package com.tonywww.slashblade_sendims.tutorial;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static com.tonywww.slashblade_sendims.tutorial.AutoRules.*;

/** Handbook order is independent of network indices and persisted resource IDs. */
public final class GuideCatalog {
    private GuideCatalog() {}
    private static final int[] ORDER = new int[ALL.length];
    private static final String[] CODES = new String[ALL.length];
    static {
        boolean[] used = new boolean[ALL.length];
        for (Entry e : ALL) {
            if (!valid(e.order()) || used[e.order()] || e.group() < 0 || e.group() >= 5 || e.steps() < 1
                    || e.ponder() && (!e.manual() || e.confirm()))
                throw new IllegalStateException("Invalid guide metadata: " + e.target());
            for (int r : e.related())
                if (!valid(r) || !ALL[r].attached()) throw new IllegalStateException("Invalid related guide: " + r);
            used[e.order()] = true;
            ORDER[e.order()] = e.index();
        }
        int eg = 0, pd = 0;
        for (int n : ORDER) {
            CODES[n] = ALL[n].ponder()
                    ? String.format(Locale.ROOT, "PD%03d", ++pd)
                    : String.format(Locale.ROOT, "EG%03d", ++eg);
        }
    }

    static int[] order() { return ORDER.clone(); }
    static String code(int n) { return valid(n) ? CODES[n] : ""; }
    public static String code(ResourceLocation id) { return code(index(id)); }
    static int group(int n) { return ALL[n].group(); }
    static int steps(int n) { return ALL[n].steps(); }
    static boolean manual(int n) { return ALL[n].manual(); }
    static boolean confirm(int n) { return valid(n) && ALL[n].confirm(); }
    public static boolean confirm(ResourceLocation id) { return confirm(index(id)); }

    // The server and the HUD never need to load the handbook's localized unlock clues.
    private static final class Hints {
        static final Map<String, String[]> ALL_HINTS;
        static {
            try (var in = new InputStreamReader(Objects.requireNonNull(GuideCatalog.class
                    .getResourceAsStream("/assets/sdbf_guide/unlock_hints.json")), StandardCharsets.UTF_8)) {
                ALL_HINTS = new Gson().fromJson(in, new TypeToken<Map<String, String[]>>() {}.getType());
            } catch (IOException e) { throw new UncheckedIOException(e); }
        }
    }
    static String hint(int n) { return Hints.ALL_HINTS.get(ALL[n].target())[0]; }
    static String hintEn(int n) { return Hints.ALL_HINTS.get(ALL[n].target())[1]; }
}
