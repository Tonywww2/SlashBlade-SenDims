package com.tonywww.slashblade_sendims.client.compat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;

/**
 * 开着光影包绘制世界时，拔刀剑的 OBJ 模型不交给 Accelerated Rendering 加速。
 * <p>
 * 拔刀剑本体自带对 Accelerated Rendering 的适配：GroupObject 渲染时，顶点消费者可加速就整组交给它。
 * 拔刀剑的渲染类型都是半透明混合，Accelerated Rendering 的 Iris 适配把它们放进半透明层，
 * 等 Iris 跑完延迟光照（deferred）之后才画。Photon 这类延迟渲染光影在 1.20.1 下用 gbuffers_entities 画半透明实体，
 * 这时写进 G-buffer 的数据已经没人读，刀整把看不见；Complementary 在 gbuffers 里直接出颜色，所以不受影响。
 * <p>
 * 这里把交给模型的顶点消费者包一层普通的委托实现。Accelerated Rendering 给 VertexConsumer 接口加的默认实现
 * 判定它不可加速，拔刀剑就按原来的逐顶点写法进入 Iris 的实体批次，在延迟光照之前画出。
 * 只在绘制世界（含 Iris 的手持物和阴影通道）且正在使用光影包时生效；物品栏图标、不开光影时都不变。
 */
public final class ShaderPackBladeRendering {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean renderingLevel;
    private static MethodHandle packInUse;
    private static boolean initialized;

    private ShaderPackBladeRendering() {
    }

    /** 由 LevelRenderer.renderLevel 的开头和返回处调用（渲染线程）。 */
    public static void setRenderingLevel(boolean value) {
        renderingLevel = value;
    }

    /** 绘制世界且使用光影包时返回不可加速的委托，否则原样返回。 */
    public static VertexConsumer wrap(VertexConsumer consumer) {
        if (!renderingLevel || consumer instanceof PlainVertexConsumer || !shaderPackInUse()) return consumer;
        return new PlainVertexConsumer(consumer);
    }

    public static volatile boolean sdbfDisableHandBatching;
    public static volatile boolean sdbfDisableWorldBatching;
    public static volatile boolean sdbfDisablePackedVertices;
    public static volatile boolean sdbfDisableShadowPacking;

    public static VertexConsumer unwrap(VertexConsumer sink) {
        return sink instanceof PlainVertexConsumer wrapped ? wrapped.delegate : sink;
    }

    private static boolean shaderPackInUse() {
        if (!initialized) {
            initialized = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object instance = api.getMethod("getInstance").invoke(null);
                packInUse = MethodHandles.publicLookup().unreflect(api.getMethod("isShaderPackInUse")).bindTo(instance);
            } catch (ClassNotFoundException ignored) {
                // 没装 Oculus。
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                LOGGER.warn("Could not resolve Iris shader pack API; SlashBlade models keep Accelerated Rendering", error);
            }
        }
        if (packInUse != null) {
            try {
                return (boolean) packInUse.invokeExact();
            } catch (Throwable error) {
                if (error instanceof VirtualMachineError fatal) throw fatal;
                packInUse = null;
                LOGGER.warn("Iris shader pack API failed; SlashBlade models keep Accelerated Rendering", error);
            }
        }
        return false;
    }

    /** 只转发顶点数据的普通实现；不实现任何加速接口，Accelerated Rendering 视为不可加速。 */
    private static final class PlainVertexConsumer implements VertexConsumer {
        private final VertexConsumer delegate;

        private PlainVertexConsumer(VertexConsumer delegate) {
            this.delegate = delegate;
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            delegate.color(red, green, blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            delegate.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            delegate.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            delegate.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            delegate.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            delegate.endVertex();
        }

        @Override
        public void vertex(float x, float y, float z, float red, float green, float blue, float alpha, float u, float v,
                           int overlay, int light, float normalX, float normalY, float normalZ) {
            delegate.vertex(x, y, z, red, green, blue, alpha, u, v, overlay, light, normalX, normalY, normalZ);
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            delegate.defaultColor(red, green, blue, alpha);
        }

        @Override
        public void unsetDefaultColor() {
            delegate.unsetDefaultColor();
        }
    }
}
