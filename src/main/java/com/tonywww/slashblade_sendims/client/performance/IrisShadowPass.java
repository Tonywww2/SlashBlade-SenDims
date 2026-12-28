package com.tonywww.slashblade_sendims.client.performance;

import com.tonywww.slashblade_sendims.client.compat.ShaderPackState;

public final class IrisShadowPass {
    private IrisShadowPass() {}

    public static boolean isActive() {
        return ShaderPackState.shadowPass();
    }
}
