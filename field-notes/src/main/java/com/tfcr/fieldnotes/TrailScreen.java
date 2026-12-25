package com.tfcr.fieldnotes;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import static com.tfcr.fieldnotes.TrailTip.text;

/** The small banner never grabs focus. The shelf is keyboard and mouse accessible. */
final class TrailScreen extends Screen {
    private static final int INK = 0xff152a30, INSET = 0xff213b40, EDGE = 0xff527474,
        PAPER = 0xfff5e4b8, GOLD = 0xfff5c779, LIGHT = 0xfff9f4dc, DIM = 0xffc3d4c9, TEAL = 0xff8ed9b7;
    private final List<TrailTip> order = new ArrayList<>();
    private int x, y, w, h, split, rows, scroll, current;
    private int keyFocus;

    TrailScreen(TrailTip focus) {
        super(text("shelf"));
        if (focus != null) order.add(focus);
        for (boolean seen : new boolean[]{true, false}) {
            for (TrailTip t : TrailTip.values()) if (t != focus && TrailClient.seen(t) == seen) order.add(t);
        }
    }
    @Override protected void init() {
        w = Math.min(422, width - 14);
        h = Math.min(265, height - 14);
        x = (width - w) / 2;
        y = (height - h) / 2;
        split = x + (w * 43) / 100;
        rows = Math.max(2, (h - 56) / 20);
        select(current);
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float tick) {}
    private static void frame(GuiGraphics g, int x, int y, int w, int h, int stroke, int fill) {
        g.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x66061116);
        g.fill(x, y, x + w, y + h, stroke);
        g.fill(x+1, y+1, x+w-1, y+h-1, fill);
    }
    private static void line(GuiGraphics g, Font f, Component text, int x, int y, int max, int c) {
        if (f.width(text) <= max) g.drawString(f, text, x, y, c, false);
        else g.drawString(f, f.plainSubstrByWidth(text.getString(), Math.max(1, max-8)) + "…", x, y, c, false);
    }
    private static int wrap(GuiGraphics g, Font f, List<FormattedCharSequence> text, int x, int y, int c) {
        for (var part : text) {
            g.drawString(f, part, x, y, c, false);
            y += 11;
        }
        return y;
    }
    private static Component shortcut() { return TrailClient.KEY.getTranslatedKeyMessage(); }
    static void card(GuiGraphics g, TrailTip tip, int age) {
        Font f = Minecraft.getInstance().font;
        // Reserve the pack's top-right map and the first row of status effects.
        int reserve = Math.min(105, Math.max(7, g.guiWidth() - 219));
        int w = Math.min(252, g.guiWidth() - reserve - 7);
        int x = Math.min((g.guiWidth() - w) / 2, g.guiWidth() - reserve - w);
        int pad = 38, tw = w - pad - 9;
        var body = f.split(tip.description(), tw);
        var title = f.split(tip.title(), tw);
        int h = 27 + 11 * (body.size() + title.size());
        int edge = Math.min(age, TrailClient.DURATION - age);
        int slide = Math.max(0, 7-edge);
        int y = 13 - (h+17) * slide * slide / 49;
        int accent = tip.accent();
        g.pose().pushPose();
        g.pose().translate(0, 0, 350);
        frame(g,x,y,w,h,EDGE,0xf211272b);
        g.fill(x+1,y+1,x+4,y+h-1,accent);
        g.fill(x+9,y+8,x+32,y+31,INSET);
        g.fill(x+9,y+30,x+32,y+31,accent);
        g.renderItem(tip.badge(), x+13,y+11);
        int top = wrap(g,f,title,x+pad,y+7,accent);
        wrap(g,f,body,x+pad,top+1,LIGHT);
        int fy = y+h-14;
        var left = text("action",shortcut());
        var right = text("history",shortcut());
        int rw = f.width(right);
        line(g,f,left,x+pad,fy,tw-rw-5,GOLD);
        line(g,f,right,x+w-rw-9,fy,rw,DIM);
        g.fill(x+4,y+h-2,x+w-1,y+h-1,INSET);
        g.fill(x+4,y+h-2,x+4+(w-5)*(TrailClient.DURATION-age)/TrailClient.DURATION,y+h-1,accent);
        g.pose().popPose();
    }

    private void select(int i) {
        current = Math.clamp(i, 0, order.size()-1);
        scroll = Math.clamp(scroll, Math.max(0,current-rows+1), Math.min(current,Math.max(0,order.size()-rows)));
    }
    private boolean over(double mx, double my, int l, int t, int w, int h) {
        return mx>=l && mx<l+w && my>=t && my<t+h;
    }
    private int rowAt(double mx, double my) {
        return over(mx,my,x+6,y+28,split-x-12,20*rows) ? scroll+(int)(my-y-28)/20 : -1;
    }
    private boolean book(double mx, double my) { return over(mx,my,split+9,y+h-52,x+w-split-20,20); }
    private boolean quiet(double mx, double my) { return over(mx,my,split+9,y+h-28,x+w-split-20,20); }
    private boolean close(double mx, double my) { return over(mx,my,x+w-22,y+2,21,20); }
    private void button(GuiGraphics g, int top, boolean hover, Component label, int c) {
        int l=split+9, end=x+w-11;
        g.fill(l,top,end,top+20,hover ? c : INSET);
        if (!hover) g.fill(l,top,l+2,top+20,c);
        line(g,font,label,l+7,top+6,end-l-13,hover?INK:c);
    }
    @Override public void render(GuiGraphics g, int mx, int my, float tick) {
        g.fill(0,0,width,height,0x8211191c);
        frame(g,x,y,w,h,EDGE,INK);
        int right = x+w;
        g.fill(x+1,y+1,right-1,y+23,0xff204943);
        g.fill(x+1,y+23,right-1,y+24,GOLD);
        line(g,font,title,x+10,y+8,w-108,GOLD);
        int n = (int)order.stream().filter(TrailClient::seen).count();
        var count = text("progress",n,order.size());
        g.drawString(font,count,right-29-font.width(count),y+8,LIGHT,false);
        g.drawString(font,"×",right-15,y+8,close(mx,my)?GOLD:LIGHT,false);
        int hover=rowAt(mx,my);
        for (int j=0;j<rows && j+scroll<order.size();j++) {
            int i=j+scroll, ry=y+28+j*20;
            var tip=order.get(i);
            int color=i==current?LIGHT:TrailClient.seen(tip)?DIM:0xff9cb4b1;
            if (i==current || i==hover) g.fill(x+6,ry,split-8,ry+19,i==current?0xff326058:INSET);
            if (i==current || TrailClient.seen(tip)) g.fill(x+6,ry+2,x+8,ry+17,tip.accent());
            g.renderItem(tip.badge(),x+11,ry+1);
            line(g,font,tip.title(),x+30,ry+6,split-x-42,color);
        }
        if (rows < order.size()) {
            int r = rows*20, sy=y+28+r*scroll/order.size();
            g.fill(split-5,y+28,split-3,y+28+r,INSET);
            g.fill(split-5,sy,split-3,sy+Math.max(5,r*rows/order.size()),TEAL);
        }
        line(g,font,text("move"),x+9,y+h-16,split-x-11,DIM);
        var tip = order.get(current);
        int l=split+11, tw=right-l-12;
        g.fill(split+3,y+29,right-6,y+h-58,PAPER);
        g.fill(split+3,y+29,right-6,y+32,tip.accent());
        g.renderItem(tip.badge(),l,y+39);
        int after = wrap(g,font,font.split(tip.title(),tw-22),l+21,y+42,INK);
        int by = Math.max(after+6,y+62);
        wrap(g,font,font.split(tip.description(),tw),l,by,INK);
        button(g,y+h-52,book(mx,my)||keyFocus==1,text("go"),GOLD);
        button(g,y+h-28,quiet(mx,my)||keyFocus==2,text(TrailClient.muted()?"enable":"mute"),TEAL);
    }
    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx,my,button);
        if (close(mx,my)) { onClose(); return true; }
        int i=rowAt(mx,my);
        if (i>=0 && i<order.size()) { select(i); keyFocus=0; return true; }
        if (book(mx,my)) { TrailClient.open(order.get(current)); return true; }
        if (quiet(mx,my)) { TrailClient.toggle(); return true; }
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (dy!=0) select(current-(int)Math.signum(dy));
        return true;
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key==GLFW.GLFW_KEY_ESCAPE || TrailClient.KEY.matches(key,scan)) { onClose(); return true; }
        if (key==GLFW.GLFW_KEY_TAB) { keyFocus=(keyFocus+(hasShiftDown()?2:1))%3; return true; }
        if (key==GLFW.GLFW_KEY_UP || key==GLFW.GLFW_KEY_DOWN) {
            select(current+(key==GLFW.GLFW_KEY_DOWN?1:-1)); keyFocus=0; return true;
        }
        if (key==GLFW.GLFW_KEY_ENTER || key==GLFW.GLFW_KEY_KP_ENTER || key==GLFW.GLFW_KEY_SPACE) {
            if (keyFocus==2) TrailClient.toggle();
            else TrailClient.open(order.get(current));
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }
}
