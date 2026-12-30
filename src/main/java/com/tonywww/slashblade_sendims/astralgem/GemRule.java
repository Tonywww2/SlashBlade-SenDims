package com.tonywww.slashblade_sendims.astralgem;

import com.google.gson.JsonObject;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Stat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** 一种宝石的一个字母。机制来自 GemRules 的总表，物品、徽章与数值由 KubeJS 启动脚本写入。 */
public final class GemRule {

    public enum Role {
        PRODUCER(Stat.SIZE), CONVERTER(Stat.POLISH), AMPLIFIER(Stat.PURITY);

        /** 作为填充物时占效率 70% 的主属性。 */
        public final Stat main;

        Role(Stat main) {
            this.main = main;
        }
    }

    /** 能读到的格子。 */
    public enum Reach { ADJACENT, DIAGONAL, GAP, RAYS, SQUARES, MIRROR }

    /** 徽章的一条加成：几种分数之和换成一个属性。label 是 balance.js 里的属性简称。 */
    public record Channel(int[] scores, String label, String attribute, boolean multiply, double factor) {}

    /** 公式参数，来自 balance.js 的 rules，并已套用 overrides。 */
    public record Params(double producerBase, double readerBase, double multiplier, double K, double step, double bonus,
                         double boost, double levelScale, double target, double periodTicks, double matchSensitivity,
                         double share, double maxShare, double lowHealth, double healthWidth, double powerBase,
                         double powerLimit) {}

    public final String key;
    public final int number;
    public final String primary;
    public final Role role;
    /** 提示框里的流向，写法见 GemRules。 */
    public final String in, out;
    public final List<Predicate<GemRule>> ports;
    final Consumer<GemCalc> formula;
    public Reach reach = Reach.ADJACENT;
    boolean readsBase;
    /** 自带的少量基础分平分到这些分数上，默认与产出相同。 */
    String seed;

    public String item = "";
    public int tier;
    public Stat badgeMain = Stat.SIZE;
    String badgeText = "";
    public List<Channel> badge = List.of();
    public Params p;
    /** 与 p 同值，供文案按名字取数。 */
    public JsonObject numbers = new JsonObject();

    GemRule(String key, Role role, String in, String out, List<Predicate<GemRule>> ports, Consumer<GemCalc> formula) {
        this.key = key;
        this.number = Integer.parseInt(key.substring(0, key.indexOf(':')));
        this.primary = key.substring(key.indexOf(':') + 1);
        this.role = role;
        this.in = in;
        this.out = out;
        this.ports = ports;
        this.formula = formula;
        this.seed = out.replaceAll("[^SGICPM]", "");
    }

    GemRule reach(Reach value) {
        reach = value;
        return this;
    }

    GemRule readsBase() {
        readsBase = true;
        return this;
    }

    GemRule seed(String value) {
        seed = value;
        return this;
    }

    public String letter() {
        return letter(primary);
    }

    public static String letter(String primary) {
        return switch (primary) {
            case "alpha" -> "α";
            case "beta" -> "β";
            case "gamma" -> "γ";
            default -> "δ";
        };
    }

    /** 全部可读的宝石，提示框用。 */
    public List<GemRule> readable() {
        List<GemRule> found = new ArrayList<>();
        for (GemRule rule : GemRules.TABLE.values()) {
            if (ports.stream().anyMatch(port -> port.test(rule))) found.add(rule);
        }
        return found;
    }
}
