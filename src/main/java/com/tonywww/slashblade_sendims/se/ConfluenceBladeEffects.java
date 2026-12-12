package com.tonywww.slashblade_sendims.se;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceSwordBridge;
import com.tonywww.slashblade_sendims.registeries.SBSDSpecialEffects;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.event.SlashBladeEvent;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 汇流系列拔刀剑（P9）的 14 个 SE。效果调用 Confluence 原型武器的实现（ConfluenceSwordBridge），
 * 挥刀效果走 DoSlashEvent，命中效果走 HitEvent，只有毁灭刃的增伤用受伤事件。
 * 数值见《汇流系列拔刀剑设计》6.2 节：每次伤害按玩家攻击力 A 折算，冷却单位是刻。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class ConfluenceBladeEffects {
    private static final ResourceLocation BLOOD_BUTCHERED = new ResourceLocation("confluence", "blood_butchered");
    private static final ResourceLocation CONFUSED = new ResourceLocation("confluence_magic_lib", "confused");
    private static final String BLOOD_LAYERS = "sbsd.cf.blood_layers";
    private static final String BLOOD_EXPIRE = "sbsd.cf.blood_expire";
    private static final int BLOOD_DURATION = 180;
    private static final int BLOOD_MAX_LAYERS = 5;

    /** 每名玩家各 SE 的下次可触发时间（服务器刻）。 */
    private static final Map<ServerPlayer, Map<String, Integer>> COOLDOWNS = new WeakHashMap<>();

    private ConfluenceBladeEffects() {
    }

    @SubscribeEvent
    public static void onDoSlash(SlashBladeEvent.DoSlashEvent event) {
        if (!(event.getUser() instanceof ServerPlayer player)) return;
        ISlashBladeState state = event.getSlashBladeState();
        if (state == null || !ConfluenceSwordBridge.isLoaded()) return;
        int level = player.experienceLevel;
        float attack = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);

        // 星坠：上空落星，每颗最多 2 个目标（星怒投射物原值）
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_STARFALL) && ready(player, "starfall", 40)) {
            ConfluenceSwordBridge.fireSwordProjectile(player, "starfury", attack * 1.5F, 0);
        }
        // 魔光：紫色能量斩，最多 2 个目标
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_DEMON_LIGHT) && ready(player, "demon_light", 26)) {
            ConfluenceSwordBridge.fireSwordProjectile(player, "lights_bane", attack * 1.0F, 2);
        }
        // 毒刺：草叶，每片最多 2 个目标（草剑投射物原值）
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_POISON_THORN) && ready(player, "poison_thorn", 10)) {
            ConfluenceSwordBridge.fireSwordProjectile(player, "blade_of_grass", attack * 0.35F, 0);
        }
        // 永夜：永夜刃环斩，环面跟随这一刀的斩击角度
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_NIGHT_EDGE) && ready(player, "night_edge", 18)) {
            ConfluenceSwordBridge.fireNightEdge(player, attack * 1.0F, event.getRoll());
        }
        // 晶光：掷出晶光刃，去回各可命中
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_CRYSTAL_SABER) && ready(player, "crystal_saber", 22)) {
            ConfluenceSwordBridge.throwPhasesaber(player, attack * 1.0F);
        }
        // 圣光：断钢剑剑形光束，最多 2 个目标
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_HOLY_LIGHT) && ready(player, "holy_light", 15)) {
            ConfluenceBladeBeams.fire(player, ConfluenceBladeBeams.HOLY_LIGHT, attack * 1.0F, 2);
        }
        // 真·圣光：更大的光束，贯穿最多 3 个
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_TRUE_HOLY_LIGHT) && ready(player, "true_holy_light", 20)) {
            ConfluenceBladeBeams.fire(player, ConfluenceBladeBeams.TRUE_HOLY_LIGHT, attack * 1.5F, 3);
        }
        // 泰拉之光：泰拉光束，贯穿最多 3 个
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_TERRA_LIGHT) && ready(player, "terra_light", 20)) {
            ConfluenceBladeBeams.fire(player, ConfluenceBladeBeams.TERRA_LIGHT, attack * 1.8F, 3);
        }
    }

    @SubscribeEvent
    public static void onHit(SlashBladeEvent.HitEvent event) {
        if (!(event.getUser() instanceof ServerPlayer player)) return;
        ISlashBladeState state = event.getSlashBladeState();
        LivingEntity target = event.getTarget();
        if (state == null || target == null || !ConfluenceSwordBridge.isLoaded()) return;
        int level = player.experienceLevel;
        float attack = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        DamageSource source = player.damageSources().playerAttack(player);

        // 血屠：叠加血腥屠戮，每层每次 0.26A
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_BLOOD_BUTCHER)) {
            applyBloodButchered(player, target, attack);
        }
        // 毒刺：命中 25% 中毒 7 秒（草剑原值）
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_POISON_THORN)) {
            ConfluenceSwordBridge.callOnDamage("blade_of_grass", player, target, source);
        }
        // 蓝刃：村正斩击，攻击 × 0.5（村正原值）
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_BLUE_BLADE) && ready(player, "blue_blade", 13)) {
            ConfluenceSwordBridge.callOnDamage("muramasa", player, target, source);
        }
        // 蜂群：1–3 只蜜蜂，每只 0.375A；目标迷惑 2 秒
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_BEE_SWARM) && ready(player, "bee_swarm", 20)) {
            ConfluenceSwordBridge.spawnBees(player, target, 1 + player.getRandom().nextInt(3), attack * 0.375F);
            ConfluenceSwordBridge.addEffect(target, CONFUSED, 40, 0, player);
        }
        // 爆炎：50% 点燃 3 秒；爆炸 0.75A，波及附近 2 个（火山原值）
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_ERUPTION) && ready(player, "eruption", 16)) {
            ConfluenceSwordBridge.callOnDamage("volcano", player, target, source);
            ConfluenceSwordBridge.volcanoExplosion(player, target);
        }
        // 永夜光束：真永夜刃光束，贯穿最多 3 个
        if (SEEventHandlers.isSEActive(state, level, SBSDSpecialEffects.CF_NIGHT_BEAM) && ready(player, "night_beam", 20)) {
            ConfluenceBladeBeams.fire(player, ConfluenceBladeBeams.NIGHT_BEAM, attack * 1.5F, 3);
        }
    }

    /** 破敌：目标生命不低于 90% 时，本体斩击伤害 × 2.5（毁灭刃原值）。 */
    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player) return;
        ItemStack blade = player.getMainHandItem();
        if (!(blade.getItem() instanceof ItemSlashBlade)) return;
        ISlashBladeState state = blade.getCapability(ItemSlashBlade.BLADESTATE).orElse(null);
        if (state == null || !SEEventHandlers.isSEActive(state, player.experienceLevel, SBSDSpecialEffects.CF_BREAKER)) return;
        LivingEntity victim = event.getEntity();
        float amount = event.getAmount();
        Float modified = ConfluenceSwordBridge.breakerModifyDamage(source, player, victim, amount);
        if (modified == null) {
            modified = victim.getHealth() >= victim.getMaxHealth() * 0.9F ? amount * 2.5F : amount;
        }
        event.setAmount(modified);
    }

    /**
     * 血腥屠戮按攻击力折算：Confluence 的效果每 35 刻造成「等级 + 4」点伤害，
     * 所以等级取「每层 0.26A × 层数 − 4」，不低于 0。层数 1–5，每次命中加一层并刷新 9 秒。
     */
    private static void applyBloodButchered(ServerPlayer player, LivingEntity target, float attack) {
        CompoundTag data = target.getPersistentData();
        int now = player.server.getTickCount();
        MobEffectInstance current = ConfluenceSwordBridge.getEffect(target, BLOOD_BUTCHERED);
        int layers = current != null && data.getInt(BLOOD_EXPIRE) > now ? data.getInt(BLOOD_LAYERS) : 0;
        layers = Math.min(BLOOD_MAX_LAYERS, layers + 1);
        int amplifier = Math.max(0, Math.round(attack * 0.26F * layers) - 4);
        if (ConfluenceSwordBridge.addEffect(target, BLOOD_BUTCHERED, BLOOD_DURATION, amplifier, player)) {
            data.putInt(BLOOD_LAYERS, layers);
            data.putInt(BLOOD_EXPIRE, now + BLOOD_DURATION);
        }
    }

    /** 冷却到了就记下一次的时间并返回 true。 */
    private static boolean ready(ServerPlayer player, String key, int cooldownTicks) {
        int now = player.server.getTickCount();
        Map<String, Integer> cooldowns = COOLDOWNS.computeIfAbsent(player, ignored -> new HashMap<>());
        Integer next = cooldowns.get(key);
        if (next != null && next > now) return false;
        cooldowns.put(key, now + cooldownTicks);
        return true;
    }
}
