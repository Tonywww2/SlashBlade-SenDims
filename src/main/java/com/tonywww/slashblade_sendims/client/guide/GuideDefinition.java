package com.tonywww.slashblade_sendims.client.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 一份教程：标题加一串步骤。定义放在数据包 data/&lt;ns&gt;/sdbf_guides/&lt;name&gt;.json，
 * 教程开始时由服务端整份发过来，客户端在这里解析。
 * <p>
 * 文本字段（title、text）可以是字符串（翻译键，或直接写文字），
 * 也可以是按语言写的对象 {"zh_cn": "…", "en_us": "…"}，找不到当前语言时依次用同语种、en_us、第一项。
 */
public final class GuideDefinition {
    public final ResourceLocation id;
    public final Text title;
    public final List<Step> steps;

    private GuideDefinition(ResourceLocation id, Text title, List<Step> steps) {
        this.id = id;
        this.title = title;
        this.steps = steps;
    }

    public static final class Step {
        public final String id;
        public final String anchor;
        public final Text text;
        /** 卡片放在哪一侧：auto、left、right、above、below */
        public final String side;
        public final boolean dim;
        /** 线框比内容向外留出的像素。 */
        public final int pad;
        public final GuideConditions.Condition done;
        public final GuideConditions.Condition requires;

        Step(String id, String anchor, Text text, String side, boolean dim, int pad,
             GuideConditions.Condition done, GuideConditions.Condition requires) {
            this.id = id;
            this.anchor = anchor;
            this.text = text;
            this.side = side;
            this.dim = dim;
            this.pad = pad;
            this.done = done;
            this.requires = requires;
        }
    }

    /** 可本地化的文本。 */
    public static final class Text {
        private final String plain;
        private final Map<String, String> byLang;

        private Text(String plain, Map<String, String> byLang) {
            this.plain = plain;
            this.byLang = byLang;
        }

        static Text of(JsonElement e) {
            if (e == null || e.isJsonNull()) return new Text("", null);
            if (e.isJsonPrimitive()) return new Text(e.getAsString(), null);
            Map<String, String> map = new java.util.LinkedHashMap<>();
            e.getAsJsonObject().entrySet().forEach(en -> map.put(en.getKey().toLowerCase(Locale.ROOT), en.getValue().getAsString()));
            return new Text(null, map);
        }

        public String resolve() {
            if (byLang == null) return I18n.exists(plain) ? I18n.get(plain) : plain;
            String lang = Minecraft.getInstance().getLanguageManager().getSelected().toLowerCase(Locale.ROOT);
            String s = byLang.get(lang);
            if (s == null) {
                String family = lang.contains("_") ? lang.substring(0, lang.indexOf('_') + 1) : lang;
                for (Map.Entry<String, String> en : byLang.entrySet()) {
                    if (en.getKey().startsWith(family)) {
                        s = en.getValue();
                        break;
                    }
                }
            }
            if (s == null) s = byLang.get("en_us");
            if (s == null) s = byLang.isEmpty() ? "" : byLang.values().iterator().next();
            return I18n.exists(s) ? I18n.get(s) : s;
        }
    }

    public static GuideDefinition parse(ResourceLocation id, String json) {
        return parse(id, JsonParser.parseString(json).getAsJsonObject());
    }

    static GuideDefinition parse(ResourceLocation id, JsonObject json) {
        List<Step> steps = new ArrayList<>();
        JsonArray arr = GsonHelper.getAsJsonArray(json, "steps");
        for (int i = 0; i < arr.size(); i++) {
            JsonObject o = arr.get(i).getAsJsonObject();
            steps.add(new Step(
                    GsonHelper.getAsString(o, "id", "step" + i),
                    GsonHelper.getAsString(o, "anchor", ""),
                    Text.of(o.get("text")),
                    GsonHelper.getAsString(o, "side", "auto"),
                    GsonHelper.getAsBoolean(o, "dim", false),
                    Math.max(0, GsonHelper.getAsInt(o, "pad", 2)),
                    condition(o, "done"),
                    condition(o, "requires")));
        }
        if (steps.isEmpty()) throw new IllegalArgumentException("guide has no steps");
        return new GuideDefinition(id, json.has("title") ? Text.of(json.get("title")) : Text.of(null), List.copyOf(steps));
    }

    private static GuideConditions.Condition condition(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? null : GuideConditions.parse(e);
    }
}
