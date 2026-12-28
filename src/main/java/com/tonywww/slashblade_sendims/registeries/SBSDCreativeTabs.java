package com.tonywww.slashblade_sendims.registeries;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.config.StructureQuillConfig;
import com.tonywww.slashblade_sendims.items.BloodJade;
import com.tonywww.slashblade_sendims.items.BloodMarrow;
import com.tonywww.slashblade_sendims.items.StructureQuill;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class SBSDCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SenDims.MOD_ID);

    public static RegistryObject<CreativeModeTab> SBS_TAB = CREATIVE_MODE_TABS.register("palmon_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(SBSDItems.DEEPREALM_CERTIFICATE.get()))
                    .title(Component.translatable("creativetab.slashblade_sendims_tab"))
                    .displayItems((pParameters, pOutput) -> {
                        pOutput.accept(SBSDItems.DEEPREALM_CERTIFICATE.get());
                        pOutput.accept(SBSDItems.TWILIGHT_BLADE_WARDEN_SPAWN_EGG.get());
                        pOutput.accept(SBSDItems.BLESSING_PETALS.get());
                        pOutput.accept(SBSDItems.PRINCIPLE_OF_SWORD_ARTS.get());
                        pOutput.accept(SBSDItems.THE_NECTAR_QUEST.get());
                        pOutput.accept(SBSDItems.TOFU_MINER_LANTERN.get());
                        pOutput.accept(SBSDItems.TOFU_HUNTER_KNIFE.get());
                        pOutput.accept(SBSDItems.ARID_STAR_SEAL.get());
                        pOutput.accept(SBSDItems.INFERNAL_STAR_SEAL.get());
                        pOutput.accept(SBSDItems.WOODLAND_STAR_SEAL.get());
                        pOutput.accept(SBSDItems.OCEANIC_STAR_SEAL.get());
                        pOutput.accept(SBSDItems.ASTRAL_MEDAL.get());
                        pOutput.accept(SBSDItems.STRUCTURE_QUILL.get());
                        StructureQuillConfig.creativeTabStructures().forEach(structureId ->
                            pOutput.accept(StructureQuill.forStructure(structureId.toString())));

                        pOutput.accept(SBSDItems.BLOOD_JADE.get());
                        pOutput.accept(BloodJade.withKillCount(10));
                        pOutput.accept(BloodJade.withKillCount(50));
                        pOutput.accept(BloodJade.withKillCount(100));
                        pOutput.accept(BloodJade.withKillCount(500));
                        pOutput.accept(BloodJade.withKillCount(1000));
                        pOutput.accept(BloodJade.withKillCount(5000));
                        pOutput.accept(BloodJade.withKillCount(10000));

                        pOutput.accept(SBSDItems.BLOOD_MARROW.get());
                        pOutput.accept(BloodMarrow.withProudSoul(100));
                        pOutput.accept(BloodMarrow.withProudSoul(500));
                        pOutput.accept(BloodMarrow.withProudSoul(1000));
                        pOutput.accept(BloodMarrow.withProudSoul(5000));
                        pOutput.accept(BloodMarrow.withProudSoul(10000));
                        pOutput.accept(BloodMarrow.withProudSoul(50000));
                        pOutput.accept(BloodMarrow.withProudSoul(100000));

                        pOutput.accept(SBSDItems.ESTUS_FLASK_0.get());
                        pOutput.accept(SBSDItems.ESTUS_FLASK_1.get());
                        pOutput.accept(SBSDItems.ESTUS_FLASK_2.get());
                        pOutput.accept(SBSDItems.ESTUS_FLASK_3.get());
                        pOutput.accept(SBSDItems.ESTUS_FLASK_4.get());
                        pOutput.accept(SBSDItems.ESTUS_FLASK_5.get());
                        pOutput.accept(SBSDItems.ESTUS_FLASK_6.get());

                        pOutput.accept(SBSDItems.HEATED_COMB_AUGMENT.get());
                        pOutput.accept(SBSDItems.INTEGRAL_COMPONENT_5.get());
                        pOutput.accept(SBSDItems.INTEGRAL_COMPONENT_6.get());

                        pOutput.accept(SBSDItems.SATURN_STONE.get());
                        pOutput.accept(SBSDItems.SATURN_COBBLESTONE.get());
                        pOutput.accept(SBSDItems.SATURN_DEEPSLATE.get());
                        pOutput.accept(SBSDItems.SATURN_COBBLED_DEEPSLATE.get());
                        pOutput.accept(SBSDItems.SATURN_SANDSTONE.get());
                        pOutput.accept(SBSDItems.POROUS_SATURN_STONE.get());
                        pOutput.accept(SBSDItems.SOUL_CRYSTAL_CLUSTER.get());
                        pOutput.accept(SBSDItems.PROUD_SOUL_SAMPLING.get());
                        pOutput.accept(SBSDItems.PROUD_SOUL_LOG.get());
                        pOutput.accept(SBSDItems.PROUD_SOUL_LEAVES.get());
                        pOutput.accept(SBSDItems.PROUD_SOUL_ORE.get());
                        pOutput.accept(SBSDItems.DEEP_PROUD_SOUL_ORE.get());

                    })
                    .build());


    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
