package com.tonywww.slashblade_sendims.client.guide;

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
    private static int step;
    private static long stepStart;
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

    static int stepIndex() {
        return step;
    }

    static GuideDefinition.Step step() {
        return guide == null ? null : guide.steps.get(step);
    }

    static int version() {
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
        return lastInput != null && lastInputTime > stepStart ? lastInput : null;
    }

    // ---------------------------------------------------------------- 服务端的包

    public static void onStart(ResourceLocation id, String json, int fromStep, boolean manual, boolean replaying) {
        GuideDefinition def;
        try {
            def = GuideDefinition.parse(id, json);
        } catch (RuntimeException e) {
            SenDims.LOGGER.error("[sdbf guide] cannot parse guide {}", id, e);
            GuideNetwork.sendToServer(new GuideNetwork.Progress(id, 0, GuideNetwork.SKIPPED, replaying));
            return;
        }
        if (manual) closeQuestBook();
        if (guide != null && guide.id.equals(id) && replay == replaying && step == fromStep && manual) return;
        guide = def;
        replay = replaying;
        step = -1;
        enter(Math.max(0, Math.min(fromStep, def.steps.size() - 1)), false);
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
        SNAPSHOTS.clear();
        version++;
        GuideOverlay.reset();
    }

    private static void enter(int index, boolean report) {
        if (index == step) return;
        step = index;
        stepStart = Util.getMillis();
        SNAPSHOTS.clear();
        version++;
        if (report) GuideNetwork.sendToServer(new GuideNetwork.Progress(guide.id, step, GuideNetwork.RUNNING, replay));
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
        if (Minecraft.getInstance().player == null) {
            clear();
            return;
        }
        GuideWorldAnchor.tick();
        GuideDefinition.Step s = guide.steps.get(step);
        // 先看完成条件，再看前提；前提不满足时退回到最近一个还没完成的步骤
        if (s.done != null && s.done.test()) {
            if (step + 1 >= guide.steps.size()) finish();
            else enter(step + 1, true);
            return;
        }
        if (s.requires != null && !s.requires.test()) {
            int back = step - 1;
            while (back > 0) {
                GuideDefinition.Step prev = guide.steps.get(back);
                if (prev.done == null || !prev.done.test()) break;
                back--;
            }
            enter(Math.max(0, back), true);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (guide != null) clear();
        GuideTriggers.clear();
        GuideOverlay.dispose();
    }

    // ---------------------------------------------------------------- 按键：跳过键和 key 条件

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void screenKey(ScreenEvent.KeyPressed.Pre event) {
        if (guide == null) return;
        if (event.getScreen().getFocused() instanceof EditBox) return;
        InputConstants.Key pressed = InputConstants.getKey(event.getKeyCode(), event.getScanCode());
        remember(pressed);
        if (jeiStep()) JeiGuideAdapter.remember(pressed);
        if ("tetra:craft".equals(step().anchor) && ModList.get().isLoaded("tetra")) TetraGuideAdapter.cancelCraftAttempt();
        if (GuideKeys.isSkip(event.getKeyCode(), event.getScanCode())) {
            skip();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void key(InputEvent.Key event) {
        if (guide == null || event.getAction() != GLFW.GLFW_PRESS || Minecraft.getInstance().screen != null) return;
        remember(InputConstants.getKey(event.getKey(), event.getScanCode()));
        if (GuideKeys.isSkip(event.getKey(), event.getScanCode())) skip();
    }

    @SubscribeEvent
    public static void mouse(InputEvent.MouseButton.Pre event) {
        if (guide == null || event.getAction() != GLFW.GLFW_PRESS) return;
        remember(InputConstants.Type.MOUSE.getOrCreate(event.getButton()));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void screenMouse(ScreenEvent.MouseButtonPressed.Pre event) {
        if (guide == null) return;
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
