package com.tonywww.slashblade_sendims.registeries;

import com.tonywww.slashblade_sendims.SenDims;
import mods.flammpfeil.slashblade.slasharts.SlashArts;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class SBSDSlashArtRegistry {

    public static final DeferredRegister<SlashArts> SLASH_ARTS = DeferredRegister.create(SlashArts.REGISTRY_KEY, SenDims.MOD_ID);
    public static final RegistryObject<SlashArts> UNLIMITED_VOID = SLASH_ARTS.register("unlimited_void",
            () -> new SlashArts(entity -> SBSDComboRegistry.UNLIMITED_VOID.getId())
                    .setComboStateSuper(entity -> SBSDComboRegistry.UNLIMITED_VOID.getId()));
    public static final RegistryObject<SlashArts> MALEVOLENT_SHRINE = SLASH_ARTS.register("malevolent_shrine",
            () -> new SlashArts(entity -> SBSDComboRegistry.MALEVOLENT_SHRINE.getId())
                    .setComboStateSuper(entity -> SBSDComboRegistry.MALEVOLENT_SHRINE.getId()));

    public static final RegistryObject<SlashArts> CALIBURN = SLASH_ARTS.register("caliburn",
            () -> new SlashArts(entity -> SBSDComboRegistry.CALIBURN.getId())
                    .setComboStateSuper(entity -> SBSDComboRegistry.CALIBURN.getId()));
    public static final RegistryObject<SlashArts> EXCALIBUR = SLASH_ARTS.register("excalibur",
            () -> new SlashArts(entity -> SBSDComboRegistry.EXCALIBUR.getId())
                    .setComboStateSuper(entity -> SBSDComboRegistry.EXCALIBUR.getId()));

    public static final RegistryObject<SlashArts> NAMELESS_THREEFOLD = SLASH_ARTS.register("nameless_threefold",
            () -> new SlashArts(entity -> SBSDComboRegistry.NAMELESS_THREEFOLD.getId())
                    .setComboStateSuper(entity -> SBSDComboRegistry.NAMELESS_THREEFOLD.getId()));

    public static final RegistryObject<SlashArts> FRENZIED_BURST = register("frenzied_burst", SBSDComboRegistry.FRENZIED_BURST.getId());
    public static final RegistryObject<SlashArts> UNENDURABLE_FRENZY = register("unendurable_frenzy", SBSDComboRegistry.UNENDURABLE_FRENZY.getId());
    public static final RegistryObject<SlashArts> GOLDEN_CRUX = register("golden_crux", SBSDComboRegistry.GOLDEN_CRUX.getId());
    public static final RegistryObject<SlashArts> GOLDEN_CRUX_EX = register("golden_crux_ex", SBSDComboRegistry.GOLDEN_CRUX_EX.getId());
    public static final RegistryObject<SlashArts> MAHAKALA = register("mahakala", SBSDComboRegistry.MAHAKALA.getId());

    public static final RegistryObject<SlashArts> EXPLOSIVE_DAWN_AMMO = register("explosive_dawn_ammo", SBSDComboRegistry.EXPLOSIVE_DAWN_AMMO.getId());
    public static final RegistryObject<SlashArts> WAVE_EDGE_AMMO = register("wave_edge_ammo", SBSDComboRegistry.WAVE_EDGE_AMMO.getId());
    public static final RegistryObject<SlashArts> VOID_SLASH_AMMO = register("void_slash_ammo", SBSDComboRegistry.VOID_SLASH_AMMO.getId());
    public static final RegistryObject<SlashArts> SAKURA_END_AMMO = register("sakura_end_ammo", SBSDComboRegistry.SAKURA_END_AMMO.getId());

    public static final RegistryObject<SlashArts> CHAOTIC_JUDGEMENT_CUT = SLASH_ARTS.register(
            "chaotic_judgement_cut",
            () -> new SlashArts(entity -> entity.onGround()
                    ? SBSDComboRegistry.CHAOTIC_JUDGEMENT_CUT.getId()
                    : SBSDComboRegistry.CHAOTIC_JUDGEMENT_CUT_SLASH_AIR.getId())
                    .setComboStateJust(entity -> SBSDComboRegistry.CHAOTIC_JUDGEMENT_CUT_SLASH_JUST.getId())
                    .setComboStateSuper(entity -> SBSDComboRegistry.CHAOTIC_JUDGEMENT_CUT_END.getId())
    );
    /** 不做超级 SA：超级版本也走同一个连招状态。 */
    public static final RegistryObject<SlashArts> TRUE_JUDGEMENT_CUT = SLASH_ARTS.register("true_judgement_cut",
            () -> new SlashArts(entity -> SBSDComboRegistry.TRUE_JUDGEMENT_CUT.getId())
                    .setComboStateSuper(entity -> SBSDComboRegistry.TRUE_JUDGEMENT_CUT.getId()));
    public static final RegistryObject<SlashArts> CHAOTIC_RAPID_BLISTERING_SWORDS = register(
            "chaotic_rapid_blistering_swords",
            SBSDComboRegistry.CHAOTIC_RAPID_BLISTERING_SWORDS.getId()
    );

    // ---- 汇流系列（Confluence 联动） ----
    public static final RegistryObject<SlashArts> CF_NIGHT_SLASH = register("cf_night_slash", SBSDComboRegistry.CF_NIGHT_SLASH.getId());
    public static final RegistryObject<SlashArts> CF_TRUE_NIGHT_SLASH = register("cf_true_night_slash", SBSDComboRegistry.CF_TRUE_NIGHT_SLASH.getId());
    public static final RegistryObject<SlashArts> CF_HOLY_REND = register("cf_holy_rend", SBSDComboRegistry.CF_HOLY_REND.getId());
    public static final RegistryObject<SlashArts> CF_TERRA_BEAM = register("cf_terra_beam", SBSDComboRegistry.CF_TERRA_BEAM.getId());

    // ---- 早期刀的剑技 ----
    public static final RegistryObject<SlashArts> SCULK_ECHO = register("sculk_echo", SBSDComboRegistry.SCULK_ECHO.getId());
    public static final RegistryObject<SlashArts> FIVE_PETAL_PLUM = register("five_petal_plum", SBSDComboRegistry.FIVE_PETAL_PLUM.getId());
    public static final RegistryObject<SlashArts> YUZUKI_DRIVE = register("yuzuki_drive", SBSDComboRegistry.YUZUKI_DRIVE.getId());
    public static final RegistryObject<SlashArts> FADED_TWOFOLD = register("faded_twofold", SBSDComboRegistry.FADED_TWOFOLD.getId());
    public static final RegistryObject<SlashArts> GINKGO_FALL = register("ginkgo_fall", SBSDComboRegistry.GINKGO_FALL.getId());
    public static final RegistryObject<SlashArts> OROCHI_BITE = register("orochi_bite", SBSDComboRegistry.OROCHI_BITE.getId());
    public static final RegistryObject<SlashArts> GHOST_WAIL = register("ghost_wail", SBSDComboRegistry.GHOST_WAIL.getId());
    public static final RegistryObject<SlashArts> CROW_FEATHERS = register("crow_feathers", SBSDComboRegistry.CROW_FEATHERS.getId());
    public static final RegistryObject<SlashArts> GATHERING_CLOUDS = register("gathering_clouds", SBSDComboRegistry.GATHERING_CLOUDS.getId());
    public static final RegistryObject<SlashArts> FOX_FIRE = register("fox_fire", SBSDComboRegistry.FOX_FIRE.getId());
    public static final RegistryObject<SlashArts> EVOLUTION = register("evolution", SBSDComboRegistry.EVOLUTION.getId());

    public static RegistryObject<SlashArts> register(String name, ResourceLocation resourceLocation) {
        return SLASH_ARTS.register(name, () -> new SlashArts((e) -> resourceLocation));
    }

    public static void register(IEventBus bus) {
        SLASH_ARTS.register(bus);
    }

}
