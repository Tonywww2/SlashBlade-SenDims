package com.tonywww.slashblade_sendims.se;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceSwordBridge;
import mods.flammpfeil.slashblade.SlashBlade;
import mods.flammpfeil.slashblade.registry.slashblade.SlashBladeDefinition;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * 汇流系列的剑形光束（断钢剑、真断钢剑、真永夜刃、泰拉刃）。Confluence 1.2.13 没有这四件物品，
 * 这里按它的剑投射物配置格式组装：实体用附魔剑的投射物 confluence:enchanted_sword（直线飞行），
 * 外观用 item 类型，显示对应的原型刀（汇流系列的命名刀），和放出光束的是哪把刀无关。
 */
public final class ConfluenceBladeBeams {
    public static final Beam HOLY_LIGHT = new Beam("holy_light", 1.1F, 24, "confluence:regular_staff_shoot_2", 1.0F, "cf_excalibur");
    public static final Beam TRUE_HOLY_LIGHT = new Beam("true_holy_light", 1.2F, 26, "confluence:regular_staff_shoot_2", 1.5F, "cf_true_excalibur");
    public static final Beam NIGHT_BEAM = new Beam("night_beam", 1.2F, 26, "confluence:regular_staff_shoot_3", 1.5F, "cf_true_nights_edge");
    public static final Beam TERRA_LIGHT = new Beam("terra_light", 1.3F, 28, "confluence:item_terra_blade", 1.5F, "cf_terra_blade");
    /** SA 用的大光束。 */
    public static final Beam HOLY_REND = new Beam("holy_rend", 1.2F, 30, "confluence:regular_staff_shoot_2", 1.8F, "cf_excalibur");
    public static final Beam TRUE_NIGHT_FINISHER = new Beam("true_night_finisher", 1.0F, 36, "confluence:regular_staff_shoot_3", 3.0F, "cf_true_nights_edge");
    public static final Beam TERRA_BEAM = new Beam("terra_beam", 1.3F, 30, "confluence:item_terra_blade", 1.5F, "cf_terra_blade");
    public static final Beam TERRA_BEAM_FINAL = new Beam("terra_beam_final", 1.1F, 36, "confluence:item_terra_blade", 3.0F, "cf_terra_blade");

    private ConfluenceBladeBeams() {
    }

    public static boolean fire(ServerPlayer player, Beam beam, float damage, int hits) {
        ItemStack model = prototype(player, beam);
        if (model.isEmpty()) return false;
        return ConfluenceSwordBridge.fireCustomProjectile(player, beam.key(), beam.json(), model, damage, hits);
    }

    /** 光束显示的原型刀；数据包里没有这把刀的定义时退回手上的刀。 */
    private static ItemStack prototype(ServerPlayer player, Beam beam) {
        SlashBladeDefinition definition = SlashBlade.getSlashBladeDefinitionRegistry(player.level())
                .get(SenDims.prefix(beam.prototype()));
        return definition != null ? definition.getBlade() : player.getMainHandItem();
    }

    /** prototype 是原型刀的命名刀 ID（slashblade_sendims 下的路径）。 */
    public record Beam(String key, float speed, int lifetime, String sound, float scale, String prototype) {
        public String json() {
            return "{\"damageFactor\":1.0,\"baseSpeed\":" + speed + ",\"acceleration\":1.0,\"existTicks\":" + lifetime
                    + ",\"gravity\":0.0,\"cooldown\":0,\"soundEvent\":\"" + sound + "\""
                    + ",\"projType\":\"confluence:enchanted_sword\""
                    + ",\"generation\":{\"type\":\"confluence:forward\",\"offsetY\":0.0,\"inaccuracy\":0.0}"
                    + ",\"appearance\":{\"type\":\"item\",\"scale\":" + scale + "}}";
        }
    }
}
