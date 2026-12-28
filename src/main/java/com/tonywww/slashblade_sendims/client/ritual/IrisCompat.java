package com.tonywww.slashblade_sendims.client.ritual;

import com.tonywww.slashblade_sendims.client.compat.ShaderPackState;

final class IrisCompat {
    private IrisCompat() {}

    static boolean shaderPackInUse() {
        return ShaderPackState.packInUse();
    }

    static boolean shadowPass() {
        return ShaderPackState.shadowPass();
    }
}
