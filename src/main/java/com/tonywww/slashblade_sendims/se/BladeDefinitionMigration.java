package com.tonywww.slashblade_sendims.se;

import com.tonywww.slashblade_sendims.SenDims;
import mods.flammpfeil.slashblade.SlashBlade;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.event.SlashBladeEvent;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.registry.slashblade.PropertiesDefinition;
import mods.flammpfeil.slashblade.registry.slashblade.SlashBladeDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import se.mickelus.tetra.items.modular.IModularItem;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 拔刀剑的 SE 和耐久在生成物品时写进 NBT，修改刀的定义不会影响已有的刀。
 * 这里把已有的刀补到当前定义：玩家背包里的刀在更新时检查一次，处理后打上版本标记。
 * 按当前定义新生成的刀在生成时直接打上标记（见 SlashBladeDefinitionMixin），不会被重复处理。
 * 版本 1 补 SE、耐久与附魔（{@link #RULES}）；版本 2 换基础攻击与 SA（{@link #BEFORE}）；
 * 版本 3 换 2.x～4.x 的基础攻击（{@link #BEFORE_MID}）。
 * 耐久上限丢失的刀不看版本标记，见 {@link #restoreDurability}。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class BladeDefinitionMigration {
    public static final String REVISION_TAG = "sbsd_def_rev";
    public static final int REVISION = 3;

    /**
     * addEffects：缺少就补上的 SE；maxDamageDelta：耐久上限的增量；
     * minMaxDamage：耐久上限至少补到这个值（0 表示不检查）；minEnchantments：附魔至少补到对应等级。
     */
    public record Rule(List<ResourceLocation> addEffects, int maxDamageDelta, int minMaxDamage,
                       Map<ResourceLocation, Integer> minEnchantments) {
        public Rule(List<ResourceLocation> addEffects, int maxDamageDelta) {
            this(addEffects, maxDamageDelta, 0, Map.of());
        }
    }

    private static final ResourceLocation AVALON = SenDims.prefix("avalon");
    private static final ResourceLocation CROW = SenDims.prefix("amagumo_crow");
    private static final ResourceLocation WIND = SenDims.prefix("amagumo_wind");
    private static final ResourceLocation BLEEDING = new ResourceLocation("slashblade", "bleeding_cutting");
    private static final ResourceLocation BLESSING_AND_BANE = SenDims.prefix("blessing_and_bane");
    private static final ResourceLocation FORTUNE = new ResourceLocation("minecraft", "fortune");
    private static final ResourceLocation ZENITH_APEX = SenDims.prefix("zenith_apex");
    private static final ResourceLocation SKY_RIFT = SenDims.prefix("sky_rift");
    private static final ResourceLocation SHARPNESS = new ResourceLocation("minecraft", "sharpness");
    private static final ResourceLocation UNBREAKING = new ResourceLocation("minecraft", "unbreaking");

    public static final Map<String, Rule> RULES = Map.ofEntries(
            Map.entry("item.slashblade_sendims.caliburn", new Rule(List.of(), 120)),
            Map.entry("item.slashblade_sendims.excalibur", new Rule(List.of(AVALON), 120)),
            Map.entry("item.last_smith.amagumo_kaze", new Rule(List.of(CROW), 0)),
            Map.entry("item.last_smith.amagumo_kumo", new Rule(List.of(CROW), 0)),
            Map.entry("item.last_smith.amagumo_munin", new Rule(List.of(CROW, WIND), 0)),
            Map.entry("item.last_smith.uma_tachyon", new Rule(List.of(CROW, WIND), 0)),
            Map.entry("item.last_smith.roukanken_nether", new Rule(List.of(BLEEDING), 0)),
            Map.entry("item.slashblade_addon.nihilul", new Rule(List.of(BLEEDING), 0)),
            Map.entry("item.slashblade_addon.nihilbx", new Rule(List.of(BLEEDING), 0)),
            Map.entry("item.sjap_adder.nihilulex", new Rule(List.of(BLEEDING), 0)),
            // 天顶剑（整合包定义）：研究刀后来补了 SE、耐久或换了研究刀，已经合成的天顶剑按当前定义补齐
            Map.entry("item.slashblade_sendims.zenith_false_kingship",
                    new Rule(List.of(AVALON, CROW, WIND), 0, 160, Map.of())),
            Map.entry("item.slashblade_sendims.zenith_false_black_crown",
                    new Rule(List.of(BLESSING_AND_BANE), 0, 0, Map.of(FORTUNE, 7))),
            // 天顶·裂空：SE 与附魔是后定的，之前拿到的刀补上
            Map.entry("item.slashblade_sendims.zenith_final",
                    new Rule(List.of(ZENITH_APEX, SKY_RIFT), 0, 0, Map.of(SHARPNESS, 10, UNBREAKING, 10)))
    );

    /** 2026-12-25 调整前的基础攻击与 SA（没有写 SA 的只调了攻击）：刀上的值还和这里相同，才换成当前定义里的值。 */
    private record Before(ResourceLocation blade, float attack, ResourceLocation art) {}

    private static final Map<String, Before> BEFORE = table("""
            blades_derby:uma_black 7
            blades_derby:uma_hishi 4.5 slashblade:drive_vertical
            blades_derby:uma_odachi_halo 7
            cialloblade:ciallo 9
            last_smith:bamboo_hermit 6
            last_smith:bamboo_top 4 slashblade:judgement_cut
            last_smith:eievui 4 slashblade:judgement_cut
            last_smith:evil_kataware 11
            last_smith:exorcism_ginkgo 5 last_smith:sakura_blistering_swords
            last_smith:exorcism_sakura 5
            last_smith:exorcism_yuki 5 last_smith:sakura_blistering_swords
            last_smith:kusabimaru 5
            last_smith:nagasada 4
            last_smith:nameless_odachi 5
            last_smith:sagequoia 6
            last_smith:silverbamboo_top 5 slashblade:judgement_cut
            last_smith:uma_cafe 5 last_smith:sakura_blistering_swords
            last_smith:uma_digital 5 last_smith:sakura_blistering_swords
            last_smith:uma_rice_shower 5 last_smith:sakura_blistering_swords
            pseudoedge_break_dawn:blackpixie 8
            pseudoedge_break_dawn:kingblade 7
            pseudoedge_break_dawn:kumasakura 6 slashblade_sendims:wave_edge_ammo
            pseudoedge_break_dawn:latent 9
            pseudoedge_break_dawn:magicblade 11.5
            pseudoedge_break_dawn:pseudosword 7.5
            pseudoedge_break_dawn:purplesblade 6.5
            pseudoedge_break_dawn:vitex 9.5
            pseudoedge_break_dawn:xblades 10
            sjap_adder:agito_ex 7.5
            sjap_adder:break_moon 3 slashblade_sendims:wave_edge_ammo
            sjap_adder:frostbane_moonveil 8.5
            sjap_adder:rainbow_slash 6
            sjap_adder:sliver_yasha_true 13
            sjap_adder:white_sword 8
            slashblade:agito 7 slashblade_sendims:wave_edge_ammo
            slashblade:diamond_sword 4.5
            slashblade:doutanuki 5
            slashblade:egg_lan 5
            slashblade:fox_black 5
            slashblade:fox_white 5 slashblade:judgement_cut
            slashblade:koseki 5
            slashblade:monster_muramasa 6.5
            slashblade:muramasa 9
            slashblade:nameless_faded 7.5 slashblade:judgement_cut
            slashblade:nameless_lone 10 slashblade:storm_bias_start
            slashblade:orotiagito 7.5
            slashblade:orotiagito_sealed 6.5 slashblade_sendims:wave_edge_ammo
            slashblade:ruby 5 slashblade:judgement_cut
            slashblade:ruined_sword 13
            slashblade:sange 6
            slashblade:tagayasan 5
            slashblade:tofu_diamond_plus 7.5
            slashblade:yasha 6 slashblade_sendims:sakura_end_ammo
            slashblade:yasha_true 6 slashblade:circle_slash
            slashblade:yuzukitukumo 4.5
            slashblade_addon:aquablaze 11
            slashblade_addon:blue 4.5 slashblade:judgement_cut
            slashblade_addon:dark_raven 4.5 slashblade_sendims:wave_edge_ammo
            slashblade_addon:fluorescent_bar 2 slashblade:judgement_cut
            slashblade_addon:frost_wolf 7
            slashblade_addon:katana 3
            slashblade_addon:kirisaya 9
            slashblade_addon:laemmle 11
            slashblade_addon:murakumo 8.5 slashblade_sendims:sakura_end_ammo
            slashblade_addon:nihil 8
            slashblade_addon:nihilex 10
            slashblade_addon:snow_crow 6 slashblade:judgement_cut
            slashblade_addon:tachi 3
            slashblade_addon:tboen 4.25 slashblade_sendims:sakura_end_ammo
            slashblade_addon:wanderer 5
            slashblade_addon:wanderer_hf 6
            slashblade_addon:yukari 6 slashblade:drive_horizontal
            slashblade_sendims:cf_bee_keeper 5 slashblade:circle_slash
            slashblade_sendims:cf_blade_of_grass 4.5
            slashblade_sendims:cf_blood_butcherer 5 slashblade:circle_slash
            slashblade_sendims:cf_lights_bane 5 slashblade:drive_horizontal
            slashblade_sendims:cf_muramasa 6.5
            slashblade_sendims:cf_nights_edge 12.5
            slashblade_sendims:cf_phaseblade 8 slashblade:drive_vertical
            slashblade_sendims:cf_starfury 3 slashblade:drive_vertical
            slashblade_sendims:cf_volcano 10
            """);

    /** 2026-12-26 按阶段和造价调整 2.x～4.x 之前的基础攻击。 */
    private static final Map<String, Before> BEFORE_MID = table("""
            energyblade:hf_blade 19.5
            foxextra:foxex_black 19
            foxextra:foxex_white 19
            foxextra:foxexfinal 25
            last_smith:amagumo_kaze 54
            last_smith:amagumo_kumo 72
            last_smith:amagumo_munin 87
            last_smith:bunshi 60
            last_smith:evil_shura 23
            last_smith:fushigiri 25.5
            last_smith:hakurouken 70
            last_smith:hakurouken_nether 57.5
            last_smith:nameless_odachi 15
            last_smith:roukanken 57.5
            last_smith:roukanken_nether 57
            last_smith:silverbamboo_blood 21
            pseudoedge_break_dawn:dragonblade 34
            redtassel:redtassel_slashblade 75.5
            sjap_adder:agito_true_ex 21
            sjap_adder:black_soul 29.5
            sjap_adder:blue_dream 47.5
            sjap_adder:crimsoncherryex 57.5
            sjap_adder:dragon_bone_ice 55
            sjap_adder:kamuy_dark 49
            sjap_adder:kamuy_death 60
            sjap_adder:kamuy_life 50
            sjap_adder:kamuyex_dark 102
            sjap_adder:kamuyex_death 85
            sjap_adder:kamuyex_fire 79
            sjap_adder:kamuyex_ligghtning 102
            sjap_adder:kamuyex_water 102
            sjap_adder:nihil_soul 27
            sjap_adder:nihilbxex 81.25
            sjap_adder:nihilulex 63
            slashblade:dissociator 22.5
            slashblade:greatsword_of_damnation_full 78
            slashblade:greatsword_of_damnation_plus 31
            slashblade:mahakala_black 52
            slashblade:moonveil 19
            slashblade:nameless_thunder 25
            slashblade:red_blade_black_soul 63.5
            slashblade:ssa_hayate 24.5
            slashblade:ssa_raye 22.5
            slashblade:ssa_roze 18.5
            slashblade:wakizashi 42.5
            slashblade_addon:crimsoncherry 50
            slashblade_addon:frosty_cherry 23
            slashblade_addon:green_mist 25
            slashblade_addon:hf_murasama 49
            slashblade_addon:kamuy_fire 72.5
            slashblade_addon:moonlight_cherry 21
            slashblade_addon:nihilbx 67
            slashblade_addon:nihilul 55
            slashblade_addon:terra_blade 45
            slashblade_sendims:caliburn 70
            slashblade_sendims:cf_true_excalibur 30
            slashblade_sendims:excalibur 90
            slashblade_sendims:limitless 65
            slashblade_sendims:mizushi 65
            slashblade_sendims:zenith_false_black_crown 81.25
            """);

    private static Map<String, Before> table(String rows) {
        return rows.lines().map(row -> row.split(" ")).collect(Collectors.toUnmodifiableMap(
                row -> "item." + row[0].replace(':', '.'),
                row -> new Before(new ResourceLocation(row[0]), Float.parseFloat(row[1]),
                        row.length > 2 ? new ResourceLocation(row[2]) : null)));
    }

    private BladeDefinitionMigration() {}

    /** 两把豆腐刀的攻击写在物品代码里，不走刀定义，启动时改一次。 */
    @Mod.EventBusSubscriber(modid = SenDims.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ItemBlades {
        private ItemBlades() {}

        @SubscribeEvent
        public static void setup(FMLCommonSetupEvent event) {
            event.enqueueWork(() -> {
                attack("slashblade_tofu_metal", 4.0F);
                attack("slashblade_tofu_diamond", 5.0F);
            });
        }

        private static void attack(String item, float value) {
            Item blade = ForgeRegistries.ITEMS.getValue(new ResourceLocation("slashblade_addon", item));
            if (!(blade instanceof ItemSlashBlade)) return;
            try {
                Field field = blade.getClass().getDeclaredField("baseAttack");
                field.setAccessible(true);
                field.setFloat(blade, value);
            } catch (ReflectiveOperationException | RuntimeException error) {
                SenDims.LOGGER.warn("Could not adjust the base attack of {}", item, error);
            }
        }
    }

    /** 新生成的刀已经符合当前定义，直接打标记。 */
    public static void stamp(ItemStack blade, String translationKey) {
        if (!blade.isEmpty() && translationKey != null
                && (RULES.containsKey(translationKey) || BEFORE.containsKey(translationKey)
                || BEFORE_MID.containsKey(translationKey))) {
            blade.getOrCreateTag().putInt(REVISION_TAG, REVISION);
        }
    }

    /** 返回是否修改了这把刀。 */
    public static boolean migrate(ItemStack blade, ISlashBladeState state, Level level) {
        if (blade.isEmpty() || state == null) return false;
        int revision = blade.hasTag() ? blade.getTag().getInt(REVISION_TAG) : 0;
        if (revision >= REVISION) return false;
        Rule rule = revision < 1 ? RULES.get(state.getTranslationKey()) : null;
        Before early = revision < 2 ? BEFORE.get(state.getTranslationKey()) : null;
        Before mid = BEFORE_MID.get(state.getTranslationKey());
        if (rule == null && early == null && mid == null) return false;
        if (rule != null) apply(rule, blade, state);
        if (early != null) renew(early, blade, state, level);
        if (mid != null) renew(mid, blade, state, level);
        blade.getOrCreateTag().putInt(REVISION_TAG, REVISION);
        return true;
    }

    /** Tetra 拔刀剑的攻击由材料决定，只换 SA。 */
    private static void renew(Before before, ItemStack blade, ISlashBladeState state, Level level) {
        SlashBladeDefinition definition = SlashBlade.getSlashBladeDefinitionRegistry(level).get(before.blade());
        if (definition == null) return;
        PropertiesDefinition now = definition.getStateDefinition();
        if (Mth.equal(state.getBaseAttackModifier(), before.attack()) && !(blade.getItem() instanceof IModularItem)) {
            state.setBaseAttackModifier(now.getBaseAttackModifier());
        }
        if (before.art() != null && before.art().equals(state.getSlashArtsKey())) {
            state.setSlashArtsKey(now.getSpecialAttackType());
        }
    }

    private static void apply(Rule rule, ItemStack blade, ISlashBladeState state) {
        for (ResourceLocation effect : rule.addEffects()) {
            if (!state.hasSpecialEffect(effect)) state.addSpecialEffect(effect);
        }
        if (rule.maxDamageDelta() != 0) {
            state.setMaxDamage(Math.max(1, state.getMaxDamage() + rule.maxDamageDelta()));
        }
        if (rule.minMaxDamage() > 0 && state.getMaxDamage() < rule.minMaxDamage()) {
            state.setMaxDamage(rule.minMaxDamage());
        }
        if (!rule.minEnchantments().isEmpty()) {
            Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(blade);
            boolean changed = false;
            for (Map.Entry<ResourceLocation, Integer> entry : rule.minEnchantments().entrySet()) {
                Enchantment enchantment = ForgeRegistries.ENCHANTMENTS.getValue(entry.getKey());
                if (enchantment == null || enchantments.getOrDefault(enchantment, 0) >= entry.getValue()) continue;
                enchantments.put(enchantment, entry.getValue());
                changed = true;
            }
            if (changed) EnchantmentHelper.setEnchantments(enchantments, blade);
        }
    }

    /**
     * 损耗为负的刀曾被存成耐久上限 0（见 SlashBladeStateMixin），原来的上限没有留下，
     * 按“定义上限 + 锻造次数（最多算 200）”估算补回。
     */
    private static void restoreDurability(ItemStack blade, ISlashBladeState state, Level level) {
        if (state.getMaxDamage() > 0 || state.isEmpty() || !state.getTranslationKey().startsWith("item.")
                || blade.getItem() instanceof IModularItem
                || blade.hasTag() && blade.getTag().getBoolean("Unbreakable")) return;
        SlashBladeDefinition definition = SlashBlade.getSlashBladeDefinitionRegistry(level)
                .get(ItemSlashBlade.parseBladeID(state.getTranslationKey()));
        if (definition == null || definition.getStateDefinition().getMaxDamage() <= 0) return;
        state.setMaxDamage(definition.getStateDefinition().getMaxDamage() + Mth.clamp(state.getRefine(), 0, 200));
        state.setDamage(0);
    }

    @SubscribeEvent
    public static void onUpdate(SlashBladeEvent.UpdateEvent event) {
        if (event.getLevel() == null || event.getLevel().isClientSide() || !(event.getEntity() instanceof Player)) return;
        restoreDurability(event.getBlade(), event.getSlashBladeState(), event.getLevel());
        migrate(event.getBlade(), event.getSlashBladeState(), event.getLevel());
    }
}
