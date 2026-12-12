package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.SBSDValues;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.events.SprintDodgeSuccessEvent;
import com.tonywww.slashblade_sendims.registeries.SBSDAttributes;
import mods.flammpfeil.slashblade.ability.Untouchable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.tracen.umapyoi.api.UmapyoiAPI;
import net.tracen.umapyoi.utils.UmaSoulUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Untouchable.class)
public class UntouchableMixin {

    @Inject(method = "doUntouchable(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"), remap = false)
    private void injectDoUntouchable(LivingEntity self, Entity other, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) {
            if (self instanceof ServerPlayer serverPlayer) {
                if (other == null || other == self) return;

                ItemStack soul = UmapyoiAPI.getUmaSoul(serverPlayer);
                if (soul == null || soul.isEmpty()) return;

                CompoundTag persistentData = serverPlayer.getPersistentData();
                if (persistentData.contains(SBSDValues.SPRINT_SUCCESSED_PATH) &&
                        persistentData.getBoolean(SBSDValues.SPRINT_SUCCESSED_PATH)) return;

                double gain = SBSDValues.SPRINT_SUCCESS_AP
                        + UmaSoulUtils.getMaxActionPoint(soul) * SBSDValues.SPRINT_SUCCESS_AP_PERC;
                AttributeInstance attributeInstance = serverPlayer.getAttribute(SBSDAttributes.AP_GAIN_PERCENTAGE.get());
                if (attributeInstance != null) gain *= attributeInstance.getValue();
                int apBefore = UmaSoulUtils.getActionPoint(soul);
                UmaSoulUtils.addActionPoint(soul, (int) gain);
                int apGained = Math.max(0, UmaSoulUtils.getActionPoint(soul) - apBefore);
                persistentData.putBoolean(SBSDValues.SPRINT_SUCCESSED_PATH, true);
                double scale = SBSDAttributes.getAttributeValue(serverPlayer, SBSDAttributes.SPRINT_CD_RETURN.get());
                int sprintCooldownAfter = (int) (persistentData.getInt(SBSDValues.SPRINT_CD_PATH) * scale);
                persistentData.putInt(SBSDValues.SPRINT_CD_PATH, sprintCooldownAfter);

                SBSDValues.doSprintSuccessIndicators(serverPlayer, 4);
                SenDims.serverScheduler.schedule(1, () -> SBSDValues.doSprintSuccessIndicators(serverPlayer, 4));
                SenDims.serverScheduler.schedule(2, () -> SBSDValues.doSprintSuccessIndicators(serverPlayer, 2));
                SenDims.serverScheduler.schedule(4, () -> SBSDValues.doSprintSuccessIndicators(serverPlayer, 1));

                // 奖励都结算完再通知其他模组（如 DLC3 的闪避成功效果）
                MinecraftForge.EVENT_BUS.post(new SprintDodgeSuccessEvent(serverPlayer, other, apGained, sprintCooldownAfter));
            }
        }
    }


}
