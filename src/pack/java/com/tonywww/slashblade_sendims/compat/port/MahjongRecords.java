package com.tonywww.slashblade_sendims.compat.port;

import com.themahjong.yaku.WinResult;
import java.util.ArrayDeque;
import java.util.List;

/** Bounded identity queue shared by score calculation and the delayed award animation. */
public final class MahjongRecords {
    private MahjongRecords() {}
    private static final int SDBF_RECORD_LIMIT = 128;
    private static ArrayDeque<Object[]> sdbf$records;

    public static synchronized void sdbf$store(WinResult result, List<String> extras) {
        if (sdbf$records == null) sdbf$records = new ArrayDeque<>();
        sdbf$records.addFirst(new Object[] {result, extras});
        while (sdbf$records.size() > SDBF_RECORD_LIMIT) sdbf$records.removeLast();
    }

    @SuppressWarnings("unchecked")
    public static synchronized List<String> sdbf$extraYaku(WinResult result) {
        if (result == null || sdbf$records == null) return List.of();
        for (Object[] entry : sdbf$records) {
            if (entry[0] == result) return (List<String>) entry[1];
        }
        return List.of();
    }
}
