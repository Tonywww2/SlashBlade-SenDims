package com.tonywww.slashblade_sendims.client.guide;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * 世界方块锚点：block:&lt;方块 id 或 #标签&gt;[|…][@半径]，例如 block:tetra:basic_workbench|tetra:forged_workbench@8（半径默认 6、最大 8）。
 * 每 10 tick 在玩家附近找最近的一个；每帧把它的外形包围盒的 8 个角投影到屏幕，取外接矩形当作锚点，
 * 在 HUD 上用同样的括角线框圈住。不在世界里画任何东西，和光影没有关系。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class GuideWorldAnchor {
    private GuideWorldAnchor() {
    }

    private static final int SEARCH_EVERY = 10, DEFAULT_RADIUS = 6, MAX_RADIUS = 8;

    private static final Matrix4f VIEW = new Matrix4f(), PROJ = new Matrix4f();
    private static final Vector4f V = new Vector4f();
    private static double camX, camY, camZ;
    private static boolean captured;

    private static String spec;
    private static Predicate<BlockState> match;
    private static int radius;
    private static BlockPos found;
    private static int searchTimer;
    private static ResourceLocation lastDim;

    static void reset() {
        captured = false;
        spec = null;
        match = null;
        found = null;
        searchTimer = 0;
        lastDim = null;
    }

    private static boolean wanted() {
        GuideDefinition.Step s = GuideRuntime.step();
        return s != null && s.anchor.startsWith("block:");
    }

    /** 记下这一帧的相机矩阵（AFTER_LEVEL 不在光影的阴影阶段触发）。 */
    @SubscribeEvent
    public static void stage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        if (!GuideRuntime.active() || !wanted()) {
            captured = false;
            return;
        }
        VIEW.set(event.getPoseStack().last().pose());
        PROJ.set(event.getProjectionMatrix());
        Vec3 cam = event.getCamera().getPosition();
        camX = cam.x;
        camY = cam.y;
        camZ = cam.z;
        captured = true;
    }

    /** 每 tick 由 GuideRuntime 调用：锚点变了就重新解析，每 10 tick 找一次最近的方块。 */
    static void tick() {
        GuideDefinition.Step s = GuideRuntime.step();
        if (s == null || !s.anchor.startsWith("block:")) {
            found = null;
            spec = null;
            return;
        }
        Level level = Minecraft.getInstance().level;
        ResourceLocation dim = level == null ? null : level.dimension().location();
        if (dim != null && !dim.equals(lastDim)) {
            lastDim = dim;
            found = null;
            searchTimer = 0;
        }
        if (!s.anchor.equals(spec)) {
            spec = s.anchor;
            parse(spec.substring(6));
            searchTimer = 0;
            found = null;
        }
        if (--searchTimer > 0) return;
        searchTimer = SEARCH_EVERY;
        found = search();
    }

    private static void parse(String body) {
        radius = DEFAULT_RADIUS;
        int at = body.lastIndexOf('@');
        if (at > 0) {
            try {
                radius = Math.max(1, Math.min(MAX_RADIUS, Integer.parseInt(body.substring(at + 1).trim())));
            } catch (NumberFormatException ignored) {
            }
            body = body.substring(0, at);
        }
        List<Predicate<BlockState>> parts = new ArrayList<>();
        for (String p : body.split("\\|")) {
            String t = p.trim();
            if (t.startsWith("#")) {
                TagKey<Block> tag = TagKey.create(Registries.BLOCK, new ResourceLocation(t.substring(1)));
                parts.add(st -> st.is(tag));
            } else if (!t.isEmpty()) {
                Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(t));
                if (block != null) parts.add(st -> st.is(block));
            }
        }
        match = st -> {
            for (Predicate<BlockState> p : parts) if (p.test(st)) return true;
            return false;
        };
    }

    private static BlockPos search() {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null || mc.player == null || match == null) return null;
        BlockPos center = mc.player.blockPosition();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    p.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    double d = dx * dx + dy * dy + dz * dz;
                    if (d >= bestD || !match.test(level.getBlockState(p))) continue;
                    bestD = d;
                    best = p.immutable();
                }
            }
        }
        return best;
    }

    /** 投影到屏幕（GUI 坐标）。方块在身后、太远或完全出屏时返回 false。 */
    static boolean resolve(GuideRect out) {
        Minecraft mc = Minecraft.getInstance();
        if (!captured || found == null || mc.level == null) return false;
        BlockState state = mc.level.getBlockState(found);
        VoxelShape shape = state.getShape(mc.level, found);
        AABB box = shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
        float gw = mc.getWindow().getGuiScaledWidth(), gh = mc.getWindow().getGuiScaledHeight();
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            double x = found.getX() + ((i & 1) == 0 ? box.minX : box.maxX) - camX;
            double y = found.getY() + ((i & 2) == 0 ? box.minY : box.maxY) - camY;
            double z = found.getZ() + ((i & 4) == 0 ? box.minZ : box.maxZ) - camZ;
            V.set((float) x, (float) y, (float) z, 1f);
            VIEW.transform(V);
            PROJ.transform(V);
            if (V.w <= 0.05f) return false;
            float sx = (V.x / V.w * 0.5f + 0.5f) * gw, sy = (0.5f - V.y / V.w * 0.5f) * gh;
            minX = Math.min(minX, sx);
            maxX = Math.max(maxX, sx);
            minY = Math.min(minY, sy);
            maxY = Math.max(maxY, sy);
        }
        if (maxX < 0 || maxY < 0 || minX > gw || minY > gh) return false;
        minX = Math.max(2, minX);
        minY = Math.max(2, minY);
        maxX = Math.min(gw - 2, maxX);
        maxY = Math.min(gh - 2, maxY);
        out.set(minX, minY, maxX - minX, maxY - minY);
        return true;
    }
}
