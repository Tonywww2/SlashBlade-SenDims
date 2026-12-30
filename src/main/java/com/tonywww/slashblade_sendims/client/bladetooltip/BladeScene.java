package com.tonywww.slashblade_sendims.client.bladetooltip;

import com.tonywww.slashblade_sendims.client.bladetooltip.BladePicture.Box;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.List;

/** 带底色的刀图；模块化刀在上下两侧标出四个部件和材料。 */
final class BladeScene implements Block {
    /** 部件在模型上的位置，以及标签放在哪个角。 */
    private record Anchor(String slot, float x, float y, boolean left, boolean top) {}

    private static final List<Anchor> ANCHORS = List.of(
            new Anchor("slashblade/handle", -5, 3.7F, true, true),
            new Anchor("slashblade/blade", 183.3F, -2.7F, false, true),
            new Anchor("slashblade/tsuba", 33.3F, -6.7F, true, false),
            new Anchor("slashblade/scabbard", 200, -24.7F, false, false));

    private final BladeInfo info;
    @Nullable private final BladePicture picture;
    private final float size, left, right;
    private final boolean labels;

    /** size 是刀图的高度，left、right 是两侧留白。 */
    BladeScene(BladeInfo info, float size, float left, float right, boolean labels) {
        this.info = info;
        this.picture = BladePicture.of(info);
        this.size = size;
        this.left = left;
        this.right = right;
        this.labels = labels;
    }

    private float margin() {
        return labels ? 12 : 3;
    }

    @Override
    public float width() {
        return labels ? Math.min(250, Math.max(pair(true), pair(false))) : 0;
    }

    /** 上面或下面两个标签一共需要的宽度。 */
    private float pair(boolean top) {
        float width = 14;
        for (Anchor anchor : ANCHORS) {
            BladePart part = part(anchor);
            if (part != null && anchor.top == top) width += slotWidth(part) + Draw.width(part.material());
        }
        return width;
    }

    @Override
    public float height(float width) {
        return size + margin() * 2;
    }

    @Override
    public void draw(Draw draw, float x, float y, float width) {
        float middle = x + width / 2, bottom = y + height(width), room = width - left - right;
        int tint = info.tint();
        draw.fade(x, y, middle, bottom, tint, 0.03F, 0.17F);
        draw.fade(middle, y, x + width, bottom, tint, 0.17F, 0.03F);
        draw.fill(x, y, x + width, bottom, Draw.WHITE, 0.035F);
        float scale = 0, originX = 0, originY = 0;
        if (picture == null) {
            draw.item(info.stack, x + left + (room - size) / 2, y + margin(), size);
        } else {
            Box box = picture.whole;
            scale = Math.min(room / box.width(), size / box.height());
            originX = x + left + (room - box.width() * scale) / 2 - box.left() * scale;
            originY = y + margin() + (size - box.height() * scale) / 2 + box.top() * scale;
            picture.draw(draw.g, originX, originY, scale);
        }
        if (!labels) return;
        // 标签要盖在刀上面。
        draw.g.pose().pushPose();
        draw.g.pose().translate(0, 0, 100);
        for (Anchor anchor : ANCHORS) {
            BladePart part = part(anchor);
            if (part == null) continue;
            float most = pair(anchor.top) <= width ? Float.MAX_VALUE : width / 2 - 7;
            Component material = Draw.trim(part.material(), most - slotWidth(part));
            float length = slotWidth(part) + Draw.width(material);
            float start = anchor.left ? x + 3 : x + width - 3 - length;
            if (picture != null) {
                // 断刀比整刀短。
                float at = anchor.slot.equals("slashblade/blade")
                        ? Math.min(anchor.x, picture.blade.right() - 5) : anchor.x;
                line(draw, part.color(), start, start + length, anchor.top ? y + 11 : bottom - 11,
                        originX + at * scale, originY - anchor.y * scale);
            }
            label(draw, part, material, start, anchor.top ? y + 1.5F : bottom - 9);
        }
        draw.g.flush();
        draw.g.pose().popPose();
    }

    /** 标签下的横线连到部件上的点。 */
    private static void line(Draw draw, int color, float start, float end, float rail, float x, float y) {
        draw.fill(Math.min(start, x), rail, Math.max(end, x + 0.5F), rail + 0.5F, color, 0.8F);
        draw.fill(x, Math.min(rail, y), x + 0.5F, Math.max(rail, y), color, 0.8F);
        draw.fill(x - 1, y - 1, x + 1.5F, y + 1.5F, 0x101114, 1);
        draw.fill(x - 0.5F, y - 0.5F, x + 1, y + 1, color, 1);
    }

    private static void label(Draw draw, BladePart part, Component material, float x, float y) {
        boolean plain = part.color() == Draw.MUTE;
        draw.text(slot(part), x, y, plain ? Draw.MUTE : Draw.TEXT);
        float left = x + slotWidth(part);
        if (!part.icon().isEmpty()) draw.item(part.icon(), left - 10, y, 8);
        draw.text(material, left, y, part.color());
    }

    @Nullable
    private BladePart part(Anchor anchor) {
        for (BladePart part : info.parts) if (part.slot().equals(anchor.slot)) return part;
        return null;
    }

    private static Component slot(BladePart part) {
        return Component.translatable("tetra.slot." + part.slot());
    }

    /** 部位名和材料图标的宽度，含后面的空隙。 */
    private static float slotWidth(BladePart part) {
        return Draw.width(slot(part)) + (part.icon().isEmpty() ? 3 : 13);
    }
}
