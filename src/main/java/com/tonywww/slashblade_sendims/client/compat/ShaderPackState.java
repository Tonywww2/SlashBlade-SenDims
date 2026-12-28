package com.tonywww.slashblade_sendims.client.compat;

import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.compat.RenderBackend;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;

/** Queried at render time, after backend selection. The user can change shader packs in-game. */
public final class ShaderPackState {
    public static final boolean VULKAN = RenderBackend.vulkanActive();

    private ShaderPackState() {}

    public static boolean packInUse() {
        return !VULKAN && Iris.PACK.get();
    }

    public static boolean shadowPass() {
        return !VULKAN && Iris.SHADOW.get();
    }

    // Never initialize the OpenGL API under Vulkan, even if its jar is on the classpath.
    private static final class Iris {
        static final Query PACK = new Query("isShaderPackInUse");
        static final Query SHADOW = new Query("isRenderingShadowPass");
    }

    private static final class Query {
        private final String name;
        private MethodHandle handle;

        Query(String name) {
            this.name = name;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object instance = api.getMethod("getInstance").invoke(null);
                handle = MethodHandles.publicLookup().unreflect(api.getMethod(name)).bindTo(instance);
            } catch (ClassNotFoundException ignored) {
                // Optional renderer absent.
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                LogUtils.getLogger().warn("Cannot bind Iris query {}", name, error);
            }
        }

        boolean get() {
            MethodHandle query = handle;
            if (query == null) return false;
            try {
                return (boolean) query.invokeExact();
            } catch (VirtualMachineError | ThreadDeath fatal) {
                throw fatal;
            } catch (Throwable error) {
                handle = null;
                LogUtils.getLogger().warn("Disabling failed Iris query {}", name, error);
                return false;
            }
        }
    }
}
