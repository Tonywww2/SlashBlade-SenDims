package com.tonywww.slashblade_sendims.client.guide;

/**
 * 锚点内容在 GUI 坐标里的范围（不含留白）。线框按步骤的 pad 向外扩，再保证不小于最小尺寸。
 */
public final class GuideRect {
    public float x, y, w, h;

    public GuideRect set(float x, float y, float w, float h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        return this;
    }

    public GuideRect copy(GuideRect o) {
        x = o.x;
        y = o.y;
        w = o.w;
        h = o.h;
        return this;
    }

    /** 四边各向外扩 d。 */
    public GuideRect grow(float d) {
        x -= d;
        y -= d;
        w += 2 * d;
        h += 2 * d;
        return this;
    }

    /** 宽高不足 min 时以中心为准撑开。 */
    public GuideRect atLeast(float min) {
        if (w < min) {
            x -= (min - w) * 0.5f;
            w = min;
        }
        if (h < min) {
            y -= (min - h) * 0.5f;
            h = min;
        }
        return this;
    }

    /** 扩成能同时包住 o 的范围。 */
    public GuideRect join(GuideRect o) {
        float right = Math.max(x + w, o.x + o.w), bottom = Math.max(y + h, o.y + o.h);
        x = Math.min(x, o.x);
        y = Math.min(y, o.y);
        w = right - x;
        h = bottom - y;
        return this;
    }

    public float cx() {
        return x + w * 0.5f;
    }

    public float cy() {
        return y + h * 0.5f;
    }
}
