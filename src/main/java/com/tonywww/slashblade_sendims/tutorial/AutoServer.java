package com.tonywww.slashblade_sendims.tutorial;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.guide.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.*;
import static com.tonywww.slashblade_sendims.tutorial.AutoRules.*;

/** No command text, player selector, step or completion status is accepted from the client. */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class AutoServer {
    static final int BASE = 0, CHANGE = 1, ACTION = 2, STATUS = 3, CARD = 4, ACTIVE = 5, WAITING = 6,
        REJECT = 7, VISITED = 8, DONE = 9, LANDMARK = 10, PAUSED = 11, HISTORY = 12, PENDING = 13,
        UNLOCK = 14, READ = 15, BOOK = 16;
    static final int OFFER = 0, USE = 1, EXPAND = 2, LATER = 3, PREV = 4,
        DISCOVER = 5, BROWSE = 6, SCENE_READ = 7;
    static final int AUTO = 0, TIPS = 1, MANUAL = 2;
    private static final int MAX_HISTORY = 32;
    static final String PREFIX = "sdbf_guide.auto.";
    static final String[] MODES = {"auto", "tips", "manual"};

    private static final String DIM_TOFU = "tofucraft:tofu_world";
    private static final String DIM_DEEP1 = "sdbf:deep_realm_level_1";
    private static final String DIM_TWILIGHT = "twilightforest:twilight_forest";
    private static final String ADV_MAZE = "twilightforest:progress_lich";

    // Completion chains normally accept skips. JEI lessons require a completed or fully read prerequisite.
    private static final Map<Integer, int[]> AFTER_DONE = Map.ofEntries(
        Map.entry(QUEST_BOOK, new int[]{AZALEA_TREE}),
        Map.entry(FIND_ITEMS, new int[]{JEI_NEARBY}),
        Map.entry(TOWN_GUIDE, new int[]{TERRA_INTRO}),
        Map.entry(TERRA_INTRO, new int[]{VACANT_ROOM}),
        Map.entry(BLADE_MOVES, new int[]{BLADE_COMBO_A}),
        Map.entry(BLADE_COMBO_A, new int[]{BLADE_COMBO_B}),
        Map.entry(BLADE_COMBO_B, new int[]{BLADE_COMBO_C}),
        Map.entry(BLADE_COMBO_C, new int[]{BLADE_PHANTOM}),
        Map.entry(BLADE_PHANTOM, new int[]{BLADE_SPECIAL}),
        Map.entry(BLADE_SPECIAL, new int[]{BLADE_AERIAL}),
        Map.entry(TETRA_ARMOR, new int[]{ARMOR_MATH}),
        Map.entry(UMA_INTRO, new int[]{UMA_PEDESTAL, UMA_SUMMON}),
        Map.entry(SKELETRON, new int[]{DEEP_DUNGEON}),
        Map.entry(CASTLE_ROUTES, new int[]{CASTLE_KEYS}),
        Map.entry(COAL_POWER, new int[]{COAL_PONDER}),
        Map.entry(ROCKET_OXYGEN, new int[]{OXYGEN_PONDER, OXYGEN_LOADER}),
        Map.entry(OXYGEN_LOADER, new int[]{SPACE_BREATHING}),
        Map.entry(ABYDOS, new int[]{TITAN_ROUTES})
    );

    private static SimpleChannel network;
    record Frame(int kind, int n, Set<Integer> values) {}
    record Request(int kind, int n) {}

    static void register(SimpleChannel channel, int nextId) {
        network = channel;
        channel.registerMessage(nextId++, Frame.class, (m, b) -> {
            b.writeVarInt(m.kind); b.writeVarInt(m.n);
            b.writeVarIntArray(m.values.stream().mapToInt(Integer::intValue).toArray());
        }, b -> {
            int kind = b.readVarInt(), n = b.readVarInt();
            Set<Integer> values = new HashSet<>();
            for (int v : b.readVarIntArray(512)) values.add(v);
            return new Frame(kind, n, values);
        }, (m, c) -> {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AutoClient.receive(m)));
            c.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        channel.registerMessage(nextId, Request.class, (m, b) -> { b.writeVarInt(m.kind); b.writeVarInt(m.n); },
            b -> new Request(b.readVarInt(), b.readVarInt()), (m, c) -> {
                ServerPlayer player = c.get().getSender();
                if (player != null) c.get().enqueueWork(() -> request(player, m));
                c.get().setPacketHandled(true);
            }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    static void send(int kind, int n) { network.sendToServer(new Request(kind, n)); }
    private static void push(ServerPlayer p, int kind, int n, Set<Integer> values) {
        network.send(PacketDistributor.PLAYER.with(() -> p), new Frame(kind, n, values));
    }
    private static void push(ServerPlayer p, int kind, int n) { push(p, kind, n, Set.of()); }

    private static final class Session {
        Set<Integer> ready = Set.of();
        int changed = -1, lastScan = -100, lastRequest = -10, lastAction = -1, lastIndex = -1;
        int mode;
        boolean launching, paused;
        long chunk = Long.MIN_VALUE;
        ResourceLocation dimension;
    }

    private static final Map<UUID, Session> PLAYERS = new HashMap<>();
    private static Session get(ServerPlayer p) { return PLAYERS.get(p.getUUID()); }

    private static CompoundTag child(CompoundTag tag, String key) {
        if (!tag.contains(key, 10)) tag.put(key, new CompoundTag());
        return tag.getCompound(key);
    }

    private static CompoundTag data(ServerPlayer p) {
        return child(child(p.getPersistentData(), Player.PERSISTED_NBT_TAG), "sdbf_auto");
    }

    private static Set<Integer> keys(CompoundTag tag) {
        Set<Integer> ids = new HashSet<>();
        for (String k : tag.getAllKeys()) if (BY_ID.containsKey(k)) ids.add(BY_ID.get(k));
        return ids;
    }

    public static boolean inCatalog(ResourceLocation id) { return valid(index(id)); }

    /** Non-pack datapack guides keep their original access rules. */
    public static boolean unlocked(ServerPlayer p, ResourceLocation id) {
        return !inCatalog(id) || data(p).getCompound("unlocked").contains(id.toString());
    }

    private static boolean unlocked(ServerPlayer p, int n) {
        return valid(n) && data(p).getCompound("unlocked").contains(ALL[n].target());
    }

    private static boolean isRead(ServerPlayer p, int n) {
        return valid(n) && data(p).getCompound("read").contains(ALL[n].target());
    }

    private static boolean doneOrRead(ServerPlayer p, int n) {
        return GuideProgress.status(p, ALL[n].id()) == GuideProgress.DONE || isRead(p, n);
    }

    /** Practice guides count as completed when done, skipped, or read in Handbook; Ponder when watched/read. */
    private static boolean completed(ServerPlayer p, int n) {
        if (!valid(n)) return false;
        Entry e = ALL[n];
        if (e.ponder()) return isRead(p, n);
        return GuideProgress.finished(p, e.id()) || isRead(p, n);
    }

    /** Build bitset of inventory-watched guides that still need scanning for this player. */
    private static BitSet neededInventory(ServerPlayer p, CompoundTag d) {
        BitSet needed = (BitSet) INVENTORY_MASK.clone();
        var unlocked = d.getCompound("unlocked");
        var read = d.getCompound("read");
        for (int n = needed.nextSetBit(0); n >= 0; n = needed.nextSetBit(n + 1)) {
            Entry e = ALL[n];
            if (GuideCatalog.manual(n)) {
                if (unlocked.contains(e.target())) needed.clear(n);
            } else {
                if (GuideProgress.finished(p, e.id()) || read.contains(e.target())) needed.clear(n);
            }
        }
        return needed;
    }

    private static Set<Integer> computeReady(ServerPlayer p, CompoundTag d) {
        BitSet needed = neededInventory(p, d);
        Set<Integer> scanned = needed.isEmpty() ? new HashSet<>() : new HashSet<>(scan(p, needed));
        var timers = d.getCompound("timers");
        if (timers.getInt("worldSec") >= 300 && !unlocked(p, FIND_ITEMS)) scanned.add(TIMER_WORLD_5M);
        if (timers.getInt("tofuSec") >= 120 && !completed(p, TETRA_ARMOR)) scanned.add(TIMER_TOFU_2M);
        return scanned;
    }

    private static void grant(CompoundTag unlocked, int n, Set<Integer> added) {
        String key = ALL[n].target();
        if (!unlocked.contains(key)) {
            unlocked.putBoolean(key, true);
            added.add(n);
        }
    }

    private static void grantGroup(CompoundTag unlocked, Entry e, Set<Integer> added) {
        grant(unlocked, e.index(), added);
        for (int other : e.related()) grant(unlocked, other, added);
    }

    // Old hint/skip records show exposure, never a completed reading.
    private static void migrate(ServerPlayer p, CompoundTag d) {
        if (d.getBoolean("bookMigrated")) return;
        var unlocked = child(d, "unlocked");
        var read = child(d, "read");
        Set<Integer> known = new HashSet<>();
        for (String k : List.of("visited", "hint", "later", "pending")) known.addAll(keys(d.getCompound(k)));
        for (var id : historyList(p)) if (valid(index(id))) known.add(index(id));
        for (var entry : ALL) {
            int status = entry.ponder() ? GuideProgress.NONE : GuideProgress.status(p, entry.id());
            if (status == GuideProgress.DONE) read.putBoolean(entry.target(), true);
            if (status != GuideProgress.NONE || known.contains(entry.index()))
                grantGroup(unlocked, entry, known);
        }
        d.putBoolean("bookMigrated", true);
    }

    /** Unlocking and presentation are separate. Cooldowns only throttle autoplay. */
    private static void unlock(ServerPlayer p, Entry e, boolean notify) {
        var d = data(p);
        var added = new LinkedHashSet<Integer>();
        grantGroup(child(d, "unlocked"), e, added);
        if (added.isEmpty()) return;
        push(p, UNLOCK, e.index(), added);
        Session s = get(p);
        if (!notify || s == null || s.paused || s.mode == MANUAL) return;
        for (int n : added) {
            if (!GuideCatalog.manual(n) && s.mode != TIPS) continue;
            child(d, "hint").putBoolean(ALL[n].target(), true);
            child(d, "visited").putBoolean(ALL[n].target(), true);
            clearPending(p, ALL[n].target());
            push(p, CARD, n);
        }
    }

    private static void triggerFollowUps(ServerPlayer p, int source) {
        int[] nexts = AFTER_DONE.get(source);
        if (nexts == null) return;
        if (source == FIND_ITEMS && !doneOrRead(p, source)) return;
        for (int target : nexts) {
            if (!valid(target) || unlocked(p, target)) continue;
            Entry e = ALL[target];
            if (!e.ponder() && !GuideCatalog.manual(target)) queuePending(p, target);
            else unlock(p, e, true);
        }
    }

    public static void started(ServerPlayer p, ResourceLocation id) {
        int n = index(id);
        if (valid(n)) unlock(p, ALL[n], false);
    }

    public static void read(ServerPlayer p, ResourceLocation id) {
        int n = index(id);
        if (!valid(n) || !unlocked(p, id)) return;
        var read = child(data(p), "read");
        if (read.contains(id.toString())) return;
        read.putBoolean(id.toString(), true);
        push(p, READ, n);
        clearPending(p, id.toString());
        // Free reading can unlock follow-ups without overwriting practice progress.
        if (n == ISLAND_HARVEST && !unlocked(p, JEI_BASICS)) queuePending(p, JEI_BASICS);
        triggerFollowUps(p, n);
    }

    private static boolean discover(ServerPlayer p, Session s, Entry e) {
        int n = e.index();
        if (!eligible(p, s, n) || e.attached()) return false;
        if (unlocked(p, n)) return true;
        var timers = data(p).getCompound("timers");
        if (n == AZALEA_TREE && !completed(p, QUEST_BOOK)) return false;
        if (n == JEI_BASICS && !doneOrRead(p, ISLAND_HARVEST)) return false;
        if (n == JEI_NEARBY && !doneOrRead(p, FIND_ITEMS)) return false;
        if (n == ISLAND_HARVEST && !data(p).getCompound("pending").contains(e.target())
                && !s.ready.contains(ISLAND_HARVEST)) return false;
        if (n == FIND_ITEMS && timers.getInt("worldSec") < 300) return false;
        if (n == TOFU_STONE && timers.getInt("tofuSec") < 60) return false;
        if (n == TETRA_ARMOR && timers.getInt("tofuSec") < 120) return false;
        if (n == DEEP_SURVEY && timers.getInt("deep1Sec") < 30) return false;
        if (n == NAMELESS_PATHS && timers.getInt("afterBladeSec") < 60) return false;
        if (n == SOUL_EXTRACTION && !completed(p, BLADE_SOUL)) return false;
        if (n == TWILIGHT_MINOSHROOM && !advancementDone(p, ADV_MAZE)) return false;
        unlock(p, e, true);
        return true;
    }

    private static void prunePending(ServerPlayer p, CompoundTag d) {
        if (!d.contains("pending", 10)) return;
        var pending = d.getCompound("pending");
        var later = d.getCompound("later");
        ResourceLocation running = GuideProgress.running(p);
        List<String> stale = new ArrayList<>();
        for (String key : pending.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            int n = index(id);
            if (!valid(n) || ALL[n].ponder() || GuideProgress.finished(p, id) || later.contains(key) || id.equals(running))
                stale.add(key);
        }
        for (String key : stale) pending.remove(key);
    }

    private static void queuePending(ServerPlayer p, int n) {
        if (!valid(n) || ALL[n].ponder()) return;
        Entry e = ALL[n];
        var d = data(p);
        if (GuideProgress.finished(p, e.id()) || d.getCompound("later").contains(e.target())
                || e.id().equals(GuideProgress.running(p))) return;
        var pending = child(d, "pending");
        if (pending.contains(e.target())) return;
        pending.putBoolean(e.target(), true);
        if (get(p) != null) push(p, PENDING, -1, keys(pending));
        if (get(p) != null) unlock(p, e, true);
    }

    private static void clearPending(ServerPlayer p, String key) {
        var d = data(p);
        if (!d.contains("pending", 10)) return;
        var pending = d.getCompound("pending");
        if (!pending.contains(key)) return;
        pending.remove(key);
        if (get(p) != null) push(p, PENDING, -1, keys(pending));
    }

    private static void status(ServerPlayer p, Session s) {
        var d = data(p);
        migrate(p, d);
        s.mode = d.getInt("mode");
        s.paused = d.getBoolean("paused");
        prunePending(p, d);
        var seen = keys(d.getCompound("hint"));
        Set<Integer> done = new HashSet<>();
        for (Entry e : ALL) if (!e.ponder() && GuideProgress.finished(p, e.id())) done.add(e.index());
        push(p, STATUS, s.mode, seen);
        push(p, UNLOCK, -1, keys(d.getCompound("unlocked")));
        push(p, READ, -1, keys(d.getCompound("read")));
        push(p, DONE, -1, done);
        push(p, WAITING, -1, keys(d.getCompound("later")));
        push(p, VISITED, -1, keys(d.getCompound("visited")));
        push(p, ACTIVE, BY_ID.getOrDefault(d.getString("auto"), -1));
        push(p, PAUSED, s.paused ? 1 : 0);
        push(p, PENDING, -1, keys(d.getCompound("pending")));
        push(p, HISTORY, GuideServer.canOpenPrevious(p) ? 1 : 0);
    }

    private static void init(ServerPlayer p, boolean onLogin) {
        Session s = new Session();
        PLAYERS.put(p.getUUID(), s);
        status(p, s);
        if (eligible(p, s)) {
            unlock(p, ALL[QUEST_BOOK], true);
            if (onLogin) {
                // A guide already unlocked in an older save may have gained a new Ponder scene.
                for (Entry entry : ALL) {
                    if (entry.related().length == 0 || !unlocked(p, entry.index())) continue;
                    for (int related : entry.related()) {
                        if (!unlocked(p, related)) unlock(p, ALL[related], true);
                    }
                }
                for (int prerequisite : AFTER_DONE.keySet()) {
                    if (completed(p, prerequisite)) triggerFollowUps(p, prerequisite);
                }
            }
            if (!unlocked(p, TWILIGHT_MINOSHROOM) && advancementDone(p, ADV_MAZE)) {
                unlock(p, ALL[TWILIGHT_MINOSHROOM], true);
            }
        }
        s.ready = computeReady(p, data(p));
        s.changed = p.getInventory().getTimesChanged();
        s.lastScan = p.tickCount;
        push(p, BASE, onLogin ? 1 : 0, s.ready);
    }

    public static void onLogin(ServerPlayer p) { init(p, true); }
    public static void onRespawn(ServerPlayer p) { init(p, false); }

    public static boolean isPaused(ServerPlayer p) {
        Session s = get(p);
        return s != null ? s.paused : data(p).getBoolean("paused");
    }

    public static void setPaused(ServerPlayer p, boolean value) {
        data(p).putBoolean("paused", value);
        Session s = get(p);
        if (s == null) return;
        s.paused = value;
        push(p, PAUSED, value ? 1 : 0);
        if (!value) {
            s.ready = computeReady(p, data(p));
            s.changed = p.getInventory().getTimesChanged();
            s.lastScan = p.tickCount;
            push(p, BASE, 0, s.ready);
        }
    }

    public static List<ResourceLocation> historyList(ServerPlayer p) {
        ListTag list = data(p).getList("history", Tag.TAG_STRING);
        List<ResourceLocation> out = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(list.getString(i));
            if (id != null) out.add(id);
        }
        return out;
    }

    public static void recordHistory(ServerPlayer p, ResourceLocation id) {
        if (id == null || GuideData.get(id) == null) return;
        String key = id.toString();
        var d = data(p);
        ListTag list = d.getList("history", Tag.TAG_STRING);
        ListTag next = new ListTag();
        for (int i = 0; i < list.size(); i++) {
            String cur = list.getString(i);
            if (!cur.equals(key)) next.add(StringTag.valueOf(cur));
        }
        next.add(StringTag.valueOf(key));
        while (next.size() > MAX_HISTORY) next.remove(0);
        d.put("history", next);
        syncHistory(p);
    }

    public static void syncHistory(ServerPlayer p) {
        if (get(p) != null) push(p, HISTORY, GuideServer.canOpenPrevious(p) ? 1 : 0);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Session s = get(p);
        if (!eligible(p, s)) return;
        String to = e.getTo().location().toString();
        if (to.equals(DIM_TOFU) && !unlocked(p, RETURN_RITUAL)) {
            unlock(p, ALL[RETURN_RITUAL], true);
        } else if (to.equals(DIM_TWILIGHT) && !unlocked(p, CASTLE_ROUTES)) {
            unlock(p, ALL[CASTLE_ROUTES], true);
        }
    }

    @SubscribeEvent
    public static void advancement(AdvancementEvent.AdvancementEarnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (!ADV_MAZE.equals(e.getAdvancement().getId().toString())) return;
        Session s = get(p);
        if (eligible(p, s) && !unlocked(p, TWILIGHT_MINOSHROOM)) {
            unlock(p, ALL[TWILIGHT_MINOSHROOM], true);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) PLAYERS.remove(p.getUUID());
    }

    @SubscribeEvent
    public static void pickup(PlayerEvent.ItemPickupEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getStack().is(Items.BAMBOO)) {
            Session s = get(p);
            if (eligible(p, s) && !unlocked(p, ISLAND_HARVEST)
                    && !data(p).getCompound("visited").contains(ALL[ISLAND_HARVEST].target())) {
                queuePending(p, ISLAND_HARVEST);
            }
        }
    }

    private static boolean eligible(ServerPlayer p, Session s) {
        return eligible(p, s, -1);
    }

    private static boolean eligible(ServerPlayer p, Session s, int n) {
        return s != null && !s.paused && p.isAlive() && !p.isSpectator()
            && (!p.isCreative() || n == TOWN_GUIDE);
    }

    private static boolean tickTimers(ServerPlayer p, Session s, CompoundTag d) {
        boolean flagsChanged = false;
        var timers = child(d, "timers");
        String dim = p.level().dimension().location().toString();

        if (!unlocked(p, FIND_ITEMS)) {
            int sec = timers.getInt("worldSec");
            if (sec < 300) {
                sec++;
                timers.putInt("worldSec", sec);
                if (sec == 300) flagsChanged = true;
            }
        }
        if (DIM_TOFU.equals(dim)) {
            if (!unlocked(p, RETURN_RITUAL)) unlock(p, ALL[RETURN_RITUAL], true);
            if (!completed(p, TOFU_STONE) || !completed(p, TETRA_ARMOR)) {
                int sec = timers.getInt("tofuSec");
                if (sec < 120) {
                    sec++;
                    timers.putInt("tofuSec", sec);
                    if (sec == 120) flagsChanged = true;
                }
                if (sec >= 60 && !unlocked(p, TOFU_STONE)) queuePending(p, TOFU_STONE);
            }
        } else if (DIM_DEEP1.equals(dim)) {
            if (!completed(p, DEEP_SURVEY)) {
                int sec = timers.getInt("deep1Sec");
                if (sec < 30) {
                    sec++;
                    timers.putInt("deep1Sec", sec);
                }
                if (sec >= 30 && !unlocked(p, DEEP_SURVEY)) queuePending(p, DEEP_SURVEY);
            }
        } else if (DIM_TWILIGHT.equals(dim)) {
            if (!unlocked(p, CASTLE_ROUTES)) unlock(p, ALL[CASTLE_ROUTES], true);
        }
        if (completed(p, TETRA_BLADE) && !unlocked(p, NAMELESS_PATHS)) {
            int sec = timers.getInt("afterBladeSec");
            if (sec < 60) {
                sec++;
                timers.putInt("afterBladeSec", sec);
            }
            if (sec >= 60) unlock(p, ALL[NAMELESS_PATHS], true);
        }
        return flagsChanged;
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        Session s = get(p);
        if (s == null || !p.isAlive() || !p.containerMenu.getCarried().isEmpty()) return;

        boolean ok = eligible(p, s);
        boolean timerFlagFlipped = false;
        if (ok && p.tickCount % 20 == 0) {
            location(p, s);
            timerFlagFlipped = tickTimers(p, s, data(p));
        }

        int changed = p.getInventory().getTimesChanged(), age = p.tickCount - s.lastScan;
        if (!timerFlagFlipped && age >= 0 && age < (changed == s.changed ? 20 : 4)) return;
        s.lastScan = p.tickCount;
        s.changed = changed;

        var d = data(p);
        Set<Integer> ready = computeReady(p, d);
        if (!ready.equals(s.ready)) {
            boolean gotBamboo = !s.ready.contains(ISLAND_HARVEST) && ready.contains(ISLAND_HARVEST);
            s.ready = ready;
            push(p, ok ? CHANGE : BASE, 0, ready);
            if (gotBamboo && ok && !unlocked(p, ISLAND_HARVEST)
                    && !d.getCompound("visited").contains(ALL[ISLAND_HARVEST].target())) {
                queuePending(p, ISLAND_HARVEST);
            }
        }
    }

    private static boolean advancementDone(ServerPlayer p, String id) {
        var adv = p.server.getAdvancements().getAdvancement(ResourceLocation.tryParse(id));
        return adv != null && p.getAdvancements().getOrStartProgress(adv).isDone();
    }

    // Only read the structure references already present in the player's current chunk, and skip once completed.
    private static void location(ServerPlayer p, Session s) {
        if (completed(p, DEEP_DUNGEON)) return;
        var dim = p.level().dimension().location();
        if (!DIM_DEEP1.equals(dim.toString())) return;
        long chunk = p.chunkPosition().toLong();
        if (s.chunk == chunk && dim.equals(s.dimension)) return;
        s.chunk = chunk; s.dimension = dim;
        var structures = p.level().registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (var structure : p.level().getChunkAt(p.blockPosition()).getAllReferences().keySet()) {
            if ("sdbf:deep_realm_1/dungeon".equals(String.valueOf(structures.getKey(structure)))) {
                push(p, LANDMARK, DEEP_DUNGEON);
                return;
            }
        }
    }

    static void action(ServerPlayer p, int i) {
        Session s = get(p);
        if (!valid(i) || !eligible(p, s) || s.lastIndex == i && p.tickCount - s.lastAction < 10) return;
        s.lastIndex = i;
        s.lastAction = p.tickCount;
        push(p, ACTION, i);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void placed(BlockEvent.EntityPlaceEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !e.getLevel().isClientSide()) {
            BitSet needed = neededInventory(p, data(p));
            if (!needed.isEmpty()) matchItems(new ItemStack(e.getPlacedBlock().getBlock()), needed, n -> action(p, n));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void block(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        BitSet needed = neededInventory(p, data(p));
        if (needed.isEmpty()) return;
        var block = e.getLevel().getBlockState(e.getPos()).getBlock();
        matchItems(new ItemStack(block), needed, n -> action(p, n));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void use(PlayerInteractEvent.RightClickItem e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            BitSet needed = neededInventory(p, data(p));
            if (!needed.isEmpty()) matchItems(e.getItemStack(), needed, n -> action(p, n));
        }
    }

    private static void request(ServerPlayer p, Request m) {
        Session s = get(p);
        if (s == null) return;
        if (m.kind == PREV) {
            if (!s.paused) GuideServer.openPrevious(p);
            return;
        }
        if (!valid(m.n)) return;
        Entry e = ALL[m.n];
        if (m.kind == DISCOVER) {
            if (!discover(p, s, e)) push(p, REJECT, m.n);
            return;
        }
        if (m.kind == SCENE_READ) {
            if (e.ponder()) read(p, e.id());
            return;
        }
        if (m.kind == BROWSE) {
            if (!s.paused && !e.ponder() && s.lastRequest != p.tickCount) {
                s.lastRequest = p.tickCount;
                GuideServer.openHandbook(p, e.id());
            }
            return;
        }
        if (m.kind == LATER) {
            if (!e.ponder() && e.id().equals(GuideProgress.running(p))) pause(p, e);
            return;
        }
        if (s.lastRequest == p.tickCount) { push(p, REJECT, m.n); return; }
        s.lastRequest = p.tickCount;
        if (!offer(p, s, m, e)) push(p, REJECT, m.n);
    }

    private static boolean offer(ServerPlayer p, Session s, Request m, Entry e) {
        if (!eligible(p, s, m.n) || s.mode == MANUAL || GuideProgress.running(p) != null
                || e.ponder() || GuideProgress.finished(p, e.id())) return false;
        var d = data(p);
        if (m.kind == EXPAND) {
            if (!unlocked(p, e.id()) || !d.getCompound("hint").contains(e.target())) return false;
            clearPending(p, e.target());
            return GuideApi.trigger(p, e.target());
        }
        if (m.kind != USE && m.kind != OFFER) return false;
        if (!discover(p, s, e) || GuideCatalog.manual(m.n) || s.mode == TIPS) return false;
        if (m.kind != USE && d.getCompound("later").contains(e.target())) return false;
        s.launching = true;
        try {
            if (!GuideApi.trigger(p, e.target())) return false;
        } finally { s.launching = false; }
        clearPending(p, e.target());
        child(d, "visited").putBoolean(e.target(), true);
        return true;
    }

    private static void pause(ServerPlayer p, Entry e) {
        child(data(p), "later").putInt(e.target(), GuideProgress.step(p, e.id()));
        clearPending(p, e.target());
        data(p).remove("auto");
        GuideServer.stop(p);
        push(p, WAITING, e.index());
        p.displayClientMessage(Component.translatable(PREFIX + "saved"), true);
    }

    /** Resume on both automatic entry and manual FTB open. Never modify replay progress. */
    public static GuideNetwork.Start resume(ServerPlayer p, GuideNetwork.Start start) {
        int n = index(start.id());
        if (!valid(n) || start.replay()) return start;
        String key = start.id().toString();
        var d = data(p);
        clearPending(p, key);
        Session s = get(p);
        if (s != null && s.launching) d.putString("auto", key);
        else if (start.manual() || !key.equals(d.getString("auto"))) d.remove("auto");
        if (s != null) push(p, ACTIVE, key.equals(d.getString("auto")) ? n : -1);
        var paused = d.getCompound("later");
        if (!paused.contains(key)) return start;
        int step = Math.max(0, paused.getInt(key));
        paused.remove(key);
        var definition = GuideData.get(start.id());
        step = definition == null ? 0 : Math.min(step, Math.max(0, definition.steps() - 1));
        GuideProgress.set(p, start.id(), GuideProgress.RUNNING, step);
        return new GuideNetwork.Start(start.id(), start.json(), step, start.manual(), false, false);
    }

    public static void progress(ServerPlayer p, ResourceLocation id, int status) {
        int n = index(id);
        if (!valid(n) || !GuideProgress.finished(p, id)) return;
        clearPending(p, id.toString());
        if (id.toString().equals(data(p).getString("auto"))) data(p).remove("auto");
        push(p, DONE, n);
        if (status == GuideProgress.DONE) {
            read(p, id);
        } else {
            // Only advance chains that accept a skip.
            triggerFollowUps(p, n);
        }
    }

    public static void manual(ServerPlayer p, ResourceLocation target) {
        var entry = GuideData.get(target);
        var current = GuideProgress.running(p);
        if (entry != null && entry.playerOpen() && valid(index(current)) && !target.equals(current)
                && current.toString().equals(data(p).getString("auto"))) pause(p, ALL[index(current)]);
    }

    public static void reset(ServerPlayer p, ResourceLocation id) {
        var d = data(p);
        for (String k : List.of("later", "hint", "visited", "pending", "unlocked", "read")) {
            if (id == null) d.remove(k);
            else d.getCompound(k).remove(id.toString());
        }
        if (id == null) {
            d.remove("history");
            d.remove("timers");
        } else if (d.contains("history", Tag.TAG_LIST)) {
            String key = id.toString();
            ListTag old = d.getList("history", Tag.TAG_STRING);
            ListTag next = new ListTag();
            for (int i = 0; i < old.size(); i++) {
                String cur = old.getString(i);
                if (!cur.equals(key)) next.add(StringTag.valueOf(cur));
            }
            d.put("history", next);
        }
        if (id == null || id.toString().equals(d.getString("auto"))) d.remove("auto");
        if (get(p) != null) status(p, get(p));
    }

    private static int togglePause(ServerPlayer p, Boolean explicit) {
        Session s = get(p);
        if (s == null) return 0;
        boolean next = explicit == null ? !s.paused : explicit;
        setPaused(p, next);
        p.sendSystemMessage(Component.translatable(PREFIX + (next ? "debug_paused" : "debug_resumed")));
        return 1;
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        var root = Commands.literal("sdbftutorial").requires(c -> c.getEntity() instanceof ServerPlayer);
        var mode = Commands.literal("mode");
        for (int i = 0; i < MODES.length; i++) {
            final int value = i;
            mode.then(Commands.literal(MODES[i]).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                Session s = get(p);
                if (s == null) return 0;
                int current = index(GuideProgress.running(p));
                if (value != AUTO && valid(current) && ALL[current].target().equals(data(p).getString("auto")))
                    pause(p, ALL[current]);
                data(p).putInt("mode", value);
                status(p, s);
                s.ready = computeReady(p, data(p));
                push(p, BASE, 0, s.ready);
                p.sendSystemMessage(Component.translatable(PREFIX + "mode", Component.translatable(PREFIX + MODES[value])));
                return 1;
            }));
        }
        var pauseCmd = Commands.literal("pause")
            .executes(c -> togglePause(c.getSource().getPlayerOrException(), null))
            .then(Commands.literal("on").executes(c -> togglePause(c.getSource().getPlayerOrException(), Boolean.TRUE)))
            .then(Commands.literal("off").executes(c -> togglePause(c.getSource().getPlayerOrException(), Boolean.FALSE)));
        e.getDispatcher().register(root
            .then(mode)
            .then(Commands.literal("book").executes(c -> {
                push(c.getSource().getPlayerOrException(), BOOK, -1);
                return 1;
            }))
            .then(pauseCmd)
            .then(Commands.literal("resume").executes(c -> togglePause(c.getSource().getPlayerOrException(), Boolean.FALSE)))
            .then(Commands.literal("prev").executes(c -> GuideServer.openPrevious(c.getSource().getPlayerOrException()) ? 1 : 0))
            .then(Commands.literal("later").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                int n = index(GuideProgress.running(p));
                if (!valid(n)) return 0;
                pause(p, ALL[n]);
                return 1;
            })));
    }
}
