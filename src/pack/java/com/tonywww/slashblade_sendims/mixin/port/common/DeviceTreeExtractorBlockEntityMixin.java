package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import cofh.lib.common.block.BlockIngredient;
import cofh.thermal.core.common.block.entity.device.DeviceTreeExtractorBlockEntity;
import cofh.thermal.core.util.managers.device.TreeExtractorManager;
import cofh.thermal.core.util.recipes.device.TreeExtractorMapping;
import it.unimi.dsi.fastutil.longs.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;
import java.util.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import cofh.thermal.lib.common.block.entity.DeviceBlockEntity;
import cofh.thermal.core.common.block.entity.device.DeviceTreeExtractorBlockEntity.TreeInfo;

@Pseudo
@Mixin(targets = {"cofh.thermal.core.common.block.entity.device.DeviceTreeExtractorBlockEntity"}, remap = false, priority = 1000)
public abstract class DeviceTreeExtractorBlockEntityMixin extends DeviceBlockEntity {
    protected DeviceTreeExtractorBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Shadow protected boolean cached;
    @Shadow protected BlockPos[] logs;
    @Shadow protected BlockPos[] leaves;
    @Shadow protected TreeExtractorMapping recipe;
    @Shadow protected static int timeConstant;
    @Shadow @Final protected static Vec3i[] TRUNK_SEARCH;
    @Shadow protected abstract boolean isTreeExtractor(BlockState state);
    @Shadow protected abstract boolean isValid();
    @Shadow protected abstract Direction[] getSearchOrder();
    @Shadow protected static int distManhattan(long pos, int x, int y, int z) { throw new AssertionError(); }

    @Redirect(method = "tickServer", at = @At(value = "INVOKE", target = "Lcofh/thermal/core/common/block/entity/device/DeviceTreeExtractorBlockEntity;updateValidity()V"))
    private void sdbf$checkProduction(DeviceTreeExtractorBlockEntity extractor) {
        sdbf$forceUpdateValidity();
    }

    @Unique private long sdbf$lastCheck;
    @Unique private long sdbf$retryAfter;
    @Unique private boolean sdbf$pending;
    @Unique private boolean sdbf$force;
    @Unique private boolean sdbf$unloaded;

    @Unique private BlockState sdbf$readState(BlockPos pos) {
        if (f_58857_.m_151570_(pos)) return Blocks.f_50016_.m_49966_();
        if (!f_58857_.m_46805_(pos)) {
            sdbf$unloaded = true;
            return null;
        }
        return f_58857_.m_8055_(pos);
    }

    @Unique private void sdbf$clearTree() {
        logs = new BlockPos[0];
        leaves = new BlockPos[0];
        recipe = null;
        renderFluid = FluidStack.EMPTY;
    }

    @Unique private void sdbf$deferUnloaded() {
        sdbf$clearTree();
        sdbf$pending = true;
        sdbf$retryAfter = f_58857_.m_46467_() + 20;
    }

    @Overwrite
    protected void updateValidity() {
        if (f_58857_ == null || f_58857_.f_46443_) return;
        long now = f_58857_.m_46467_();
        if (!sdbf$force && cached && (now == sdbf$lastCheck || now < sdbf$retryAfter)) {
            sdbf$pending = true;
            return;
        }
        sdbf$lastCheck = now;
        sdbf$retryAfter = now;
        sdbf$pending = false;
        sdbf$unloaded = false;
        cached = true;
        if (!f_58857_.m_46832_(f_58858_.m_7918_(-1, -1, -1), f_58858_.m_7918_(1, 1, 1))) { sdbf$deferUnloaded(); return; }
        if (isValid()) {
            BlockIngredient leaf = recipe.getLeaves(), trunk = recipe.getTrunk();
            boolean valid = true;
            for (BlockPos pos : leaves) {
                BlockState state = sdbf$readState(pos);
                if (state == null || !leaf.test(state)) { valid = false; break; }
            }
            if (valid) for (BlockPos pos : logs) {
                BlockState state = sdbf$readState(pos);
                if (state == null || !trunk.test(state)) { valid = false; break; }
            }
            if (valid) return;
            if (sdbf$unloaded) { sdbf$deferUnloaded(); return; }
        }
        for (Direction dir : getSearchOrder()) {
            TreeInfo info = detectTree(f_58858_.m_121945_(dir));
            if (sdbf$unloaded) { sdbf$deferUnloaded(); return; }
            if (info != null) {
                leaves = info.leaves();
                logs = info.logs();
                recipe = info.recipe();
                renderFluid = recipe.getFluid();
                return;
            }
        }
        sdbf$clearTree();
    }

    @Overwrite
    protected void updateActiveState() {
        if (!cached || sdbf$pending && f_58857_ != null && f_58857_.m_46467_() != sdbf$lastCheck && f_58857_.m_46467_() >= sdbf$retryAfter) updateValidity();
        // The builder changes this super-call to DeviceBlockEntity.updateActiveState.
        super.updateActiveState();
    }

    @Unique private void sdbf$forceUpdateValidity() {
        sdbf$force = true;
        try { updateValidity(); } finally { sdbf$force = false; }
    }

    @Overwrite
    protected int getTimeConstant() {
        if (f_58857_ == null || !isValid()) return timeConstant;
        int count = 2;
        BlockPos base = logs[0];
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockState state = sdbf$readState(base.m_121945_(direction));
            if (state == null) { sdbf$deferUnloaded(); return timeConstant; }
            if (isTreeExtractor(state)) ++count;
        }
        return count * timeConstant / 2;
    }

    @Overwrite
    protected TreeInfo detectTree(BlockPos basePos) {
        BlockState base = sdbf$readState(basePos);
        if (base == null) return null;
        List<TreeExtractorMapping> matching = new ArrayList<>();
        Iterator<TreeExtractorMapping> iterator = TreeExtractorManager.instance().getRecipes().iterator();
        while (iterator.hasNext()) {
            TreeExtractorMapping entry = iterator.next();
            if (!entry.getTrunk().test(base)) continue;
            Block sapling = entry.getSapling();
            if (sapling == null || sapling.m_49966_().m_60710_(f_58857_, basePos)) matching.add(entry);
        }
        if (matching.isEmpty()) return null;
        TreeExtractorMapping[] candidates = matching.toArray(new TreeExtractorMapping[0]);
        TreeInfo result = detectTreeDirection(candidates, basePos, Direction.UP);
        return result == null && !sdbf$unloaded ? detectTreeDirection(candidates, basePos, Direction.DOWN) : result;
    }

    @Overwrite
    protected TreeInfo detectTreeDirection(TreeExtractorMapping[] input, BlockPos base, Direction growth) {
        int min = f_58857_.m_141937_(), max = f_58857_.m_151558_();
        List<BlockPos> trunks = new ArrayList<>();
        trunks.add(base.m_7949_());
        BlockPos.MutableBlockPos cursor = base.m_122032_();
        TreeExtractorMapping[] candidates = java.util.Arrays.copyOf(input, input.length);
        TreeExtractorMapping[] scratch = new TreeExtractorMapping[input.length];
        int count = candidates.length;
        scan: while (cursor.m_123342_() < max && cursor.m_123342_() > min) {
            cursor.m_122173_(growth);
            // These offsets are cumulative in Thermal. Preserve their exact order.
            for (Vec3i offset : TRUNK_SEARCH) {
                cursor.m_122193_(offset);
                BlockState state = sdbf$readState(cursor);
                if (state == null) return null;
                int matches = 0;
                for (int i = 0; i < count; ++i) if (candidates[i].getTrunk().test(state)) scratch[matches++] = candidates[i];
                if (matches > 0) {
                    trunks.add(cursor.m_7949_());
                    TreeExtractorMapping[] swap = candidates; candidates = scratch; scratch = swap;
                    count = matches;
                    continue scan;
                }
            }
            break;
        }
        int accepted = 0;
        for (int i = 0; i < count; ++i) if (trunks.size() >= candidates[i].getMinHeight()) candidates[accepted++] = candidates[i];
        count = accepted;
        if (count == 0) return null;

        // Match Reference2ReferenceArrayMap's identity de-duplication and insertion order.
        int unique = 0;
        for (int i = 0; i < count; ++i) {
            TreeExtractorMapping entry = candidates[i];
            boolean duplicate = false;
            for (int j = 0; j < unique; ++j) if (candidates[j] == entry) { duplicate = true; break; }
            if (!duplicate) candidates[unique++] = entry;
        }
        count = unique;
        LongArrayList[] leafLists = new LongArrayList[count];
        // A radius-six Manhattan ball has 377 positions, including the starting trunk.
        for (int i = 0; i < count; ++i) leafLists[i] = new LongArrayList(Math.min(candidates[i].getMaxLeaves(), 376));
        cursor = trunks.get(trunks.size() - 1).m_122032_();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        queue.enqueue(cursor.m_121878_());
        LongOpenHashSet visited = new LongOpenHashSet(128);
        visited.add(queue.firstLong());
        int x = cursor.m_123341_(), y = cursor.m_123342_(), z = cursor.m_123343_();
        Direction[] directions = Direction.values();
        while (!queue.isEmpty()) {
            long pos = queue.dequeueLong();
            for (Direction dir : directions) {
                long adj = BlockPos.m_121915_(pos, dir);
                if (distManhattan(adj, x, y, z) > 6 || !visited.add(adj)) continue;
                BlockState state = sdbf$readState(cursor.m_122188_(adj));
                if (state == null) return null;
                boolean valid = false;
                for (int i = 0; i < count; ++i) {
                    TreeExtractorMapping entry = candidates[i];
                    if (entry.getLeaves().test(state)) {
                        LongArrayList blocks = leafLists[i];
                        blocks.add(adj);
                        valid = true;
                        if (blocks.size() >= entry.getMaxLeaves()) return new TreeInfo(entry, trunks, blocks);
                    } else if (entry.getTrunk().test(state)) valid = true;
                }
                if (valid) queue.enqueue(adj);
            }
        }
        int best = -1;
        for (int i = 0; i < count; ++i) if (leafLists[i].size() >= candidates[i].getMinLeaves() && (best < 0 || leafLists[i].size() > leafLists[best].size())) best = i;
        return best < 0 ? null : new TreeInfo(candidates[best], trunks, leafLists[best]);
    }
}
