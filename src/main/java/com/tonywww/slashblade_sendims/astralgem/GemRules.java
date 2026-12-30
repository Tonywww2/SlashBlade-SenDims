package com.tonywww.slashblade_sendims.astralgem;

import com.tonywww.deeprealm4th.astral.data.GemPayload.Operation;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Stat;
import com.tonywww.slashblade_sendims.astralgem.GemCalc.Source;
import com.tonywww.slashblade_sendims.astralgem.GemRule.Reach;
import com.tonywww.slashblade_sendims.astralgem.GemRule.Role;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * 84 条填充物规则：编号:字母、输入、产出、可读来源、公式。数值全部取自 balance.js。
 * 产出类公式返回产分的倍率；其余公式用 c.add 写入结果，c.add 会再乘以自身倍率（2 × 效率）。
 * 输入与产出用于提示框：S 力量、G 敏捷、I 智力、C 体质、P 感知、M 魔力，“+”相加、“x”相乘、“/”二选一。
 */
public final class GemRules {
    /** 顺序与 ScoreType 一致。 */
    public static final int S = 0, G = 1, I = 2, C = 3, P = 4, M = 5;
    /** 来源还可以按总分、基础分、加成分读取。 */
    public static final int TOTAL = 6, BASE = 7, GAIN = 8;
    public static final String LETTERS = "SGICPM";

    public static final Map<String, GemRule> TABLE = new LinkedHashMap<>();
    /** 物品 id 到它的各个字母，由目录写入。 */
    public static Map<String, List<GemRule>> BY_ITEM = Map.of();

    private static final Predicate<GemRule> PRODUCERS = r -> r.role == Role.PRODUCER;
    private static final Predicate<GemRule> ANY = r -> true;
    private static final Predicate<GemRule> READERS = r -> r.role != Role.PRODUCER && r.number != 34;
    private static final Predicate<GemRule> LIGHT = PRODUCERS.or(only("1:beta", "2:beta", "3:beta", "5:beta", "6:beta",
            "6:gamma", "7:beta", "7:gamma", "8:alpha", "29:beta", "29:gamma"));
    private static final Predicate<GemRule> WIDE = LIGHT.or(only("8:beta", "8:gamma"));
    private static final Predicate<GemRule> SPLIT = only("8:alpha", "20:alpha");
    private static final Predicate<GemRule> MIXED = only("6:gamma", "8:alpha", "10:beta", "20:alpha", "21:beta",
            "21:gamma", "27:beta", "30:gamma", "32:beta");
    private static final Predicate<GemRule> MAGIC = only("16:beta", "29:beta", "29:gamma");

    private static final String CRIT = "attributeslib:crit_chance", PIERCE = "attributeslib:armor_pierce";
    private static final String FIRE = "attributeslib:fire_damage", COLD = "attributeslib:cold_damage";
    private static final String HEALING = "attributeslib:healing_received", FRENZY = "slashblade_sendims:frenzy_damage";
    private static final String BLADE = "slashblade:slashblade_damage";

    static {
        producer("1:alpha", "C", c -> c.steps(c.variety(r -> r.number)));
        converter("1:beta", "any3", "C", PRODUCERS, c -> c.add(C, c.blend(false)));

        producer("2:alpha", "I", c -> 1 + c.p.bonus() * Math.log1p(c.state.level() / c.p.levelScale()));
        converter("2:beta", "P+M", "I", PRODUCERS,
                c -> c.add(I, c.pair(c.with(P), c.with(M), (x, y) -> c.opposite(x, y) ? x.get(P) + y.get(M) : 0)));

        producer("3:alpha", "G", c -> c.steps(c.gem.overLimit()));
        converter("3:beta", "C", "S", PRODUCERS,
                c -> c.add(S, c.high(C) * (1 + c.p.bonus() * Math.max(0, c.gem.highest() - 1))));

        producer("4:alpha", "P", c -> c.steps(c.board.around(c.cell, c.board::free)));
        producer("4:beta", "M", c -> c.steps(c.near(r -> r.number == c.rule.number)));

        producer("5:alpha", "G/M", c -> c.when(c.state.night()));
        converter("5:beta", "M/G", "G/M", PRODUCERS, c -> {
            boolean night = c.state.night();
            c.add(night ? M : G, c.high(night ? G : M) * c.when(night));
        });

        producer("6:alpha", "P", c -> c.match(c.gem.highest() - c.gem.lowest()));
        amplifier("6:beta", "M+M", "M", PRODUCERS,
                c -> c.add(M, c.pair(c.with(M), c.with(M), (x, y) -> Math.min(x.get(M), y.get(M)))));
        converter("6:gamma", "C+M", "C/M", PRODUCERS, c -> {
            double gap = c.pair(c.with(C), c.with(M), (x, y) -> Math.abs(x.get(C) - y.get(M)));
            c.add(c.first.get(C) > c.second.get(M) ? M : C, gap);
        });

        producer("7:alpha", "P", c -> c.ramp(c.state.attribute(CRIT) / c.p.target()));
        amplifier("7:beta", "P+G", "P", PRODUCERS,
                c -> c.add(P, c.pair(c.with(P), c.with(G), (x, y) -> x.get(P) * c.grow(y.get(G)))));
        converter("7:gamma", "P", "G/M", PRODUCERS,
                c -> c.add(c.state.attribute(CRIT) < c.p.target() ? G : M, c.high(P)));

        converter("8:alpha", "S", "G+M", PRODUCERS, c -> c.split(c.high(S), c.p.share(), G, M));
        converter("8:beta", "SxPxM", "I", LIGHT, c -> c.add(I, c.triple(c.with(S), c.with(P), c.with(M),
                (x, y, z) -> x.get(S) * y.get(P) * z.get(M) / (c.p.K() * c.p.K()))));
        amplifier("8:gamma", "M+M", "M", LIGHT, c -> {
            if (c.with(M).size() < 2) return;
            double high = c.high(M);
            c.add(M, high * c.grow(high - c.low(M)));
        });

        producer("9:alpha", "M", c -> c.when(c.gem.negativeAffixes() == 0));
        converter("9:beta", "gain", "M", WIDE, c -> c.add(M, c.high(GAIN)));
        amplifier("9:gamma", "M", "M", WIDE.or(only("9:beta")),
                c -> c.add(M, c.best(M, x -> x.get(M) * (1 + x.gain() / x.base))));

        producer("10:alpha", "S", c -> c.ramp(c.state.attribute(BLADE) / c.p.target()));
        converter("10:beta", "C", "S+C", WIDE,
                c -> c.split(c.high(C), c.share(c.state.attribute(PIERCE) / c.p.target()), S, C));
        amplifier("10:gamma", "S", "S", WIDE, c -> c.add(S, c.high(S))).reach(Reach.GAP);

        producer("11:alpha", "G", c -> c.when(!c.state.onGround()));
        converter("11:beta", "P", "C", WIDE, c -> c.add(C, c.high(P) * c.when(c.state.onGround())));

        producer("12:alpha", "P", c -> c.ramp(c.pulse()));
        amplifier("12:beta", "P", "P", only("12:alpha"), c -> c.add(P, c.high(P) * c.ramp(c.pulse())));

        amplifier("13:alpha", "SxS", "S", PRODUCERS, c -> c.add(S,
                c.pair(c.with(S), c.with(S), (x, y) -> c.opposite(x, y) ? x.get(S) * y.get(S) / c.p.K() : 0)));
        converter("13:beta", "G+P+M", "I", PRODUCERS, c -> c.add(I, c.triple(c.with(G), c.with(P), c.with(M),
                (x, y, z) -> (x.get(G) * y.get(P) + x.get(G) * z.get(M) + y.get(P) * z.get(M)) / c.p.K())));

        amplifier("14:alpha", "G", "G", PRODUCERS, c -> c.add(G, c.high(G))).reach(Reach.DIAGONAL);
        converter("14:beta", "total", "M", PRODUCERS.or(only("5:beta", "8:alpha")),
                c -> c.add(M, c.high(TOTAL))).reach(Reach.MIRROR);

        producer("15:alpha", "P", PRODUCERS, c -> c.steps(c.with(BASE).count(x -> x.base < c.base()))).readsBase();
        amplifier("15:beta", "P+P", "P", PRODUCERS, c -> {
            if (c.with(P).size() < 2) return;
            double low = c.low(P);
            c.add(P, low * c.grow(c.sum(P, 4) - low));
        });
        converter("15:gamma", "total", "I", PRODUCERS,
                c -> c.add(I, c.top(TOTAL, x -> c.gem(x).positiveAffixes()).total));

        producer("16:alpha", "P", c -> c.when(!c.state.raining()));
        amplifier("16:beta", "M+M", "M", PRODUCERS, c -> c.add(M, c.pair(c.with(M), c.with(M), (x, y) -> {
            double a = x.get(M), b = y.get(M);
            return c.state.thundering() ? (a + b) * c.grow(Math.min(a, b)) : c.state.raining() ? a + b : Math.max(a, b);
        })));
        converter("16:gamma", "S+G", "M", PRODUCERS, c -> c.add(M, c.pair(c.with(S), c.with(G), (x, y) ->
                x.get(S) + y.get(G) + (c.state.thundering() ? x.get(S) * y.get(G) / c.p.K() : 0))));

        producer("17:alpha", "I", c -> c.ramp(c.state.experience()));
        converter("17:beta", "S+P+M", "I", PRODUCERS, c -> c.add(I, c.triple(c.with(S), c.with(P), c.with(M),
                (x, y, z) -> (x.get(S) + y.get(P) + z.get(M)) * c.when(c.clockwise(x, y, z)))));

        producer("18:alpha", "C", c -> 1 + c.p.bonus()
                * Math.log1p(Math.max(0, c.state.attribute(FIRE) + c.state.attribute(COLD)) / c.p.target()));
        converter("18:beta", "M", "S", PRODUCERS, c -> c.add(S, c.run(M))).reach(Reach.RAYS);

        producer("19:alpha", "I", c -> c.steps(c.board.fullSquares(c.cell)));
        amplifier("19:beta", "I4", "I", PRODUCERS,
                c -> c.add(I, c.with(I).size() == 4 ? c.sum(I, 4) * c.grow(c.low(I)) : 0)).reach(Reach.DIAGONAL);
        converter("19:gamma", "base", "P", ANY, c -> c.add(P, c.square() / (c.p.K() * c.p.K())))
                .reach(Reach.SQUARES).readsBase();

        converter("20:alpha", "S", "I+P+M", PRODUCERS, c -> {
            double each = c.high(S) / 3;
            c.add(I, each);
            c.add(P, each);
            c.add(M, each);
        });
        converter("20:beta", "total", "P", SPLIT,
                c -> c.add(P, c.best(TOTAL, x -> x.total * c.steps(Integer.bitCount(x.types()) - 1))));

        producer("21:alpha", "P", c -> c.steps(c.variety(r -> r.role.ordinal())));
        amplifier("21:beta", "any2", "any", SPLIT, c -> {
            c.pair(c.with(TOTAL), c.with(TOTAL), (x, y) -> {
                double shared = 0;
                for (int s = S; s <= M; s++) shared += x.get(s) * y.get(s);
                return shared;
            });
            for (int s = S; s <= M; s++) c.add(s, c.first.get(s) * c.second.get(s) / c.p.K());
        }).seed("IM");
        converter("21:gamma", "total", "any+P", SPLIT, c -> {
            Source x = c.top(TOTAL);
            int kept = S;
            for (int s = G; s <= M; s++) if (x.get(s) > x.get(kept)) kept = s;
            c.add(kept, x.get(kept));
            c.add(P, x.total - x.get(kept));
        });

        producer("22:alpha", "C", c -> c.steps(c.board.cluster(c.cell) - 1));
        amplifier("22:beta", "C", "C", only("22:alpha"),
                c -> c.add(C, c.best(C, x -> x.get(C) * c.steps(c.board.cluster(x.cell) - 1))));
        converter("22:gamma", "C+P", "I", only("1:beta", "22:beta"), PRODUCERS,
                c -> c.add(I, c.pair(c.with(C), c.with(1, P), (x, y) -> x.get(C) * c.grow(y.get(P)))));

        producer("23:alpha", "C", c -> c.steps(c.board.around(c.cell, other -> other < 0)));
        amplifier("23:beta", "C", "C", only("1:beta", "10:beta", "11:beta", "22:beta"), c -> c.add(C, c.best(C, x -> {
            double gained = x.get(C) * x.gainRatio();
            return gained * c.grow(gained);
        })));
        converter("23:gamma", "C+M", "S", PRODUCERS.or(only("1:beta", "22:beta", "23:beta")), PRODUCERS.or(MAGIC),
                c -> c.add(S, c.pair(c.with(C), c.with(1, M), (x, y) -> {
                    double low = Math.min(x.get(C), y.get(M));
                    return low * c.grow(low);
                })));

        producer("24:alpha", "S", c -> c.ramp(c.state.damageable() ? 1 - c.state.durability() : 0));
        amplifier("24:beta", "S", "S", WIDE,
                c -> c.add(S, c.high(S) * c.ramp(c.state.damageable() ? c.state.durability() : 0)));

        producer("25:alpha", "M", c -> c.ramp(c.state.attribute(FIRE) / c.p.target()));
        amplifier("25:beta", "M", "M", WIDE, c -> {
            int fire = c.state.attribute(FIRE) >= c.p.target() ? 1 : 0;
            int cold = c.state.attribute(COLD) >= c.p.target() ? 1 : 0;
            c.add(M, c.high(M) * c.steps(fire + cold));
        });
        converter("25:gamma", "S", "M", WIDE,
                c -> c.add(M, c.high(S) * c.ramp(c.state.attribute(FRENZY) / c.p.target())));

        producer("26:alpha", "C", c -> c.ramp(c.state.attribute(HEALING) / c.p.target()));
        converter("26:beta", "C", "P", PRODUCERS, c -> c.add(P, c.high(C) * c.ramp(c.state.health())));

        producer("27:alpha", "M", c -> c.steps(c.gem.positiveAffixes(Operation.FLAT)));
        converter("27:beta", "S", "M+I", PRODUCERS,
                c -> c.split(c.high(S), c.share(c.gem.positiveAffixes(Operation.PERCENT) / 5.0), M, I)).seed("M");

        amplifier("28:alpha", "S", "S", PRODUCERS.or(only("13:alpha")), c -> {
            double high = c.high(S);
            c.add(S, high * c.grow(high));
        });
        converter("28:beta", "SxM", "M", only("18:beta", "28:alpha"), PRODUCERS,
                c -> c.add(M, c.pair(c.with(S), c.with(1, M), (x, y) -> x.get(S) * y.get(M) / c.p.K())));

        producer("29:alpha", "S", c -> c.ramp((1 - c.state.health()) / (1 - c.p.lowHealth())));
        amplifier("29:beta", "M", "M", PRODUCERS,
                c -> c.add(M, c.sum(M, c.state.attribute(GemState.ATTACK) >= c.p.target() ? 2 : 1)));
        converter("29:gamma", "C", "C+M", PRODUCERS, c -> {
            double high = c.high(C);
            double t = GemCalc.clamp((c.p.lowHealth() + c.p.healthWidth() / 2 - c.state.health()) / c.p.healthWidth());
            double blend = t * t * (3 - 2 * t);
            c.add(C, high * (1 - blend));
            c.add(M, high * c.share(blend));
        });

        producer("30:alpha", "I", c -> c.when(c.state.crouching()));
        amplifier("30:beta", "M", "M", PRODUCERS.or(MAGIC), c -> {
            double high = c.high(M);
            c.add(M, high * Math.pow(c.grow(high), c.power()));
        });
        converter("30:gamma", "M", "M+I", MAGIC.or(only("30:beta")), c -> {
            Source x = c.top(M);
            c.split(x.get(M), 1 - x.gainRatio(), M, I);
        }).seed("I");

        converter("31:alpha", "base", "I", ANY, c -> c.add(I, c.high(BASE))).readsBase();
        converter("31:beta", "total", "G+I", WIDE, c -> {
            Source x = c.top(TOTAL);
            c.add(G, x.base);
            c.add(I, x.gain());
        });

        producer("32:alpha", "C", c -> c.ramp(c.state.food()));
        converter("32:beta", "S", "C+M", PRODUCERS, c -> c.split(c.high(S), c.share(c.state.food()), C, M));

        producer("33:alpha", "G", GemCalc::sizeMatch);
        converter("33:beta", "C+P", "G", PRODUCERS, c -> c.add(G, c.pair(c.with(C), c.with(P), (x, y) ->
                (x.get(C) + y.get(P)) * c.match(c.gem(x).fraction(Stat.PURITY) - c.gem(y).fraction(Stat.PURITY)))));

        amplifier("34:alpha", "M+I+P", "M", READERS, c -> c.add(M, c.triple(c.with(M), c.with(I), c.with(P),
                (x, y, z) -> x.get(M) * c.grow(y.get(I)) * c.grow(z.get(P)))));
        converter("34:beta", "total23", "I", MIXED, c -> c.add(I, c.blend(true)));
        converter("34:gamma", "total3", "C", READERS, c -> {
            GemCalc.Pool all = c.with(TOTAL);
            c.add(C, c.triple(all, all, all, (x, y, z) -> {
                if (x.rule == y.rule || x.rule == z.rule || y.rule == z.rule) return 0;
                double low = Math.min(x.total, Math.min(y.total, z.total));
                return low * c.grow(low) * c.grow(low);
            }));
        });
        converter("34:delta", "any", "S", READERS, c -> c.add(S, c.best(TOTAL, x -> {
            double high = 0;
            for (int s = S; s <= M; s++) high = Math.max(high, x.get(s));
            return high * c.grow(x.total - high);
        })));
    }

    private GemRules() {}

    /** 没有这种宝石时为 null。 */
    public static GemRule find(String item, String primary) {
        List<GemRule> rules = BY_ITEM.get(item);
        if (rules != null) for (GemRule rule : rules) if (rule.primary.equals(primary)) return rule;
        return null;
    }

    /** 单个字母对应的分数，其余写法为 -1。 */
    public static int score(String token) {
        return token.length() == 1 ? LETTERS.indexOf(token) : -1;
    }

    private static Predicate<GemRule> only(String... keys) {
        Set<String> set = Set.of(keys);
        return rule -> set.contains(rule.key);
    }

    private static GemRule producer(String key, String out, ToDoubleFunction<GemCalc> factor) {
        return producer(key, out, null, factor);
    }

    private static GemRule producer(String key, String out, Predicate<GemRule> from, ToDoubleFunction<GemCalc> factor) {
        return put(key, Role.PRODUCER, "", out, from == null ? List.of() : List.of(from),
                c -> c.scale(factor.applyAsDouble(c)));
    }

    private static GemRule converter(String key, String in, String out, Predicate<GemRule> from,
                                     Consumer<GemCalc> formula) {
        return put(key, Role.CONVERTER, in, out, List.of(from), formula);
    }

    private static GemRule converter(String key, String in, String out, Predicate<GemRule> first,
                                     Predicate<GemRule> second, Consumer<GemCalc> formula) {
        return put(key, Role.CONVERTER, in, out, List.of(first, second), formula);
    }

    private static GemRule amplifier(String key, String in, String out, Predicate<GemRule> from,
                                     Consumer<GemCalc> formula) {
        return put(key, Role.AMPLIFIER, in, out, List.of(from), formula);
    }

    private static GemRule put(String key, Role role, String in, String out, List<Predicate<GemRule>> ports,
                               Consumer<GemCalc> formula) {
        GemRule rule = new GemRule(key, role, in, out, ports, formula);
        TABLE.put(key, rule);
        return rule;
    }
}
