package com.tonywww.slashblade_sendims.guide;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 数据包里的教程：data/&lt;命名空间&gt;/sdbf_guides/&lt;名字&gt;.json。
 * 服务端只保存原始 JSON 和触发条件；步骤由客户端在教程开始时解析。
 */
public final class GuideData extends SimpleJsonResourceReloadListener {
    public static final String FOLDER = "sdbf_guides";
    static final GuideData INSTANCE = new GuideData();

    /** 一份教程：原始 JSON（发给客户端）、触发条件、是否只触发一次、步骤数。 */
    public record Entry(ResourceLocation id, String json, JsonObject trigger, boolean once, boolean playerOpen, int steps) {
    }

    private static volatile Map<ResourceLocation, Entry> entries = Map.of();

    private GuideData() {
        super(new Gson(), FOLDER);
    }

    public static Map<ResourceLocation, Entry> all() {
        return entries;
    }

    public static Entry get(ResourceLocation id) {
        return entries.get(id);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, Entry> out = new LinkedHashMap<>();
        files.forEach((id, element) -> {
            try {
                JsonObject json = element.getAsJsonObject();
                int steps = GsonHelper.getAsJsonArray(json, "steps").size();
                if (steps == 0) throw new IllegalArgumentException("no steps");
                JsonObject trigger = json.has("trigger") ? GsonHelper.getAsJsonObject(json, "trigger") : null;
                out.put(id, new Entry(id, json.toString(), trigger, GsonHelper.getAsBoolean(json, "once", true),
                        GsonHelper.getAsBoolean(json, "player_open", false), steps));
            } catch (RuntimeException e) {
                SenDims.LOGGER.error("[sdbf guide] invalid guide {}: {}", id, e.getMessage());
            }
        });
        entries = Collections.unmodifiableMap(out);
        SenDims.LOGGER.info("[sdbf guide] loaded {} guides", out.size());
    }
}
