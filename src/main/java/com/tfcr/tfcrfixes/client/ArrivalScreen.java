package com.tfcr.tfcrfixes.client;

import com.tfcr.tfcrfixes.arrival.ArrivalCities;
import com.tfcr.tfcrfixes.arrival.FirstArrival;
import java.text.Collator;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.HashMap;
import net.yazloysasha.tfcrealworld.util.geography.GeographyManager;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.yazloysasha.tfcrealworld.client.GeographyMapTexture;
import net.yazloysasha.tfcrealworld.config.TFCRealWorldConfig;

public final class ArrivalScreen extends Screen implements ReadWithoutToasts {
    private static boolean pending;
    private static boolean attempted;
    private static final int ROW = 14;
    private static final int GOLD = 0xffffd581;
    private static final int INK = 0xff112533;
    private static final int WHITE = 0xfff7f5e7;
    private record Point(String ref, String title, String search, double u, double v, boolean capital) {}
    private List<Point> cities, visible;
    private Point choice;
    private EditBox search;
    private Button confirm;
    private int left, top, mapW, mapH, side, listLeft, rows, scroll;
    private double zoom = 1, panX, panY;
    private boolean sent;
    private String query = "";

    private static Component label(String key) { return Component.translatable("tfcr.arrival." + key); }
    public static void register() {
        FirstArrival.showOffer = available -> {
            pending = available;
            Minecraft mc = Minecraft.getInstance();
            if (!available && mc.screen instanceof ArrivalScreen) mc.setScreen(null);
        };
        NeoForge.EVENT_BUS.addListener(ArrivalScreen::openWhenReady);
        NeoForge.EVENT_BUS.addListener(ArrivalScreen::logout);
    }
    private static void logout(ClientPlayerNetworkEvent.LoggingOut event) { pending = false; attempted = false; }
    private static void openWhenReady(ClientTickEvent.Post event) {
        if (!pending) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getOverlay() != null ||
            mc.screen != null) return;
        pending = false;
        mc.setScreen(new ArrivalScreen());
    }

    private ArrivalScreen() { super(label("title")); }

    @Override protected void init() {
        int w = Math.min(width - 16, 720);
        side = Mth.clamp(w / 4, 91, 155);
        mapW = Math.min(w - side - 7, (height - 110) * 2);
        mapH = mapW / 2;
        left = (width - mapW - side - 7) / 2;
        top = (height - mapH) / 2 - 1;
        listLeft = left + mapW + 7;
        rows = Math.max(1, (mapH - 23) / ROW);
        String lang = minecraft.getLanguageManager().getSelected();
        double sx = TFCRealWorldConfig.HORIZONTAL_SCALE.get() * 2.0;
        double sz = TFCRealWorldConfig.VERTICAL_SCALE.get() * 2.0;
        if (cities == null) {
            var active = ArrivalCities.active();
            var names = new HashMap<String, Integer>();
            active.forEach(c -> names.merge(c.node().getTitle(lang), 1, Integer::sum));
            var collation = Collator.getInstance(Locale.forLanguageTag(lang.replace('_', '-')));
            cities = active.stream().map(c -> {
                String name = c.node().getTitle(lang);
                String parent = c.node().parentRef();
                var region = parent == null ? null : GeographyManager.get(parent);
                String area = region == null ? "" : region.getTitle(lang);
                // In Chinese, for example, there are three different places named 乔治敦.
                boolean ambiguous = names.get(name) > 1 || name.length() == 1;
                String title = ambiguous && !area.isBlank() ? name + " · " + area : name;
                String words = name + " " + c.node().getTitle("en_us") + " " + c.node().slug();
                if (ambiguous) words += " " + area;
                return new Point(c.id(), title, searchKey(words), .5 + c.x() / sx, .5 + c.z() / sz, c.node().capital());
            }).sorted(Comparator.comparing(Point::title, collation).thenComparing(Point::ref)).toList();
        }
        search = addRenderableWidget(new EditBox(font, listLeft + 1, top + 1, side - 2, 16, label("search")));
        search.setHint(label("search"));
        search.setMaxLength(48);
        search.setValue(query);
        search.setResponder(this::filter);
        filter(query);
        int controls = top + mapH + 19;
        addRenderableWidget(Button.builder(label("stay"), b -> submit(""))
            .bounds(left, controls, Math.min(138, mapW / 2), 20).build());
        confirm = addRenderableWidget(Button.builder(label("go"), b -> {
            if (choice != null) submit(choice.ref());
        }).bounds(listLeft, controls, side, 20).build());
        confirm.active = choice != null;
        addRenderableWidget(Button.builder(Component.literal("−"), b -> scale(.67, .5, .5))
            .bounds(listLeft - 70, controls, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("1×"), b -> { zoom = 1; panX = panY = 0; })
            .bounds(listLeft - 49, controls, 22, 20).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> scale(1.5, .5, .5))
            .bounds(listLeft - 26, controls, 20, 20).build());
        clampPan();
    }
    private static String searchKey(String value) {
        // Permit an unaccented search (e.g. Sao Paulo) without changing display names.
        return Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "").replace('_', ' ');
    }
    private void filter(String value) {
        query = value;
        String needle = searchKey(value.strip());
        visible = cities.stream().filter(p -> p.search().contains(needle)).toList();
        if (choice != null && !visible.contains(choice)) choice = null;
        scroll = 0;
        if (confirm != null) confirm.active = choice != null;
    }
    private void submit(String ref) {
        if (!sent && minecraft.getConnection() != null) {
            sent = true;
            attempted = !ref.isEmpty();
            PacketDistributor.sendToServer(new FirstArrival.Choose(ref));
        }
        minecraft.setScreen(null);
    }
    // The two explicit buttons make the one-time decision. ESC should not consume it by mistake.
    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return true; }

    private boolean onMap(double x, double y) { return x >= left && x < left + mapW && y >= top && y < top + mapH; }
    private int sx(Point p) { return left + (int)Math.round(mapW * p.u() * zoom - panX); }
    private int sy(Point p) { return top + (int)Math.round(mapH * p.v() * zoom - panY); }
    private void clampPan() {
        panX = Mth.clamp(panX, 0.0, (zoom - 1) * mapW);
        panY = Mth.clamp(panY, 0.0, (zoom - 1) * mapH);
    }
    private void scale(double by, double u, double v) {
        double z = Mth.clamp(zoom * by, 1, 16);
        panX = (panX + u * mapW) * z / zoom - u * mapW;
        panY = (panY + v * mapH) * z / zoom - v * mapH;
        zoom = z;
        clampPan();
    }
    private Point at(double x, double y) {
        if (onMap(x, y)) {
            double best = 36.0;
            Point nearest = null;
            for (Point p : visible) {
                double dx = x - sx(p), dy = y - sy(p);
                if (dx*dx + dy*dy < best) {
                    best = dx*dx + dy*dy;
                    nearest = p;
                }
            }
            return nearest;
        }
        if (x >= listLeft && x < listLeft + side && y >= top + 22 && y < top + 22 + rows * ROW) {
            int index = scroll + (int)(y - top - 22) / ROW;
            if (index < visible.size()) return visible.get(index);
        }
        return null;
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        Point hit = at(x, y);
        if (button == 0 && hit != null) {
            choice = hit;
            confirm.active = true;
            setFocused(null);
            if (onMap(x, y)) {
                scroll = Mth.clamp(visible.indexOf(hit) - rows / 2, 0, Math.max(0, visible.size() - rows));
            } else {
                zoom = Math.max(zoom, 2);
                panX = mapW * (hit.u() * zoom - .5);
                panY = mapH * (hit.v() * zoom - .5);
                clampPan();
            }
            return true;
        }
        return super.mouseClicked(x, y, button);
    }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) {
        if (onMap(x, y)) {
            scale(Math.pow(1.25, v), (x - left) / mapW, (y - top) / mapH);
            return true;
        }
        if (x >= listLeft) {
            scroll = Mth.clamp(scroll - (int)Math.signum(v) * 3, 0, Math.max(0, visible.size() - rows));
            return true;
        }
        return super.mouseScrolled(x, y, h, v);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button == 0 && onMap(x, y)) {
            panX -= dx; panY -= dy; clampPan(); return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }
    @Override public void render(GuiGraphics g, int mx, int my, float partialTick) {
        g.fill(0, 0, width, height, 0xb0081924);
        int edge = listLeft + side;
        g.fill(left - 6, top - 36, edge + 6, top + mapH + 45, 0xfa102230);
        g.renderOutline(left - 6, top - 36, edge - left + 12, mapH + 81, 0xff526978);
        g.drawString(font, title, left, top - 29, GOLD);
        String count = visible.size() + " / " + cities.size();
        int countX = left + font.width(title) + 12;
        if (countX + font.width(count) <= edge) g.drawString(font, count, countX, top - 29, WHITE);
        g.drawString(font, font.plainSubstrByWidth(label(attempted ? "retry" : "help").getString(), edge - left), left, top - 15, 0xffbed2d9);
        g.enableScissor(left, top, left + mapW, top + mapH);
        var map = GeographyMapTexture.getOrCreate();
        int tw = GeographyMapTexture.width(), th = GeographyMapTexture.height();
        g.blit(map, left - (int)panX, top - (int)panY, (int)(mapW * zoom), (int)(mapH * zoom), 0f, 0f, tw, th, tw, th);
        Point hover = at(mx, my);
        for (Point point : visible) {
            int x = sx(point), y = sy(point);
            if (!onMap(x, y)) continue;
            int r = point.capital() ? 2 : 1;
            g.fill(x-r, y-r, x+r+1, y+r+1, 0xcf0a2434);
            g.fill(x-r+1, y-r+1, x+r, y+r, point.capital() ? 0xffffecd0 : 0xffb9ffef);
        }
        if (choice != null) marker(g, choice, GOLD);
        if (hover != null) marker(g, hover, WHITE);
        g.disableScissor();
        g.renderOutline(left, top, mapW, mapH, 0xff4c7481);
        for (int row = 0; row < rows && scroll + row < visible.size(); row++) {
            Point point = visible.get(scroll + row);
            int y = top + 22 + ROW * row;
            g.fill(listLeft, y, edge, y + ROW - 1, point == choice ? 0xff87612c : point == hover ? 0xff39576a : 0xff1d3545);
            g.drawString(font, font.plainSubstrByWidth(point.title(), side - 8), listLeft + 3, y + 3, WHITE);
        }
        if (visible.size() > rows) {
            int y = top + 22 + scroll * (rows * ROW - 7) / (visible.size() - rows);
            g.fill(edge - 2, y, edge, y + 6, GOLD);
        }
        String status = choice == null ? label("once").getString() : Component.translatable("tfcr.arrival.destination", choice.title()).getString();
        g.drawString(font, font.plainSubstrByWidth(status, edge - left), left, top + mapH + 6, GOLD);
        super.render(g, mx, my, partialTick);
        if (hover != null) g.renderTooltip(font, Component.literal(hover.title()), mx, my);
    }
    private void marker(GuiGraphics g, Point p, int color) {
        int x = sx(p), y = sy(p);
        g.renderOutline(x-5, y-5, 11, 11, INK);
        g.renderOutline(x-4, y-4, 9, 9, color);
        g.fill(x-1, y-1, x+2, y+2, color);
    }
    @Override public void renderBackground(GuiGraphics g, int x, int y, float partialTick) {}
}
