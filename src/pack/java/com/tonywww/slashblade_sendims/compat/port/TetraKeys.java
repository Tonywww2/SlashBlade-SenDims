package com.tonywww.slashblade_sendims.compat.port;

import java.util.concurrent.atomic.AtomicReferenceArray;
import net.minecraft.nbt.*;

public final class TetraKeys {
    private TetraKeys() {}
    private static final AtomicReferenceArray<Object> sdbf$tetraKeySlots = new AtomicReferenceArray<>(64);

    // Identity only selects a slot. A hit requires an exact content comparison.
    // The first occurrence keeps only the original string. Admit small, repeated
    // values on their second lookup, without retaining the live tag or stack.
    public static String key(CompoundTag tag) {
        if (tag.getClass() != CompoundTag.class) return tag.toString();
        int slot = System.identityHashCode(tag) & 63;
        Object last = sdbf$tetraKeySlots.get(slot);
        if (last instanceof Object[] entry && sdbf$tetraSame(tag, entry[1])) return (String) entry[0];

        String text = tag.toString();
        if (text.length() > 4096) return text;
        if (last instanceof String prev && prev.equals(text)) {
            Object snapshot = sdbf$tetraSnapshot(tag, 0);
            // Avoid publishing a mismatched key if the tag changed while sampling it.
            if (snapshot != null && text.equals(tag.toString()) && sdbf$tetraSame(tag, snapshot)) {
                sdbf$tetraKeySlots.set(slot, new Object[] { text, snapshot });
            }
        } else {
            sdbf$tetraKeySlots.set(slot, text);
        }
        return text;
    }

    // Object[] nodes remember encounter order as well as type, keys, and values.
    // A Map.equals comparison cannot distinguish signed zeros or key order.
    private static Object sdbf$tetraSnapshot(Tag tag, int depth) {
        if (tag == null || depth > 32) return null;
        Class<?> type = tag.getClass();
        if (type == CompoundTag.class) {
            CompoundTag compound = (CompoundTag) tag;
            Object[] node = new Object[1 + 2 * compound.m_128440_()];
            node[0] = type;
            int i = 1;
            for (String key : compound.m_128431_()) {
                Object child = sdbf$tetraSnapshot(compound.m_128423_(key), depth + 1);
                if (child == null || i + 1 >= node.length) return null;
                node[i++] = key;
                node[i++] = child;
            }
            return i == node.length ? node : null;
        }
        if (type == ListTag.class) {
            ListTag list = (ListTag) tag;
            Object[] node = new Object[1 + list.size()];
            node[0] = type;
            for (int i = 1; i < node.length; i++) {
                node[i] = sdbf$tetraSnapshot(list.get(i - 1), depth + 1);
                if (node[i] == null) return null;
            }
            return node;
        }
        // Vanilla numeric and string tags are immutable. Array tags need a deep copy.
        if (type == ByteTag.class || type == ShortTag.class || type == IntTag.class ||
                type == LongTag.class || type == FloatTag.class || type == DoubleTag.class ||
                type == StringTag.class) return tag;
        if (type == ByteArrayTag.class || type == IntArrayTag.class || type == LongArrayTag.class)
            return tag.m_6426_();
        return null; // Unsupported modded tag types always use the actual serializer.
    }

    private static boolean sdbf$tetraSame(Tag tag, Object saved) {
        if (tag == null) return false;
        Class<?> type = tag.getClass();
        if (saved instanceof Object[] node) {
            if (node[0] != type) return false;
            if (type == CompoundTag.class) {
                CompoundTag compound = (CompoundTag) tag;
                if (node.length != 1 + 2 * compound.m_128440_()) return false;
                int i = 1;
                for (String key : compound.m_128431_()) {
                    if (i + 1 >= node.length || !key.equals(node[i++]) ||
                            !sdbf$tetraSame(compound.m_128423_(key), node[i++])) return false;
                }
                return i == node.length;
            }
            ListTag list = (ListTag) tag;
            if (node.length != 1 + list.size()) return false;
            for (int i = 1; i < node.length; i++)
                if (!sdbf$tetraSame(list.get(i - 1), node[i])) return false;
            return true;
        }
        if (type != saved.getClass()) return false;
        if (type == FloatTag.class)
            return Float.floatToRawIntBits(((FloatTag) tag).m_7057_())
                    == Float.floatToRawIntBits(((FloatTag) saved).m_7057_());
        if (type == DoubleTag.class)
            return Double.doubleToRawLongBits(((DoubleTag) tag).m_7061_())
                    == Double.doubleToRawLongBits(((DoubleTag) saved).m_7061_());
        return saved.equals(tag);
    }
}
