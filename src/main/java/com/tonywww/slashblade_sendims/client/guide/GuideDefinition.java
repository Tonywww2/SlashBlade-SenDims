package com.tonywww.slashblade_sendims.client.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tonywww.slashblade_sendims.tutorial.GuideCatalog;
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
    final boolean confirm;

    private GuideDefinition(ResourceLocation id, Text title, List<Step> steps, boolean confirm) {
        this.id = id;
        this.title = title;
        this.steps = steps;
        this.confirm = confirm;
    }

    public static final class Step {
        public final String id;
        /** 线框：每一项画一个框；一项里写了几个候选时，用第一个能找到的。 */
        final GuideAnchors.Anchor[][] anchors;
        /** 只在这些界面里圈界面元素，空表示不限：容器的 MenuType id，或 GuideApi 里注册的条件名。 */
        final String[] screens;
        public final Text text;
        /** 独立显示在正文末尾的非引导操作提示（如“按 [→] 继续。”），可为空。 */
        public final Text prompt;
        /** 卡片放在哪一侧：auto、left、right、above、below */
        public final String side;
        public final boolean dim;
        /** 线框比内容向外留出的像素。 */
        public final int pad;
        public final GuideConditions.Condition done;
        final boolean advanceKey;
        public final GuideConditions.Condition requires;

        Step(String id, GuideAnchors.Anchor[][] anchors, String[] screens, Text text, Text prompt, String side, boolean dim, int pad,
             GuideConditions.Goal goal, GuideConditions.Condition requires) {
            this.id = id;
            this.anchors = anchors;
            this.screens = screens;
            this.text = text;
            this.prompt = prompt;
            this.side = side;
            this.dim = dim;
            this.pad = pad;
            this.done = goal.condition();
            this.advanceKey = goal.advanceKey();
            this.requires = requires;
        }

        /** 第一个以 prefix 开头的锚点原文，没有返回 null。 */
        String anchor(String prefix) {
            for (GuideAnchors.Anchor[] options : anchors)
                for (GuideAnchors.Anchor a : options) if (a.text().startsWith(prefix)) return a.text();
            return null;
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
        boolean confirm = GuideCatalog.confirm(id);
        List<Step> steps = new ArrayList<>();
        JsonArray arr = GsonHelper.getAsJsonArray(json, "steps");
        for (int i = 0; i < arr.size(); i++) {
            JsonObject o = arr.get(i).getAsJsonObject();
            steps.add(new Step(
                    GsonHelper.getAsString(o, "id", "step" + i),
                    GuideAnchors.parse(o.get("anchor")),
                    GuideAnchors.strings(o.get("screen")),
                    Text.of(o.get("text")),
                    Text.of(o.get("prompt")),
                    GsonHelper.getAsString(o, "side", "auto"),
                    GsonHelper.getAsBoolean(o, "dim", false),
                    Math.max(0, GsonHelper.getAsInt(o, "pad", 2)),
                    GuideConditions.goal(o.get("done"), confirm),
                    condition(o, "requires")));
        }
        if (steps.isEmpty()) throw new IllegalArgumentException("guide has no steps");
        return new GuideDefinition(id, json.has("title") ? Text.of(json.get("title")) : Text.of(null),
                List.copyOf(steps), confirm);
    }

    private static GuideConditions.Condition condition(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? null : GuideConditions.parse(e);
    }
}
