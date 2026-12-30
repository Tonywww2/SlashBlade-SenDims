package com.tonywww.slashblade_sendims.client.bladetooltip;

import com.tonywww.slashblade_sendims.client.bladetooltip.BladeInfo.Effect;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Column;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Gap;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Lines;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Rule;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Split;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

import java.util.ArrayList;
import java.util.List;

/** 插在刀名下面的一整块内容：默认样式，或按住 Shift 的详情。 */
final class BladeCard implements TooltipComponent, ClientTooltipComponent {
    private static final int WIDTH = 204, DETAIL_WIDTH = 344;
    /** 两栏的间距。 */
    private static final float GAP = 11;
    /** 附魔超过这个数就单独分列。 */
    private static final int MANY = 8;

    private final Block content;
    private final int width, height;

    private BladeCard(List<Block> page, float width) {
        this.content = new Column(page);
        this.width = Mth.ceil(width);
        this.height = Mth.ceil(content.height(this.width));
    }

    /** 左边基础信息和附魔，右边属性；least 是提示框里其他文字需要的宽度。 */
    static BladeCard brief(BladeInfo info, float least) {
        List<Block> names = BladeBlocks.lines(info.lines.enchantments), left = new ArrayList<>();
        boolean many = names.size() > MANY;
        BladeBlocks.count(left, info.lines.soul);
        BladeBlocks.count(left, info.lines.kill);
        left.add(BladeBlocks.art(info));
        BladeBlocks.count(left, info.lines.refine);
        for (Effect effect : info.effects) left.add(BladeBlocks.effect(effect, false));
        if (!many) left.addAll(names);
        List<Block> right = new ArrayList<>();
        BladeBlocks.attributes(right, info, false);
        float leftWidth = Mth.clamp(Mth.ceil(Block.widest(left)), 84, 122);
        float rightWidth = Mth.clamp(Mth.ceil(Block.widest(right)), 84, 110);

        List<Block> page = new ArrayList<>(List.of(new Gap(1), BladeBlocks.header(info),
                new BladeScene(info, 34, 3, 3, !info.parts.isEmpty()), BladeBlocks.gauge(info)));
        BladeBlocks.powers(page, info);
        float width = Math.max(Math.max(WIDTH, least), Math.max(leftWidth + GAP + rightWidth, Block.widest(page)));
        page.add(new Split(new Column(left), new Column(right), leftWidth, GAP));
        if (many) {
            page.add(new Rule(2));
            page.add(new Lines(names, (int) (width / 62), 6));
        }
        if (info.rarity != null || !info.sockets.isEmpty()) page.add(new Rule(2));
        BladeBlocks.mythic(page, info);
        page.add(Text.line(Text.lang("hint"), Draw.MUTE));
        return new BladeCard(page, width);
    }

    /** 上面一条刀图，左边基础信息、附魔和属性，右边 SA 与 SE 的说明，模块化刀的部件排在下面。 */
    static BladeCard detail(BladeInfo info, float least, float most) {
        float width = Math.max(least, Math.min(DETAIL_WIDTH, most));
        List<Block> page = new ArrayList<>(List.of(new Gap(1), BladeBlocks.hero(info), new Gap(4)));
        BladeBlocks.powers(page, info);
        page.add(columns(info, width));
        if (!info.parts.isEmpty()) {
            page.add(new Rule(3));
            BladeBlocks.parts(page, info, width);
        }
        BladeBlocks.footer(page, info);
        return new BladeCard(page, width);
    }

    /** 试几种左栏宽度，取最矮的；左栏的短行放不下时尽量宽。 */
    private static Block columns(BladeInfo info, float width) {
        Block best = null;
        float lowest = Float.MAX_VALUE;
        for (float leftWidth = 134; leftWidth <= 166; leftWidth += 8) {
            List<Block> left = new ArrayList<>(), right = new ArrayList<>();
            BladeBlocks.count(left, info.lines.soul);
            BladeBlocks.count(left, info.lines.kill);
            BladeBlocks.count(left, info.lines.refine);
            if (info.parts.isEmpty()) {
                List<Block> names = BladeBlocks.lines(info.lines.enchantments);
                left.add(new Lines(names, names.size() > 3 ? 2 : 1, 6));
            }
            if (new Column(left).height(leftWidth) > 0) left.add(new Gap(3));
            BladeBlocks.attributes(left, info, true);
            BladeBlocks.skills(right, info);
            boolean shorter = new Column(left).height(leftWidth) <= new Column(right).height(width - leftWidth - GAP);
            (shorter ? left : right).addAll(BladeBlocks.mythicDetail(info));

            Block split = new Split(new Column(left), new Column(right), leftWidth, GAP);
            float height = split.height(width) + (Block.widest(left) > leftWidth ? 1000 - leftWidth : 0);
            if (height < lowest) {
                lowest = height;
                best = split;
            }
        }
        return best;
    }

    @Override
    public int getWidth(Font font) {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics g) {
        content.draw(new Draw(g), x, y, width);
        g.flush();
    }
}
