package com.tonywww.slashblade_sendims.client.bladevfx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.performance.IrisShadowPass;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;

/**
 * 光影（Oculus / Emberlens）下的处理。
 * <p>
 * 开了光影包时，Oculus 按材质用的原版着色器把绘制交给光影包的程序：{@link RenderType#eyes} 和
 * {@link RenderType#entityTranslucentEmissive} 都进 gbuffers_spidereyes，整合包的 Photon 把这一层当作加色发光层
 * （和拔刀剑原本的刀光同一层，带泛光）。加色的白芯、火花在这一层里正合适；但靠半透明「压暗」的部分
 * （暗色刀的主体、烟、虚空球）在加色层里会直接看不见，所以开光影时改用 {@link #litTranslucent} 画，
 * 它走 gbuffers_entities_translucent，按普通半透明实体混合，暗色能盖住背景。
 * 阴影阶段一律不画特效（不让刀光投影）。
 */
public final class VfxShaders {
    private static MethodHandle packInUse;
    private static boolean initialized;

    private VfxShaders() {
    }

    /** 现在是否开着光影包。 */
    public static boolean packInUse() {
        if (!initialized) {
            initialized = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object instance = api.getMethod("getInstance").invoke(null);
                packInUse = MethodHandles.publicLookup().unreflect(api.getMethod("isShaderPackInUse")).bindTo(instance);
            } catch (ClassNotFoundException ignored) {
                // 没装 Oculus
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                SenDims.LOGGER.warn("Could not resolve Iris shader-pack API; blade effects assume no shader pack", error);
            }
        }
        if (packInUse == null) return false;
        try {
            return (boolean) packInUse.invokeExact();
        } catch (Throwable error) {
            if (error instanceof VirtualMachineError fatal) throw fatal;
            packInUse = null;
            SenDims.LOGGER.warn("Iris shader-pack API failed; blade effects assume no shader pack", error);
            return false;
        }
    }

    /** 光影的阴影阶段。 */
    public static boolean shadowPass() {
        return IrisShadowPass.isActive();
    }

    /** 不写深度、双面、普通半透明混合的实体材质（开光影时给暗色部分用）。 */
    static RenderType litTranslucent(String name, ResourceLocation texture) {
        return Shards.litTranslucent(name, texture);
    }

    /** 借 {@link RenderStateShard} 的受保护常量拼材质。 */
    private static final class Shards extends RenderStateShard {
        private Shards() {
            super("slashblade_sendims_vfx", () -> {
            }, () -> {
            });
        }

        static RenderType litTranslucent(String name, ResourceLocation texture) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false);
            return RenderType.create("slashblade_sendims_vfx_" + name, DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.QUADS, 256, true, true, state);
        }
    }
}
