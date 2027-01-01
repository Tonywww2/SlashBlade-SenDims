package com.tonywww.slashblade_sendims;

import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.astralgem.AstralGems;
import com.tonywww.slashblade_sendims.astralgem.GemStatePacket;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import com.tonywww.slashblade_sendims.network.HolySwordVisualPacket;
import com.tonywww.slashblade_sendims.network.UseEstusPacket;
import net.minecraftforge.network.NetworkDirection;
import java.util.Optional;
import com.tonywww.slashblade_sendims.kubejs.SBSDPlugin;
import com.tonywww.slashblade_sendims.network.LeaderParryFeedbackPacket;
import com.tonywww.slashblade_sendims.network.LeaderStateSyncPacket;
import com.tonywww.slashblade_sendims.network.UnlimitedVoidPacket;
import com.tonywww.slashblade_sendims.network.AstralTrialPacket;
import com.tonywww.slashblade_sendims.trial.AstralTrials;
import com.tonywww.slashblade_sendims.network.MadnessSyncPacket;
import com.tonywww.slashblade_sendims.registeries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import org.slf4j.Logger;

import com.tonywww.slashblade_sendims.worldgen.SaturnRingWorldGenRegistry;
import se.mickelus.mutil.scheduling.ServerScheduler;

@Mod(SenDims.MOD_ID)
public class SenDims {
    // Define mod id in a common place for everything to reference
    public static final String MOD_ID = "slashblade_sendims";

    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    public static ServerScheduler serverScheduler;

    private static final String PROTOCOL_VERSION = "18";
    public static final SimpleChannel NETWORK = NetworkRegistry.newSimpleChannel(
            prefix("main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public SenDims(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        context.registerConfig(ModConfig.Type.COMMON, SenDimsConfig.SPEC, SenDimsConfig.FILE_NAME);
        MinecraftForge.EVENT_BUS.register(serverScheduler = new ServerScheduler());
        if (net.minecraftforge.fml.ModList.get().isLoaded("gateways")) {
            MinecraftForge.EVENT_BUS.register(AstralTrials.class);
        }
        if (ModList.get().isLoaded("deeprealm_4th")) {
            AstralGems.init(modEventBus);
        }

        SBSDPlugin.register(modEventBus);

        modEventBus.addListener(this::clientSetup);

        SBSDParticles.registerCommon(modEventBus);
        com.tonywww.slashblade_sendims.yakuman.YakumanRegistry.bootstrap();
        SBSDSpecialEffects.register(modEventBus);
        SBSDMobEffects.register(modEventBus);
        SBSDComboRegistry.register(modEventBus);
        SBSDSlashArtRegistry.register(modEventBus);

        SBSDEntities.register(modEventBus);
        SBSDAttributes.register(modEventBus);
        SBSDBlocks.register(modEventBus);
        SBSDItems.register(modEventBus);
        SBSDCreativeTabs.register(modEventBus);

        SaturnRingWorldGenRegistry.register(modEventBus);

        if (ModList.get().isLoaded("sgjourney")) {
            com.tonywww.slashblade_sendims.compat.sgjourney.StargateAutoGen.init();
        }

        registerPackets();

    }

    public static void registerPackets() {
        int id = 0;
        NETWORK.registerMessage(id++, MadnessSyncPacket.class,
                MadnessSyncPacket::encode,
                MadnessSyncPacket::decode,
                MadnessSyncPacket::handle);
        NETWORK.registerMessage(id++, LeaderStateSyncPacket.class,
            LeaderStateSyncPacket::encode,
            LeaderStateSyncPacket::decode,
            LeaderStateSyncPacket::handle);
        NETWORK.registerMessage(id++, HolySwordVisualPacket.class,
                HolySwordVisualPacket::encode, HolySwordVisualPacket::decode,
                HolySwordVisualPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NETWORK.registerMessage(id++, com.tonywww.slashblade_sendims.network.SukunaVisualPacket.class,
                com.tonywww.slashblade_sendims.network.SukunaVisualPacket::encode,
                com.tonywww.slashblade_sendims.network.SukunaVisualPacket::decode,
                com.tonywww.slashblade_sendims.network.SukunaVisualPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // 0-3 above, 4 and 5 in the static block; ritual visuals use 6, True Judgement Cut uses 7.
        NETWORK.registerMessage(6, com.tonywww.slashblade_sendims.network.RitualVisualPacket.class,
                com.tonywww.slashblade_sendims.network.RitualVisualPacket::encode,
                com.tonywww.slashblade_sendims.network.RitualVisualPacket::decode,
                com.tonywww.slashblade_sendims.network.RitualVisualPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NETWORK.registerMessage(7, com.tonywww.slashblade_sendims.network.ZenithRiftPacket.class,
                com.tonywww.slashblade_sendims.network.ZenithRiftPacket::encode,
                com.tonywww.slashblade_sendims.network.ZenithRiftPacket::decode,
                com.tonywww.slashblade_sendims.network.ZenithRiftPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // 刀特效：命中 8，SA 9
        NETWORK.registerMessage(8, com.tonywww.slashblade_sendims.network.BladeHitVfxPacket.class,
                com.tonywww.slashblade_sendims.network.BladeHitVfxPacket::encode,
                com.tonywww.slashblade_sendims.network.BladeHitVfxPacket::decode,
                com.tonywww.slashblade_sendims.network.BladeHitVfxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NETWORK.registerMessage(9, com.tonywww.slashblade_sendims.network.SlashArtVfxPacket.class,
                com.tonywww.slashblade_sendims.network.SlashArtVfxPacket::encode,
                com.tonywww.slashblade_sendims.network.SlashArtVfxPacket::decode,
                com.tonywww.slashblade_sendims.network.SlashArtVfxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NETWORK.registerMessage(10, LeaderParryFeedbackPacket.class,
                LeaderParryFeedbackPacket::encode, LeaderParryFeedbackPacket::decode,
                LeaderParryFeedbackPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NETWORK.registerMessage(11, UnlimitedVoidPacket.class,
                UnlimitedVoidPacket::encode, UnlimitedVoidPacket::decode,
                UnlimitedVoidPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NETWORK.registerMessage(12, AstralTrialPacket.class,
                AstralTrialPacket::encode, AstralTrialPacket::decode,
                AstralTrialPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NETWORK.registerMessage(13, UseEstusPacket.class,
                UseEstusPacket::encode, UseEstusPacket::decode,
                UseEstusPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        NETWORK.registerMessage(14, GemStatePacket.class,
                GemStatePacket::encode, GemStatePacket::decode,
                GemStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    static {
        NETWORK.registerMessage(5, com.tonywww.slashblade_sendims.network.GoldenCruxVisualPacket.class,
                com.tonywww.slashblade_sendims.network.GoldenCruxVisualPacket::encode,
                com.tonywww.slashblade_sendims.network.GoldenCruxVisualPacket::decode,
                com.tonywww.slashblade_sendims.network.GoldenCruxVisualPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NETWORK.registerMessage(4, com.tonywww.slashblade_sendims.yakuman.YakumanVisualPacket.class,
                com.tonywww.slashblade_sendims.yakuman.YakumanVisualPacket::encode,
                com.tonywww.slashblade_sendims.yakuman.YakumanVisualPacket::decode,
                com.tonywww.slashblade_sendims.yakuman.YakumanVisualPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    @SuppressWarnings("removal")
    private void clientSetup(final FMLClientSetupEvent event) {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        event.enqueueWork(() -> {
            SBSDParticles.registerClient(bus);
            com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals.init();
        });

    }

    public static ResourceLocation prefix(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
