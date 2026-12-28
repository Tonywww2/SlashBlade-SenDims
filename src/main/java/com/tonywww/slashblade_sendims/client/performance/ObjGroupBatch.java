package com.tonywww.slashblade_sendims.client.performance;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tonywww.slashblade_sendims.client.compat.ShaderPackState;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.RandomAccess;
import mods.flammpfeil.slashblade.client.renderer.model.obj.Face;
import mods.flammpfeil.slashblade.client.renderer.model.obj.GroupObject;
import mods.flammpfeil.slashblade.client.renderer.model.obj.TextureCoordinate;
import mods.flammpfeil.slashblade.client.renderer.model.obj.Vertex;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Replays complete triangles only. Never stores a consumer, model, item, native address or GL object. */
public final class ObjGroupBatch {
    public interface Sink {
        ByteBuffer sdbf$buffer();
        int sdbf$offset();
        VertexFormat sdbf$triangleFormat();
    }

    public interface Wrapped {
        VertexConsumer sdbf$delegate();
    }

    private static final int BUDGET = 16 * 1024 * 1024;
    private static final int COMPONENTS = 8;
    // Several frames can share a single tick's camera pose. Don't copy a full model for that tick.
    private static final long MIN_STABLE_NANOS = 75_000_000L;
    private static final ObjectLinkedOpenHashSet<Slot> RESIDENT = new ObjectLinkedOpenHashSet<>();
    private static long epoch;
    private static int usedBytes;
    private static boolean drawing;
    // Keep independent signatures for e.g. world, shadow and inventory draws of the same group.
    // Four stands can use eight different transforms for one group, plus the player's own blade.
    private final Slot[] slots = new Slot[16];
    private int next;

    private static final class Iris {
        static final VertexFormat ENTITY = entityFormat();

        private static VertexFormat entityFormat() {
            try {
                Class<?> formats = Class.forName("net.irisshaders.iris.vertices.IrisVertexFormats");
                return (VertexFormat) formats.getField("ENTITY").get(null);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
                return null;
            }
        }
    }

    private static VertexConsumer unwrap(VertexConsumer consumer) {
        return consumer instanceof Wrapped wrapped ? wrapped.sdbf$delegate() : consumer;
    }

    public static boolean eligible(GroupObject group, VertexConsumer consumer) {
        if (ShaderPackState.VULKAN || !RenderSystem.isOnRenderThread() || drawing || group.getClass() != GroupObject.class
                || Face.alphaOverride != Face.alphaNoOverride || !(group.faces instanceof RandomAccess)
                || group.faces.size() < 24 || group.faces.size() > 8192) return false;
        if (ClientPerformanceOptions.diagnostics) RenderOptimizationCounters.objGroupCalls++;
        VertexConsumer raw = unwrap(consumer);
        return raw != null && raw.getClass() == BufferBuilder.class && raw instanceof Sink;
    }

    private static void release(Slot slot) {
        if (slot.bytes == null) return;
        RESIDENT.remove(slot);
        usedBytes -= slot.size();
        slot.recorded = false;
        slot.bytes = null;
        slot.tail = null;
        slot.source = null;
    }

    private static final class Slot {
        final Matrix4f pose = new Matrix4f();
        final Matrix3f normal = new Matrix3f();
        final Vector4f uv = new Vector4f();
        int color, light, count, repeats;
        long firstSeen;
        boolean recent, recorded, rejected;
        VertexFormat format;
        ByteBuffer bytes, tail;
        float[] source;

        int size() {
            return bytes.capacity() + source.length * Float.BYTES;
        }

        boolean matches(PoseStack.Pose current, VertexFormat layout, int n, int lighting, int argb) {
            return format == layout && count == n && color == argb && light == lighting
                    && pose.equals(current.pose()) && normal.equals(current.normal()) && uv.equals(Face.uvOperator);
        }

        void remember(PoseStack.Pose current, VertexFormat layout, int n, int lighting, int argb) {
            // Keep an evictable allocation for similarly sized poses; never keep its contents valid.
            recorded = rejected = recent = false;
            repeats = 0;
            firstSeen = System.nanoTime();
            pose.set(current.pose());
            normal.set(current.normal());
            uv.set(Face.uvOperator);
            format = layout;
            count = n;
            color = argb;
            light = lighting;
        }

        void allocate(int stride) {
            int length = count * 3 * stride;
            if (bytes != null) {
                if (bytes.capacity() == length && source.length == count * 3 * COMPONENTS) return;
                release(this);
            }
            int total = length + count * 3 * COMPONENTS * Float.BYTES;
            while (usedBytes + total > BUDGET) release(RESIDENT.first());
            bytes = ByteBuffer.allocate(length);
            tail = bytes.slice(3 * stride, length - 3 * stride);
            source = new float[count * 3 * COMPONENTS];
            RESIDENT.add(this);
            usedBytes += total;
        }
    }

    public boolean draw(List<Face> faces, VertexConsumer consumer, PoseStack matrices, int light, int color) {
        BufferBuilder builder = (BufferBuilder) unwrap(consumer);
        Sink sink = (Sink) builder;
        VertexFormat format = sink.sdbf$triangleFormat();
        if (format == null || (format != DefaultVertexFormat.NEW_ENTITY
                && (!ShaderPackState.packInUse() || format != Iris.ENTITY))) return false;
        int stride = format.getVertexSize();
        if (stride < 1 || stride > 128) return false;
        long generation = RenderResourceEpoch.current();
        if (generation != epoch) {
            while (!RESIDENT.isEmpty()) release(RESIDENT.first());
            epoch = generation;
        }
        if (ClientPerformanceOptions.diagnostics) RenderOptimizationCounters.objBatchEligible++;
        PoseStack.Pose pose = matrices.last();
        for (Slot slot : slots) {
            if (slot == null || !slot.matches(pose, format, faces.size(), light, color)) continue;
            if (slot.rejected) return false;
            if (slot.repeats < 2) {
                slot.repeats++;
                return false;
            }
            if (!slot.recorded && System.nanoTime() - slot.firstSeen < MIN_STABLE_NANOS) return false;
            slot.recent = true;
            drawing = true;
            try {
                return submit(slot, faces, consumer, matrices, builder, sink, stride);
            } finally {
                drawing = false;
            }
        }
        // Do not allocate vertex storage for one-off transforms or continuously moving blades.
        // A moving hand must not evict frequently reused stand transforms at every frame.
        while (slots[next] != null && slots[next].recent) {
            slots[next].recent = false;
            next = (next + 1) % slots.length;
        }
        Slot slot = slots[next];
        if (slot == null) slots[next] = slot = new Slot();
        next = (next + 1) % slots.length;
        slot.remember(pose, format, faces.size(), light, color);
        return false;
    }

    private static boolean submit(Slot slot, List<Face> faces, VertexConsumer consumer, PoseStack pose,
                                  BufferBuilder builder, Sink sink, int stride) {
        boolean capture = !slot.recorded;
        if (capture) slot.allocate(stride);
        if (!geometry(faces, slot.source, capture)) {
            slot.rejected = capture;
            release(slot);
            return false;
        }
        int start = sink.sdbf$offset();
        int prefix = 3 * stride;
        // Run a whole triangle through the real pipeline to include live shader IDs and extended attributes.
        faces.get(0).addFaceForRender(consumer, pose, slot.light, slot.color);
        if (!capture && sink.sdbf$offset() == start + prefix && sink.sdbf$triangleFormat() == slot.format
                && samePrefix(sink.sdbf$buffer(), start, slot.bytes, prefix)) {
            builder.putBulkData(slot.tail.rewind());
            RESIDENT.addAndMoveToLast(slot);
            if (ClientPerformanceOptions.diagnostics) {
                RenderOptimizationCounters.objBatchHits++;
                RenderOptimizationCounters.objBatchFaces += slot.count - 1;
            }
            return true;
        }
        for (int i = 1; i < slot.count; i++) {
            faces.get(i).addFaceForRender(consumer, pose, slot.light, slot.color);
        }
        // The backing buffer may have grown. Read it only after all original submissions have finished.
        int bytes = slot.bytes.capacity();
        if (sink.sdbf$offset() == start + bytes && sink.sdbf$triangleFormat() == slot.format
                && start >= 0 && start <= sink.sdbf$buffer().limit() - bytes) {
            slot.bytes.order(sink.sdbf$buffer().order()).put(0, sink.sdbf$buffer(), start, bytes);
            slot.recorded = true;
            if (ClientPerformanceOptions.diagnostics) RenderOptimizationCounters.objBatchCaptures++;
        } else {
            release(slot);
        }
        return true;
    }

    private static boolean samePrefix(ByteBuffer actual, int start, ByteBuffer previous, int length) {
        if (start < 0 || start > actual.limit() - length || previous.order() != actual.order()) return false;
        int i = 0;
        for (; i + 8 <= length; i += 8) if (actual.getLong(start + i) != previous.getLong(i)) return false;
        for (; i < length; i++) if (actual.get(start + i) != previous.get(i)) return false;
        return true;
    }

    // OBJ arrays and vertex fields are public and mutable. Check every live component, including inset signs.
    private static boolean geometry(List<Face> faces, float[] source, boolean capture) {
        int at = 0;
        Vector4f uv = Face.uvOperator;
        for (int f = 0; f < faces.size(); f++) {
            Face face = faces.get(f);
            if (face == null || face.getClass() != Face.class || face.vertices == null || face.vertices.length != 3
                    || face.textureCoordinates == null || face.textureCoordinates.length != 3) return false;
            for (int i = 0; i < 3; i++, at += COMPONENTS) {
                Vertex v = face.vertices[i];
                Vertex n = face.vertexNormals != null && i < face.vertexNormals.length && face.vertexNormals[i] != null
                        ? face.vertexNormals[i] : face.faceNormal;
                TextureCoordinate t = face.textureCoordinates[i];
                if (v == null || n == null || t == null) return false;
                float u = t.u * uv.x + uv.z + (face.texUSign != null && i < face.texUSign.length && face.texUSign[i] ? -0.0005f : 0.0005f);
                float w = t.v * uv.y + uv.w + (face.texVSign != null && i < face.texVSign.length && face.texVSign[i] ? -0.0005f : 0.0005f);
                if (capture) {
                    source[at] = v.x; source[at + 1] = v.y; source[at + 2] = v.z;
                    source[at + 3] = n.x; source[at + 4] = n.y; source[at + 5] = n.z;
                    source[at + 6] = u; source[at + 7] = w;
                } else if (source[at] != v.x || source[at + 1] != v.y || source[at + 2] != v.z
                        || source[at + 3] != n.x || source[at + 4] != n.y || source[at + 5] != n.z
                        || source[at + 6] != u || source[at + 7] != w) {
                    return false;
                }
            }
        }
        return true;
    }
}
