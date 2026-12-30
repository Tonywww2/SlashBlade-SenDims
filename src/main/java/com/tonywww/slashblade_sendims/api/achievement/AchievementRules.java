package com.tonywww.slashblade_sendims.api.achievement;

import com.google.gson.Gson;
import com.tonywww.slashblade_sendims.kubejs.DifficultyRules;
import dev.latvian.mods.kubejs.stages.Stages;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Immutable route definitions with progress in the existing per-UUID server data. */
public final class AchievementRules {
    private static final String TOFU = "tofucraft:tofu_world";
    private record Goal(String kind, String target, String label, List<String> dimensions) {
        String key() { return kind + "/" + target; }
    }
    private record Criteria(String kind, String target, List<String> targets, List<String> dimensions,
                            boolean route, boolean earlyLock, boolean noDeaths, boolean noOtto, Integer minLevel) {
        boolean matches(String dimension) { return dimensions == null || dimensions.contains(dimension); }
    }
    private record Entry(String id, String title, Criteria criteria) {}
    private record Book(int routeVersion, List<List<Goal>> route, List<Entry> achievements) {}
    private record Step(int index, Goal goal) {}

    private final Book book;
    private final Map<String, Step> goals = new HashMap<>();
    private final Map<String, List<Entry>> observed = new HashMap<>();

    public AchievementRules(String definitions) {
        book = new Gson().fromJson(definitions, Book.class);
        for (int i = 0; i < book.route.size(); i++) {
            for (var goal : book.route.get(i)) goals.put(goal.key(), new Step(i, goal));
        }
        for (var entry : book.achievements) {
            Criteria c = entry.criteria;
            List<String> targets = c.targets != null ? c.targets : c.target != null ? List.of(c.target) : List.of();
            for (var target : targets) observed.computeIfAbsent(c.kind + "/" + target, k -> new ArrayList<>()).add(entry);
        }
    }

    public static CompoundTag child(CompoundTag parent, String key) {
        if (!parent.contains(key, Tag.TAG_COMPOUND)) parent.put(key, new CompoundTag());
        return parent.getCompound(key);
    }

    public boolean tracks(String key) { return goals.containsKey(key) || observed.containsKey(key); }

    public boolean observes(String kind, String target, String dimension) {
        String key = kind + "/" + target;
        var step = goals.get(key);
        if (step != null && (step.goal.dimensions == null || step.goal.dimensions.contains(dimension))) return true;
        for (var entry : observed.getOrDefault(key, List.of())) if (entry.criteria.matches(dimension)) return true;
        return false;
    }

    public CompoundTag initialize(ServerPlayer player, CompoundTag state, String origin) {
        if (!state.contains("ottoOrigin") && "otto".equals(origin)) state.putString("ottoOrigin", "world");
        if (!state.contains("routeVersion")) {
            boolean start = player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) == 0;
            state.putInt("routeVersion", book.routeVersion);
            state.putBoolean("knownStart", start);
            if (start && player.level().dimension() != net.minecraft.world.level.Level.OVERWORLD)
                state.putString("routeFailure", "首次记录时未位于主世界");
        }
        return state;
    }

    public boolean earlyLock(ServerPlayer player, CompoundTag state, int level) {
        if (!state.getBoolean("knownStart") || state.getBoolean("visitedTofu") || state.contains("earlyLockLevel")
                || TOFU.equals(player.level().dimension().location().toString())) return false;
        state.putInt("earlyLockLevel", level);
        return true;
    }

    private boolean advance(CompoundTag state, String key, String dimension) {
        var entry = goals.get(key);
        int index = state.getInt("routeStep");
        if (entry == null || !state.getBoolean("knownStart") || state.contains("routeFailure")
                || state.getInt("routeVersion") != book.routeVersion || entry.index < index) return false;
        Goal goal = entry.goal;
        if (goal.dimensions != null && !goal.dimensions.contains(dimension)) {
            if (!"item".equals(goal.kind)) return false;
            state.putString("routeFailure", goal.label + "的维度条件未满足");
            return true;
        }
        if (entry.index > index) {
            state.putString("routeFailure", "提前完成「" + goal.label + "」");
            return true;
        }
        var completed = child(state, "stepGoals");
        if (completed.getBoolean(key)) return false;
        completed.putBoolean(key, true);
        if (book.route.get(index).stream().allMatch(g -> completed.getBoolean(g.key()))) {
            state.putInt("routeStep", index + 1);
            state.remove("stepGoals");
        }
        return true;
    }

    private static boolean blocked(CompoundTag state, Criteria criteria) {
        return criteria.noOtto && state.contains("ottoOrigin");
    }

    private static boolean award(CompoundTag state, List<Entry> entries, Predicate<Criteria> check, ServerPlayer player) {
        var awards = child(state, "awards");
        List<String> titles = new ArrayList<>();
        for (var entry : entries) {
            if (awards.contains(entry.id) || blocked(state, entry.criteria) || !check.test(entry.criteria)) continue;
            awards.putLong(entry.id, System.currentTimeMillis());
            titles.add(entry.title);
        }
        if (!titles.isEmpty() && player != null)
            player.sendSystemMessage(Component.literal("获得成就 · " + String.join("、", titles)).withStyle(ChatFormatting.GOLD));
        return !titles.isEmpty();
    }

    public void offlineSignal(CompoundTag state, String signal) {
        award(state, observed.getOrDefault("signal/" + signal, List.of()), c -> signal.equals(c.target), null);
    }

    private static int deaths(ServerPlayer player) { return player.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS)); }

    private void victory(ServerPlayer player, CompoundTag state, int level) {
        int deaths = deaths(player);
        state.putBoolean("finished", true);
        state.putInt("levelAtVictory", level);
        state.putInt("deathsAtVictory", deaths);
        award(state, book.achievements, c -> {
            if (!"victory".equals(c.kind) || c.noDeaths && deaths != 0 || c.minLevel != null && level < c.minLevel) return false;
            if (c.route && (state.getInt("routeVersion") != book.routeVersion || state.contains("routeFailure")
                    || state.getInt("routeStep") != book.route.size())) return false;
            return !c.earlyLock || state.getBoolean("knownStart") && state.getBoolean("visitedTofu")
                    && state.contains("earlyLockLevel") && state.getInt("earlyLockLevel") >= c.minLevel
                    && Stages.get(player).has("sdbf_difficulty_locked");
        }, player);
    }

    public boolean record(ServerPlayer player, CompoundTag state, String kind, String target, String dimension, DifficultyRules rules) {
        String key = kind + "/" + target;
        boolean changed = advance(state, key, dimension);
        if ("travel".equals(kind) && TOFU.equals(target) && !state.getBoolean("visitedTofu")) {
            state.putBoolean("visitedTofu", true);
            changed = true;
        }
        if (key.equals("boss/elder_bosses:promised_consort") && dimension.equals("deeprealm_4th:fourth_layer")
                && !state.getBoolean("finished")) {
            victory(player, state, rules.individual(player).axis().level());
            changed = true;
        }
        var entries = observed.get(key);
        if (entries != null) changed |= award(state, entries, c -> c.matches(dimension), player);
        return changed;
    }

    // Keep the plain detail for older clients. Structured progress is display-only.
    private String routeDetail(CompoundTag state, CompoundTag progress, boolean earned) {
        if (state.getInt("routeVersion") != book.routeVersion) return "本轮使用了旧版路线";
        int index = state.getInt("routeStep");
        int total = book.route.size();
        if (index < 0 || index > total || total == 0) return "无法验证";
        if (earned && index != total) return "路线已完成";
        progress.putInt("completed", index);
        progress.putInt("total", total);
        if (earned) return "路线已完成";

        String failure = state.getString("routeFailure");
        if (failure.isEmpty() && state.getBoolean("finished")) failure = "首次通关时未达成";
        if (!failure.isEmpty()) progress.putString("failure", failure);
        if (index == total) return failure.isEmpty() ? "路线已完成" : "路线失效 · " + failure;

        var done = state.getCompound("stepGoals");
        var step = book.route.get(index);
        var pending = new ListTag();
        for (var goal : step) {
            if (!done.getBoolean(goal.key())) pending.add(StringTag.valueOf(goal.label));
        }
        progress.putInt("stepSize", step.size());
        progress.put("pending", pending);
        if (!failure.isEmpty()) return "路线失效 · " + failure;
        return "第 " + (index + 1) + " / " + total + " 步 · " + pending.stream()
                .map(Tag::getAsString).collect(Collectors.joining("、"));
    }

    private static String lockDetail(CompoundTag state, int rank) {
        boolean visited = state.getBoolean("visitedTofu");
        if (!state.contains("earlyLockLevel")) return visited ? "首次进入豆腐世界前未锁定难度" : "尚未锁定难度";
        int level = state.getInt("earlyLockLevel");
        String text = "首次进入豆腐世界前锁定 N" + (level > 0 ? "+" : "") + level;
        return text + (level < rank ? "，未达到要求" : visited ? "，已进入豆腐世界" : "，尚未进入豆腐世界");
    }

    public CompoundTag packet(ServerPlayer player, CompoundTag state) {
        var packet = new CompoundTag();
        var awards = state.getCompound("awards");
        for (var entry : book.achievements) {
            var row = new CompoundTag();
            var c = entry.criteria;
            row.putLong("earnedAt", awards.getLong(entry.id));
            if (!awards.contains(entry.id) && blocked(state, c)) {
                row.putString("detail", "world".equals(state.getString("ottoOrigin"))
                        ? "已禁用 · 本世界创建时选择了 otto 空岛" : "已禁用 · 曾加入使用 otto 空岛的队伍");
            } else if ((c.route || c.earlyLock) && !state.getBoolean("knownStart")) {
                row.putString("detailKey", "info.kubejs.achievement.unverifiable");
                row.putString("detail", "无法验证");
            } else if (c.route) {
                row.putString("detail", routeDetail(state, child(row, "route"), awards.contains(entry.id)));
            } else if (c.earlyLock) row.putString("detail", lockDetail(state, c.minLevel));
            else if (c.noDeaths) row.putString("detail", "死亡次数 · " +
                    (state.getBoolean("finished") ? state.getInt("deathsAtVictory") : deaths(player)));
            packet.put(entry.id, row);
        }
        return packet;
    }
}
