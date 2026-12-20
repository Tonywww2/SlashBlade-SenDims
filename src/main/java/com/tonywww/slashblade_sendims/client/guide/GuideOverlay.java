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

/**
 * 画引导：遮罩、锚点线框（Tetra 的选中括角 + 细框，任意宽高）、连线和文本卡。
 * 界面打开时在 ScreenEvent.Render.Post 画，否则在 RenderGuiEvent.Post 画。
 * 所有线框、连线、遮罩写进同一批 GUI 四边形。说明与线框都只绘制，不参与鼠标命中。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class GuideOverlay {
    private GuideOverlay() {
    }

    private static final float Z = 350f;
    private static final int GAP = 12;
    private static final int WHITE = 0xFFFFFF;
    /** 线框（含留白）的最小边长：括角再外扩 2 后正好是 Tetra 原图的 16×16，四个角不会重叠。 */
    private static final int MIN_FRAME = 12;
    private static final long MORPH_MS = 200, CARD_FADE_MS = 150, LINE_MS = 180, BREATH_MS = 1200, RIPPLE_EVERY_MS = 2400, RIPPLE_MS = 700;

    private static final int LEFT = 0, RIGHT = 1, ABOVE = 2, BELOW = 3, DOCKED = 4;

    private static final GuideRect anchor = new GuideRect();
    private static final GuideRect shown = new GuideRect();
    private static final GuideRect from = new GuideRect();
    private static boolean hasShown;
    private static long morphStart, stepStart, cardStart;
    private static int seenVersion = -1;
    /** 每个步骤第一次找到锚点时定下卡片在哪一侧，避免界面动画中途来回翻。 */
    private static int stepSide = -1, lastSide = -1;

    static void reset() {
        hasShown = false;
        stepSide = -1;
        lastSide = -1;
        seenVersion = -1;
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
        GuideDefinition.Step step = GuideRuntime.step();
        if (step == null) return;
        long now = Util.getMillis();
        int version = GuideRuntime.version();
        if (version != seenVersion) {
            seenVersion = version;
            stepStart = now;
            cardStart = now;
            stepSide = -1;
            if (hasShown) {
                from.copy(shown);
                morphStart = now;
            }
        }

        // 1. 预留说明文字和键位提示的空间
        boolean resolved = GuideAnchors.resolve(screen, step.anchor, anchor);
        float cardH = GuideCard.prepare(g, screen, resolved);

        // 2. 锚点与线框动画
        if (resolved) {
            // 内容范围 → 线框范围：按步骤留白外扩、保证最小尺寸、对齐到整像素，任意宽高都能圈住
            anchor.grow(step.pad).atLeast(MIN_FRAME);
            float fx = Math.round(anchor.x), fy = Math.round(anchor.y);
            anchor.set(fx, fy, Math.round(anchor.x + anchor.w) - fx, Math.round(anchor.y + anchor.h) - fy);
            if (!hasShown) {
                from.copy(anchor).grow(6);
                morphStart = now;
                hasShown = true;
            }
            float t = Mth.clamp((now - morphStart) / (float) MORPH_MS, 0f, 1f);
            if (t >= 1f) shown.copy(anchor);
            else lerp(from, anchor, ease(t), shown);
        } else {
            hasShown = false;
        }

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
            pl = acs.getGuiLeft();
            pr = pl + acs.getXSize();
        }
        int bottom = resolved && screen == null ? sh - 48 : sh;
        if (!resolved) {
            // 无线框时按完整屏幕居中，不受容器偏移或快捷栏预留高度影响。
            side = DOCKED;
            cx = sw - cw - 8;
            cy = (sh - cardH) * .5f;
        } else {
            // HUD 投影和 JEI 目标可以跨过屏幕中心。原侧放不下时才重新选边。
            if (stepSide < 0 || !fits(stepSide, anchor, cw, cardH, sw, bottom)) {
                stepSide = pickSide(step.side, anchor, panel, pl, pr, cw, cardH, sw, bottom);
            }
            side = stepSide;
            float ax = shown.cx(), ay = shown.cy();
            switch (side) {
                case LEFT -> cx = (panel ? Math.min(pl, shown.x) : shown.x) - GAP - cw;
                case RIGHT -> cx = (panel ? Math.max(pr, shown.x + shown.w) : shown.x + shown.w) + GAP;
                default -> cx = ax - cw / 2f;
            }
            switch (side) {
                case ABOVE -> cy = shown.y - GAP - cardH;
                case BELOW -> cy = shown.y + shown.h + GAP;
                default -> cy = ay - cardH / 2f;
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
        boolean sprites = GuideSprites.available();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        float appear = ease(Mth.clamp((now - stepStart) / (float) MORPH_MS, 0f, 1f));
        float frameA = 0f, rippleA = 0f, rippleGrow = 0f;
        if (resolved) {
            if (step.dim) dim(vc, m, shown, sw, sh, 0.35f * appear);
            float breath = 0.775f + 0.225f * Mth.sin((now % BREATH_MS) / (float) BREATH_MS * Mth.TWO_PI);
            frameA = breath * Math.max(appear, 0.35f);
            long rp = now % RIPPLE_EVERY_MS;
            if (rp < RIPPLE_MS) {
                float p = rp / (float) RIPPLE_MS;
                rippleGrow = ease(p) * 6f;
                rippleA = 0.45f * (1f - p) * frameA;
            }
            // 细框在线框位置，括角再向外 2 像素（与 Tetra 选中格的样子一致）
            int fx = Math.round(shown.x), fy = Math.round(shown.y), fw = Math.round(shown.w), fh = Math.round(shown.h);
            outline(vc, m, fx - 1, fy - 1, fw + 2, fh + 2, 0x111619, 0.72f * frameA);
            outline(vc, m, fx, fy, fw, fh, GuideCard.SIGNAL, 0.9f * frameA);
            if (!sprites) {
                plainBrackets(vc, m, fx, fy, fw, fh, 2, frameA);
                if (rippleA > 0.01f) plainBrackets(vc, m, fx, fy, fw, fh, 2 + Math.round(rippleGrow), rippleA);
            }
            if (cardH > 0f) {
                float lineT = ease(Mth.clamp((now - cardStart) / (float) LINE_MS, 0f, 1f));
                connector(vc, m, shown, side, cx, cy, cw, cardH, lineT, 0.8f * cardA);
            }
        }
        RenderSystem.enableDepthTest();
        g.flush();

        // 5. Tetra 括角和原生指南卡片
        if (sprites && resolved) {
            int fx = Math.round(shown.x), fy = Math.round(shown.y), fw = Math.round(shown.w), fh = Math.round(shown.h);
            GuideSprites.begin(GuideSprites.WORKBENCH, false);
            GuideSprites.brackets(m, fx, fy, fw, fh, 2, frameA);
            if (rippleA > 0.01f) GuideSprites.brackets(m, fx, fy, fw, fh, 2 + Math.round(rippleGrow), rippleA);
            GuideSprites.end();
        }
        if (cardA > 0f) GuideCard.draw(g, cx, cy, cardA);
        g.pose().popPose();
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
    private static void plainBrackets(VertexConsumer vc, Matrix4f m, float x, float y, float w, float h, int out, float a) {
        float x0 = x - out, y0 = y - out, x1 = x + w + out, y1 = y + h + out;
        float arm = 4f;
        corner(vc, m, x0, y0, arm, 1, 1, a);
        corner(vc, m, x1, y0, arm, -1, 1, a);
        corner(vc, m, x0, y1, arm, 1, -1, a);
        corner(vc, m, x1, y1, arm, -1, -1, a);
    }

    /** (x, y) 是角点；dx/dy 指向框内。L 形，1 像素粗。 */
    private static void corner(VertexConsumer vc, Matrix4f m, float x, float y, float arm, int dx, int dy, float a) {
        float px = dx > 0 ? x : x - 1, py = dy > 0 ? y : y - 1;
        quad(vc, m, Math.min(px, px + dx * arm), py, Math.max(px + 1, px + 1 + dx * (arm - 1)), py + 1, WHITE, a);
        quad(vc, m, px, Math.min(py, py + dy * arm), px + 1, Math.max(py + 1, py + 1 + dy * (arm - 1)), WHITE, a);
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
    private static void connector(VertexConsumer vc, Matrix4f m, GuideRect r, int side, float cx, float cy, float cw, float ch, float t, float a) {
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
            left = seg(vc, m, ax, ay, mid, ay, left, a);
            left = seg(vc, m, mid, ay, mid, by, left, a);
            seg(vc, m, mid, by, bx, by, left, a);
        } else {
            left = seg(vc, m, ax, ay, ax, mid, left, a);
            left = seg(vc, m, ax, mid, bx, mid, left, a);
            seg(vc, m, bx, mid, bx, by, left, a);
        }
        if (t >= 1f) {
            diamond(vc, m, Math.round(bx), Math.round(by), 2, GuideCard.SIGNAL, a);
            quad(vc, m, bx, by, bx + 1, by + 1, GuideCard.SIGNAL, a);
        }
    }

    /** 画一段轴向线段的前 budget 长度，返回剩余长度。端点按像素格子。 */
    private static float seg(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float budget, float a) {
        if (budget <= 0f) return 0f;
        float len = Math.abs(x1 - x0) + Math.abs(y1 - y0);
        if (len < 0.5f) return budget;
        float k = Math.min(1f, budget / len);
        float ex = x0 + (x1 - x0) * k, ey = y0 + (y1 - y0) * k;
        float x = Math.min(x0, ex), y = Math.min(y0, ey), right = Math.max(x0, ex) + 1, bottom = Math.max(y0, ey) + 1;
        quad(vc, m, x, y + 1, right + 1, bottom + 1, 0x111619, .75f * a);
        quad(vc, m, x, y, right, bottom, GuideCard.SIGNAL, a);
        return budget - len;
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
