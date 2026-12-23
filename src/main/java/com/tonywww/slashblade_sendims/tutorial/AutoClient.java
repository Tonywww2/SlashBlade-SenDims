package com.tonywww.slashblade_sendims.tutorial;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.guide.GuideKeys;
import com.tonywww.slashblade_sendims.client.guide.GuideRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.*;
import static com.tonywww.slashblade_sendims.tutorial.AutoRules.*;
import static com.tonywww.slashblade_sendims.tutorial.AutoServer.*;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class AutoClient {
    // Preserve existing key bindings in options.txt across migration.
    private static final KeyMapping RELATED = new KeyMapping("sdbf_tutorials.auto.open", GLFW.GLFW_KEY_HOME, PREFIX + "category");
    private static final KeyMapping PAUSE = new KeyMapping("sdbf_tutorials.auto.later", GLFW.GLFW_KEY_END, PREFIX + "category");

    @Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e) { e.register(RELATED); e.register(PAUSE); }
    }

    static final Set<Integer> ready = new HashSet<>(), done = new HashSet<>(), visited = new HashSet<>();
    static final Set<Integer> hints = new HashSet<>();
    private static final Set<Integer> waiting = new HashSet<>(), serverPending = new HashSet<>();
    private static final Set<Integer> unlocked = new HashSet<>(), read = new HashSet<>(), discovering = new HashSet<>();
    private static final Deque<Integer> notices = new ArrayDeque<>();
    private static final int NOTICE_TICKS = 160;
    private static int nextNotice, bookRevision;
    private static boolean handbookHeld;

    static int bookRevision() { return bookRevision; }
    public static boolean unlocked(int n) { return unlocked.contains(n); }
    public static boolean unread(int n) { return unlocked(n) && !read.contains(n); }
    public static int unreadCount() { return Math.max(0, unlocked.size() - read.size()); }

    public static void lockedMessage() {
        if (MC.player != null) MC.player.displayClientMessage(Component.translatable("sdbf_guide.locked"), true);
    }

    public static void sceneRead(int n) {
        if (valid(n) && ALL[n].ponder() && unlocked(n) && read.add(n)) {
            bookRevision++;
            send(SCENE_READ, n);
        }
    }

    static void playFromBook(int n) {
        if (!valid(n) || !unlocked(n)) { lockedMessage(); return; }
        if (debugPaused) {
            MC.player.displayClientMessage(Component.translatable(PREFIX + "debug_paused"), true);
            return;
        }
        if (card == n) card = -1;
        if (ALL[n].ponder()) {
            if (net.minecraftforge.fml.ModList.get().isLoaded("ponder")) Storyboards.open(ALL[n].id());
        } else send(BROWSE, n);
    }

    private static final Map<Integer, Candidate> pending = new HashMap<>();
    private static Set<Integer> context = Set.of();
    private record Candidate(int n, int priority, int at) {}
    private static int time, next, unsafe, requested = -1, deadline, card = -1, life, active = -1,
        automatic = -1, version, idle, mode = MANUAL, selected = -1, clearTicks, afterGuide;
    private static boolean replay, initialized, rocketPickup, debugPaused, joinPending, hasPrevGuide;
    private static Screen lastScreen;
    private static final Minecraft MC = Minecraft.getInstance();

    private static void replace(Set<Integer> target, Set<Integer> values) {
        target.clear(); target.addAll(values);
    }

    public static boolean isDebugPaused() { return debugPaused; }
    public static boolean hasPreviousGuide() { return hasPrevGuide; }
    public static void requestPreviousGuide() {
        if (!debugPaused && initialized) send(PREV, 0);
    }

    private static boolean allowGameMode(LocalPlayer p, int n) {
        return p != null && !p.isSpectator() && (!p.isCreative() || n == TOWN_GUIDE);
    }

    /** True only while this guide still needs client-side observation (crosshair / screen / held-item). */
    static boolean needsWatch(int n) {
        if (!valid(n) || ALL[n].attached() || done.contains(n) || read.contains(n)) return false;
        if (ALL[n].ponder() && !net.minecraftforge.fml.ModList.get().isLoaded("ponder")) return false;
        return !(GuideCatalog.manual(n) && (unlocked(n) || hints.contains(n)));
    }

    static void receive(Frame m) {
        int n = m.n();
        switch (m.kind()) {
            case STATUS -> {
                rocketPickup = false;
                mode = n; replace(hints, m.values());
                pending.clear(); card = requested = -1;
                discovering.clear(); notices.clear(); nextNotice = 0;
            }
            case UNLOCK -> {
                if (n < 0) replace(unlocked, m.values());
                else unlocked.addAll(m.values());
                discovering.removeAll(m.values());
                bookRevision++;
            }
            case READ -> {
                bookRevision++;
                if (n < 0) replace(read, m.values());
                else {
                    read.add(n);
                    if (card == n) card = -1;
                    notices.remove(n);
                }
            }
            case BOOK -> HandbookScreen.open();
            case ACTIVE -> {
                automatic = n;
                if (automatic >= 0 && automatic == active) {
                    idle = time;
                    version = GuideRuntime.version();
                }
            }
            case BASE -> {
                rocketPickup = false;
                replace(ready, m.values());
                selected = -1; initialized = true;
                context = Set.of(); AutoContext.reset();
                if (n == 1) joinPending = true;
                if (GuideRuntime.active()) {
                    idle = time;
                    version = GuideRuntime.version();
                }
            }
            case CHANGE -> {
                for (int i : m.values()) if (!ready.contains(i) && valid(i)
                    && i != JEI_BASICS && i != ISLAND_HARVEST && i != AZALEA_TREE) {
                    if (i == ROCKET_OXYGEN) {
                        rocketPickup = !waiting.contains(i) && !suppressed(i);
                        if (rocketPickup && !unlocked(i) && discovering.add(i)) send(DISCOVER, i);
                        continue;
                    }
                    int weight = 2;
                    if (i == TERRA_COINS || i == BLADE_STAMINA || i == UMA_INTRO) weight = 1;
                    else if (i == RIFT_PLACER_USE) weight = ready.contains(RIFT_PLACER_PONDER) && !waiting.contains(RIFT_PLACER_USE) ? 7 : 2;
                    else if (i == UMA_GODDESS || i == UMA_TRAINING || i == UMA_FINALIZE || i == UMA_SKILL || i == UMA_FACTORS || i == BEE_SANCTUM) weight = 3;
                    offer(i, weight);
                }
                replace(ready, m.values());
            }
            case ACTION -> offer(n, 8);
            case LANDMARK -> { if (!waiting.contains(n)) offer(n, 7); }
            case CARD -> {
                hints.add(n); visited.add(n);
                serverPending.remove(n);
                if (n == QUEST_BOOK) joinPending = false;
                if (requested == n) requested = -1;
                pending.remove(n);
                if (unread(n) && !notices.contains(n)) notices.addLast(n);
            }
            case REJECT -> { discovering.remove(n); if (requested == n) requested = -1; }
            case WAITING -> {
                if (n < 0) replace(waiting, m.values());
                else {
                    waiting.add(n); serverPending.remove(n);
                    if (n == QUEST_BOOK) joinPending = false;
                    pending.clear(); next = time + 900;
                }
            }
            case DONE -> {
                if (n < 0) replace(done, m.values());
                else {
                    done.add(n); waiting.remove(n); serverPending.remove(n);
                    if (n == QUEST_BOOK) joinPending = false;
                    pending.clear();
                }
            }
            case VISITED -> replace(visited, m.values());
            case PAUSED -> {
                debugPaused = n != 0;
                if (debugPaused) { pending.clear(); card = requested = -1; }
            }
            case HISTORY -> hasPrevGuide = n != 0;
            case PENDING -> replace(serverPending, m.values());
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        ready.clear(); visited.clear(); done.clear(); hints.clear(); waiting.clear(); pending.clear(); serverPending.clear();
        unlocked.clear(); read.clear(); discovering.clear(); notices.clear(); nextNotice = 0;
        handbookHeld = false;
        time = next = unsafe = idle = clearTicks = afterGuide = 0;
        automatic = active = requested = card = selected = -1;
        context = Set.of(); rocketPickup = false; initialized = false; replay = false;
        debugPaused = false; joinPending = false; hasPrevGuide = false; mode = MANUAL; lastScreen = null;
        AutoContext.reset();
    }

    public static void started(ResourceLocation id, boolean manual, boolean playing) {
        active = index(id);
        notices.remove(active);
        if (active == ROCKET_OXYGEN) rocketPickup = false;
        if (active == QUEST_BOOK) joinPending = false;
        replay = playing;
        if (manual || playing) automatic = -1;
        if (valid(active) && !playing) {
            waiting.remove(active);
            serverPending.remove(active);
            visited.add(active);
        }
        idle = time; version = GuideRuntime.version();
        card = requested = -1; pending.clear();
        if (!playing) next = time + 900;
    }

    private static boolean suppressed(int n) {
        return !valid(n) || ALL[n].attached() || done.contains(n)
            || read.contains(n) && !waiting.contains(n)
            || ALL[n].ponder() && !net.minecraftforge.fml.ModList.get().isLoaded("ponder")
            || (GuideCatalog.manual(n) || mode == TIPS) && (hints.contains(n) || unlocked(n));
    }

    // 1–5 inventory, 6 deliberate selection, 7 observed activity, 8 use/place, 9 matching screen.
    static void offer(int n, int priority) {
        if (debugPaused || !valid(n) || !allowGameMode(MC.player, n)
                || suppressed(n) || waiting.contains(n) && priority < 6) return;
        // Record the trigger edge even during another guide, in quiet mode or on cooldown.
        if (!unlocked(n) && validHere(n, MC.player) && discovering.add(n)) send(DISCOVER, n);
        if (mode == MANUAL || GuideCatalog.manual(n) || mode == TIPS) return;
        if (GuideRuntime.active() || card >= 0 || requested >= 0) {
            if (n == active && priority >= 6) idle = time;
            return;
        }
        if (time < next && priority < 6 && n != ROCKET_OXYGEN) return;
        Candidate prev = pending.get(n);
        if (prev == null || prev.priority < priority) pending.put(n, new Candidate(n, priority, time));
    }

    static boolean seen(int n) { return done.contains(n) || visited.contains(n); }
    static boolean learned(int n) { return done.contains(n) || read.contains(n); }

    private static boolean validHere(int n, LocalPlayer p) {
        if (p == null) return false;
        String dim = p.level().dimension().location().toString();
        if (n == TWILIGHT_PORTAL) return p.level().dimension() == Level.OVERWORLD;
        if (n == CLOUD_MINER) return "twilightforest:twilight_forest".equals(dim);
        if (n == DEEP_SURVEY) return "sdbf:deep_realm_level_1".equals(dim);
        return true;
    }

    private static int pickServerPending(LocalPlayer p) {
        if (serverPending.isEmpty()) return -1;
        int[] ordered = {AZALEA_TREE, ISLAND_HARVEST, JEI_BASICS};
        for (int n : ordered) {
            if (serverPending.contains(n) && canTriggerPending(n, p)) return n;
        }
        int best = -1;
        for (int n : serverPending) {
            if (canTriggerPending(n, p) && (best < 0 || n < best)) best = n;
        }
        return best;
    }

    private static boolean canTriggerPending(int n, LocalPlayer p) {
        if (!allowGameMode(p, n) || suppressed(n) || waiting.contains(n) || !validHere(n, p)) return false;
        if (n == JEI_BASICS && !net.minecraftforge.fml.ModList.get().isLoaded("jei")) return false;
        return true;
    }

    private static void choose(LocalPlayer p) {
        if (requested >= 0 && time >= deadline) requested = -1;
        if (requested >= 0 || card >= 0 || GuideRuntime.active() || debugPaused) return;
        if (joinPending) {
            if (done.contains(QUEST_BOOK) || waiting.contains(QUEST_BOOK) || suppressed(QUEST_BOOK)) {
                joinPending = false;
            } else if (allowGameMode(p, QUEST_BOOK) && MC.screen == null && clearTicks >= 10 && time >= afterGuide) {
                joinPending = false;
                requested = QUEST_BOOK; deadline = time + 100;
                send(OFFER, QUEST_BOOK);
                return;
            }
        }
        if (MC.screen == null && clearTicks >= 10 && time >= afterGuide) {
            int queued = pickServerPending(p);
            if (queued >= 0) {
                requested = queued; deadline = time + 100;
                send(OFFER, queued);
                return;
            }
        }
        if (rocketPickup && MC.screen == null && allowGameMode(p, ROCKET_OXYGEN)) {
            rocketPickup = false;
            if (ready.contains(ROCKET_OXYGEN)) offer(ROCKET_OXYGEN, 5);
        }
        if (pending.isEmpty()) return;
        Candidate best = null;
        int score = -1;
        var it = pending.values().iterator();
        while (it.hasNext()) {
            Candidate c = it.next();
            int n = c.n;
            if (!allowGameMode(p, n) || suppressed(n) || !validHere(n, p) || c.priority < 6 && !ready.contains(n)
                || c.priority == 9 && !context.contains(n)
                || time - c.at > 1200 && c.priority < 8) { it.remove(); continue; }
            if (MC.screen != null && !context.contains(n)) continue;
            int weight = c.priority;
            if (weight > score || weight == score && (best == null || c.at > best.at || c.at == best.at && n < best.n)) {
                best = c; score = weight;
            }
        }
        if (best == null || time - best.at < (best.priority == 9 ? 5 : 10)) return;
        pending.clear();
        requested = best.n; deadline = time + 100;
        send(best.priority >= 6 ? USE : OFFER, best.n);
    }

    private static boolean blockingScreen() {
        Screen s = MC.screen;
        return s instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen
            || s instanceof net.minecraft.client.gui.screens.LevelLoadingScreen
            || s instanceof net.minecraft.client.gui.screens.ProgressScreen
            || s instanceof net.minecraft.client.gui.screens.GenericDirtMessageScreen
            || s instanceof net.minecraft.client.gui.screens.DeathScreen
            || s instanceof net.minecraft.client.gui.screens.PauseScreen;
    }

    static boolean unsafe() {
        var p = MC.player;
        return p == null || !p.isAlive() || p.isSleeping() || p.isFallFlying() || p.fallDistance > 2.5
            || p.hurtTime > 0 || time < unsafe || blockingScreen()
            || MC.screen instanceof net.minecraft.client.gui.screens.ChatScreen;
    }

    private static boolean ponderOpen() {
        return MC.screen != null && net.minecraftforge.fml.ModList.get().isLoaded("ponder") && Storyboards.showing(MC.screen);
    }

    public static boolean frozen() {
        return debugPaused || MC.screen instanceof HandbookScreen || ponderOpen() || blockingScreen()
            || automatic >= 0 && automatic == active && unsafe();
    }

    @SubscribeEvent
    public static void attack(net.minecraftforge.event.entity.player.AttackEntityEvent e) {
        if (e.getEntity() == MC.player) unsafe = time + 100;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || MC.player == null || MC.level == null || MC.isPaused()) return;
        // Dispatch once, before the displayed notification can expire or be replaced.
        boolean clicked = false;
        while (GuideKeys.HANDBOOK.consumeClick()) clicked = true;
        if (clicked && !handbookHeld && MC.screen == null && !openNotice()) HandbookScreen.open();
        handbookHeld = GuideKeys.HANDBOOK.isDown();
        time++;
        LocalPlayer p = MC.player;
        if (!GuideRuntime.active()) {
            if (active >= 0) {
                active = -1;
                afterGuide = time + 10;
            }
        }
        if (p.hurtTime > 0) unsafe = time + 100;
        if (frozen()) {
            clearTicks = 0;
            idle++;
            return;
        }
        clearTicks = MC.screen == null ? Math.min(clearTicks + 1, 100) : 0;
        if (noticeVisible() && MC.isWindowActive() && --life <= 0) {
            card = -1;
            nextNotice = time + 10;
        }
        if (!initialized || p.isSpectator()) {
            pending.clear(); return;
        }
        boolean changed = lastScreen != MC.screen;
        if (changed || time % 5 == 0) {
            Set<Integer> now = AutoContext.current(p, MC.screen, lastScreen);
            for (int i : now) if (!context.contains(i) || changed && MC.screen != null)
                offer(i, MC.screen == null ? 7 : 9);
            context = now;
            lastScreen = MC.screen;
        }
        if (MC.screen == null && !p.isCreative()) {
            int slot = p.getInventory().selected;
            if (slot != selected) {
                if (selected >= 0) {
                    matchItems(p.getMainHandItem(), null, n -> {
                        if (needsWatch(n)) offer(n, 6);
                    });
                }
                selected = slot;
            }
        } else selected = -1;

        if (GuideRuntime.active()) {
            pending.clear();
            if (automatic == active && valid(active) && !replay) {
                int v = GuideRuntime.version();
                boolean preparing = active == ROCKET_OXYGEN && (MC.screen instanceof CraftingScreen
                    || MC.screen instanceof AnvilScreen
                    || MC.screen instanceof InventoryScreen
                    || MC.screen instanceof AbstractFurnaceScreen<?>);
                if (preparing || GuideRuntime.waitingForConfirmation() || version != v
                    || context.contains(active) && MC.screen != null) idle = time;
                version = v;
                if (time - idle >= 400) { send(LATER, active); idle = time; }
            }
            return;
        }
        if (joinPending && !unlocked(QUEST_BOOK) && allowGameMode(p, QUEST_BOOK) && discovering.add(QUEST_BOOK))
            send(DISCOVER, QUEST_BOOK);
        if (mode == MANUAL || unsafe() || !p.containerMenu.getCarried().isEmpty() || !MC.isWindowActive() || AutoContext.typing()) return;
        if (mode == AUTO) choose(p);
        if (card < 0 && requested < 0 && time >= nextNotice && time >= afterGuide) {
            while (!notices.isEmpty()) {
                int n = notices.removeFirst();
                if (!unread(n)) continue;
                card = n;
                life = NOTICE_TICKS;
                break;
            }
        }
    }

    private static int related() {
        if (!valid(active) || !GuideRuntime.active()) return -1;
        for (int n : ALL[active].related()) if (ALL[n].ponder() && net.minecraftforge.fml.ModList.get().isLoaded("ponder")) return n;
        return -1;
    }

    public static String opener(String text) {
        if (active == TOWN_GUIDE && !GuideRuntime.isReviewMode() && !read.contains(TERRA_INTRO) && GuideRuntime.shownIndex() == 0)
            return text + "\n" + Component.translatable(PREFIX + "town").getString();
        if (active != COAL_POWER || automatic != active || replay || GuideRuntime.shownIndex() != 0 || MC.screen != null) return text;
        if ("打开 Ad Astra 的 [燃煤发电机]。".equals(text)) return "把 Ad Astra 的 [燃煤发电机] 放到机器旁，按 [右键] 打开，并备好 [煤炭] 或 [木炭]。";
        if ("Open the Ad Astra [Coal Generator].".equals(text)) return "Place the Ad Astra [Coal Generator] next to your machine, [Right-Click] to open it, and bring [Coal] or [Charcoal].";
        return text;
    }

    private static boolean noticeVisible() {
        return card >= 0 && !GuideRuntime.active() && !MC.options.hideGui && !unsafe() && !frozen()
                && !(MC.screen != null && MC.screen.getFocused() instanceof EditBox) && !AutoContext.typing();
    }

    private static boolean openNotice() {
        if (!noticeVisible()) return false;
        int n = card;
        card = -1;
        nextNotice = time + 10;
        if (ALL[n].ponder()) {
            if (net.minecraftforge.fml.ModList.get().isLoaded("ponder")) Storyboards.open(ALL[n].id());
        } else send(EXPAND, n);
        return true;
    }

    private static boolean key(int key, int scan) {
        if (debugPaused || blockingScreen() || ponderOpen() || MC.screen instanceof HandbookScreen
                || MC.screen instanceof net.minecraft.client.gui.screens.ChatScreen
                || MC.screen != null && MC.screen.getFocused() instanceof EditBox || AutoContext.typing()) return false;
        // IN_GAME mappings are only queued in the world. Handle notices over containers here.
        if (MC.screen != null && GuideKeys.HANDBOOK.matches(key, scan) && openNotice()) return true;
        if (GuideKeys.isPrev(key, scan)) {
            requestPreviousGuide();
            return true;
        }
        if (PAUSE.matches(key, scan)) {
            if (card >= 0) { card = -1; return true; }
            if (valid(active) && !replay && GuideRuntime.active()) { send(LATER, active); return true; }
        }
        if (RELATED.matches(key, scan)) {
            int n = related();
            if (!valid(n)) return false;
            Storyboards.open(ALL[n].id());
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void key(InputEvent.Key e) {
        if (MC.screen == null && e.getAction() == GLFW.GLFW_PRESS) key(e.getKey(), e.getScanCode());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void screenKey(ScreenEvent.KeyPressed.Pre e) {
        if (key(e.getKeyCode(), e.getScanCode())) e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void hud(RenderGuiEvent.Post e) { if (MC.screen == null) draw(e.getGuiGraphics()); }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void screen(ScreenEvent.Render.Post e) { draw(e.getGuiGraphics()); }

    private static void draw(GuiGraphics g) {
        if (noticeVisible()) drawNotice(g);
    }

    // Lightweight, modeless HUD. No screen, focus change, extra texture or mouse capture.
    private static void drawNotice(GuiGraphics g) {
        var font = MC.font;
        String title = (MC.getLanguageManager().getSelected().startsWith("zh")
                ? ALL[card].zh() : ALL[card].en())[0];
        String key = GuideKeys.HANDBOOK.getTranslatedKeyMessage().getString();
        String view = Component.translatable(PREFIX + "view").getString();
        int keyWidth = font.width(key) + 10;
        int actions = keyWidth + font.width(view) + 16;
        int width = Math.min(g.guiWidth() - 16, Math.max(218, Math.min(304, 43 + font.width(title) + actions)));
        int height = font.lineHeight * 2 + 16;
        int x = (g.guiWidth() - width) / 2;
        int y = g.guiHeight() - Math.max(54, g.guiHeight() * 24 / 100) - height;
        int right = x + width, keyX = right - actions, mid = y + height / 2;
        g.pose().pushPose();
        g.pose().translate(0, Math.max(0, life - NOTICE_TICKS + 5), 520);
        g.fill(x, y, right, y + height, 0xf31c2224);
        g.fill(x, y, x + 2, y + height, 0xfff6df44);
        g.fill(x, y + height - 1, x + width * life / NOTICE_TICKS, y + height, 0xfff6df44);
        HandbookScreen.drawBook(g, x + 10, mid - 8, 16, 0xfff6df44);
        g.drawString(font, Component.translatable(PREFIX + "unlocked"), x + 34, y + 6, 0xfff6df44, false);
        g.drawString(font, font.plainSubstrByWidth(title, width - actions - 39), x + 34, mid + 2, 0xfff7f9f7, false);
        g.fill(keyX, mid - 6, keyX + keyWidth, mid + 7, 0xfff3f6f5);
        g.drawString(font, key, keyX + 5, mid - 4, 0xff182026, false);
        g.drawString(font, view, keyX + keyWidth + 5, mid - 4, 0xfff3f6f5, false);
        g.pose().popPose();
    }
}
