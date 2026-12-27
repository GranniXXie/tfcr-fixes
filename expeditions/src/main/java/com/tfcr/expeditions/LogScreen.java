package com.tfcr.expeditions;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import static com.tfcr.expeditions.Expeditions.text;

/** A snapshot taken when the log is opened, with independently browsable route legs. */
final class LogScreen extends Screen implements com.tfcr.tfcrfixes.client.ReadWithoutToasts {
    private static final int INK = 0xff183b45, MIST = 0xffdae7df, PAPER = 0xfffff2d2;
    private static final int DEEP = 0xff103239, WATER = 0xff195054, SUN = 0xffffc45f;
    private static final int SEAL = 0xff973f22, PALE = 0xff87ceba;
    private final CompoundTag page;
    private final int completed, next;
    private final boolean last;

    private boolean stamped(int i) {
        return last ? (page.getInt("stamps") & (1 << i)) != 0 : i < completed;
    }
    private int selected;
    private int x, y, w, h, spine, cell, count, rowY, scroll, overflow;
    private Component hover;

    static void initClient() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
            (net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) -> IceAge.sync(false, WinterClock.NONE));
    }

    static void open(CompoundTag data) {
        if (Minecraft.getInstance().player != null) Minecraft.getInstance().setScreen(new LogScreen(data));
    }

    private LogScreen(CompoundTag page) {
        super(text(page.getBoolean("last") ? "last.name" : "ice.name"));
        this.page = page;
        this.last = page.getBoolean("last");
        this.count = last ? Crossing.GOALS.length : Winter.MILESTONES.length;
        this.completed = Mth.clamp(page.getInt("stage"), 0, count);
        int cursor = 0;
        while (cursor < count && stamped(cursor)) cursor++;
        if (last && page.getBoolean("moon") && stamped(5)) cursor = stamped(6) ? 7 : 6;
        this.next = cursor;
        this.selected = Math.min(cursor, count - 1);
    }

    @Override protected void init() {
        w = Math.min(444,width - 12);
        h = Math.min(226,height - 10);
        x = (width - w) / 2;
        y = (height - h) / 2;
        spine = x + Math.round(w * .39f);
        rowY = y + 31;
        cell = (h - 55) / count;
    }

    @Override public boolean isPauseScreen() { return false; }
    private void select(int i) {
        selected = Mth.clamp(i,0,count-1);
        scroll = 0;
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && mx >= x+w-25 && mx < x+w && my >= y && my < y+24) {
            onClose();
            return true;
        }
        if (button == 0 && mx >= x && mx < spine && my >= rowY && my < rowY+cell*count) {
            select(((int)my-rowY)/cell);
            return true;
        }
        return super.mouseClicked(mx,my,button);
    }

    @Override public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (v == 0) return false;
        if (mx > spine && overflow > 0) scroll = Mth.clamp(scroll + (v > 0 ? -1 : 1),0,overflow);
        else select(selected + (v > 0 ? -1 : 1));
        return true;
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_RIGHT) select(selected+1);
        else if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_LEFT) select(selected-1);
        else if (key == GLFW.GLFW_KEY_PAGE_DOWN) scroll = Math.min(scroll+3,overflow);
        else if (key == GLFW.GLFW_KEY_PAGE_UP) scroll = Math.max(scroll-3,0);
        else return super.keyPressed(key,scan,modifiers);
        return true;
    }

    private int bodyWidth;
    private String bodyText;
    private final java.util.List<String> wrapped = new java.util.ArrayList<>();

    // Modern UI may reuse another locale's offsets for a translated Component.
    // Measure the plain strings we actually draw and keep whole words together.
    private java.util.List<String> bodyLines(String value, int width) {
        if (width == bodyWidth && value.equals(bodyText)) return wrapped;
        bodyWidth = width;
        bodyText = value;
        wrapped.clear();
        var breaks = java.text.BreakIterator.getLineInstance(Locale.ROOT);
        for (var paragraph : value.split("\\n", -1)) {
            if (paragraph.isBlank()) {
                wrapped.add("");
                continue;
            }
            breaks.setText(paragraph);
            int start = 0;
            while (start < paragraph.length()) {
                int end = start;
                for (int next = breaks.following(start); next != java.text.BreakIterator.DONE; next = breaks.next()) {
                    if (font.width(paragraph.substring(start, next).stripTrailing()) > width) break;
                    end = next;
                }
                if (end == start) {
                    end = paragraph.offsetByCodePoints(start, 1);
                    while (end < paragraph.length()) {
                        int next = paragraph.offsetByCodePoints(end, 1);
                        if (font.width(paragraph.substring(start, next)) > width) break;
                        end = next;
                    }
                }
                wrapped.add(paragraph.substring(start, end).stripTrailing());
                start = end;
            }
        }
        return wrapped;
    }


    private void line(GuiGraphics g, Component t, int l, int top, int max, int color, int mx, int my) {
        String s = t.getString();
        if (font.width(s)>max) {
            s = font.plainSubstrByWidth(s,Math.max(1,max-font.width("…"))) + "…";
            if (mx >= l && mx <= l+max && my >= top-4 && my <= top+12) hover=t;
        }
        g.drawString(font,s,l,top,color,false);
    }

    private static String temp(int tenths) {
        return String.format(Locale.ROOT,"%.1f °C",tenths/10.0);
    }

    private Component goal(int i) {
        if (last) return text("last.body." + i);
        if (completed == count && i == count - 1)
            return text("ice.certificate", page.getLong("elapsed"), temp(page.getInt("reading")));
        return text("ice.body." + i);
    }

    private Component status(int i) {
        if (last) {
            if (i == 5 && page.contains("landed")) return text(page.getBoolean("early") ? "last.arrived" : "last.behind",
                    1 + page.getLong("landed") / WinterClock.DAY);
            if (i == 7 && page.contains("bed")) return page.getInt("hours") > 0
                    ? text("last.time", page.getInt("hours")) : text("last.ripe");
            if (stamped(i)) return text("done");
            if (i == 1) return text("last.hearth", page.getInt("progress"));
            if (i == 3) return text("last.air",page.getBoolean("air") ? "+" : "–",page.getInt("portions"));
            return text("last.check." + i);
        }
        if (completed > i) return i == 5 ? text("ice.sample", temp(page.getInt("reading"))) : text("done");
        if (i > completed) return text("ice.later");
        if (i == 1) return text("holding", page.getInt("charge"), Winter.WARM_UP);
        if (i == 3) return text("ice.layers", page.getInt("layers"));
        if (i == 6) {
            if (page.getInt("relay") > Winter.RADIUS) return text("range",page.getInt("relay"));
            if (!page.getBoolean("night")) return text("ice.night");
        }
        if (i == 7 && page.getInt("return") > Winter.RADIUS) return text("range",page.getInt("return"));
        if (i == 2 || i == 4 || i == 6 || i == 7) {
            int room = page.getInt("room");
            if ((room & Camp.ROOF) == 0) return text("need_roof");
            if ((room & Camp.WALLS) == 0) return text("need_walls");
            if ((room & Camp.FIRE) == 0) return text("need_fire");
            if (!page.getBoolean("ground")) return text("ice.ground");
        }
        if (i == 7) return text(page.getInt("portions") > 0 ? "ice.seal" : "ice.supper");
        if (i >= 3 && page.getInt("layers") < 2) return text("need_coat");
        if (i == 2 || i == 6) return text("holding", page.getInt("progress"), i == 2 ? Winter.SHELTER : Winter.WATCH);
        if (page.getInt("portions") < 4 || !page.getBoolean("thermometer") || !page.getBoolean("tinder"))
            return text("kit",page.getInt("layers"),page.getInt("portions"),
                page.getBoolean("thermometer") ? "+" : "–", page.getBoolean("tinder") ? "+" : "–");
        if (i == 5) {
            if (page.getInt("return") < Winter.DISTANCE) return text("ice.travel",page.getInt("return"));
            if (!page.getBoolean("sky")) return text("need_sky");
            return text("ice.cold");
        }
        return text("ice.seal");
    }

    private static void star(GuiGraphics g, int cx, int cy, int colour) {
        g.fill(cx-6,cy,cx+7,cy+1,colour);
        g.fill(cx,cy-7,cx+1,cy+8,colour);
        g.fill(cx-1,cy-3,cx+2,cy+4,colour);
        g.fill(cx-3,cy-1,cx+4,cy+2,colour);
        g.fill(cx,cy,cx+1,cy+1,DEEP);
    }

    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        super.render(g,mx,my,partial);
        hover = null;
        int r=x+w, b=y+h;
        g.fill(x-3,y-3,r+3,b+3,0xa0101c24);
        g.fill(x,y,r,b,DEEP);
        g.fill(x,y+25,spine,b-20,WATER);
        g.fill(spine,y+25,r,b-20,PAPER);
        g.fill(x,y+23,r,y+25,SUN);
        star(g,x+14,y+11,SUN);
        String reading = "%02d h   %s".formatted(page.getInt("clock"),temp(page.getInt("temperature")));
        int stats = r-29-font.width(reading);
        line(g,title,x+28,y+8,stats-x-34,PAPER,mx,my);
        g.drawString(font,reading,stats,y+8,PALE,false);
        g.drawString(font,"×",r-15,y+8,PAPER,false);
        for (int i=0;i<count;i++) {
            int ty=rowY+i*cell, cy=ty+cell/2;
            boolean active=i==selected;
            boolean over=mx>=x&&mx<spine&&my>=ty&&my<ty+cell;
            if (active || over) g.fill(x+4,ty,spine-4,ty+cell-1,active?PAPER:0xff266469);
            if (i<count-1) g.fill(x+15,cy+3,x+16,cy+cell-3,0xff61958a);
            int badge=stamped(i)?(active?WATER:PALE):i==next?(active?SEAL:SUN):0xff8bb4ab;
            g.fill(x+11,cy-4,x+20,cy+5,badge);
            if (!stamped(i)) g.fill(x+13,cy-2,x+18,cy+3,active?PAPER:WATER);
            if (i==next) g.fill(x+14,cy-1,x+17,cy+2,badge);
            line(g,text((last ? "last.title." : "ice.title.")+i),x+26,cy-4,spine-x-33,active?INK:i==next?SUN:PAPER,mx,my);
        }
        int l=spine+9, span=r-l-9;
        String marker = selected == 6 && page.contains("site") ? "site" : "home";
        BlockPos target = BlockPos.of(page.getLong(marker));
        Component position = !page.contains(marker) ? text("ice.first")
            : Component.literal("X " + target.getX() + "   Z " + target.getZ());
        if (last) {
            if (selected >= 6 && page.contains("bed")) {
                var place = BlockPos.of(page.getLong("bed"));
                position = Component.literal("X " + place.getX() + "   Y " + place.getY() + "   Z " + place.getZ());
            } else position = text("last.shift",temp(page.getInt("loss")));
        }
        line(g,position,l,y+34,span-20,WATER,mx,my);
        star(g,r-17,y+37,SEAL);
        g.fill(l,y+47,r-9,y+48,0xffb6b99c);
        int footer=b-47;
        var lines=bodyLines(goal(selected).getString(),span-8);
        int shown=Math.max(1,(footer-(y+52))/11);
        overflow=Math.max(0,lines.size()-shown);
        scroll=Math.min(scroll,overflow);
        for(int i=scroll;i<lines.size()&&i<scroll+shown;i++)
            g.drawString(font,lines.get(i),l,y+54+(i-scroll)*11,INK,false);
        if(overflow>0) {
            int height=shown*11;
            g.fill(r-10,y+54,r-8,y+54+height,0xffe2d2ae);
            int thumb=height*shown/lines.size();
            int t=y+54+(height-thumb)*scroll/overflow;
            g.fill(r-10,t,r-8,t+thumb,SEAL);
        }
        g.fill(l-2,footer+2,r-7,b-25,MIST);
        line(g,status(selected),l+2,footer+8,span-4,stamped(selected)?WATER:SEAL,mx,my);
        int days = page.getInt("front");
        Component footerText = days == 0 ? text("ice.today",page.getInt("heat")) : text("ice.weather",page.getInt("heat"),days);
        if (last) footerText = page.contains("deadline") ? text("last.hours", page.getString("deadline"))
                : page.getInt("remaining") > 0 ? text("last.days",page.getInt("remaining"))
                : text("last.end");
        line(g,footerText,x+8,b-14,w-62,last && page.getInt("remaining") <= 10 ? SUN : PAPER,mx,my);
        g.drawString(font,completed+" / "+count,r-38,b-14,SUN,false);
        if (hover!=null) g.renderTooltip(font,hover,mx,my);
    }
}
