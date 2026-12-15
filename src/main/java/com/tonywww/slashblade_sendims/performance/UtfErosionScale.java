package com.tonywww.slashblade_sendims.performance;

/** Per-cell terrain and river factor, valid only during the current tile erosion pass. */
public interface UtfErosionScale {
    void sendims$setErosionScale(float scale);
    float sendims$erosionScale();
}
