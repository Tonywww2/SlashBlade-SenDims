package com.tonywww.slashblade_sendims.registeries;

import cn.mmf.slashblade_addon.registry.SBAComboStateRegistry;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.sa.*;
import com.tonywww.slashblade_sendims.utils.ChaoticAttackManager;
import mods.flammpfeil.slashblade.SlashBlade;
import mods.flammpfeil.slashblade.ability.StunManager;
import mods.flammpfeil.slashblade.event.client.UserPoseOverrider;
import mods.flammpfeil.slashblade.event.handler.FallHandler;
import mods.flammpfeil.slashblade.init.DefaultResources;
import mods.flammpfeil.slashblade.registry.ComboStateRegistry;
import mods.flammpfeil.slashblade.registry.combo.ComboState;
import mods.flammpfeil.slashblade.util.AttackManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Consumer;

public class SBSDComboRegistry {
    public static final DeferredRegister<ComboState> COMBO_STATES = DeferredRegister.create(ComboState.REGISTRY_KEY, SenDims.MOD_ID);
    public static final RegistryObject<ComboState> UNLIMITED_VOID = COMBO_STATES.register("unlimited_void",
            ComboState.Builder.newInstance().startAndEnd(400, 429).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(new ComboState.TimeoutNext(8, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SlashBlade.prefix("none"))
                    .clickAction(UnlimitedVoid::begin)::build);
    public static final RegistryObject<ComboState> MALEVOLENT_SHRINE = COMBO_STATES.register("malevolent_shrine",
            ComboState.Builder.newInstance().startAndEnd(400,429).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(new ComboState.TimeoutNext(8,entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SlashBlade.prefix("none"))
                    .clickAction(SukunaArts::begin)::build);

    public static final RegistryObject<ComboState> CALIBURN = COMBO_STATES.register("caliburn",
            ComboState.Builder.newInstance().startAndEnd(400, 409).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(new ComboState.TimeoutNext(6, entity -> HolySwordArts.CALIBURN_FINISH))
                    .nextOfTimeout(entity -> HolySwordArts.CALIBURN_FINISH)
                    .clickAction(HolySwordArts::begin).addTickAction(HolySwordArts::tick)::build);
    public static final RegistryObject<ComboState> CALIBURN_FINISH = COMBO_STATES.register("caliburn_finish",
            ComboState.Builder.newInstance().startAndEnd(1600, 1621).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(new ComboState.TimeoutNext(14, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SlashBlade.prefix("none"))
                    .clickAction(HolySwordArts::finishCaliburn)::build);
    public static final RegistryObject<ComboState> EXCALIBUR = COMBO_STATES.register("excalibur",
            ComboState.Builder.newInstance().startAndEnd(1600, 1618).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(new ComboState.TimeoutNext(12, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SlashBlade.prefix("none"))
                    .clickAction(HolySwordArts::begin).addTickAction(HolySwordArts::tick)::build);

    public static final RegistryObject<ComboState> ALL_REUSE = COMBO_STATES.register(
            "all_reuse",
            ComboState.Builder.newInstance().startAndEnd(459, 488).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation).next(entity -> SlashBlade.prefix("none"))
                    .nextOfTimeout(entity -> SlashBlade.prefix("none"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder().put(0, AttackManager::playQuickSheathSoundAction).build())
                    .releaseAction(ComboState::releaseActionQuickCharge)::build
    );

    public static final RegistryObject<ComboState> NAMELESS_THREEFOLD = COMBO_STATES.register("nameless_threefold",
            ComboState.Builder.newInstance().startAndEnd(400, 451).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(new ComboState.TimeoutNext(NamelessThreefold.OPENING_TICKS, entity -> NamelessThreefold.PURSUIT_ID))
                    .nextOfTimeout(entity -> NamelessThreefold.PURSUIT_ID)
                    .addTickAction(NamelessThreefold::tick)
                    .addHitEffect(StunManager::setStun)
                    ::build);

    public static final RegistryObject<ComboState> NAMELESS_THREEFOLD_PURSUIT = COMBO_STATES.register("nameless_threefold_pursuit",
            ComboState.Builder.newInstance().startAndEnd(918, 957).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(new ComboState.TimeoutNext(14, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SlashBlade.prefix("none"))
                    .clickAction(NamelessThreefold::beginPursuit)
                    .addTickAction(NamelessThreefold::pursuitTick)
                    .addHitEffect(StunManager::setStun)
                    ::build);

    public static final RegistryObject<ComboState> FRENZIED_BURST = COMBO_STATES.register("frenzied_burst",
            ComboState.Builder.newInstance().startAndEnd(400, 459).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(15, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SenDims.prefix("all_reuse"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(2, FrenziedBurst::doPreFrenziedBurst)
                            .put(4, FrenziedBurst::doPreFrenziedBurst)
                            .put(6, FrenziedBurst::doPreFrenziedBurst)
                            .put(8, FrenziedBurst::doPreFrenziedBurst)
                            .put(12, FrenziedBurst::doFrenziedBurst)
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build);

    public static final RegistryObject<ComboState> UNENDURABLE_FRENZY = COMBO_STATES.register("unendurable_frenzy",
            ComboState.Builder.newInstance().startAndEnd(400, 459).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(23, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SenDims.prefix("all_reuse"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(0, UnendurableFrenzy::doUnendurableFrenzy)
                            .put(2, UnendurableFrenzy::doUnendurableFrenzy)
                            .put(5, UnendurableFrenzy::doUnendurableFrenzy)
                            .put(7, UnendurableFrenzy::doUnendurableFrenzy)
                            .put(10, UnendurableFrenzy::doUnendurableFrenzy)
                            .put(12, UnendurableFrenzy::doUnendurableFrenzy)
                            .put(15, UnendurableFrenzy::doUnendurableFrenzy)
                            .put(17, UnendurableFrenzy::doUnendurableFrenzy)
                            .put(20, UnendurableFrenzy::doUnendurableFrenzy)
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build);

    public static final RegistryObject<ComboState> GOLDEN_CRUX = COMBO_STATES.register("golden_crux",
            ComboState.Builder.newInstance().startAndEnd(1800, 1812).timeout(100).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(entity -> SlashBlade.prefix("none"))
                    .nextOfTimeout(entity -> GoldenCrux.DIVE)
                    .clickAction(GoldenCrux::begin)
                    ::build);

    public static final RegistryObject<ComboState> GOLDEN_CRUX_DIVE = COMBO_STATES.register("golden_crux_dive",
            ComboState.Builder.newInstance().startAndEnd(1812, 1817).loop().timeout(2200).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(entity -> SlashBlade.prefix("none"))
                    .nextOfTimeout(entity -> SlashBlade.prefix("none"))
                    ::build);

    public static final RegistryObject<ComboState> GOLDEN_CRUX_LANDING = COMBO_STATES.register("golden_crux_landing",
            ComboState.Builder.newInstance().startAndEnd(1817, 1841).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(entity -> SlashBlade.prefix("none"))
                    .nextOfTimeout(entity -> SlashBlade.prefix("none"))
                    .addTickAction(UserPoseOverrider::resetRot)
                    ::build);

    public static final RegistryObject<ComboState> GOLDEN_CRUX_EX = COMBO_STATES.register("golden_crux_ex",
            ComboState.Builder.newInstance().startAndEnd(400, 459).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(25, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SenDims.prefix("all_reuse"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(1, GoldenCruxEX::doGoldenCruxEXStart)

                            .put(3, GoldenCruxEX::doGoldenCruxEXHit0)
                            .put(10, GoldenCruxEX::doGoldenCruxEXHit1)
                            .put(12, GoldenCruxEX::doGoldenCruxEXHit2)
                            .put(15, GoldenCruxEX::doGoldenCruxEXHit3)
                            .put(18, GoldenCruxEX::doGoldenCruxEXHit4)

                            .put(19, GoldenCruxEX::doGoldenCruxEXEnd)
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build);

    public static final RegistryObject<ComboState> MAHAKALA = COMBO_STATES.register("mahakala",
            ComboState.Builder.newInstance().startAndEnd(400, 459).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(25, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SenDims.prefix("all_reuse"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(4, Mahakala::doTick4)
                            .put(7, Mahakala::doTick7)
                            .put(10, Mahakala::doTick10)
                            .put(13, Mahakala::doTick13)
                            .put(16, Mahakala::doTick16)
                            .put(17, Mahakala::doTickFinal)
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build);

    public static final RegistryObject<ComboState> EXPLOSIVE_DAWN_AMMO = COMBO_STATES.register("explosive_dawn_ammo",
            ComboState.Builder.newInstance().startAndEnd(400, 459).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(18, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SenDims.prefix("all_reuse"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(1, ExplosiveDawnAmmo::onInit)
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build);

    public static final RegistryObject<ComboState> WAVE_EDGE_AMMO = COMBO_STATES.register("wave_edge_ammo",
            ComboState.Builder.newInstance().startAndEnd(400, 459).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(18, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SenDims.prefix("all_reuse"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(1, WaveEdgeAmmo::onInit)
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build);

    public static final RegistryObject<ComboState> VOID_SLASH_AMMO = COMBO_STATES.register("void_slash_ammo",
            ComboState.Builder.newInstance().startAndEnd(400, 459).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(18, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SenDims.prefix("all_reuse"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(1, VoidSlashAmmo::onInit)
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build);

    public static final RegistryObject<ComboState> SAKURA_END_AMMO = COMBO_STATES.register("sakura_end_ammo",
            ComboState.Builder.newInstance().startAndEnd(400, 459).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(18, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SenDims.prefix("all_reuse"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(1, SakuraEndAmmo::onInit)
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build);

    public static final RegistryObject<ComboState> CHAOTIC_JUDGEMENT_CUT = COMBO_STATES.register(
            "chaotic_judgement_cut",
            ComboState.Builder.newInstance()
                    .startAndEnd(1900, 1923)
                    .priority(50)
                    .next(entity -> SenDims.prefix("chaotic_judgement_cut"))
                    .nextOfTimeout(entity -> SenDims.prefix("chaotic_judgement_cut_slash"))
                    .addTickAction(ChaoticJudgementCut::doCharge)
                    .addTickAction(FallHandler::fallDecrease)
                    .addTickAction(UserPoseOverrider::resetRot)
                    ::build
    );

    public static final RegistryObject<ComboState> CHAOTIC_JUDGEMENT_CUT_SLASH = COMBO_STATES.register(
            "chaotic_judgement_cut_slash",
            ComboState.Builder.newInstance()
                    .startAndEnd(1923, 1928)
                    .speed(0.4F)
                    .priority(50)
                    .next(entity -> SenDims.prefix("chaotic_judgement_cut_slash"))
                    .nextOfTimeout(entity -> ComboStateRegistry.JUDGEMENT_CUT_SHEATH.getId())
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(0, ChaoticJudgementCut::doJudgementCut)
                            .build())
                    .addTickAction(FallHandler::fallDecrease)
                    .addHitEffect(StunManager::setStun)
                    ::build
    );

    public static final RegistryObject<ComboState> CHAOTIC_JUDGEMENT_CUT_SLASH_AIR = COMBO_STATES.register(
            "chaotic_judgement_cut_slash_air",
            ComboState.Builder.newInstance()
                    .startAndEnd(1923, 1928)
                    .speed(0.5F)
                    .priority(50)
                    .next(entity -> SenDims.prefix("chaotic_judgement_cut_slash_air"))
                    .nextOfTimeout(entity -> ComboStateRegistry.JUDGEMENT_CUT_SHEATH_AIR.getId())
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(0, ChaoticJudgementCut::doJudgementCutAir)
                            .build())
                    .addTickAction(FallHandler::fallResist)
                    .addTickAction(UserPoseOverrider::resetRot)
                    .addHitEffect(StunManager::setStun)
                    ::build
    );

    public static final RegistryObject<ComboState> CHAOTIC_JUDGEMENT_CUT_SLASH_JUST = COMBO_STATES.register(
            "chaotic_judgement_cut_slash_just",
            ComboState.Builder.newInstance()
                    .startAndEnd(1923, 1928)
                    .priority(45)
                    .next(entity -> SenDims.prefix("chaotic_judgement_cut_slash_just"))
                    .nextOfTimeout(entity -> ComboStateRegistry.JUDGEMENT_CUT_SLASH_JUST2.getId())
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(1, ChaoticJudgementCut::doJudgementCutJust)
                            .build())
                    .addTickAction(UserPoseOverrider::resetRot)
                    .addTickAction(FallHandler::fallResist)
                    .addHitEffect(StunManager::setStun)
                    ::build
    );

    public static final RegistryObject<ComboState> CHAOTIC_JUDGEMENT_CUT_END = COMBO_STATES.register(
            "chaotic_judgement_cut_end",
            ComboState.Builder.newInstance()
                    .startAndEnd(1923, 1928)
                    .priority(50)
                    .next(entity -> SenDims.prefix("chaotic_judgement_cut_end"))
                    .nextOfTimeout(entity -> ComboStateRegistry.JUDGEMENT_CUT_SHEATH.getId())
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(0, ChaoticJudgementCut::doJudgementCutSuper)
                            .build())
                    .addTickAction(FallHandler::fallDecrease)
                    .addHitEffect(StunManager::setStun)
                    ::build
    );

    /** 天顶·裂空「真·次元斩」：停在次元斩的收招姿势，约第 56 tick 超时进入原生收刀动作；判定和画面由 ZenithRiftArts 驱动。 */
    public static final RegistryObject<ComboState> TRUE_JUDGEMENT_CUT = COMBO_STATES.register(
            "true_judgement_cut",
            ComboState.Builder.newInstance()
                    .startAndEnd(1923, 1928)
                    .priority(50)
                    .timeout(2700)
                    .next(entity -> SenDims.prefix("true_judgement_cut"))
                    .nextOfTimeout(entity -> ComboStateRegistry.JUDGEMENT_CUT_SHEATH.getId())
                    .clickAction(ZenithRiftArts::begin)
                    .addTickAction(FallHandler::fallDecrease)
                    ::build
    );

    public static final RegistryObject<ComboState> CHAOTIC_RAPID_BLISTERING_SWORDS = COMBO_STATES.register(
            "chaotic_rapid_blistering_swords",
            ComboState.Builder.newInstance()
                    .startAndEnd(400, 459)
                    .priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(15, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SBAComboStateRegistry.RAPID_BLISTERING_SWORDS_END.getId())
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(2, entity -> ChaoticAttackManager.doSlash(
                                    entity,
                                    -30.0F,
                                    Vec3.ZERO,
                                    false,
                                    false,
                                    0.1F
                            ))
                            .put(3, entity -> ChaoticRapidBlisteringSwords.doSlash(
                                    entity,
                                    false,
                                    10.0F
                            ))
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build
    );

    // ---- 汇流系列（Confluence 联动），每一拍放出的东西见 ConfluenceBladeArts ----
    /** 永夜刃「永夜斩」：连续三道永夜刃环斩，两道斜斩交叉后一道水平 */
    public static final RegistryObject<ComboState> CF_NIGHT_SLASH = COMBO_STATES.register("cf_night_slash",
            ComboState.Builder.newInstance().startAndEnd(400, 459).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(18, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SlashBlade.prefix("none"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(2, entity -> ConfluenceBladeArts.nightSlash(entity, -40.0F))
                            .put(8, entity -> ConfluenceBladeArts.nightSlash(entity, 40.0F))
                            .put(14, entity -> ConfluenceBladeArts.nightSlash(entity, 0.0F))
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build);

    /** 真永夜刃「真·永夜斩」：三道永夜刃挥斩后射出巨大的真永夜刃光束 */
    public static final RegistryObject<ComboState> CF_TRUE_NIGHT_SLASH = COMBO_STATES.register("cf_true_night_slash",
            ComboState.Builder.newInstance().startAndEnd(400, 459).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(18, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SlashBlade.prefix("none"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(2, entity -> ConfluenceBladeArts.nightSlash(entity, -40.0F))
                            .put(8, entity -> ConfluenceBladeArts.nightSlash(entity, 40.0F))
                            .put(14, entity -> ConfluenceBladeArts.nightSlash(entity, 0.0F))
                            .put(20, ConfluenceBladeArts::trueNightFinisher)
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build);

    /** 断钢剑、真断钢剑「圣光裂斩」：连续三道剑形光束 */
    public static final RegistryObject<ComboState> CF_HOLY_REND = COMBO_STATES.register("cf_holy_rend",
            ComboState.Builder.newInstance().startAndEnd(400, 459).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(18, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SlashBlade.prefix("none"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(2, ConfluenceBladeArts::holyRend)
                            .put(7, ConfluenceBladeArts::holyRend)
                            .put(12, ConfluenceBladeArts::holyRend)
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build);

    /** 泰拉刃「泰拉光刃」：连射泰拉光束，最后一道放大 */
    public static final RegistryObject<ComboState> CF_TERRA_BEAM = COMBO_STATES.register("cf_terra_beam",
            ComboState.Builder.newInstance().startAndEnd(400, 459).priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(18, entity -> SlashBlade.prefix("none")))
                    .nextOfTimeout(entity -> SlashBlade.prefix("none"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(2, ConfluenceBladeArts::terraBeam)
                            .put(5, ConfluenceBladeArts::terraBeam)
                            .put(8, ConfluenceBladeArts::terraBeam)
                            .put(11, ConfluenceBladeArts::terraBeam)
                            .put(15, ConfluenceBladeArts::terraBeamFinal)
                            .build())
                    .addHitEffect(StunManager::setStun)
                    ::build);

    // ---- 早期刀的剑技，每一拍的伤害见 EarlyBladeArts，画面见 EarlyArtScripts ----
    public static final RegistryObject<ComboState> SCULK_ECHO = early("sculk_echo", 400, 459, "drive_horizontal_end", EarlyBladeArts::sculkEcho);
    public static final RegistryObject<ComboState> FIVE_PETAL_PLUM = early("five_petal_plum", 710, 764, "combo_b7_end", EarlyBladeArts::fivePetalPlum);
    public static final RegistryObject<ComboState> FADED_TWOFOLD = early("faded_twofold", 400, 451, "combo_c_end", EarlyBladeArts::fadedTwofold);
    public static final RegistryObject<ComboState> OROCHI_BITE = early("orochi_bite", 800, 839, "combo_a4_ex_end", EarlyBladeArts::orochiBite);
    public static final RegistryObject<ComboState> GINKGO_FALL = early("ginkgo_fall", 1900, 1923, "judgement_cut_sheath", EarlyBladeArts::ginkgoFall);
    public static final RegistryObject<ComboState> GHOST_WAIL = early("ghost_wail", 725, 743, "circle_slash_end", EarlyBladeArts::ghostWail);
    public static final RegistryObject<ComboState> CROW_FEATHERS = early("crow_feathers", 1300, 1328, "aerial_rave_a3_end", EarlyBladeArts::crowFeathers);
    public static final RegistryObject<ComboState> GATHERING_CLOUDS = early("gathering_clouds", 1600, 1659, "drive_vertical_end", EarlyBladeArts::gatheringClouds);
    public static final RegistryObject<ComboState> FOX_FIRE = early("fox_fire", 1900, 1923, "judgement_cut_sheath", EarlyBladeArts::foxFire);
    /** 幻影刃·结月：横斩接竖斩，两段动作各放一道幻影刃 */
    public static final RegistryObject<ComboState> YUZUKI_DRIVE = step("yuzuki_drive", 400, 412, "yuzuki_drive_vertical", EarlyBladeArts::yuzukiDrive);
    public static final RegistryObject<ComboState> YUZUKI_DRIVE_VERTICAL = early("yuzuki_drive_vertical", 1600, 1659, "drive_vertical_end", entity -> {});
    /** 进化：三刀借用普通连段的前三式 */
    public static final RegistryObject<ComboState> EVOLUTION = step("evolution", 1, 9, "evolution_second", EarlyBladeArts::evolution);
    public static final RegistryObject<ComboState> EVOLUTION_SECOND = step("evolution_second", 100, 109, "evolution_third", entity -> {});
    public static final RegistryObject<ComboState> EVOLUTION_THIRD = early("evolution_third", 200, 218, "combo_a3_end", entity -> {});

    /** 动作放到第 15 帧后可以接别的招式。 */
    private static RegistryObject<ComboState> early(String name, int start, int end, String finish, Consumer<LivingEntity> action) {
        return COMBO_STATES.register(name, ComboState.Builder.newInstance().startAndEnd(start, end).priority(50)
                .motionLoc(DefaultResources.ExMotionLocation)
                .next(ComboState.TimeoutNext.buildFromFrame(15, entity -> SlashBlade.prefix("none")))
                .nextOfTimeout(entity -> SlashBlade.prefix(finish))
                .clickAction(action).addTickAction(FallHandler::fallDecrease).addHitEffect(StunManager::setStun)::build);
    }

    /** 中间段：自动进入下一段，途中不接别的招式。 */
    private static RegistryObject<ComboState> step(String name, int start, int end, String following, Consumer<LivingEntity> action) {
        return COMBO_STATES.register(name, ComboState.Builder.newInstance().startAndEnd(start, end).priority(50)
                .motionLoc(DefaultResources.ExMotionLocation)
                .next(entity -> SenDims.prefix(name))
                .nextOfTimeout(entity -> SenDims.prefix(following))
                .clickAction(action).addTickAction(FallHandler::fallDecrease).addHitEffect(StunManager::setStun)::build);
    }

    public static void register(IEventBus bus) {
        COMBO_STATES.register(bus);

    }
}
