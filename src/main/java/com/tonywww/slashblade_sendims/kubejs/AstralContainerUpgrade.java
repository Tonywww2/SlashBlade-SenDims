package com.tonywww.slashblade_sendims.kubejs;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/** Map the source shape to each target once. Keep even malformed duplicate slots in overflow. */
public final class AstralContainerUpgrade {
    private static final String KEY = "AstralContainer";

    private record Layout(String id, int width, int height, List<String> rows) {
        boolean open(int x, int y) {
            return x >= 0 && y >= 0 && x < width && y < height && rows.get(y).charAt(x) == 'X';
        }
    }
    private record Cell(int x, int y, CompoundTag stack) {}
    private record Target(Layout layout, int dx, int dy, List<Integer> slots) {}

    private final Layout base;
    private final Map<String, Target> targets = new HashMap<>();

    public AstralContainerUpgrade(String definitions) {
        var gson = new Gson();
        var config = JsonParser.parseString(definitions).getAsJsonObject();
        base = gson.fromJson(config.get("base"), Layout.class);
        for (var entry : config.entrySet()) {
            if (entry.getKey().equals("base")) continue;
            Layout layout = gson.fromJson(entry.getValue(), Layout.class);
            targets.put(layout.id, map(layout));
        }
    }

    private Target map(Layout layout) {
        int maxX = layout.width - base.width, maxY = layout.height - base.height;
        if (maxX < 0 || maxY < 0) throw new IllegalArgumentException(layout.id);
        int bestFit = -1, drift = Integer.MAX_VALUE, dx = 0, dy = 0;
        for (int y = 0; y <= maxY; y++) for (int x = 0; x <= maxX; x++) {
            int fit = 0;
            for (int j = 0; j < base.height; j++) for (int i = 0; i < base.width; i++)
                if (base.open(i, j) && layout.open(i + x, j + y)) fit++;
            int distance = Math.abs(2 * x - maxX) + Math.abs(2 * y - maxY);
            if (fit > bestFit || fit == bestFit && distance < drift) {
                bestFit = fit;
                drift = distance;
                dx = x;
                dy = y;
            }
        }
        var slots = new ArrayList<Integer>();
        for (int i = 0; i < layout.width * layout.height; i++)
            if (layout.open(i % layout.width, i / layout.width)) slots.add(i);
        return new Target(layout, dx, dy, List.copyOf(slots));
    }

    private static String id(ItemStack stack) {
        return String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    public boolean accepts(ItemStack body, ItemStack template) {
        return body != null && template != null && !body.isEmpty() && base.id.equals(id(body))
                && targets.containsKey(id(template));
    }

    private static void append(ListTag items, int slot, CompoundTag stack) {
        var entry = new CompoundTag();
        entry.putInt("Slot", slot);
        entry.put("Stack", stack.copy());
        items.add(entry);
    }

    public ItemStack upgrade(ItemStack body, ItemStack template) {
        if (!accepts(body, template)) throw new IllegalArgumentException("not_upgradable");
        var out = template.copyWithCount(1);
        CompoundTag root = body.getTagElement(KEY);
        if (root == null) return out;
        Target target = targets.get(id(template));
        Layout shape = target.layout;
        boolean legacy = root.getInt("Size") == 108;
        var free = new LinkedHashSet<>(target.slots);
        var seen = new HashSet<Integer>();
        var displaced = new ArrayList<Cell>();
        var loose = new ArrayList<CompoundTag>();
        var items = new ListTag();
        for (var raw : root.getList("Items", Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) raw;
            var stack = entry.getCompound("Stack");
            if (ItemStack.of(stack).isEmpty()) continue;
            int index = entry.getInt("Slot");
            int x = legacy ? index % 12 - 4 : index % base.width;
            int y = legacy ? index / 12 - 2 : index / base.width;
            if (index < 0 || !base.open(x, y) || !seen.add(index)) {
                loose.add(stack);
                continue;
            }
            x += target.dx;
            y += target.dy;
            int slot = y * shape.width + x;
            if (free.remove(slot)) append(items, slot, stack);
            else displaced.add(new Cell(x, y, stack));
        }
        for (var raw : root.getList("Overflow", Tag.TAG_COMPOUND)) {
            if (!ItemStack.of((CompoundTag) raw).isEmpty()) loose.add((CompoundTag) raw);
        }
        if (items.isEmpty() && displaced.isEmpty() && loose.isEmpty()) return out;

        var overflow = new ListTag();
        for (Cell cell : displaced) {
            int best = -1, min = Integer.MAX_VALUE;
            for (int index : free) {
                int distance = Math.abs(index % shape.width - cell.x) + Math.abs(index / shape.width - cell.y);
                if (distance < min) { min = distance; best = index; }
            }
            if (free.remove(best)) append(items, best, cell.stack);
            else overflow.add(cell.stack.copy());
        }
        for (var stack : loose) {
            if (free.isEmpty()) overflow.add(stack.copy());
            else {
                int index = free.iterator().next();
                free.remove(index);
                append(items, index, stack);
            }
        }
        var result = new CompoundTag();
        result.putInt("Version", 1);
        result.putInt("Size", shape.width * shape.height);
        result.put("Items", items);
        if (!overflow.isEmpty()) result.put("Overflow", overflow);
        out.getOrCreateTag().put(KEY, result);
        return out;
    }
}
