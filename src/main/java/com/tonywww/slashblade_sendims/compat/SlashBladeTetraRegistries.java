package com.tonywww.slashblade_sendims.compat;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;

/**
 * Called from SlashBladeTetra 1.0.18's existing client-only branch.
 * Keep the Minecraft and ClientPacketListener descriptors out of its common
 * ingredient mixin, which Mixin also transforms on a dedicated server.
 */
public final class SlashBladeTetraRegistries {
    private SlashBladeTetraRegistries() {}

    @Nullable
    public static RegistryAccess clientRegistries() {
        var connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : connection.registryAccess();
    }
}
