package com.tonywww.slashblade_sendims.astralgem;

import com.tonywww.deeprealm4th.astral.FillerContext;
import com.tonywww.deeprealm4th.astral.ScoreType;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Stat;
import com.tonywww.deeprealm4th.astral.node.CellView;
import com.tonywww.deeprealm4th.astral.node.FillerFilter;
import com.tonywww.deeprealm4th.astral.node.FillerResult;
import com.tonywww.deeprealm4th.astral.node.LocalScoreWriter;
import com.tonywww.deeprealm4th.astral.node.ReadPlan;
import com.tonywww.deeprealm4th.astral.score.AstralNumber;
import com.tonywww.deeprealm4th.astral.score.BigScoreSheet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/** 一颗填充物的一次结算。GemRules 里的公式通过这里取来源、组合并写入分数。 */
public final class GemCalc {
    private static final ScoreType[] TYPES = ScoreType.values();
    private static final String[] PORTS = {"source", "second"};

    /** 客户端最近一次结算里各格的过程，界面用它画读取范围与来源。 */
    public static final Map<Integer, GemCalc> CLIENT = new HashMap<>();

    /** 公式实际取用的一项来源：哪一格、哪种数值、多少。 */
    public record Use(int cell, int kind, double value) {}

    /** 一格来源的分数。 */
    static final class Source {
        static final Source NONE = new Source(-1, null, new double[TYPES.length], 0);
        final int cell;
        final GemRule rule;
        final double base, total;
        private final double[] scores;

        Source(int cell, GemRule rule, double[] scores, double base) {
            this.cell = cell;
            this.rule = rule;
            this.scores = scores;
            this.base = base;
            this.total = GemCalc.total(scores);
        }

        double get(int kind) {
            return switch (kind) {
                case GemRules.TOTAL -> total;
                case GemRules.BASE -> base;
                case GemRules.GAIN -> gain();
                default -> scores[kind];
            };
        }

        double gain() {
            return Math.max(0, total - base);
        }

        double gainRatio() {
            return total > 0 ? gain() / total : 0;
        }

        /** 带有哪些分数，按位表示。 */
        int types() {
            int mask = 0;
            for (int s = 0; s < scores.length; s++) if (scores[s] > 0) mask |= 1 << s;
            return mask;
        }
    }

    /** 某种数值大于 0 的全部来源。 */
    record Pool(int kind, List<Source> sources) {
        int size() {
            return sources.size();
        }

        int count(Predicate<Source> test) {
            return (int) sources.stream().filter(test).count();
        }
    }

    interface Pair {
        double of(Source x, Source y);
    }

    interface Triple {
        double of(Source x, Source y, Source z);
    }

    public final GemRule rule;
    public final GemBoard board;
    public final int cell;
    public final List<Use> uses = new ArrayList<>();
    final GemData gem;
    final GemRule.Params p;
    final GemState state;
    /** 最近一次组合选中的来源。 */
    Source first = Source.NONE, second = Source.NONE;
    private final List<List<Source>> ports = new ArrayList<>();
    private final double[] scores;
    private final double base, multiplier;

    private GemCalc(GemData gem, FillerContext context, ReadPlan.Inputs inputs, LocalScoreWriter out) {
        this.gem = gem;
        rule = gem.rule;
        p = rule.p;
        board = GemBoard.of(context);
        cell = context.index();
        state = GemState.of(context);
        multiplier = p.multiplier() * gem.efficiency(rule.role.main);
        scores = scores(out.snapshot());
        base = total(scores);
        for (int i = 0; i < rule.ports.size(); i++) {
            List<Source> sources = new ArrayList<>();
            for (FillerResult result : inputs.results(PORTS[i])) {
                double[] read = scores(rule.readsBase ? result.baseScores() : result.finalScores());
                double own = rule.readsBase ? total(read) : total(scores(result.baseScores()));
                sources.add(new Source(result.cellRef(), board.rules[result.cellRef()], read, own));
            }
            sources.sort(Comparator.comparingInt(source -> source.cell));
            ports.add(sources);
        }
    }

    // ---- 供 AstralGems 注册的三个阶段 ----

    static void intrinsic(GemData gem, FillerContext context, LocalScoreWriter out) {
        GemRule rule = gem.rule;
        String seed = rule.key.equals("5:alpha") ? GemState.night(context.player()) ? "M" : "G" : rule.seed;
        double amount = rule.role == GemRule.Role.PRODUCER ? rule.p.producerBase() : rule.p.readerBase();
        double each = amount * gem.efficiency(rule.role.main) / seed.length();
        for (char letter : seed.toCharArray()) out.add(TYPES[GemRules.LETTERS.indexOf(letter)], each);
    }

    static ReadPlan reads(GemRule rule, FillerContext context) {
        ReadPlan.Builder plan = ReadPlan.builder();
        if (rule.ports.isEmpty()) return plan.build();
        GemBoard board = GemBoard.of(context);
        List<CellView> cells = board.reach(rule.reach, context.index()).stream().map(board.cells::get).toList();
        for (int i = 0; i < rule.ports.size(); i++) {
            Predicate<GemRule> port = rule.ports.get(i);
            FillerFilter filter = view -> board.rules[view.index()] != null && port.test(board.rules[view.index()]);
            if (rule.readsBase) plan.baseScores(PORTS[i], cells, filter);
            else plan.finalScores(PORTS[i], cells, filter);
        }
        return plan.build();
    }

    static void run(GemData gem, FillerContext context, ReadPlan.Inputs inputs, LocalScoreWriter out) {
        GemCalc calc = new GemCalc(gem, context, inputs, out);
        gem.rule.formula.accept(calc);
        for (ScoreType type : TYPES) out.set(type, AstralNumber.fromDouble(calc.scores[type.ordinal()]));
        if (context.player().level().isClientSide) CLIENT.put(calc.cell, calc);
    }

    private static double[] scores(BigScoreSheet sheet) {
        double[] scores = new double[TYPES.length];
        for (ScoreType type : TYPES) scores[type.ordinal()] = sheet.get(type).toFiniteDouble();
        return scores;
    }

    private static double total(double[] scores) {
        double sum = 0;
        for (double score : scores) sum += score;
        return sum;
    }

    // ---- 供界面读取 ----

    /** 当前分数：只产出一种分数时取那一种，否则取总分。 */
    public double result() {
        int score = GemRules.score(rule.out);
        return score < 0 ? total(scores) : scores[score];
    }

    /** 还缺哪些输入，写法同 rule.in；来源齐全但位置等条件不满足时为空。 */
    public List<String> missing() {
        List<String> tokens = List.of(rule.in.split("[+x/]")), missing = new ArrayList<>();
        if (rule.in.contains("/")) tokens = List.of(tokens.get(state.night() ? 1 : 0));
        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            int letter = GemRules.LETTERS.indexOf(token.charAt(0));
            int kind = switch (token) {
                case "base" -> GemRules.BASE;
                case "gain" -> GemRules.GAIN;
                default -> letter < 0 ? GemRules.TOTAL : letter;
            };
            int need = switch (token) {
                case "any2", "total23" -> 2;
                case "total3" -> 3;
                case "I4" -> 4;
                default -> Collections.frequency(tokens, token);
            };
            if (with(Math.min(i, ports.size() - 1), kind).size() < need && !missing.contains(token)) missing.add(token);
        }
        return missing;
    }

    // ---- 倍率 ----

    static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    double steps(int count) {
        return Math.pow(p.step(), count);
    }

    double when(boolean met) {
        return met ? p.boost() : 1;
    }

    double ramp(double progress) {
        return 1 + p.bonus() * clamp(progress);
    }

    /** 差距越小加成越高。 */
    double match(double gap) {
        return 1 + p.bonus() * Math.exp(-p.matchSensitivity() * Math.abs(gap));
    }

    double grow(double score) {
        return 1 + score / p.K();
    }

    double share(double progress) {
        return p.share() + (p.maxShare() - p.share()) * clamp(progress);
    }

    /** 30β 的指数，随效率从 powerBase 趋近 powerLimit。 */
    double power() {
        return power(p, gem.efficiency(rule.role.main));
    }

    public static double power(GemRule.Params p, double efficiency) {
        return p.powerBase() + (p.powerLimit() - p.powerBase()) * (1 - Math.exp(-efficiency));
    }

    double pulse() {
        return (1 - Math.cos(state.seconds() * 20 * 2 * Math.PI / p.periodTicks())) / 2;
    }

    // ---- 盘面 ----

    double base() {
        return base;
    }

    GemData gem(Source source) {
        return board.gem(source.cell);
    }

    int near(Predicate<GemRule> test) {
        return board.around(cell, other -> board.rule(other) != null && test.test(board.rule(other)));
    }

    /** 上下左右的填充物按某个编号去重后有几种。 */
    int variety(ToIntFunction<GemRule> group) {
        long seen = 0;
        for (int d = 0; d < 4; d++) {
            GemRule other = board.rule(board.step(cell, d, 1));
            if (other != null) seen |= 1L << group.applyAsInt(other);
        }
        return Long.bitCount(seen);
    }

    double sizeMatch() {
        double factor = 1;
        for (int d = 0; d < 4; d++) {
            int other = board.step(cell, d, 1);
            if (board.rule(other) == null) continue;
            factor *= match(board.gem(other).fraction(Stat.SIZE) - gem.fraction(Stat.SIZE));
        }
        return factor;
    }

    boolean opposite(Source x, Source y) {
        return x.cell + y.cell == 2 * cell;
    }

    /** 从 x 起顺时针先遇到 y 再遇到 z。 */
    boolean clockwise(Source x, Source y, Source z) {
        int from = direction(x);
        return (direction(y) - from + 4) % 4 < (direction(z) - from + 4) % 4;
    }

    private int direction(Source source) {
        int d = 0;
        while (board.step(cell, d, 1) != source.cell) d++;
        return d;
    }

    // ---- 来源 ----

    Pool with(int kind) {
        return with(0, kind);
    }

    Pool with(int port, int kind) {
        List<Source> found = new ArrayList<>();
        for (Source source : ports.get(port)) if (source.get(kind) > 0) found.add(source);
        return new Pool(kind, found);
    }

    double high(int kind) {
        return top(kind).get(kind);
    }

    Source top(int kind) {
        return top(kind, source -> 0);
    }

    /** 先比 rank，再比数值。 */
    Source top(int kind, ToIntFunction<Source> rank) {
        Source best = Source.NONE;
        int high = Integer.MIN_VALUE;
        for (Source source : with(kind).sources) {
            int own = rank.applyAsInt(source);
            if (own > high || own == high && source.get(kind) > best.get(kind)) {
                best = source;
                high = own;
            }
        }
        use(best, kind);
        return best;
    }

    double best(int kind, ToDoubleFunction<Source> value) {
        double best = 0;
        Source chosen = Source.NONE;
        for (Source source : with(kind).sources) {
            double next = value.applyAsDouble(source);
            if (next > best) {
                best = next;
                chosen = source;
            }
        }
        use(chosen, kind);
        return best;
    }

    double low(int kind) {
        Source best = Source.NONE;
        for (Source source : with(kind).sources) {
            if (best == Source.NONE || source.get(kind) < best.get(kind)) best = source;
        }
        use(best, kind);
        return best.get(kind);
    }

    /** 最高的若干格之和。 */
    double sum(int kind, int most) {
        List<Source> sources = with(kind).sources;
        sources.sort(Comparator.comparingDouble(source -> -source.get(kind)));
        double sum = 0;
        for (Source source : sources.subList(0, Math.min(most, sources.size()))) {
            sum += source.get(kind);
            use(source, kind);
        }
        return sum;
    }

    double pair(Pool a, Pool b, Pair value) {
        double best = 0;
        first = second = Source.NONE;
        for (Source x : a.sources) {
            for (Source y : b.sources) {
                double next = x.cell == y.cell ? 0 : value.of(x, y);
                if (next <= best) continue;
                best = next;
                first = x;
                second = y;
            }
        }
        use(first, a.kind);
        use(second, b.kind);
        return best;
    }

    double triple(Pool a, Pool b, Pool c, Triple value) {
        double best = 0;
        Source third = Source.NONE;
        first = second = Source.NONE;
        for (Source x : a.sources) {
            for (Source y : b.sources) {
                if (x.cell == y.cell) continue;
                for (Source z : c.sources) {
                    double next = x.cell == z.cell || y.cell == z.cell ? 0 : value.of(x, y, z);
                    if (next <= best) continue;
                    best = next;
                    first = x;
                    second = y;
                    third = z;
                }
            }
        }
        use(first, a.kind);
        use(second, b.kind);
        use(third, c.kind);
        return best;
    }

    /** 18β：四个方向各自连续的一段，取最高的一段。 */
    double run(int kind) {
        double best = 0;
        List<Source> line = List.of();
        for (int d = 0; d < 4; d++) {
            List<Source> run = new ArrayList<>();
            double sum = 0;
            while (true) {
                Source next = at(board.step(cell, d, run.size() + 1));
                if (next.get(kind) <= 0) break;
                run.add(next);
                sum += next.get(kind);
            }
            sum *= steps(run.size());
            if (sum <= best) continue;
            best = sum;
            line = run;
        }
        for (Source source : line) use(source, kind);
        return best;
    }

    /** 19γ：同一个 2×2 方阵里另外三格基础分的乘积，取最高的方阵。 */
    double square() {
        double best = 0;
        for (int corner = 0; corner < 4; corner++) {
            int[] square = board.square(cell, corner);
            if (square == null) continue;
            Source x = at(square[0]), y = at(square[1]), z = at(square[2]);
            double next = x.base * y.base * z.base;
            if (next <= best) continue;
            best = next;
            uses.clear();
            use(x, GemRules.BASE);
            use(y, GemRules.BASE);
            use(z, GemRules.BASE);
        }
        return best;
    }

    private Source at(int cell) {
        for (Source source : ports.get(0)) if (source.cell == cell) return source;
        return Source.NONE;
    }

    /** 1β：1 到 3 格，每格取一种分数。34β（whole）：2 到 3 格，只看带两种以上分数的格子，取整格总分。 */
    double blend(boolean whole) {
        List<Source> from = with(GemRules.TOTAL).sources;
        if (whole) from.removeIf(source -> Integer.bitCount(source.types()) < 2);
        return blend(whole, from, 0, new ArrayList<>(), 0, 0);
    }

    private double blend(boolean whole, List<Source> from, int start, List<Use> taken, int types, double best) {
        if (taken.size() >= (whole ? 2 : 1)) {
            double sum = 0;
            for (Use use : taken) sum += use.value;
            double value = sum * steps(Integer.bitCount(types) - (whole ? 0 : 1));
            if (value > best) {
                best = value;
                uses.clear();
                uses.addAll(taken);
            }
        }
        if (taken.size() == 3) return best;
        for (int i = start; i < from.size(); i++) {
            Source source = from.get(i);
            for (int kind = whole ? GemRules.TOTAL : 0; kind <= (whole ? GemRules.TOTAL : GemRules.M); kind++) {
                if (source.get(kind) <= 0) continue;
                taken.add(new Use(source.cell, kind, source.get(kind)));
                best = blend(whole, from, i + 1, taken, types | (whole ? source.types() : 1 << kind), best);
                taken.remove(taken.size() - 1);
            }
        }
        return best;
    }

    private void use(Source source, int kind) {
        Use use = new Use(source.cell, kind, source.get(kind));
        if (source != Source.NONE && !uses.contains(use)) uses.add(use);
    }

    // ---- 写入 ----

    void add(int score, double amount) {
        scores[score] += amount * multiplier;
    }

    void split(double amount, double share, int shared, int rest) {
        add(shared, amount * share);
        add(rest, amount * (1 - share));
    }

    /** 产出类：产分整体乘以倍率。 */
    void scale(double factor) {
        for (int s = 0; s < scores.length; s++) scores[s] *= factor;
    }
}
