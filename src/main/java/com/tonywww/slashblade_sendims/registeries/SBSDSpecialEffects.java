package com.tonywww.slashblade_sendims.registeries;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.se.*;
import mods.flammpfeil.slashblade.registry.specialeffects.SpecialEffect;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class SBSDSpecialEffects {
    public static final DeferredRegister<SpecialEffect> SE = DeferredRegister.create(SpecialEffect.REGISTRY_KEY, SenDims.MOD_ID);

    // Holy swords have no additional experience-level gate; progression belongs to recipes.
    public static final RegistryObject<SpecialEffect> MANA_BURST = SE.register("mana_burst", () -> new SpecialEffect(0));
    public static final RegistryObject<SpecialEffect> KINGS_SELECTION = SE.register("kings_selection", () -> new SpecialEffect(0));
    public static final RegistryObject<SpecialEffect> INVISIBLE_AIR = SE.register("invisible_air", () -> new SpecialEffect(0));
    public static final RegistryObject<SpecialEffect> AVALON = SE.register("avalon", () -> new SpecialEffect(0));
    /** 天云系列：「鸦」斩击命中时放出追踪的红枫叶 */
    public static final RegistryObject<SpecialEffect> AMAGUMO_CROW = SE.register("amagumo_crow", () -> new SpecialEffect(0));
    /** 天云「无念」：「风」强化「鸦」 */
    public static final RegistryObject<SpecialEffect> AMAGUMO_WIND = SE.register("amagumo_wind", () -> new SpecialEffect(0));
    /** 天顶·裂空：「天顶」「裂空」，见 ZenithRiftEffects */
    public static final RegistryObject<SpecialEffect> ZENITH_APEX = SE.register("zenith_apex", () -> new SpecialEffect(0));
    public static final RegistryObject<SpecialEffect> SKY_RIFT = SE.register("sky_rift", () -> new SpecialEffect(0));
    public static final RegistryObject<SpecialEffect> INFINITY = SE.register("infinity", () -> new SpecialEffect(0));
    public static final RegistryObject<SpecialEffect> MAHORAGA_FALSE = SE.register("mahoraga_false", () -> new SpecialEffect(0));
    public static final RegistryObject<SpecialEffect> SPACE_CUT = SE.register("space_cut", () -> new SpecialEffect(0));
    public static final RegistryObject<SpecialEffect> REVERSE_CURSED_TECHNIQUE = SE.register("reverse_cursed_technique", () -> new SpecialEffect(0));

    public static final RegistryObject<SpecialEffect> FRENZIED_FLAME = SE.register("frenzied_flame", FrenziedFlame::new);
    public static final RegistryObject<SpecialEffect> ARCANE_A = SE.register("arcane_a", ArcaneA::new);
    public static final RegistryObject<SpecialEffect> THREE_FINGERS = SE.register("three_fingers", ThreeFingers::new);
    public static final RegistryObject<SpecialEffect> DISTANT_THUNDER = SE.register("distant_thunder", DistantThunder::new);
    public static final RegistryObject<SpecialEffect> MANA_DETONATION = SE.register("mana_detonation", ManaDetonation::new);
    public static final RegistryObject<SpecialEffect> INVINCIBLE_PIERCE = SE.register("invincible_pierce", InvinciblePierce::new);
    public static final RegistryObject<SpecialEffect> AFTERSHOCK = SE.register("aftershock", Aftershock::new);
    public static final RegistryObject<SpecialEffect> ARMOR_MELT = SE.register("armor_melt", ArmorMelt::new);
    public static final RegistryObject<SpecialEffect> BLESSING_AND_BANE = SE.register("blessing_and_bane", BlessingAndBane::new);
    public static final RegistryObject<SpecialEffect> MAHAKALA = SE.register("mahakala", Mahakala::new);

    // ---- 无名王者系列 (Nameless King) ----
    /** 无名「褪名」：空闲 5 秒后命中会钳制耐久 */
    public static final RegistryObject<SpecialEffect> NAMELESS_SE_FADED =
            SE.register("nameless_se_faded", NamelessFaded::new);
    /** 无名「孤高」起：斩击命中累积王威充能，满层恢复 AP */
    public static final RegistryObject<SpecialEffect> NAMELESS_SE_SOVEREIGNTY =
            SE.register("nameless_se_sovereignty", NamelessSovereignty::new);
    /** 无名王者「无冠」：王威·极（40 层 / 20% AP） */
    public static final RegistryObject<SpecialEffect> NAMELESS_SE_SOVEREIGNTY_EX =
            SE.register("nameless_se_sovereignty_ex", NamelessSovereignty::new);
    /** 无名「雷霆」起：SA 释放赋予风暴穿透并落雷 */
    public static final RegistryObject<SpecialEffect> NAMELESS_SE_STORM =
            SE.register("nameless_se_storm", NamelessStorm::new);
    /** 无名「天罚」起：对精英/Boss 斩击附加真实伤害 */
    public static final RegistryObject<SpecialEffect> NAMELESS_SE_SUPPRESSION =
            SE.register("nameless_se_suppression", NamelessSuppression::new);
    /** 无名王者「无冠」：加冕标记，替换褪名 */
    public static final RegistryObject<SpecialEffect> NAMELESS_SE_CROWNLESS =
            SE.register("nameless_se_crownless", NamelessCrownless::new);

    // ---- 汇流系列（Confluence 联动，效果见 ConfluenceBladeEffects；按泰拉瑞亚的规则不继承，每把刀只有自己的一个） ----
    /** 星怒「星坠」：挥刀时从上空落星 */
    public static final RegistryObject<SpecialEffect> CF_STARFALL = SE.register("cf_starfall", () -> new SpecialEffect(15));
    /** 魔光剑「魔光」：挥刀时放出紫色能量斩 */
    public static final RegistryObject<SpecialEffect> CF_DEMON_LIGHT = SE.register("cf_demon_light", () -> new SpecialEffect(30));
    /** 血腥屠刀「血屠」：命中叠加血腥屠戮 */
    public static final RegistryObject<SpecialEffect> CF_BLOOD_BUTCHER = SE.register("cf_blood_butcher", () -> new SpecialEffect(30));
    /** 草剑「毒刺」：挥刀放出草叶，命中概率中毒 */
    public static final RegistryObject<SpecialEffect> CF_POISON_THORN = SE.register("cf_poison_thorn", () -> new SpecialEffect(30));
    /** 村正「蓝刃」：命中追加村正斩击 */
    public static final RegistryObject<SpecialEffect> CF_BLUE_BLADE = SE.register("cf_blue_blade", () -> new SpecialEffect(30));
    /** 养蜂人「蜂群」：命中放出蜜蜂，目标迷惑 */
    public static final RegistryObject<SpecialEffect> CF_BEE_SWARM = SE.register("cf_bee_swarm", () -> new SpecialEffect(30));
    /** 火山「爆炎」：命中爆炸，波及附近并点燃 */
    public static final RegistryObject<SpecialEffect> CF_ERUPTION = SE.register("cf_eruption", () -> new SpecialEffect(35));
    /** 永夜刃「永夜」：挥刀时放出永夜刃斩击 */
    public static final RegistryObject<SpecialEffect> CF_NIGHT_EDGE = SE.register("cf_night_edge", () -> new SpecialEffect(35));
    /** 毁灭刃「破敌」：对高生命目标增伤 */
    public static final RegistryObject<SpecialEffect> CF_BREAKER = SE.register("cf_breaker", () -> new SpecialEffect(35));
    /** 晶光刃「晶光」：挥刀时掷出晶光刃 */
    public static final RegistryObject<SpecialEffect> CF_CRYSTAL_SABER = SE.register("cf_crystal_saber", () -> new SpecialEffect(40));
    /** 断钢剑「圣光」：挥刀射出剑形光束 */
    public static final RegistryObject<SpecialEffect> CF_HOLY_LIGHT = SE.register("cf_holy_light", () -> new SpecialEffect(40));
    /** 真永夜刃「永夜光束」：命中时射出贯穿光束 */
    public static final RegistryObject<SpecialEffect> CF_NIGHT_BEAM = SE.register("cf_night_beam", () -> new SpecialEffect(40));
    /** 真断钢剑「真·圣光」：挥刀射出贯穿光束 */
    public static final RegistryObject<SpecialEffect> CF_TRUE_HOLY_LIGHT = SE.register("cf_true_holy_light", () -> new SpecialEffect(45));
    /** 泰拉刃、泰拉魔剑「泰拉之光」：挥刀射出泰拉光束 */
    public static final RegistryObject<SpecialEffect> CF_TERRA_LIGHT = SE.register("cf_terra_light", () -> new SpecialEffect(50));

    public static void register(IEventBus eventBus) {
        SE.register(eventBus);

    }

}
