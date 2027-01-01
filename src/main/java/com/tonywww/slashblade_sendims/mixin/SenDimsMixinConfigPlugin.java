package com.tonywww.slashblade_sendims.mixin;

import com.tonywww.slashblade_sendims.compat.RenderBackend;
import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class SenDimsMixinConfigPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
        com.tonywww.slashblade_sendims.startup.EarlyStartupOptimizer.install();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    // Skip only hooks into the replaced renderers and the direct BufferBuilder batch path.
    // The generic OBJ face emitter works with ordinary VertexConsumers on both backends.
    private static boolean requiresGlRenderer(String target, String mixin) {
        return target.startsWith("net.irisshaders.iris.")
                || mixin.endsWith(".iris.ProgramCacheSyncMixin")
                || mixin.contains(".mixin.embeddium.")
                || mixin.endsWith(".sketchrender.SketchIndirectChunkRendererMixin")
                || mixin.endsWith(".sketchrender.SketchRegionMeshDataStorageMixin")
                || mixin.endsWith(".sketchrender.SketchViewportMixin")
                || mixin.contains(".sketchrender.SketchHiz")
                || mixin.endsWith(".port.client.WavefrontObjectMixin")
                || mixin.endsWith(".port.client.BufferPolygonsMixin")
                || mixin.endsWith(".port.client.ShaderCompatMixin")
                || mixin.endsWith(".minecraft.ChunkRenderDispatcherBufferPoolMixin")
                || mixin.endsWith(".performance.SlashBladeGroupMixin")
                || mixin.endsWith(".performance.BladeBufferMixin")
                || mixin.endsWith(".performance.BladePlainConsumerAccessor")
                || mixin.endsWith(".slashblade.WavefrontObjectShaderPackMixin")
                || mixin.endsWith(".minecraft.LevelRendererShaderPackBladeMixin");
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (RenderBackend.vulkanActive() && requiresGlRenderer(targetClassName, mixinClassName)) return false;
        if (mixinClassName.endsWith("ServerTrailMixin")
                && !net.minecraftforge.fml.loading.FMLLoader.getDist().isDedicatedServer()) {
            return false;
        }
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        // World hooks can target vanilla classes even when the optional rendering backend is absent.
        if ((mixinClassName.contains(".mixin.flywheel") || mixinClassName.contains(".mixin.ae2.Ae")
                || mixinClassName.endsWith(".botania.FlowerIslandRendererMixin")
                || mixinClassName.endsWith(".netmusic.MusicPlayerRendererMixin")
                || mixinClassName.endsWith(".netmusic.BigMegaphoneRendererMixin"))
                && classLoader.getResource("dev/engine_room/flywheel/api/visualization/VisualizerRegistry.class") == null) {
            return false;
        }
        if (mixinClassName.contains(".mixin.flywheelgeo.")
                && classLoader.getResource("software/bernie/geckolib/renderer/GeoBlockRenderer.class") == null) {
            return false;
        }
        if ((mixinClassName.endsWith(".SketchViewportMixin") || mixinClassName.contains(".sketchrender.SketchHiz")
                || mixinClassName.endsWith(".OpalLightStageMixin"))
                && classLoader.getResource("com/maxim/resolutionscaler/render/WorldRenderHook.class") == null) {
            return false;
        }
        if ((mixinClassName.endsWith(".RegionalTreeMixin") || mixinClassName.endsWith(".RegionalLookupMixin"))
                && (classLoader.getResource("terrablender/worldgen/IExtendedParameterList.class") == null
                || classLoader.getResource("org/embeddedt/modernfix/world/gen/FlatClimateTree.class") == null)) {
            return false;
        }
        if (mixinClassName.endsWith(".CosmicCrystalDamageMixin")
                && (classLoader.getResource("org/mesdag/portlib/diff/IPortLivingEntity.class") == null
                || classLoader.getResource("org/mesdag/portlib/wrapper/common/damagesource/PortDamageContainer.class") == null)) {
            return false;
        }
        if (mixinClassName.contains(".draconicevolution.")
                && classLoader.getResource("com/brandon3055/draconicevolution/DraconicEvolution.class") == null) {
            return false;
        }
        if (mixinClassName.contains(".quark.")
                && classLoader.getResource("org/violetmoon/quark/content/management/module/ItemSharingModule.class") == null) {
            return false;
        }
        if (mixinClassName.endsWith(".GemNameMixin")
                && classLoader.getResource("com/tonywww/deeprealm4th/astral/AstralFillers.class") == null) {
            return false;
        }
        if (mixinClassName.endsWith(".SimplifiedBladeLayerMixin")
                && targetClassName.endsWith(".LayerMainBlade")
                && classLoader.getResource("mods/flammpfeil/slashblade/client/renderer/layers/LayerSlashBlade.class") != null) {
            // Resharped moved the shared render methods to LayerSlashBlade in 1.9.67.
            return false;
        }
        if (!com.tonywww.slashblade_sendims.compat.port.PackMixinHooks.enabled(mixinClassName, classLoader)) return false;
        String targetResource = targetClassName.replace('.', '/') + ".class";
        return classLoader.getResource(targetResource) != null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        com.tonywww.slashblade_sendims.compat.port.PackMixinHooks.before(mixinClassName, targetClass);
        com.tonywww.slashblade_sendims.compat.InteractionStackBounds.prepare(targetClassName, targetClass, mixinClassName);
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        com.tonywww.slashblade_sendims.compat.port.PackMixinHooks.after(mixinClassName, targetClass);
        // DE 3.1.2.621 tick() reuses one local for ClientLevel and ServerLevel. When the
        // night guard transforms the class, ASM tries to load ClientLevel to merge them.
        // On a physical server the client arm is unreachable. Keep the original server arm.
        if (mixinClassName.endsWith(".confluence.seed.TimeWarpSeedMixin")
                && net.minecraftforge.fml.loading.FMLLoader.getDist().isDedicatedServer()) {
            for (var method : targetClass.methods) {
                if (!method.name.equals("tick") || !method.desc.equals("()V")) continue;
                for (var insn : method.instructions.toArray()) {
                    if (!(insn instanceof org.objectweb.asm.tree.TypeInsnNode cast)
                            || cast.getOpcode() != org.objectweb.asm.Opcodes.CHECKCAST
                            || !cast.desc.equals("net/minecraft/client/multiplayer/ClientLevel")) continue;
                    var prev = insn.getPrevious();
                    while (prev != null && !(prev instanceof org.objectweb.asm.tree.JumpInsnNode)) prev = prev.getPrevious();
                    if (prev instanceof org.objectweb.asm.tree.JumpInsnNode branch
                            && branch.getOpcode() == org.objectweb.asm.Opcodes.IFEQ
                            && branch.getPrevious() instanceof org.objectweb.asm.tree.FieldInsnNode field
                            && field.owner.equals("net/minecraft/world/level/Level") && field.desc.equals("Z")) {
                        method.instructions.insertBefore(branch, new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.POP));
                        branch.setOpcode(org.objectweb.asm.Opcodes.GOTO);
                    }
                }
            }
        }
    }
}
