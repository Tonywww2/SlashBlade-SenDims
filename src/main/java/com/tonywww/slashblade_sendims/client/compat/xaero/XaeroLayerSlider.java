package com.tonywww.slashblade_sendims.client.compat.xaero;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** "分层浏览"档的选层控件：滑条从左到右是最低层到最高层，最右一格是地表；输入框填 Y，留空是地表。 */
public final class XaeroLayerSlider extends AbstractSliderButton {
    private final XaeroDimension dimension;
    private final int lowest;
    private final int highest;
    private int layer;
    private EditBox field;

    public XaeroLayerSlider(int x, int y, int width, int height, XaeroDimension dimension) {
        super(x, y, width, height, CommonComponents.EMPTY, 0.0);
        this.dimension = dimension;
        this.lowest = XaeroLayerBrowse.lowest(dimension);
        this.highest = XaeroLayerBrowse.highest(dimension);
        this.show(XaeroLayerBrowse.selected(dimension));
    }

    public EditBox createField(int x, int y, int width, int height) {
        this.field = new EditBox(Minecraft.getInstance().font, x, y, width, height, Component.literal("Y"));
        this.field.setMaxLength(5);
        this.field.setFilter(text -> text.matches("-?\\d*"));
        this.field.setValue(this.fieldText());
        this.field.setResponder(this::onTyped);
        return this.field;
    }

    /** 玩家换层后跟过去；"未到达"和输入框的提示也随之更新。 */
    public void tick() {
        int selected = XaeroLayerBrowse.selected(this.dimension);
        if (selected != this.layer) this.moveTo(selected);
        this.updateMessage();
        if (this.field != null) {
            String hint = this.field.getValue().isEmpty() ? XaeroLayerBrowse.label(this.dimension, XaeroLayerBrowse.SURFACE).getString() : "";
            this.field.setSuggestion(hint);
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key != GLFW.GLFW_KEY_LEFT && key != GLFW.GLFW_KEY_RIGHT) return super.keyPressed(key, scanCode, modifiers);
        this.choose(this.stepOf(this.layer) + (key == GLFW.GLFW_KEY_LEFT ? -1 : 1));
        return true;
    }

    @Override
    protected void applyValue() {
        this.choose((int) Math.round(this.value * this.lastStep()));
    }

    @Override
    protected void updateMessage() {
        this.setMessage(XaeroLayerBrowse.label(this.dimension, this.layer));
    }

    private void choose(int step) {
        step = Mth.clamp(step, 0, this.lastStep());
        int chosen = step == this.lastStep() ? XaeroLayerBrowse.SURFACE : this.lowest + step;
        XaeroLayerBrowse.select(this.dimension, chosen);
        this.moveTo(chosen);
    }

    private void onTyped(String text) {
        if (text.equals("-")) return;
        int typed = text.isEmpty() ? XaeroLayerBrowse.SURFACE : Mth.clamp(Integer.parseInt(text) >> 4, this.lowest, this.highest);
        if (typed == this.layer) return;
        XaeroLayerBrowse.select(this.dimension, typed);
        this.show(typed);
    }

    private void moveTo(int layer) {
        boolean changed = layer != this.layer;
        this.show(layer);
        if (changed && this.field != null) this.field.setValue(this.fieldText());
    }

    private void show(int layer) {
        this.layer = layer;
        this.value = this.stepOf(layer) / (double) this.lastStep();
        this.updateMessage();
    }

    private String fieldText() {
        return this.layer == XaeroLayerBrowse.SURFACE ? "" : Integer.toString(this.layer << 4);
    }

    private int stepOf(int layer) {
        return layer == XaeroLayerBrowse.SURFACE ? this.lastStep() : Mth.clamp(layer - this.lowest, 0, this.lastStep() - 1);
    }

    private int lastStep() {
        return this.highest + 1 - this.lowest;
    }
}
