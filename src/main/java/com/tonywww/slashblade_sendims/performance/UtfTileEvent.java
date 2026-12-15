package com.tonywww.slashblade_sendims.performance;

import java.util.concurrent.CompletableFuture;
import jdk.jfr.Category;
import jdk.jfr.Enabled;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;

/** Opt-in JFR diagnostics for expensive terrain tile loads, coalesced requests and retirement. */
@Name("sendims.UtfTile")
@Category({"Minecraft", "World Generation"})
@Label("UTF terrain tile")
@Enabled(false)
public final class UtfTileEvent extends Event {
    public int tileX;
    public int tileZ;
    public String operation;

    public static void record(int x, int z, String operation) {
        UtfTileEvent e = new UtfTileEvent();
        if (!e.isEnabled()) return;
        e.tileX = x;
        e.tileZ = z;
        e.operation = operation;
        e.commit();
    }

    public static void track(int x, int z, CompletableFuture<?> task) {
        if (!new UtfTileEvent().isEnabled()) return;
        record(x, z, "start");
        task.whenComplete((tile, failure) -> record(x, z, failure == null ? "ready" : "failed"));
    }
}
