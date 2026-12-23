package com.tonywww.slashblade_sendims.client.guide;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * 画引导：遮罩、锚点线框（Tetra 的选中括角 + 细框，任意宽高，一步可以有好几个）、连线和文本卡。
 * 一步完成后线框变绿，主线框角上打勾，停一下再换到下一步的位置。
 * 界面打开时在 ScreenEvent.Render.Post 画，否则在 RenderGuiEvent.Post 画。
 * 所有线框、连线、遮罩写进同一批 GUI 四边形。说明与线框都只绘制，不参与鼠标命中。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class GuideOverlay {
    private GuideOverlay() {
    }

    private static final float Z = 350f;
    private static final int GAP = 12;
    private static final int WHITE = 0xFFFFFF, INK = 0x111619;
    /** 线框（含留白）的最小边长：括角再外扩 2 后正好是 Tetra 原图的 16×16，四个角不会重叠。 */
    private static final int MIN_FRAME = 12;
    private static final long MORPH_MS = 200, CARD_FADE_MS = 150, LINE_MS = 180, BREATH_MS = 1200, RIPPLE_EVERY_MS = 2400, RIPPLE_MS = 700;
    static final long CHECK_MS = 160;

    private static final int LEFT = 0, RIGHT = 1, ABOVE = 2, BELOW = 3, DOCKED = 4;

    /** 一个线框。下标和步骤里的锚点顺序一致，第一个是主线框。 */
    private static final class Frame {
        final GuideRect target = new GuideRect(), shown = new GuideRect(), from = new GuideRect();
        boolean visible;
        long start;
    }

    private static final List<Frame> frames = new ArrayList<>();
    /** 上一步留下的线框，新线框从它们的位置移过来。 */
    private static final List<GuideRect> last = new ArrayList<>();
    /** 全部线框（目标位置）的外接矩形，卡片据此选边、让开。 */
    private static final GuideRect bounds = new GuideRect(), probe = new GuideRect();
    private static long stepStart, cardStart;
    private static int seenView = -1;
    /** 每个步骤第一次找到锚点时定下卡片在哪一侧，避免界面动画中途来回翻。 */
    private static int stepSide = -1, lastSide = -1;

    static void reset() {
        frames.clear();
        last.clear();
        stepSide = -1;
        lastSide = -1;
        seenView = -1;
        GuideCard.dispose();
    }

    static void dispose() {
        reset();
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void screen(ScreenEvent.Render.Post event) {
        if (!GuideRuntime.active()) return;
        draw(event.getGuiGraphics(), event.getScreen());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void hud(RenderGuiEvent.Post event) {
        if (!GuideRuntime.active()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.options.hideGui) return;
        draw(event.getGuiGraphics(), null);
    }

    private static void draw(GuiGraphics g, Screen screen) {
        if (com.tonywww.slashblade_sendims.tutorial.AutoClient.frozen()) return;
        GuideDefinition.Step step = GuideRuntime.shownStep();
        if (step == null) return;
        long now = Util.getMillis();
        if (GuideRuntime.view() != seenView) {
            seenView = GuideRuntime.view();
            stepStart = now;
            cardStart = now;
            stepSide = -1;
            last.clear();
            for (Frame f : frames) if (f.visible) last.add(new GuideRect().copy(f.shown));
            while (frames.size() < step.anchors.length) frames.add(new Frame());
            while (frames.size() > step.anchors.length) frames.remove(frames.size() - 1);
            for (Frame f : frames) f.visible = false;
        }

        // 1. 找到这一步的每个锚点。刚打开界面时上一步的方块已经不在画面里，借下一步的位置摆卡片，免得它来回跳
        boolean resolved = locate(screen, step, now);
        boolean placed = resolved || GuideRuntime.holding() && preview(screen, GuideRuntime.step());

        // 2. 预留说明文字和键位提示的空间
        float cardH = GuideCard.prepare(g, screen, placed);

        var win = Minecraft.getInstance().getWindow();
        int sw = win.getGuiScaledWidth(), sh = win.getGuiScaledHeight();

        // 3. 卡片位置
        float cw = GuideCard.width();
        int side;
        float cx, cy;
        float pl = 0, pr = 0;
        boolean panel = screen instanceof AbstractContainerScreen<?>;
        if (panel) {
            AbstractContainerScreen<?> acs = (AbstractContainerScreen<?>) screen;
            float scale = GuideAnchors.scale(acs);
            pl = acs.getGuiLeft() * scale;
            pr = pl + acs.getXSize() * scale;
        }
        int bottom = placed && screen == null ? sh - 48 : sh;
        if (!placed) {
            // 无线框时按完整屏幕居中，不受容器偏移或快捷栏预留高度影响。
            side = DOCKED;
            cx = sw - cw - 8;
            cy = (sh - cardH) * .5f;
        } else {
            // HUD 投影和 JEI 目标可以跨过屏幕中心。原侧放不下时才重新选边。
            if (stepSide < 0 || !fits(stepSide, bounds, cw, cardH, sw, bottom)) {
                stepSide = pickSide(resolved ? step.side : GuideRuntime.step().side, bounds, panel, pl, pr, cw, cardH, sw, bottom);
            }
            side = stepSide;
            switch (side) {
                case LEFT -> cx = (panel ? Math.min(pl, bounds.x) : bounds.x) - GAP - cw;
                case RIGHT -> cx = (panel ? Math.max(pr, bounds.x + bounds.w) : bounds.x + bounds.w) + GAP;
                default -> cx = bounds.cx() - cw / 2f;
            }
            switch (side) {
                case ABOVE -> cy = bounds.y - GAP - cardH;
                case BELOW -> cy = bounds.y + bounds.h + GAP;
                default -> cy = bounds.cy() - cardH / 2f;
            }
        }
        cx = Mth.clamp(cx, 4, Math.max(4, sw - cw - 4));
        cy = Mth.clamp(cy, 4, Math.max(4, bottom - cardH - 4));
        if (screen != null && side != lastSide) {
            // 卡片换了位置（例如锚点刚出现）就重新淡入
            lastSide = side;
            cardStart = now;
        }
        float cardA = ease(Mth.clamp((now - cardStart) / (float) CARD_FADE_MS, 0f, 1f));
        // 出现时朝锚点方向滑入 6 像素（按物理像素取整，避免贴图采样抖动）
        float slide = (1f - cardA) * 6f;
        float scale = (float) win.getGuiScale();
        if (side == LEFT) cx -= slide;
        else if (side == RIGHT || side == DOCKED) cx += slide;
        else if (side == ABOVE) cy -= slide;
        else cy += slide;
        cx = Math.round(cx * scale) / scale;
        cy = Math.round(cy * scale) / scale;

        // 4. 纯色四边形一批：遮罩、细框、连线及回退括角
        g.pose().pushPose();
        g.pose().translate(0f, 0f, Z);
        Matrix4f m = g.pose().last().pose();
        boolean sprites = GuideSprites.available(), checked = GuideRuntime.checked();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        float appear = ease(Mth.clamp((now - stepStart) / (float) MORPH_MS, 0f, 1f));
        int color = checked ? GuideCard.DONE : GuideCard.SIGNAL, brackets = checked ? GuideCard.DONE : WHITE;
        float frameA = 0f, rippleA = 0f, rippleGrow = 0f;
        if (resolved) {
            if (step.dim) dim(vc, m, bounds, sw, sh, 0.35f * appear);
            float breath = checked ? 1f : 0.775f + 0.225f * Mth.sin((now % BREATH_MS) / (float) BREATH_MS * Mth.TWO_PI);
            frameA = breath * Math.max(appear, 0.35f);
            // 平时每隔一阵荡开一圈；打勾时只荡开一次
            long rp = checked ? GuideRuntime.checkedMs() : now % RIPPLE_EVERY_MS;
            if (rp < RIPPLE_MS) {
                float p = rp / (float) RIPPLE_MS;
                rippleGrow = ease(p) * 6f;
                rippleA = 0.45f * (1f - p) * frameA;
            }
            Frame near = null;
            for (Frame f : frames) {
                if (!f.visible) continue;
                // 细框在线框位置，括角再向外 2 像素（与 Tetra 选中格的样子一致）
                int fx = Math.round(f.shown.x), fy = Math.round(f.shown.y), fw = Math.round(f.shown.w), fh = Math.round(f.shown.h);
                outline(vc, m, fx - 1, fy - 1, fw + 2, fh + 2, INK, 0.72f * frameA);
                outline(vc, m, fx, fy, fw, fh, color, 0.9f * frameA);
                if (!sprites) {
                    plainBrackets(vc, m, fx, fy, fw, fh, 2, brackets, frameA);
                    if (rippleA > 0.01f) plainBrackets(vc, m, fx, fy, fw, fh, 2 + Math.round(rippleGrow), brackets, rippleA);
                }
                if (near == null || closer(side, f.shown, near.shown)) near = f;
            }
            // 连线从最靠近卡片的线框引出；卡片只能压在线框上时不画
            if (cardH > 0f && near != null && !overlaps(near.shown, cx, cy, cw, cardH)) {
                float lineT = ease(Mth.clamp((now - cardStart) / (float) LINE_MS, 0f, 1f));
                connector(vc, m, near.shown, side, cx, cy, cw, cardH, color, lineT, 0.8f * cardA);
            }
        }
        RenderSystem.enableDepthTest();
        g.flush();

        // 5. Tetra 括角、线框角上的勾和原生指南卡片
        if (sprites && resolved) {
            GuideSprites.begin(GuideSprites.WORKBENCH, false);
            for (Frame f : frames) {
                if (!f.visible) continue;
                int fx = Math.round(f.shown.x), fy = Math.round(f.shown.y), fw = Math.round(f.shown.w), fh = Math.round(f.shown.h);
                GuideSprites.brackets(m, fx, fy, fw, fh, 2, brackets, frameA);
                if (rippleA > 0.01f) GuideSprites.brackets(m, fx, fy, fw, fh, 2 + Math.round(rippleGrow), brackets, rippleA);
            }
            GuideSprites.end();
        }
        if (checked && resolved) {
            for (Frame f : frames) {
                if (!f.visible) continue;
                vc = g.bufferSource().getBuffer(RenderType.gui());
                badge(vc, m, Math.round(f.shown.x + f.shown.w), Math.round(f.shown.y), GuideRuntime.checkedMs());
                g.flush();
                break;
            }
        }
        if (cardA > 0f) GuideCard.draw(g, cx, cy, cardA);
        g.pose().popPose();
    }

    /** 更新每个线框的目标和动画位置，算出外接矩形。一个都找不到时返回 false。 */
    private static boolean locate(Screen screen, GuideDefinition.Step step, long now) {
        boolean allowed = GuideAnchors.allowed(screen, step), any = false;
        for (int i = 0; i < frames.size(); i++) {
            Frame f = frames.get(i);
            if (!allowed || !GuideAnchors.resolve(screen, step.anchors[i], f.target)) {
                f.visible = false;
                continue;
            }
            frame(f.target, step.pad);
            if (!f.visible) {
                f.visible = true;
                f.start = now;
                if (last.isEmpty() || now - stepStart > MORPH_MS) f.from.copy(f.target).grow(6);
                else f.from.copy(last.get(Math.min(i, last.size() - 1)));
            }
            float t = Mth.clamp((now - f.start) / (float) MORPH_MS, 0f, 1f);
            if (t >= 1f) f.shown.copy(f.target);
            else lerp(f.from, f.target, ease(t), f.shown);
            if (any) bounds.join(f.target);
            else bounds.copy(f.target);
            any = true;
        }
        return any;
    }

    /** 只算外接矩形，不画框。 */
    private static boolean preview(Screen screen, GuideDefinition.Step step) {
        if (step == null || !GuideAnchors.allowed(screen, step)) return false;
        boolean any = false;
        for (GuideAnchors.Anchor[] options : step.anchors) {
            if (!GuideAnchors.resolve(screen, options, probe)) continue;
            frame(probe, step.pad);
            if (any) bounds.join(probe);
            else bounds.copy(probe);
            any = true;
        }
        return any;
    }

    /** 内容范围 → 线框范围：按步骤留白外扩、保证最小尺寸、对齐到整像素，任意宽高都能圈住。 */
    private static void frame(GuideRect r, int pad) {
        r.grow(pad).atLeast(MIN_FRAME);
        float x = Math.round(r.x), y = Math.round(r.y);
        r.set(x, y, Math.round(r.x + r.w) - x, Math.round(r.y + r.h) - y);
    }

    private static boolean closer(int side, GuideRect a, GuideRect b) {
        return switch (side) {
            case LEFT -> a.x < b.x;
            case RIGHT -> a.x + a.w > b.x + b.w;
            case ABOVE -> a.y < b.y;
            case BELOW -> a.y + a.h > b.y + b.h;
            default -> false;
        };
    }

    private static boolean overlaps(GuideRect r, float x, float y, float w, float h) {
        return x < r.x + r.w && x + w > r.x && y < r.y + r.h && y + h > r.y;
    }

    private static boolean fits(int side, GuideRect a, float cw, float ch, int sw, int sh) {
        return switch (side) {
            case LEFT -> a.x - GAP - cw >= 4;
            case RIGHT -> a.x + a.w + GAP + cw <= sw - 4;
            case ABOVE -> a.y - GAP - ch >= 4;
            case BELOW -> a.y + a.h + GAP + ch <= sh - 4;
            default -> false;
        };
    }

    private static int pickSide(String wanted, GuideRect a, boolean panel, float pl, float pr, float cw, float ch, int sw, int sh) {
        switch (wanted) {
            case "left": return LEFT;
            case "right": return RIGHT;
            case "above": return ABOVE;
            case "below": return BELOW;
            default: break;
        }
        float leftEdge = panel ? Math.min(pl, a.x) : a.x;
        float rightEdge = panel ? Math.max(pr, a.x + a.w) : a.x + a.w;
        boolean leftFits = leftEdge - GAP - cw >= 4;
        boolean rightFits = rightEdge + GAP + cw <= sw - 4;
        boolean preferRight = panel ? a.cx() > (pl + pr) * 0.5f + (pr - pl) * 0.15f : a.cx() < sw * 0.5f + 1;
        if (preferRight ? rightFits : leftFits) return preferRight ? RIGHT : LEFT;
        if (preferRight ? leftFits : rightFits) return preferRight ? LEFT : RIGHT;
        if (fits(LEFT, a, cw, ch, sw, sh)) return LEFT;
        if (fits(RIGHT, a, cw, ch, sw, sh)) return RIGHT;
        if (a.y + a.h + GAP + ch <= sh - 4) return BELOW;
        if (a.y - GAP - ch >= 4) return ABOVE;
        return a.cx() < sw * .5f ? RIGHT : LEFT;
    }

    // ---------------------------------------------------------------- 图形

    /** 遮罩：四块矩形围出线框外 3 像素的洞。 */
    private static void dim(VertexConsumer vc, Matrix4f m, GuideRect r, int sw, int sh, float a) {
        float x0 = r.x - 3, y0 = r.y - 3, x1 = r.x + r.w + 3, y1 = r.y + r.h + 3;
        quad(vc, m, 0, 0, sw, y0, 0, a);
        quad(vc, m, 0, y1, sw, sh, 0, a);
        quad(vc, m, 0, y0, x0, y1, 0, a);
        quad(vc, m, x1, y0, sw, y1, 0, a);
    }

    /** 没有 Tetra 贴图时的括角：四角 L 形，臂长 4。 */
    private static void plainBrackets(VertexConsumer vc, Matrix4f m, float x, float y, float w, float h, int out, int rgb, float a) {
        float x0 = x - out, y0 = y - out, x1 = x + w + out, y1 = y + h + out;
        float arm = 4f;
        corner(vc, m, x0, y0, arm, 1, 1, rgb, a);
        corner(vc, m, x1, y0, arm, -1, 1, rgb, a);
        corner(vc, m, x0, y1, arm, 1, -1, rgb, a);
        corner(vc, m, x1, y1, arm, -1, -1, rgb, a);
    }

    /** (x, y) 是角点；dx/dy 指向框内。L 形，1 像素粗。 */
    private static void corner(VertexConsumer vc, Matrix4f m, float x, float y, float arm, int dx, int dy, int rgb, float a) {
        float px = dx > 0 ? x : x - 1, py = dy > 0 ? y : y - 1;
        quad(vc, m, Math.min(px, px + dx * arm), py, Math.max(px + 1, px + 1 + dx * (arm - 1)), py + 1, rgb, a);
        quad(vc, m, px, Math.min(py, py + dy * arm), px + 1, Math.max(py + 1, py + 1 + dy * (arm - 1)), rgb, a);
    }

    /** 像素风菱形：曼哈顿距离等于 r 的一圈像素（连线端点用）。 */
    private static void diamond(VertexConsumer vc, Matrix4f m, int cx, int cy, int r, int rgb, float a) {
        if (r <= 0) return;
        for (int dy = -r; dy <= r; dy++) {
            int dx = r - Math.abs(dy);
            quad(vc, m, cx - dx, cy + dy, cx - dx + 1, cy + dy + 1, rgb, a);
            if (dx != 0) quad(vc, m, cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, rgb, a);
        }
    }

    /**
     * 连线：从锚点朝卡片一侧的端点出发，必要时折一次，最后进到卡片边上并画一个 3×3 端点。
     * t 控制线从锚点向卡片“画出来”的进度。
     */
    private static void connector(VertexConsumer vc, Matrix4f m, GuideRect r, int side, float cx, float cy, float cw, float ch, int rgb, float t, float a) {
        if (a <= 0.01f || side == DOCKED) return;
        float ax, ay, bx, by;
        boolean horizontal = side == LEFT || side == RIGHT;
        // 起点让开括角（向外 2）；终点在卡片外 2 像素，端点菱形不压面板边框
        float extra = 2;
        if (horizontal) {
            ay = Math.round(r.cy() - 0.5f);
            ax = side == LEFT ? Math.round(r.x) - extra - 1 : Math.round(r.x + r.w) + extra;
            bx = side == LEFT ? Math.round(cx + cw) + 2 : Math.round(cx) - 3;
            by = Mth.clamp(ay, Math.round(cy) + 5, Math.round(cy + ch) - 6);
        } else {
            ax = Math.round(r.cx() - 0.5f);
            ay = side == ABOVE ? Math.round(r.y) - extra - 1 : Math.round(r.y + r.h) + extra;
            by = side == ABOVE ? Math.round(cy + ch) + 2 : Math.round(cy) - 3;
            bx = Mth.clamp(ax, Math.round(cx) + 5, Math.round(cx + cw) - 6);
        }
        // 折线：主方向走到一半，横向偏移，再走完
        float mid = horizontal ? Math.round((ax + bx) * 0.5f) : Math.round((ay + by) * 0.5f);
        float l1, l2, l3;
        if (horizontal) {
            l1 = Math.abs(mid - ax);
            l2 = Math.abs(by - ay);
            l3 = Math.abs(bx - mid);
        } else {
            l1 = Math.abs(mid - ay);
            l2 = Math.abs(bx - ax);
            l3 = Math.abs(by - mid);
        }
        float total = l1 + l2 + l3;
        if (total < 1f) return;
        float left = total * t;
        if (horizontal) {
            left = seg(vc, m, ax, ay, mid, ay, rgb, left, a);
            left = seg(vc, m, mid, ay, mid, by, rgb, left, a);
            seg(vc, m, mid, by, bx, by, rgb, left, a);
        } else {
            left = seg(vc, m, ax, ay, ax, mid, rgb, left, a);
            left = seg(vc, m, ax, mid, bx, mid, rgb, left, a);
            seg(vc, m, bx, mid, bx, by, rgb, left, a);
        }
        if (t >= 1f) {
            diamond(vc, m, Math.round(bx), Math.round(by), 2, rgb, a);
            quad(vc, m, bx, by, bx + 1, by + 1, rgb, a);
        }
    }

    /** 画一段轴向线段的前 budget 长度，返回剩余长度。端点按像素格子。 */
    private static float seg(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, int rgb, float budget, float a) {
        if (budget <= 0f) return 0f;
        float len = Math.abs(x1 - x0) + Math.abs(y1 - y0);
        if (len < 0.5f) return budget;
        float k = Math.min(1f, budget / len);
        float ex = x0 + (x1 - x0) * k, ey = y0 + (y1 - y0) * k;
        float x = Math.min(x0, ex), y = Math.min(y0, ey), right = Math.max(x0, ex) + 1, bottom = Math.max(y0, ey) + 1;
        quad(vc, m, x, y + 1, right + 1, bottom + 1, INK, .75f * a);
        quad(vc, m, x, y, right, bottom, rgb, a);
        return budget - len;
    }

    /** 像素勾，8×6；每行是 {行, 起点, 终点}。 */
    private static final int[][] CHECK = {{0, 6, 8}, {1, 5, 8}, {2, 0, 1}, {2, 4, 7}, {3, 0, 2}, {3, 3, 6}, {4, 1, 5}, {5, 2, 4}};

    /** 勾从左往右画出来，t 是进度。 */
    static void check(VertexConsumer vc, Matrix4f m, float x, float y, int rgb, float t, float a) {
        float limit = 8 * Mth.clamp(t, 0f, 1f);
        for (int[] run : CHECK) {
            float end = Math.min(run[2], limit);
            if (end > run[1]) quad(vc, m, x + run[1], y + run[0], x + end, y + run[0] + 1, rgb, a);
        }
    }

    /** 主线框右上角的勾：深色小方块垫底，在亮色界面上也看得清。 */
    private static void badge(VertexConsumer vc, Matrix4f m, int right, int top, long age) {
        float a = Mth.clamp(age / 80f, 0f, 1f);
        int x = right - 6, y = top - 7;
        quad(vc, m, x, y, x + 14, y + 12, INK, .92f * a);
        outline(vc, m, x, y, 14, 12, GuideCard.DONE, a);
        check(vc, m, x + 3, y + 3, GuideCard.DONE, age / (float) CHECK_MS, a);
    }

    static void outline(VertexConsumer vc, Matrix4f m, float x, float y, float w, float h, int rgb, float a) {
        quad(vc, m, x, y, x + w, y + 1, rgb, a);
        quad(vc, m, x, y + h - 1, x + w, y + h, rgb, a);
        quad(vc, m, x, y + 1, x + 1, y + h - 1, rgb, a);
        quad(vc, m, x + w - 1, y + 1, x + w, y + h - 1, rgb, a);
    }

    static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, int rgb, float a) {
        if (a <= 0.004f) return;
        int r = (rgb >> 16) & 0xFF, gr = (rgb >> 8) & 0xFF, b = rgb & 0xFF, al = Math.min(255, (int) (a * 255f));
        vc.vertex(m, x0, y0, 0f).color(r, gr, b, al).endVertex();
        vc.vertex(m, x0, y1, 0f).color(r, gr, b, al).endVertex();
        vc.vertex(m, x1, y1, 0f).color(r, gr, b, al).endVertex();
        vc.vertex(m, x1, y0, 0f).color(r, gr, b, al).endVertex();
    }

    private static void lerp(GuideRect a, GuideRect b, float t, GuideRect out) {
        out.x = a.x + (b.x - a.x) * t;
        out.y = a.y + (b.y - a.y) * t;
        out.w = a.w + (b.w - a.w) * t;
        out.h = a.h + (b.h - a.h) * t;
    }

    private static float ease(float t) {
        float u = 1f - t;
        return 1f - u * u * u;
    }
}
