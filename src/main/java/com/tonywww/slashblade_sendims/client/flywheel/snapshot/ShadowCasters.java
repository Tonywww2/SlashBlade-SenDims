package com.tonywww.slashblade_sendims.client.flywheel.snapshot;

import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.performance.DistantShadow;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.IdentityHashMap;
import java.util.Map;

/** A deliberately narrower subset of the visual rules. A stable visible mesh alone does not imply a stable shadow. */
public final class ShadowCasters {
    private static final Map<BlockEntityType<?>, SnapshotRules.Rule> RULES = new IdentityHashMap<>();

    static {
        SnapshotRules.forEach((key, rule) -> {
            var id = ResourceLocation.tryParse(key);
            if (id == null) return;
            boolean fixed = rule.mode() == SnapshotRules.Mode.FIXED
                    && (key.endsWith("bed") || key.endsWith("statue") || key.equals("minecraft:decorated_pot"));
            boolean port = rule.mode() == SnapshotRules.Mode.PORT && key.startsWith("pipez:");
            if (!fixed && !port && !key.equals("minecraft:skull") && !key.equals("umapyoi:three_goddess")) return;
            BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(id).ifPresent(type -> RULES.put(type, rule));
        });
    }

    private ShadowCasters() {}

    public static Object[] trackedSlots(BlockEntityRenderer<?> renderer) {
        return renderer.getClass().getName().equals("appeng.client.render.tesr.InscriberTESR")
                ? new Object[4] : null;
    }

    public static boolean unchanged(BlockEntity be, Object[] slots) {
        return slots == null || Press.unchanged(be, slots);
    }

    // Resolve the optional class only for the AE2 renderer. Its own Flywheel path always wins.
    private static final class Press {
        static boolean unchanged(BlockEntity be, Object[] slots) {
            var inv = ((appeng.blockentity.misc.InscriberBlockEntity) be).getInternalInventory();
            boolean same = true;
            for (int i = 0; i < slots.length; i++) {
                var item = inv.getStackInSlot(i).getItem();
                same &= slots[i] == item;
                slots[i] = item;
            }
            return same;
        }

        static boolean idle(BlockEntity be) {
            if (!(be instanceof appeng.blockentity.misc.InscriberBlockEntity press)
                    || press.isSmash() || press.isRepeatSmash()) return false;
            var inv = press.getInternalInventory();
            for (int slot = 0; slot < 4; slot++) {
                var item = inv.getStackInSlot(slot);
                if (!item.isEmpty() && (item.hasTag() || !DistantShadow.isPlate(item))) return false;
            }
            return true;
        }
    }

    public static boolean eligible(BlockEntity be, BlockEntityRenderer<?> renderer) {
        if (renderer.getClass() == ChestRenderer.class && be instanceof LidBlockEntity lid) {
            // A double lid is driven by both neighbors. Leave that case with the renderer.
            var state = be.getBlockState();
            return (be.getType() == BlockEntityType.CHEST || be.getType() == BlockEntityType.TRAPPED_CHEST)
                    && state.hasProperty(ChestBlock.TYPE) && state.getValue(ChestBlock.TYPE) == ChestType.SINGLE
                    && lid.getOpenNess(0) == 0 && lid.getOpenNess(1) == 0 && !SdbfVisuals.draws(be);
        }
        if (renderer.getClass().getName().equals("appeng.client.render.tesr.InscriberTESR")) {
            return !SdbfVisuals.draws(be) && Press.idle(be);
        }
        var rule = RULES.get(be.getType());
        if (rule == null || !rule.renderer().equals(renderer.getClass().getName()) || !rule.idle(be)) return false;
        var visual = SnapshotVisuals.LIVE.get(be);
        if (visual != null && visual.submitted()) return false;
        if (rule.mode() == SnapshotRules.Mode.HEAD) {
            // Animated jaws and skins resolved asynchronously must not be captured.
            var block = be.getBlockState().getBlock();
            return block == Blocks.SKELETON_SKULL || block == Blocks.SKELETON_WALL_SKULL
                    || block == Blocks.WITHER_SKELETON_SKULL || block == Blocks.WITHER_SKELETON_WALL_SKULL
                    || block == Blocks.CREEPER_HEAD || block == Blocks.CREEPER_WALL_HEAD
                    || block == Blocks.ZOMBIE_HEAD || block == Blocks.ZOMBIE_WALL_HEAD;
        }
        return true;
    }
}
