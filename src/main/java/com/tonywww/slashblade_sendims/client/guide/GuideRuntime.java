package com.tonywww.slashblade_sendims.client.guide;

import com.tonywww.slashblade_sendims.tutorial.AutoClient;
import com.mojang.blaze3d.platform.InputConstants;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.guide.GuideNetwork;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModList;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * 客户端的教程状态：当前教程、当前步骤和进入步骤的时间。
 * 教程由服务端开始（命令、触发器、脚本）；换步骤、完成、跳过时回报服务端，只在变化时发包。
 * 没有教程时所有事件第一行就返回。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class GuideRuntime {
    private GuideRuntime() {
    }

    private static GuideDefinition guide;
    private static boolean replay;
    private static boolean reviewMode;
    private static boolean reviewStep;
    /** 只为正在实操的那一步锁存；回看过往步骤不消费这个状态。 */
    private static boolean confirmed;
    private static ResourceLocation suspendedGuide;
    private static int suspendedStep;
    private static int heldArrow = GLFW.GLFW_KEY_UNKNOWN;
    private static int step = -1;
    private static int maxStep;
    private static long stepStart;
    private static long frozenAt;
    /** 判定每次换步骤加一，瞬时条件据此重新取基准。 */
    private static int version;

    /**
     * 界面上显示的步骤。判定随时往前走，不漏掉连着做的动作；显示在每步完成后停一下打勾，再跟上来。
     * shown < step 或 finished 时，眼前这一步已经完成。
     */
    private static int shown = -1;
    private static final int HOLD = 20, HOLD_SHORT = 10;
    /** 打勾还要停留的 tick 数和总数。按 → 翻过的文字页、停留期间又完成的步骤用短的。 */
    private static int hold, holdTotal;
    /** 最后一步已经完成，等打勾显示完再结束。 */
    private static boolean finished;
    /** 眼前显示的步骤每换一次加一，线框和卡片据此重新排版。 */
    private static int view;
    /** 眼前这一步开始显示、打上勾的时间。 */
    private static long viewStart, checkedAt;

    private static final Map<Integer, ItemStack> SNAPSHOTS = new HashMap<>();
    /** 最近一次按下的键或鼠标键（给 key 条件用）和时间。 */
    private static InputConstants.Key lastInput;
    private static long lastInputTime;

    public static boolean active() {
        return guide != null;
    }

    static GuideDefinition guide() {
        return guide;
    }

    public static int stepIndex() {
        return step;
    }

    public static boolean isReviewMode() {
        return reviewMode;
    }

    public static boolean isReviewingStep() {
        return reviewStep;
    }

    public static boolean waitingForConfirmation() {
        return guide != null && guide.confirm && !reviewMode && (confirmed || reviewStep);
    }

    static boolean showsNext() {
        return hold > 0 || reviewMode || reviewStep || guide.confirm || step().advanceKey;
    }

    static boolean canAdvance() {
        return reviewMode || reviewStep || (guide.confirm ? confirmed : step().advanceKey);
    }

    private static boolean isLastStep() {
        return guide != null && step >= guide.steps.size() - 1;
    }

    static GuideDefinition.Step shownStep() {
        return guide == null || shown < 0 || shown >= guide.steps.size() ? null : guide.steps.get(shown);
    }

    public static int shownIndex() {
        return shown;
    }

    static int view() {
        return view;
    }

    /** 眼前这一步完成了，正停着打勾。 */
    static boolean holding() {
        return hold > 0;
    }

    /** 眼前这一步要打勾：停留期间，或者逐步确认的指南等玩家按 →。 */
    static boolean checked() {
        return hold > 0 || confirmed && !reviewMode && !reviewStep && step().done != null;
    }

    /** 打勾以后过了多久。 */
    static long checkedMs() {
        return Util.getMillis() - checkedAt;
    }

    /** 停留走完的比例。 */
    static float holdProgress(float partial) {
        return holdTotal <= 0 ? 1f : Math.max(0f, Math.min(1f, (holdTotal - hold + partial) / holdTotal));
    }

    static GuideDefinition.Step step() {
        return guide == null || step < 0 || step >= guide.steps.size() ? null : guide.steps.get(step);
    }

    public static int version() {
        return version;
    }

    /** 计时条件从这一步显示出来开始算。 */
    static long stepAgeMs() {
        return shown < step ? 0 : Util.getMillis() - viewStart;
    }

    /** 这一步开始以后最近按下的键或鼠标键；没有返回 null。 */
    static InputConstants.Key inputThisStep() {
        return lastInput != null && lastInputTime >= stepStart ? lastInput : null;
    }

    // ---------------------------------------------------------------- 服务端的包

    public static void onStart(ResourceLocation id, String json, int fromStep, boolean manual, boolean replaying, boolean reviewing) {
        GuideDefinition def;
        try {
            def = GuideDefinition.parse(id, json);
        } catch (RuntimeException e) {
            SenDims.LOGGER.error("[sdbf guide] cannot parse guide {}", id, e);
            GuideNetwork.sendToServer(new GuideNetwork.Progress(id, 0, GuideNetwork.SKIPPED, replaying));
            return;
        }
        if (manual) closeQuestBook();
        int targetStep = Math.max(0, Math.min(fromStep, def.steps.size() - 1));
        if (guide != null && guide.id.equals(id) && replay == replaying && reviewMode == reviewing && step == targetStep) {
            AutoClient.started(id, manual, replaying);
            return;
        }
        // 从手册或历史返回时，只还原原实操中已经通过检测的那一步。
        if (reviewing && guide != null && !replay && confirmed) {
            suspendedGuide = guide.id;
            suspendedStep = maxStep;
        }
        confirmed = !replaying && def.confirm && id.equals(suspendedGuide) && targetStep == suspendedStep;
        if (!replaying) suspendedGuide = null;
        guide = def;
        replay = replaying;
        reviewMode = reviewing;
        reviewStep = false;
        step = -1;
        maxStep = targetStep;
        frozenAt = 0;
        lastInput = null;
        lastInputTime = 0;
        shown = -1;
        finished = false;
        jump(targetStep, false);
        AutoClient.started(id, manual, replaying);
    }

    private static void closeQuestBook() {
        Minecraft minecraft = Minecraft.getInstance();
        var screen = minecraft.screen;
        if (screen == null || !screen.getClass().getName().equals("dev.ftb.mods.ftblibrary.ui.ScreenWrapper")) return;
        try {
            Object gui = screen.getClass().getMethod("getGui").invoke(screen);
            if (gui != null && gui.getClass().getName().equals("dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen")) {
                minecraft.setScreen(null);
            }
        } catch (ReflectiveOperationException e) {
            SenDims.LOGGER.warn("[sdbf guide] cannot close the FTB quest book", e);
        }
    }

    public static void onStop(ResourceLocation id) {
        if (id.equals(suspendedGuide) && !reviewMode) suspendedGuide = null;
        if (guide != null && guide.id.equals(id)) clear();
    }

    // ---------------------------------------------------------------- 本地推进

    /** 跳过整个教程（跳过键）。 */
    static void skip() {
        if (guide == null) return;
        if (finished) {
            finish();
            return;
        }
        GuideNetwork.sendToServer(new GuideNetwork.Progress(guide.id, step, GuideNetwork.SKIPPED, replay));
        clear();
    }

    private static void finish() {
        GuideNetwork.sendToServer(new GuideNetwork.Progress(guide.id, step, GuideNetwork.DONE, replay));
        clear();
    }

    private static void clear() {
        guide = null;
        replay = false;
        reviewMode = false;
        reviewStep = false;
        confirmed = false;
        step = -1;
        maxStep = 0;
        shown = -1;
        hold = 0;
        finished = false;
        frozenAt = 0;
        lastInput = null;
        lastInputTime = 0;
        SNAPSHOTS.clear();
        version++;
        if (ModList.get().isLoaded("jei")) JeiGuideAdapter.enterStep();
        view++;
        GuideOverlay.reset();
        GuideWorldAnchor.reset();
        if (ModList.get().isLoaded("tetra")) TetraGuideAdapter.cancelCraftAttempt();
    }

    private static void enter(int index, boolean report) {
        if (guide == null || index < 0 || index >= guide.steps.size() || index == step) return;
        step = index;
        if (!reviewMode && !reviewStep && report) {
            maxStep = step;
            confirmed = false;
        }
        stepStart = Util.getMillis();
        lastInput = null;
        lastInputTime = 0;
        SNAPSHOTS.clear();
        version++;
        if (ModList.get().isLoaded("jei")) JeiGuideAdapter.enterStep();
        if (report) GuideNetwork.sendToServer(new GuideNetwork.Progress(guide.id, step, GuideNetwork.RUNNING, replay));
    }

    /** 换到某一步，显示同时跟过去。 */
    private static void jump(int index, boolean report) {
        enter(index, report);
        follow();
    }

    /** 显示直接跟到判定所在的步骤。 */
    private static void follow() {
        if (shown == step && hold == 0) return;
        shown = step;
        hold = 0;
        view++;
        viewStart = Util.getMillis();
    }

    /** 往回翻以眼前显示的这一步为准；最后一步打完勾就结束，不再往回翻。 */
    private static void stepBack() {
        if (guide == null || finished) return;
        if (shown > 0) {
            if (!reviewMode) reviewStep = true;
            jump(shown - 1, reviewMode);
        } else if (hold == 0 && AutoClient.hasPreviousGuide()) {
            AutoClient.requestPreviousGuide();
        }
    }

    private static void stepForward() {
        if (guide == null) return;
        if (hold > 0) {
            // 停留期间再按一次就不等了
            hold = 0;
            showNext();
            return;
        }
        if (!canAdvance()) return;
        if (reviewStep) {
            int next = step + 1;
            if (next >= maxStep) reviewStep = false;
            if (next < guide.steps.size()) jump(next, false);
        } else if (reviewMode) {
            complete(0);
        } else if (guide.confirm) {
            // 有判定的步骤在满足条件时就打过勾了
            complete(step().done == null ? HOLD_SHORT : 0);
        } else {
            // 二类保留原条件，包括“界面仍然打开 AND 按 →”等组合。当场判定，免得同一 tick 的鼠标点击把 → 顶掉。
            remember(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_RIGHT));
            if (step().done != null && step().done.test()) complete(HOLD_SHORT);
        }
    }

    /** 当前步骤完成：判定立刻转到下一步，显示停 ticks 打勾。 */
    private static void complete(int ticks) {
        if (isLastStep()) {
            finished = true;
            version++;
        } else enter(step + 1, true);
        if (hold > 0) return; // 前一步的勾还没放完，轮到这一步时再打
        hold = ticks;
        if (ticks == 0) showNext();
        else check(ticks);
    }

    private static void check(int ticks) {
        hold = holdTotal = ticks;
        checkedAt = Util.getMillis();
    }

    /** 勾放完了，显示下一步；它如果也已经完成，接着打勾。 */
    private static void showNext() {
        if (finished && shown == step) {
            finish();
            return;
        }
        shown++;
        view++;
        viewStart = checkedAt = Util.getMillis();
        if (shown < step || finished) check(HOLD_SHORT);
    }

    /** 进入步骤后第一次看到这个格子时记下物品，供 slot_changed 比较。 */
    static ItemStack snapshot(int slot) {
        ItemStack now = GuideConditions.slotStack(slot);
        if (now == null) return null;
        return SNAPSHOTS.computeIfAbsent(slot, k -> now.copy());
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (guide == null || event.phase != TickEvent.Phase.END) return;
        if (Minecraft.getInstance().player == null) return;
        if (AutoClient.frozen()) {
            // 暂停时不画指南，没必要让勾继续占着
            if (finished) {
                finish();
                return;
            }
            follow();
            if (frozenAt == 0) frozenAt = Util.getMillis();
            return;
        }
        if (frozenAt != 0) {
            long paused = Util.getMillis() - frozenAt;
            stepStart += paused;
            viewStart += paused;
            frozenAt = 0;
        }
        if (hold > 0 && --hold == 0) {
            showNext();
            if (guide == null) return;
        }
        GuideWorldAnchor.tick();
        if (finished || reviewMode || reviewStep || confirmed) return;
        GuideDefinition.Step s = guide.steps.get(step);
        if (guide.confirm) {
            // 瞬时事件（如切换 JEI 分类）只要满足一次即可；离开界面仍能翻页。
            if (s.requires == null || s.requires.test()) {
                confirmed = s.done == null ? s.advanceKey : s.done.test();
                if (confirmed && hold == 0) checkedAt = Util.getMillis();
                return;
            }
        } else if (s.done != null && s.done.test()) {
            complete(HOLD);
            return;
        } else if (s.requires == null || s.requires.test()) {
            return;
        }
        // 前提不再满足时，回到最近一个尚未完成的步骤。
        int back = step - 1;
        while (back > 0) {
            GuideDefinition.Step prev = guide.steps.get(back);
            if (prev.done == null || !prev.done.test()) break;
            back--;
        }
        jump(Math.max(0, back), true);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        suspendedGuide = null;
        heldArrow = GLFW.GLFW_KEY_UNKNOWN;
        clear();
        GuideTriggers.clear();
        GuideOverlay.dispose();
    }

    // ---------------------------------------------------------------- 按键：跳过键、回看键和 key 条件

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void screenKey(ScreenEvent.KeyPressed.Pre event) {
        if (guide == null || AutoClient.frozen()) return;
        if (event.getScreen() instanceof net.minecraft.client.gui.screens.ChatScreen
                || ModList.get().isLoaded("jei") && JeiGuideAdapter.typing()) return;
        if (event.getScreen().getFocused() instanceof EditBox box) {
            // The vanilla anvil keeps its name field focused even after clicking a slot.
            // Only take an unmodified right arrow when it cannot move the caret or selection.
            if (!(event.getScreen() instanceof AnvilScreen) || !guide.id.toString().equals("sdbf:anvil_refine")
                    || !GuideKeys.isStepForward(event.getKeyCode()) || !showsNext() || event.getModifiers() != 0
                    || !box.getHighlighted().isEmpty() || box.getCursorPosition() < box.getValue().length()) return;
        }
        if (GuideKeys.isSkip(event.getKeyCode(), event.getScanCode())) {
            skip();
            event.setCanceled(true);
            return;
        }
        int key = event.getKeyCode();
        if (GuideKeys.isStepBack(key) || GuideKeys.isStepForward(key) && showsNext()) {
            // ScreenEvent 同时接收 GLFW_PRESS 和 GLFW_REPEAT，一次按下只翻一页。
            if (heldArrow != key) {
                heldArrow = key;
                if (GuideKeys.isStepBack(key)) stepBack();
                else stepForward();
            }
            event.setCanceled(true);
            return;
        }
        InputConstants.Key pressed = InputConstants.getKey(key, event.getScanCode());
        remember(pressed);
        if (jeiStep()) JeiGuideAdapter.remember(pressed);
        if (craftStep()) TetraGuideAdapter.beforeInput();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void screenKeyReleased(ScreenEvent.KeyReleased.Pre event) {
        if (event.getKeyCode() == heldArrow) heldArrow = GLFW.GLFW_KEY_UNKNOWN;
    }

    @SubscribeEvent
    public static void key(InputEvent.Key event) {
        if (event.getAction() == GLFW.GLFW_RELEASE && event.getKey() == heldArrow) heldArrow = GLFW.GLFW_KEY_UNKNOWN;
        if (guide == null || AutoClient.frozen() || event.getAction() != GLFW.GLFW_PRESS || Minecraft.getInstance().screen != null) return;
        if (GuideKeys.isSkip(event.getKey(), event.getScanCode())) {
            skip();
            return;
        }
        if (GuideKeys.isStepBack(event.getKey()) || GuideKeys.isStepForward(event.getKey()) && showsNext()) {
            heldArrow = event.getKey();
            if (GuideKeys.isStepBack(event.getKey())) stepBack();
            else stepForward();
            return;
        }
        remember(InputConstants.getKey(event.getKey(), event.getScanCode()));
    }

    /** 只记录用于检测实操的鼠标输入，原样交给游戏和物品界面处理。 */
    @SubscribeEvent
    public static void mouse(InputEvent.MouseButton.Pre event) {
        if (guide == null || AutoClient.frozen() || event.getAction() != GLFW.GLFW_PRESS) return;
        remember(InputConstants.Type.MOUSE.getOrCreate(event.getButton()));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void screenMouse(ScreenEvent.MouseButtonPressed.Pre event) {
        if (guide == null || AutoClient.frozen()) return;
        if (jeiStep()) JeiGuideAdapter.remember(InputConstants.Type.MOUSE.getOrCreate(event.getButton()));
        if (finished || reviewMode || reviewStep || !ModList.get().isLoaded("tetra")) return;
        // The player can fill the last slot and click craft between two client ticks.
        if (!guide.confirm && !isLastStep() && step().anchor("tetra:material/") != null
                && guide.steps.get(step + 1).anchor("tetra:craft") != null
                && (step().requires == null || step().requires.test()) && step().done != null && step().done.test()) {
            complete(HOLD);
        }
        if (craftStep()) {
            TetraGuideAdapter.beforeInput();
            TetraGuideAdapter.craftClicked(event.getScreen(), event.getMouseX(), event.getMouseY());
        }
    }

    private static boolean jeiStep() {
        return step().anchor("jei:") != null && ModList.get().isLoaded("jei");
    }

    private static boolean craftStep() {
        return step().anchor("tetra:craft") != null && ModList.get().isLoaded("tetra");
    }

    private static void remember(InputConstants.Key key) {
        lastInput = key;
        lastInputTime = Util.getMillis();
    }
}
