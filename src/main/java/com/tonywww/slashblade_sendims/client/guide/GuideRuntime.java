package com.tonywww.slashblade_sendims.client.guide;

import com.tonywww.slashblade_sendims.tutorial.AutoClient;
import com.mojang.blaze3d.platform.InputConstants;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.guide.GuideNetwork;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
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
    /** 每次换步骤加一，卡片据此判断要不要重画。 */
    private static int version;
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
        return reviewMode || reviewStep || guide.confirm || step().advanceKey;
    }

    static boolean canAdvance() {
        return reviewMode || reviewStep || (guide.confirm ? confirmed : step().advanceKey);
    }

    public static boolean isLastStep() {
        return guide != null && step >= guide.steps.size() - 1;
    }

    static GuideDefinition.Step step() {
        return guide == null || step < 0 || step >= guide.steps.size() ? null : guide.steps.get(step);
    }

    public static int version() {
        return version;
    }

    static long stepStart() {
        return stepStart;
    }

    static long stepAgeMs() {
        return Util.getMillis() - stepStart;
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
        enter(targetStep, false);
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
        frozenAt = 0;
        lastInput = null;
        lastInputTime = 0;
        SNAPSHOTS.clear();
        version++;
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
        if (report) GuideNetwork.sendToServer(new GuideNetwork.Progress(guide.id, step, GuideNetwork.RUNNING, replay));
    }

    private static void stepBack() {
        if (guide == null) return;
        if (step > 0) {
            if (!reviewMode) reviewStep = true;
            enter(step - 1, reviewMode);
        } else if (AutoClient.hasPreviousGuide()) {
            AutoClient.requestPreviousGuide();
        }
    }

    private static void stepForward() {
        if (guide == null || !canAdvance()) return;
        if (reviewStep) {
            int next = step + 1;
            if (next >= maxStep) reviewStep = false;
            if (next < guide.steps.size()) enter(next, false);
        } else if (reviewMode || guide.confirm) {
            advance();
        } else {
            // 二类保留原条件，包括“界面仍然打开 AND 按 →”等组合。
            remember(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_RIGHT));
        }
    }

    private static void advance() {
        if (isLastStep()) finish();
        else enter(step + 1, true);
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
            if (frozenAt == 0) frozenAt = Util.getMillis();
            return;
        }
        if (frozenAt != 0) {
            stepStart += Util.getMillis() - frozenAt;
            frozenAt = 0;
        }
        GuideWorldAnchor.tick();
        if (reviewMode || reviewStep || confirmed) return;
        GuideDefinition.Step s = guide.steps.get(step);
        if (guide.confirm) {
            // 瞬时事件（如切换 JEI 分类）只要满足一次即可；离开界面仍能翻页。
            if (s.requires == null || s.requires.test()) {
                confirmed = s.done == null ? s.advanceKey : s.done.test();
                return;
            }
        } else if (s.done != null && s.done.test()) {
            advance();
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
        enter(Math.max(0, back), true);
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
                || event.getScreen().getFocused() instanceof EditBox
                || ModList.get().isLoaded("jei") && JeiGuideAdapter.typing()) return;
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
        if ("tetra:craft".equals(step().anchor) && ModList.get().isLoaded("tetra")) TetraGuideAdapter.cancelCraftAttempt();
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
        if ("tetra:craft".equals(step().anchor) && ModList.get().isLoaded("tetra")) {
            TetraGuideAdapter.cancelCraftAttempt();
            if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                TetraGuideAdapter.craftClicked(event.getScreen(), event.getMouseX(), event.getMouseY());
            }
        }
    }

    private static boolean jeiStep() {
        return step().anchor.startsWith("jei:") && ModList.get().isLoaded("jei");
    }

    private static void remember(InputConstants.Key key) {
        lastInput = key;
        lastInputTime = Util.getMillis();
    }
}
