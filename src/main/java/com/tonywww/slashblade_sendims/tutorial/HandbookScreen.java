package com.tonywww.slashblade_sendims.tutorial;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.guide.GuideKeys;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.List;

import static com.tonywww.slashblade_sendims.tutorial.AutoRules.ALL;
import static com.tonywww.slashblade_sendims.tutorial.HandbookIcon.*;

/** Native, non-pausing guide browser. Inspecting an entry never sends a read acknowledgement. */
public final class HandbookScreen extends Screen {
    private static final int INK = 0xff1b2122, DIM = 0xff536064, WHITE = 0xfff7f9f7, YELLOW = 0xfff6df44;
    private static final int BOOK_SIZE = 20, HUD_MARGIN = 8;
    private static final int HUD_GUTTER = BOOK_SIZE + HUD_MARGIN;
    private static final String TITLE = "sdbf_guide.handbook.title";
    private static final HandbookIcon[] GROUPS = { SEED, BOX, BLADES, COMPASS, ROCKET };
    private static final String[] CN = {"空岛生存", "工具仓储", "战斗成长", "维度探索", "工业星海"};
    private static final String[] EN = {"Survival", "Storage", "Combat", "Exploration", "Industry"};
    private static final String[] TYPES_CN = {"全部", "实操", "思索"}, TYPES_EN = {"All", "Practice", "Ponder"};
    private static int lastEntry = -1, lastFilter;

    private final HandbookPreview preview = new HandbookPreview();
    private final int[] order = GuideCatalog.order();
    private final int[] entries = new int[ALL.length];
    private final boolean[] dots = new boolean[GROUPS.length];
    private int selected = lastEntry, filter = lastFilter, group, count, unlocked;
    private int start, rows, revision;
    private boolean dragging, zh, stacked, selectedOpen;
    private long openedAt, listAt, detailAt, tabAt;
    private float tabFrom;
    private final String[] rowNames = new String[ALL.length];
    private int originX, originY, w, h, pad, header, nav, tabW, tabGap, top, bottom, sidebar, rowHeight, listTop;
    private int rightX, rightW, inset, foot, actionW, actionH, actionX, actionY, gridBottom;
    private String[] tabs, types;
    private String serial, seal, description;
    private List<FormattedCharSequence> lines;
    private String tooltip;

    private HandbookScreen() {
        super(Component.translatable(TITLE));
        if (selected < 0) selected = order[0];
        // Prefer unread entries in the last group, then the first group with new material.
        int previousGroup = GuideCatalog.group(selected);
        int firstUnread = -1;
        for (int n : order) {
            if (!AutoClient.unread(n)) continue;
            if (firstUnread < 0) firstUnread = n;
            if (GuideCatalog.group(n) == previousGroup) { firstUnread = n; break; }
        }
        if (firstUnread >= 0) {
            selected = firstUnread;
            if (!matchesFilter(selected)) filter = 0;
        }
        group = GuideCatalog.group(selected);
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null && !(mc.screen instanceof HandbookScreen)
                && mc.player.containerMenu.getCarried().isEmpty()) mc.setScreen(new HandbookScreen());
    }

    public static void drawBook(GuiGraphics g, int x, int y, int size, int argb) {
        BOOK.draw(g, x, y, size, argb);
        g.flush();
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void removed() {
        preview.close();
        if (count > 0) {
            lastEntry = selected;
            lastFilter = filter;
        }
        super.removed();
    }

    @Override protected void init() {
        zh = minecraft.getLanguageManager().getSelected().startsWith("zh");
        tabs = zh ? CN : EN;
        types = zh ? TYPES_CN : TYPES_EN;
        // Size the window in native GUI units. Keep a small exterior margin even at maximum GUI scale.
        w = Math.min(width-12, Mth.clamp(Math.round(width*.80f), 312, 552));
        h = Math.min(height-12, Mth.clamp(Math.round(height*.82f), 208, height > width*1.2f ? 440 : 320));
        originX = (width-w)/2;
        originY = (height-h)/2;
        stacked = h > w * 1.2f;
        boolean compact = h < 240;
        pad = compact ? 6 : Mth.clamp(Math.min(w/42, h/24), 7, 16);
        header = compact ? 24 : Mth.clamp(h/9, 28, 41);
        nav = compact ? 27 : Mth.clamp(h/10, 30, 37);
        tabGap = w < 460 ? 3 : 14;
        tabW = Math.min(78, (w-pad*2-tabGap*4)/5);
        top = header + nav + pad;
        bottom = h - pad;
        sidebar = stacked ? w-2*pad : Math.max(116, (w-3*pad)*32/100);
        int step = Mth.clamp(h/14, 18, 24);
        listTop = top + step + 5;
        int listH = stacked ? (h-listTop)/3 : bottom-listTop;
        rows = Math.max(1, Math.round((float)listH/Mth.clamp(h/11, 21, 34)));
        rowHeight = listH / rows;
        rightX = stacked ? pad : sidebar + 2*pad;
        rightW = w-pad-rightX;
        inset = Mth.clamp(rightW/26, 6, 15);
        actionW = Math.min(rightW/2, 90);
        actionH = Mth.clamp(h/13, 18, 26);
        actionX = w-pad-inset-actionW;
        actionY = bottom-(inset+1)/2-actionH;
        foot = actionY-(inset+1)/2;
        dragging = false;
        Arrays.fill(rowNames, null);
        if (openedAt == 0) openedAt = listAt = detailAt = Util.getMillis();
        tabFrom = group;
        tabAt = 0;
        refresh();
        rebuild(false);
    }

    private int previewTop() { return stacked ? listTop + rows*rowHeight + pad : top; }
    private String tr(String chinese, String english) { return zh ? chinese : english; }
    private String[] copy(int n) { return zh ? ALL[n].zh() : ALL[n].en(); }

    private void refresh() {
        revision = AutoClient.bookRevision();
        Arrays.fill(dots, false);
        unlocked = 0;
        for (int n : order) {
            if (AutoClient.unlocked(n)) unlocked++;
            if (AutoClient.unread(n)) dots[GuideCatalog.group(n)] = true;
        }
    }

    @Override public void tick() {
        if (revision == AutoClient.bookRevision()) return;
        refresh();
        rebuild(true);
    }

    private boolean matchesFilter(int n) {
        return filter == 0 || filter == (ALL[n].ponder() ? 2 : 1);
    }

    private void rebuild(boolean keepScroll) {
        count = 0;
        int position = 0;
        // Stable partition, preserving the authored order within both parts.
        for (int pass = 0; pass < 2; pass++) {
            for (int n : order) {
                if (GuideCatalog.group(n) != group || !matchesFilter(n) || AutoClient.unread(n) != (pass == 0)) continue;
                if (selected == n) position = count;
                entries[count++] = n;
            }
        }
        if (!keepScroll) start = 0;
        start = Mth.clamp(start, 0, Math.max(0,count-rows));
        if (count > 0) {
            if (!keepScroll && AutoClient.unread(entries[0])) position = 0;
            if (keepScroll) {
                selected = entries[position];
                details();
            } else select(position);
        }
    }

    private void select(int position) {
        if (selected != entries[position]) detailAt = Util.getMillis();
        selected = entries[position];
        start = Mth.clamp(start, position - rows + 1, position);
        details();
    }

    private void change(int newGroup, int newFilter) {
        if (newGroup == group && newFilter == filter) return;
        long now = Util.getMillis();
        if (newGroup != group) {
            tabFrom = tabPosition(now);
            tabAt = now;
        }
        group = newGroup;
        filter = newFilter;
        listAt = detailAt = now;
        dragging = false;
        rebuild(false);
    }

    private static float ease(long elapsed, int duration) {
        if (elapsed >= duration) return 1;
        if (elapsed <= 0) return 0;
        float remaining = 1 - elapsed / (float)duration;
        return 1 - remaining * remaining * remaining;
    }

    private float tabPosition(long now) {
        return Mth.lerp(ease(now-tabAt, 175), tabFrom, group);
    }

    private void details() {
        selectedOpen = AutoClient.unlocked(selected);
        boolean ponder = ALL[selected].ponder();
        preview.select(ALL[selected]);
        serial = "GUIDE  /  " + GuideCatalog.code(selected);
        int total = GuideCatalog.steps(selected);
        seal = types[ponder ? 2 : 1] + " · " + total + (ponder ? tr(" 个分镜", " shots") : tr(" 步", " steps"));
        description = selectedOpen ? copy(selected)[1]
                : zh ? "解锁条件　" + GuideCatalog.hint(selected) : "To unlock   " + GuideCatalog.hintEn(selected);
        lines = font.split(Component.literal(description), rightW-2*inset);
        int textH = inset + 20 + Math.max(2, lines.size())*12 + inset/2;
        gridBottom = Math.max(previewTop()+42, foot-textH);
    }

    @Override public Component getNarrationMessage() {
        if (count == 0) return getTitle();
        return getTitle().copy().append("  " + tabs[group] + "  " + copy(selected)[0] + "  " + description);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partialTick) {
        long now = Util.getMillis();
        tooltip = null;
        g.fill(0,0,width,height,0x730c1114);
        g.fill(originX+2,originY+3,originX+w+2,originY+h+3,0x50101517);
        g.enableScissor(originX,originY,originX+w,originY+h);
        g.pose().pushPose();
        g.pose().translate(originX,originY,0);
        g.fillGradient(0,0,w,h,0xffdce4e8,0xffe5eaeb);
        g.pose().pushPose();
        g.pose().translate(.58f*w + 20*(1-ease(now-openedAt,260)),0,0);
        var matrix = g.pose().last().pose();
        matrix.m10(matrix.m10() - .36f);
        g.fill(0,0,w/6,h,0x47ffffff);
        g.fill(w/4,0,w/4+6,h,0x44ffffff);
        g.pose().popPose();

        int x = mx-originX, y = my-originY;
        header(g,x,y,now);
        directory(g,x,y,now);
        if (count > 0) detail(g,x,y,now);
        else center(g, tr("此分类暂无指南", "No guides in this category"), rightX, rightW, (previewTop()+bottom)/2, DIM);
        g.flush();
        g.pose().popPose();
        g.disableScissor();
        if (tooltip != null) g.renderTooltip(font, font.split(Component.literal(tooltip), Math.min(270,width-20)), mx, my);
    }

    private void header(GuiGraphics g, int mx, int my, long now) {
        g.fillGradient(0,0,w,header,0xff171c1e,0xff30373a);
        int mid = header/2;
        int lead = Math.round(7*(1-ease(now-openedAt,190)));
        BOOK.draw(g,pad-lead,mid-9,18,YELLOW);
        label(g,getTitle().getString(),pad+24-lead,mid,1.45f,w/2-35,WHITE);
        int closeX = w-pad-23;
        g.fill(closeX,mid-10,closeX+1,mid+10,0xff50585a);
        CLOSE.draw(g,closeX+9,mid-8,16,inside(mx,my,closeX,0,w-closeX,header) ? YELLOW : WHITE);
        String total = "/ " + ALL.length;
        int right = closeX-12-font.width(total);
        text(g,total,right,mid,WHITE);
        String current = Integer.toString(unlocked);
        right -= 5+Math.round(font.width(current)*1.3f);
        label(g,current,right,mid,1.3f,38,YELLOW);
        String unlockedLabel = tr("已解锁","Unlocked");
        text(g,unlockedLabel,right-5-font.width(unlockedLabel),mid,WHITE);

        int edge = header+nav;
        g.fill(0,header,w,edge,0x95ffffff);
        g.fill(0,edge-1,w,edge,0xffb8c3c7);
        for (int i=0; i<GROUPS.length; i++) {
            int x = pad + i*(tabW+tabGap), color = i==group ? INK : DIM;
            if (inside(mx,my,x,header,tabW,nav)) g.fill(x,header,x+tabW,edge-1,0x85ffffff);
            int size = font.width(tabs[i]);
            if (tabW < 68 || size+21 > tabW) {
                GROUPS[i].draw(g,x+tabW/2f-5.5f,header+3,11,color);
                center(g,tabs[i],x,tabW,edge-9,color);
            } else {
                int x0 = x + (tabW-size-17)/2;
                GROUPS[i].draw(g,x0,header+nav/2f-6,12,color);
                text(g,tabs[i],x0+17,header+nav/2,color);
            }
            if (dots[i]) dot(g,x+tabW-3,header+6);
        }
        int underline = pad + Math.round(tabPosition(now)*(tabW+tabGap));
        int length = Math.round(tabW*ease(now-openedAt,210));
        g.fill(underline,edge-3,underline+length,edge,INK);
        g.fill(underline,edge-3,underline+length/5,edge,YELLOW);
    }

    private void directory(GuiGraphics g, int mx, int my, long now) {
        int filterH = listTop-top-5;
        g.fill(pad,top,pad+sidebar,top+filterH,0xffccd4d6);
        for (int i=0; i<3; i++) {
            int x = pad+i*sidebar/3, end = pad+(i+1)*sidebar/3;
            if (filter==i || inside(mx,my,x,top,end-x,filterH))
                g.fill(x+2,top+2,end-1,top+filterH-2,filter==i ? 0xff32393b : 0xffeff2f2);
            center(g,types[i],x,end-x,top+filterH/2,i==filter ? WHITE : INK);
        }
        int listW = sidebar-5;
        for (int i=0; i<rows && start+i<count; i++) {
            int n = entries[start+i], y = listTop+i*rowHeight, mid = y+(rowHeight-3)/2;
            boolean focus = n==selected, open = AutoClient.unlocked(n);
            boolean hover = inside(mx,my,pad,y,listW,rowHeight-3);
            // Only the row contents move. The row and hit area are fixed even on quick clicks.
            int offset = Math.round(7*(1-ease(now-listAt-14L*Math.min(i,6),145)));
            g.fill(pad,y,pad+listW,y+rowHeight-3,focus ? INK : hover ? 0xffffffff : open ? 0xfff8fafa : 0xffe3e9ea);
            if (focus) {
                int bar = Math.round((rowHeight-3)*ease(now-detailAt,135));
                g.fill(pad,mid-bar/2,pad+3,mid-bar/2+bar,YELLOW);
            }
            int iconColor = focus ? YELLOW : DIM;
            (ALL[n].ponder() ? BOX : HAND).draw(g,pad+8-offset,mid-6,12,iconColor);
            String name = copy(n)[0];
            if (rowNames[n] == null)
                rowNames[n] = font.width(name) <= listW-44 ? name
                        : font.plainSubstrByWidth(name,listW-44-font.width("…")) + "…";
            if (hover && !name.equals(rowNames[n])) tooltip = name;
            text(g,rowNames[n],pad+24-offset,mid,focus ? WHITE : open ? INK : DIM);
            if (!open) LOCK.draw(g,pad+listW-14,mid-5,10,iconColor);
            else if (AutoClient.unread(n)) dot(g,pad+listW-10,mid);
        }

        if (count>rows) {
            int x = pad+sidebar-3;
            g.fill(x,listTop,x+2,listTop+track(),0x50afbabc);
            int y = listTop+start*(track()-thumb())/(count-rows);
            g.fill(x,y,x+2,y+thumb(),0xff697679);
        }
    }

    private int track() { return rows*rowHeight-3; }
    private int thumb() { return Math.max(10,track()*rows/count); }

    private void illustration(GuiGraphics g, int y, int right, int imageHeight, float reveal) {
        // Reveal a fixed-size texture. The moving edge must never trigger texture regeneration.
        int edge = rightX+Math.max(1,Math.round(rightW*reveal));
        // In 1.20.1 scissor coordinates are screen-relative, unaffected by the pose translation.
        if (edge < right) g.enableScissor(originX+rightX,originY+y,originX+edge,originY+gridBottom);
        g.fillGradient(rightX,y,right,gridBottom,0xffedf4f1,0xffc3d3d3);
        preview.render(g,!selectedOpen,rightX,y,rightW,imageHeight);
        if (edge < right) {
            g.disableScissor();
            g.fill(edge-1,y,edge+1,gridBottom,YELLOW);
        }
        for (int i=0; i<4; i++) {
            int x0 = i%2==0 ? rightX+6 : right-6, y0 = i<2 ? y+6 : gridBottom-6;
            g.fill(x0,y0,x0+(i%2==0?6:-6),y0+1,0xffffffff);
            g.fill(x0,y0,x0+1,y0+(i<2?6:-6),0xffffffff);
        }
    }

    private void detail(GuiGraphics g, int mx, int my, long now) {
        int y = previewTop(), right = rightX+rightW, inner = rightX+inset, content = rightW-2*inset;
        g.fill(rightX+1,y+1,right+1,bottom+1,0x21374749);
        g.fill(rightX,y,right,bottom,WHITE);
        float reveal = ease(now-detailAt,215);
        boolean ponder = ALL[selected].ponder();
        // Keep captions outside the artwork even at the smallest GUI sizes.
        int imageHeight = gridBottom-y;
        int corner = Math.max(21+Math.round(font.width(serial)*.82f), 24+Math.round(font.width(seal)*.88f));
        boolean captionRow = ponder || rightW/2-imageHeight < corner;
        if (!ponder) illustration(g,y,right,imageHeight-(captionRow ? 17 : 0),reveal);
        int captionY = captionRow ? gridBottom-12 : y+14;
        STRIPES.draw(g,rightX+10,captionY-4,8,DIM);
        label(g,serial,rightX+21,captionY,.82f,rightW/3,DIM);
        int sealX = right-12-(int)(font.width(seal)*.88f);
        (ponder ? BOX : HAND).draw(g,sealX-12,gridBottom-17,10,DIM);
        label(g,seal,sealX,gridBottom-12,.88f,rightW/2,DIM);

        int titleY = gridBottom+inset+5;
        int rise = Math.round(4*(1-ease(now-detailAt,165)));
        label(g,copy(selected)[0],inner,titleY+rise,1.42f,content,INK);
        int textY = titleY+12;
        int limit = Math.max(1,(foot-textY)/12);
        for (int i=0; i<Math.min(lines.size(),limit); i++) {
            if (i==limit-1 && lines.size()>limit) {
                g.drawString(font,"…",inner,textY+12*i+rise,DIM,false);
                if (inside(mx,my,rightX,gridBottom,rightW,foot-gridBottom)) tooltip = description;
            } else g.drawString(font,lines.get(i),inner,textY+12*i+rise,0xff435054,false);
        }

        g.fill(inner,foot,right-inset,foot+1,0xffd6dddd);
        int mid = actionY+actionH/2;
        boolean unread = AutoClient.unread(selected);
        (selectedOpen ? unread ? BOOK : CHECK : LOCK).draw(g,inner,mid-5,10,DIM);
        String status = selectedOpen ? unread ? tr("未读","Unread") : tr("已读","Read") : tr("尚未解锁","Locked");
        label(g,status,inner+14,mid,.95f,actionX-inner-16,DIM);

        boolean hover = inside(mx,my,actionX,actionY,actionW,actionH);
        g.fill(actionX,actionY,actionX+actionW,actionY+actionH,!selectedOpen ? 0xffdbe0e1 : hover ? 0xffffea59 : YELLOW);
        if (selectedOpen) g.fill(actionX,actionY+actionH-2,actionX+Math.round(actionW*reveal),actionY+actionH,INK);
        String action = !selectedOpen ? tr("待解锁","Locked") : unread ? tr("查看指南","View guide") : tr("重新查看","Replay");
        int color = selectedOpen ? INK : DIM;
        int x0 = actionX + Math.max(3,(actionW - font.width(action)-16)/2);
        (selectedOpen ? PLAY : LOCK).draw(g,x0,mid-6,11,color);
        label(g,action,x0+16,mid-1,1,actionX+actionW-x0-20,color);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx>=x && mx<x+w && my>=y && my<y+h;
    }

    private void text(GuiGraphics g, String value, int x, int mid, int color) {
        g.drawString(font,value,x,mid-font.lineHeight/2,color,false);
    }

    private void center(GuiGraphics g, String value, int x, int width, int mid, int color) {
        int size = Math.min(font.width(value),width-5);
        label(g,value,x+(width-size)/2,mid,1,size,color);
    }

    private void label(GuiGraphics g, String value, int x, int mid, float scale, int max, int color) {
        if (max <= 0 || value.isEmpty()) return;
        scale = Math.min(scale,(float)max/Math.max(1,font.width(value)));
        g.pose().pushPose();
        g.pose().translate(x,mid-font.lineHeight*.5f*scale,0);
        g.pose().scale(scale,scale,1);
        g.drawString(font,value,0,0,color,false);
        g.pose().popPose();
    }

    private void play() {
        if (count==0 || !AutoClient.unlocked(selected)) return;
        onClose();
        AutoClient.playFromBook(selected);
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button != 0 || !inside(x,y,originX,originY,w,h)) return false;
        x -= originX;
        y -= originY;
        if (x>=w-pad-23 && y<header) { onClose(); return true; }
        for (int i=0; i<GROUPS.length; i++) {
            if (inside(x,y,pad+i*(tabW+tabGap),header,tabW,nav)) {
                change(i,filter);
                return true;
            }
        }
        if (inside(x,y,pad,top,sidebar,listTop-top-5)) {
            change(group,(int)((x-pad)*3/sidebar));
            return true;
        }
        if (inside(x,y,pad,listTop,sidebar,track())) {
            if (count>rows && x>=pad+sidebar-5) {
                dragging = true;
                dragTo(y);
            } else {
                int position = start + (int)((y-listTop)/rowHeight);
                if (position<count && (y-listTop)%rowHeight < rowHeight-3) select(position);
            }
            return true;
        }
        if (inside(x,y,actionX,actionY,actionW,actionH)) { play(); return true; }
        return false;
    }

    private void dragTo(double y) {
        double ratio = (y-listTop-thumb()*.5)/(track()-thumb());
        start = Mth.clamp((int)Math.round((count-rows)*ratio),0,count-rows);
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!dragging || button!=0) return false;
        dragTo(y-originY);
        return true;
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        boolean wasDragging = dragging;
        dragging = false;
        return wasDragging;
    }

    @Override public boolean mouseScrolled(double x, double y, double amount) {
        if (count<=rows || amount==0 || !inside(x,y,originX,originY,w,h)) return false;
        start = Mth.clamp(start-(int)Math.signum(amount)*2,0,count-rows);
        return true;
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        int position = 0;
        while (position<count && entries[position]!=selected) position++;
        switch (key) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT -> {
                change(Math.floorMod(group+(key==GLFW.GLFW_KEY_LEFT ? -1 : 1), GROUPS.length),filter);
            }
            case GLFW.GLFW_KEY_TAB -> change(group,(filter+(hasShiftDown() ? 2 : 1))%3);
            case GLFW.GLFW_KEY_UP -> { if (position>0) select(position-1); }
            case GLFW.GLFW_KEY_DOWN -> { if (position+1<count) select(position+1); }
            case GLFW.GLFW_KEY_PAGE_UP -> { if (count>0) select(Math.max(0,position-rows)); }
            case GLFW.GLFW_KEY_PAGE_DOWN -> { if (count>0) select(Math.min(count-1,position+rows)); }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> play();
            default -> {
                if (GuideKeys.HANDBOOK.matches(key,scan)) onClose();
                else return super.keyPressed(key,scan,modifiers);
            }
        }
        return true;
    }

    private static void shortcut(GuiGraphics g, int x, int y, boolean hover) {
        g.fill(x,y,x+BOOK_SIZE,y+BOOK_SIZE,0xed182126);
        g.renderOutline(x,y,BOOK_SIZE,BOOK_SIZE,0x66ffffff);
        drawBook(g,x+3,y+3,14,hover ? YELLOW : WHITE);
        if (AutoClient.unreadCount()>0) dot(g,x+18,y+2);
    }

    private static final class InventoryShortcut extends Button {
        private final InventoryScreen screen;

        InventoryShortcut(InventoryScreen screen) {
            super(0,0,BOOK_SIZE,BOOK_SIZE,Component.translatable(TITLE), b -> open(), DEFAULT_NARRATION);
            this.screen = screen;
            Component key = GuideKeys.HANDBOOK.getTranslatedKeyMessage();
            setTooltip(Tooltip.create(Component.translatable(TITLE).append("  [").append(key).append("]")));
            position();
        }

        private void position() {
            // Follow the actual ninth hotbar slot, including the recipe book's horizontal shift.
            Slot ninth = screen.getMenu().getSlot(InventoryMenu.USE_ROW_SLOT_END-1);
            int cx = screen.getGuiLeft()+ninth.x+8;
            int below = screen.getGuiTop()+Math.max(screen.getYSize()+2,ninth.y+20);
            setX(Mth.clamp(cx-BOOK_SIZE/2, 2, screen.width-BOOK_SIZE-2));
            setY(Math.min(below,screen.height-BOOK_SIZE-2));
        }

        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
            position();
            shortcut(g,getX(),getY(),isHoveredOrFocused());
        }
    }

    @Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
    public static final class Events {
        @SubscribeEvent public static void init(ScreenEvent.Init.Post event) {
            if (event.getScreen() instanceof InventoryScreen screen)
                event.addListener(new InventoryShortcut(screen));
        }

        @SubscribeEvent public static void hud(RenderGuiEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null || mc.screen != null || mc.options.hideGui
                    || mc.options.renderDebug || AutoClient.unreadCount()==0) return;
            GuiGraphics g = event.getGuiGraphics();
            shortcut(g,g.guiWidth()-HUD_GUTTER,g.guiHeight()-HUD_GUTTER,false);
        }

        @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
            lastEntry = -1;
            lastFilter = 0;
        }
    }
}
