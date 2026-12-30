package com.tonywww.slashblade_sendims.client.bladetooltip;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;

/** 提示框里的一块内容：宽度由外面给定，高度随宽度变化。 */
interface Block {
    int LINE = 10;

    /** 一行写完需要的宽度；可以随意折行的内容为 0。 */
    default float width() {
        return 0;
    }

    float height(float width);

    void draw(Draw draw, float x, float y, float width);

    static float widest(List<? extends Block> blocks) {
        float width = 0;
        for (Block block : blocks) width = Math.max(width, block.width());
        return width;
    }

    record Gap(float size) implements Block {
        @Override
        public float height(float width) {
            return size;
        }

        @Override
        public void draw(Draw draw, float x, float y, float width) {}
    }

    /** 横线，上下各留 margin。 */
    record Rule(float margin) implements Block {
        @Override
        public float height(float width) {
            return margin * 2 + 1;
        }

        @Override
        public void draw(Draw draw, float x, float y, float width) {
            draw.fill(x, y + margin, x + width, y + margin + 1, Draw.WHITE, 0.13F);
        }
    }

    /** 小标题，后面接一条横线。 */
    record Section(Component title) implements Block {
        @Override
        public float width() {
            return Draw.width(title);
        }

        @Override
        public float height(float width) {
            return 12;
        }

        @Override
        public void draw(Draw draw, float x, float y, float width) {
            float end = draw.text(title, x, y + 1, Draw.HEAD);
            draw.fill(x + end + 4, y + 5, x + width, y + 6, Draw.WHITE, 0.13F);
        }
    }

    interface Painter {
        void draw(Draw draw, float x, float y, float width);
    }

    /** 高度固定、自己画的一块。 */
    record Fixed(float width, float height, Painter painter) implements Block {
        @Override
        public float height(float width) {
            return height;
        }

        @Override
        public void draw(Draw draw, float x, float y, float width) {
            painter.draw(draw, x, y, width);
        }
    }

    /** 整体右移。 */
    record Indent(Block inner, float left) implements Block {
        @Override
        public float width() {
            float width = inner.width();
            return width == 0 ? 0 : width + left;
        }

        @Override
        public float height(float width) {
            return inner.height(width - left);
        }

        @Override
        public void draw(Draw draw, float x, float y, float width) {
            inner.draw(draw, x + left, y, width - left);
        }
    }

    /** 左边一个标签、图标或名字，右边是内容；left 是右边内容离左端的距离。 */
    record Side(Block head, float left, Block inner) implements Block {
        @Override
        public float width() {
            float width = inner.width();
            return width == 0 ? 0 : width + left;
        }

        @Override
        public float height(float width) {
            return Math.max(head.height(left), inner.height(width - left));
        }

        @Override
        public void draw(Draw draw, float x, float y, float width) {
            head.draw(draw, x, y, left);
            inner.draw(draw, x + left, y, width - left);
        }
    }

    /** 从上到下排列。 */
    record Column(List<Block> blocks) implements Block {
        @Override
        public float width() {
            return widest(blocks);
        }

        @Override
        public float height(float width) {
            float height = 0;
            for (Block block : blocks) height += block.height(width);
            return height;
        }

        @Override
        public void draw(Draw draw, float x, float y, float width) {
            for (Block block : blocks) {
                block.draw(draw, x, y, width);
                y += block.height(width);
            }
        }
    }

    /** 左右两栏，中间一条竖线。 */
    record Split(Block left, Block right, float leftWidth, float gap) implements Block {
        @Override
        public float height(float width) {
            return Math.max(left.height(leftWidth), right.height(width - leftWidth - gap));
        }

        @Override
        public void draw(Draw draw, float x, float y, float width) {
            float middle = x + leftWidth + gap / 2;
            left.draw(draw, x, y, leftWidth);
            draw.fill(middle - 0.5F, y + 1, middle + 0.5F, y + height(width) - 1, Draw.WHITE, 0.16F);
            right.draw(draw, x + leftWidth + gap, y, width - leftWidth - gap);
        }
    }

    /** 一行排得下就排成一行，排不下就一项一行。 */
    record Row(List<Block> items, float gap) implements Block {
        @Override
        public float width() {
            float width = -gap;
            for (Block item : items) width += item.width() + gap;
            return width;
        }

        @Override
        public float height(float width) {
            if (width() > width) return new Column(items).height(width);
            float height = 0;
            for (Block item : items) height = Math.max(height, item.height(item.width()));
            return height;
        }

        @Override
        public void draw(Draw draw, float x, float y, float width) {
            if (width() > width) {
                new Column(items).draw(draw, x, y, width);
                return;
            }
            for (Block item : items) {
                item.draw(draw, x, y, item.width());
                x += item.width() + gap;
            }
        }
    }

    /** 短行分列：先从上到下，再到下一列；放不下就少分几列。 */
    record Lines(List<Block> items, int most, float gap) implements Block {
        @Override
        public float width() {
            return items.isEmpty() ? 0 : most * (widest(items) + gap) - gap;
        }

        private int columns(float width) {
            return Mth.clamp((int) ((width + gap) / (widest(items) + gap)), 1, most);
        }

        private int rows(int columns) {
            return Mth.positiveCeilDiv(items.size(), columns);
        }

        @Override
        public float height(float width) {
            int columns = columns(width);
            return columns == 1 ? new Column(items).height(width) : rows(columns) * LINE;
        }

        @Override
        public void draw(Draw draw, float x, float y, float width) {
            int columns = columns(width), rows = rows(columns);
            if (columns == 1) {
                new Column(items).draw(draw, x, y, width);
                return;
            }
            float cell = (width - gap * (columns - 1)) / columns;
            for (int i = 0; i < items.size(); i++) {
                items.get(i).draw(draw, x + i / rows * (cell + gap), y + i % rows * LINE, cell);
            }
        }
    }

    /** 等宽的格子，从左到右再换行。 */
    record Grid(List<Block> items, int columns, float gap) implements Block {
        private float cell(float width) {
            return (width - gap * (columns - 1)) / columns;
        }

        private float row(int first, float width) {
            float height = 0;
            for (int i = first; i < Math.min(first + columns, items.size()); i++) {
                height = Math.max(height, items.get(i).height(cell(width)));
            }
            return height;
        }

        @Override
        public float height(float width) {
            float height = -3;
            for (int i = 0; i < items.size(); i += columns) height += row(i, width) + 3;
            return height;
        }

        @Override
        public void draw(Draw draw, float x, float y, float width) {
            float cell = cell(width);
            for (int i = 0; i < items.size(); i++) {
                if (i > 0 && i % columns == 0) y += row(i - columns, width) + 3;
                items.get(i).draw(draw, x + i % columns * (cell + gap), y, cell);
            }
        }
    }
}
