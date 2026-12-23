package com.tonywww.slashblade_sendims.client.guide;

import dev.ftb.mods.ftblibrary.ui.ScreenWrapper;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * FTB 任务书的锚点，只在装了 FTB Quests 时加载。
 * map 是章节地图（没有打开任务时），prev、next、links 是任务页上的前置、后续箭头和链条图标。
 */
final class QuestGuideAdapter {
    private QuestGuideAdapter() {
    }

    static boolean resolve(Screen screen, String target, GuideRect out) {
        if (!(screen instanceof ScreenWrapper wrapper) || !(wrapper.getGui() instanceof QuestScreen book)) return false;
        if (target.equals("map")) return !book.isViewingQuest() && set(book.questPanel, out);
        if (!book.isViewingQuest()) return false;
        for (Widget w : book.viewQuestPanel.getWidgets()) {
            boolean match = target.equals("links") ? w.getClass().getSimpleName().equals("ViewQuestLinksButton")
                    : w.getTitle().getContents() instanceof TranslatableContents text
                    && text.getKey().endsWith(target.equals("prev") ? "_dependencies" : "_dependants");
            if (match) return set(w, out);
        }
        return false;
    }

    private static boolean set(Widget w, GuideRect out) {
        out.set(w.getX(), w.getY(), w.width, w.height);
        return w.width > 0 && w.height > 0;
    }
}
