package com.tonywww.slashblade_sendims.client.performance;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.client.flywheel.snapshot.ShadowCasters;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.IdentityHashMap;

import static org.lwjgl.opengl.GL33C.*;

/** One owner per Emberlens shadow renderer. Only ordinary world BERs participate. */
public final class StaticShadowCache implements AutoCloseable {
    private static final int LIMIT = 4096;
    private static final long BUDGET = 1_000_000L;
    private static StaticShadowCache collecting;
    private static StaticShadowCache current;

    private static final class Caster {
        final BlockEntity owner;
        final Object[] slots;
        BlockState state;
        BlockEntityRenderer<?> renderer;
        boolean far, cached, dirty;
        int seen;
        Caster(BlockEntity owner, BlockEntityRenderer<?> renderer) {
            this.owner = owner;
            slots = ShadowCasters.trackedSlots(renderer);
        }
    }

    private final IdentityHashMap<BlockEntity, Caster> tracked = new IdentityHashMap<>();
    private final ArrayList<Caster> deferred = new ArrayList<>();
    private final ShadowLayer layer = new ShadowLayer();
    private final Matrix4f anchor = new Matrix4f(), projection = new Matrix4f();
    private final Matrix3f normal = new Matrix3f();
    private final Vector3d origin = new Vector3d();
    private final PoseStack replay = new PoseStack();
    private ClientLevel level;
    private MultiBufferSource.BufferSource buffers;
    private PoseStack passPose;
    private int distance, width, resolution, height, frame, members, observed, seenCached, resets;
    private long epoch, window, cooldown;
    private boolean anchored, failed, ready, applied;
    private int detail;
    private long hits, captures, bypasses;
    private int reused;

    public static void dirty(BlockEntity entity) {
        var cache = current;
        if (cache != null && Minecraft.getInstance().isSameThread()) {
            Caster caster = cache.tracked.get(entity);
            if (caster != null) caster.dirty = true;
        }
    }

    public static void reset() {
        if (current != null) current.close();
    }

    // Called by the dispatcher after the real shadow culler, Flywheel filters and shouldRender.
    // No shadow list is inferred from main-camera visibility.
    public static boolean defer(BlockEntityRenderer<?> renderer, BlockEntity be, PoseStack pose) {
        var cache = collecting;
        // Iris replaces BufferSource with a per-entity lambda. The actual level pose survives
        // the wrapper and excludes inventory previews and off-screen rendering.
        return cache != null && pose == cache.passPose && be.getLevel() == cache.level && !be.isRemoved()
                && ShadowCasters.eligible(be, renderer) && cache.observe(be, renderer);
    }

    private boolean observe(BlockEntity be, BlockEntityRenderer<?> renderer) {
        Caster caster = tracked.get(be);
        if (caster == null) {
            if (tracked.size() >= LIMIT) return false;
            tracked.put(be, caster = new Caster(be, renderer));
        }
        if (caster.seen == frame) return false;
        boolean far = DistantShadow.use(be);
        boolean stable = ShadowCasters.unchanged(be, caster.slots)
                && caster.seen == frame - 1 && caster.renderer == renderer && !caster.dirty
                && caster.state == be.getBlockState() && caster.far == far;
        caster.seen = frame;
        caster.state = be.getBlockState();
        caster.far = far;
        caster.renderer = renderer;
        caster.dirty = false;
        if (!stable) return false;
        observed++;
        if (!anchored) return false;
        if (caster.cached) seenCached++;
        deferred.add(caster);
        return true;
    }

    /** Called before PER_FRAME uniforms are captured. Shift the camera origin, never the shadow texels. */
    public void prepare(PoseStack view, Vector3d camera, int mapSize, int range, boolean supported) {
        if (current != null && current != this) current.close();
        var mc = Minecraft.getInstance();
        ready = applied = false;
        if (!supported || !ClientPerformanceOptions.staticShadowCache || mc.level == null
                || mapSize < 256 || mapSize > 2048 || range <= 0 || !camera.isFinite()) {
            if (current == this) close();
            return;
        }
        current = this;
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        long generation = RenderResourceEpoch.current();
        if (epoch != generation || level != mc.level || resolution != mapSize || distance != range
                || width != w || height != h || detail != ClientPerformanceOptions.fullShadowRadius) {
            clear();
            level = mc.level;
            width = w;
            height = h;
            resolution = mapSize;
            distance = range;
            epoch = generation;
            detail = ClientPerformanceOptions.fullShadowRadius;
        }
        long now = System.nanoTime();
        if (failed || now < cooldown) return;
        ready = true;
        if (observed < ClientPerformanceOptions.staticShadowMinCasters) {
            if (anchored) invalidate();
            anchored = false;
            if (observed == 0 && (frame & 63) == 0) layer.close();
            return;
        }
        Matrix4f matrix = view.last().pose();
        if (!matrix.isFinite()) { ready = false; return; }
        double radius = ClientPerformanceOptions.staticShadowTravel;
        if (!anchored || origin.distanceSquared(camera) > radius * radius || sunMoved(matrix)) {
            if (anchored && tooFrequent(now)) { ready = false; return; }
            invalidate();
            anchor.set(matrix);
            normal.set(view.last().normal());
            origin.set(camera);
            anchored = true;
        }
        setAnchor(view, camera);
    }

    private boolean sunMoved(Matrix4f m) {
        // The squared Frobenius difference of rotations is 8 sin^2(angle / 2).
        double limit = Math.sin(Math.toRadians(ClientPerformanceOptions.staticShadowSunStep * 0.01) * 0.5);
        double d = 0;
        for (int c = 0; c < 3; c++) for (int r = 0; r < 3; r++) {
            double delta = m.get(c, r) - anchor.get(c, r);
            d += delta * delta;
        }
        return d > 8 * limit * limit;
    }

    public void apply(PoseStack view, Vector3d camera) {
        if (ready) {
            applied = true;
            if (anchored) setAnchor(view, camera);
        }
    }

    private void setAnchor(PoseStack view, Vector3d camera) {
        view.last().pose().set(anchor).translate((float)(camera.x - origin.x),
                (float)(camera.y - origin.y), (float)(camera.z - origin.z));
        view.last().normal().set(normal);
    }

    private boolean tooFrequent(long now) {
        if (now - window > 1_000_000_000L) { window = now; resets = 0; }
        if (++resets <= 4) return false;
        invalidate();
        anchored = false;
        cooldown = now + 1_000_000_000L;
        bypasses++;
        return true;
    }

    public boolean start(MultiBufferSource.BufferSource source, PoseStack pose, Matrix4f projectionNow) {
        if (!ready || !applied || current != this || collecting != null || projectionNow == null) return false;
        ready = false;
        if (!projection.equals(projectionNow)) {
            projection.set(projectionNow);
            invalidate();
        }
        observed = seenCached = 0;
        deferred.clear();
        frame++;
        buffers = source;
        passPose = pose;
        reused = 0;
        collecting = this;
        return true;
    }

    public void finish(PoseStack view, double x, double y, double z, float partial,
                       int fbo, int color, int depth) {
        collecting = null;
        if ((frame & 31) == 0) tracked.values().removeIf(c -> c.seen != frame);
        if (members != seenCached || !layer.matches(fbo, resolution, color, depth)) {
            if (members != 0 && tooFrequent(System.nanoTime())) {
                drawRemaining(view, x, y, z, partial);
                return;
            }
            invalidate();
        }
        if (deferred.isEmpty()) return;
        if (deferred.size() < ClientPerformanceOptions.staticShadowMinCasters
                || glIsEnabled(GL_SCISSOR_TEST) || glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING) != 0) {
            invalidate();
            drawRemaining(view, x, y, z, partial);
            return;
        }

        if (!layer.matches(fbo, resolution, color, depth)) {
            try {
                layer.allocate(fbo, resolution, color, depth);
            } catch (RuntimeException | LinkageError error) {
                fail(error);
                drawRemaining(view, x, y, z, partial);
                return;
            }
        }
        reused = members;
        if (members < deferred.size()) {
            // Empty the regular queue before substituting the target contents. Never cache mobs,
            // dynamic BERs or the separate Flywheel draw. Bound new caster submissions per update.
            buffers.endBatch();
            layer.extend(() -> {
                long started = System.nanoTime();
                int added = 0;
                for (Caster caster : deferred) {
                    if (caster.cached) continue;
                    renderOne(caster, view, x, y, z, partial);
                    caster.cached = true;
                    members++;
                    if (++added >= 64 || System.nanoTime() - started >= BUDGET) break;
                }
                buffers.endBatch();
            });
            captures++;
        }
        if (reused != 0) hits++;
        layer.composite();
        if (members != deferred.size()) drawRemaining(view, x, y, z, partial);
    }

    private void drawRemaining(PoseStack view, double x, double y, double z, float partial) {
        for (Caster caster : deferred) {
            if (!caster.cached) renderOne(caster, view, x, y, z, partial);
        }
    }

    private void renderOne(Caster caster, PoseStack view, double x, double y, double z, float partial) {
        var pos = caster.owner.getBlockPos();
        replay.last().pose().set(view.last().pose());
        replay.last().normal().set(view.last().normal());
        replay.translate(pos.getX() - x, pos.getY() - y, pos.getZ() - z);
        Minecraft.getInstance().getBlockEntityRenderDispatcher().render(caster.owner, partial, replay, buffers);
    }

    private void fail(Throwable error) {
        failed = true;
        invalidate();
        layer.close();
        LogUtils.getLogger().warn("Static shadows unavailable for this target, keeping normal block entity shadows", error);
    }

    public void end() {
        if (collecting == this) collecting = null;
        deferred.clear();
        buffers = null;
        passPose = null;
    }

    private void invalidate() {
        layer.invalidate();
        if (members != 0) {
            for (Caster caster : tracked.values()) caster.cached = false;
        }
        members = 0;
    }

    public String diagnostics() {
        if (current != this) return null;
        return "[SenDims] Static shadows " + (failed ? "fallback" : anchored ? "anchored" : "live")
                + " | stable " + observed + " | cached " + members + " | reused " + reused
                + " | hits " + hits + " | rebuild batches " + captures + " | cooldowns " + bypasses;
    }

    private void clear() {
        end();
        layer.close();
        tracked.clear();
        ready = anchored = failed = false;
        members = observed = resets = reused = 0;
        window = cooldown = 0;
        level = null;
    }

    @Override public void close() {
        clear();
        if (current == this) current = null;
    }
}
