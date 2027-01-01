package com.tonywww.slashblade_sendims.client.flywheel.rotors;

/** Ad Astra accessors read interpolation fields. NuclearCraft controller queries are render-thread only. */
public interface RotorMotion {
    float sdbf$rotorMotion(float tick);
    default float sdbf$bladeScale() { return -1; }
}
