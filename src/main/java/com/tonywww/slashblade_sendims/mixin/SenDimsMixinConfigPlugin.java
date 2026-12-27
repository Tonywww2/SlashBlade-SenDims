package com.tonywww.slashblade_sendims.mixin;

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

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("ServerTrailMixin")
                && !net.minecraftforge.fml.loading.FMLLoader.getDist().isDedicatedServer()) {
            return false;
        }
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        if ((mixinClassName.endsWith(".SketchViewportMixin") || mixinClassName.endsWith(".OpalLightStageMixin"))
                && classLoader.getResource("com/maxim/resolutionscaler/render/WorldRenderHook.class") == null) {
            return false;
        }
        if ((mixinClassName.endsWith(".RegionalTreeMixin") || mixinClassName.endsWith(".RegionalLookupMixin"))
                && (classLoader.getResource("terrablender/worldgen/IExtendedParameterList.class") == null
                || classLoader.getResource("org/embeddedt/modernfix/world/gen/FlatClimateTree.class") == null)) {
            return false;
        }
        if ((mixinClassName.endsWith(".CosmicCrystalDamageMixin") || mixinClassName.endsWith(".PlayerPortDamageMixin"))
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
    }
}
