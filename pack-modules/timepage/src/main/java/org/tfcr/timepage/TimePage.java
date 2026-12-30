package org.tfcr.timepage;

import com.tfcr.expeditions.IceAge;
import java.lang.reflect.Field;
import net.dries007.tfc.client.screen.CalendarScreen;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.calendar.ICalendar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.LoggerFactory;

@Mod(value = "tfcr_timepage", dist = Dist.CLIENT)
public final class TimePage {
    public TimePage() {
        NeoForge.EVENT_BUS.addListener(TimePage::init);
        NeoForge.EVENT_BUS.addListener(TimePage::render);
    }

    private static void init(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof CalendarScreen screen && Clock.read() != null) {
            event.addListener(new Leaf(screen));
        }
    }

    // Draw after TFC's native labels. The slots, moon, title and other inventory tabs stay usable.
    private static void render(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof CalendarScreen screen) {
            for (var child : screen.children()) {
                if (child instanceof Leaf leaf) {
                    leaf.paint(event.getGuiGraphics(), Clock.read());
                    break;
                }
            }
        }
    }

    /** Expeditions 1.1.0 Season payload mirror. Resolve once and never mutate a game rule or timer. */
    private record Clock(long now, int monthLength, Deadline deadline) {
        private static final Field ACTIVE = field("local", boolean.class);
        private static final Field ORIGIN = field("clientOrigin", long.class);

        private static Field field(String name, Class<?> type) {
            try {
                Field f = IceAge.class.getDeclaredField(name);
                if (f.getType() == type && f.trySetAccessible()) return f;
            } catch (ReflectiveOperationException | SecurityException e) {
                LoggerFactory.getLogger("tfcr_timepage").warn("Missing Season field {}", name, e);
                return null;
            }
            LoggerFactory.getLogger("tfcr_timepage").warn("Inaccessible Season field {}", name);
            return null;
        }

        static Clock read() {
            if (Minecraft.getInstance().level == null || ACTIVE == null || ORIGIN == null) return null;
            try {
                if (!ACTIVE.getBoolean(null)) return null;
                long now = Calendars.CLIENT.getCalendarTicks();
                int length = Calendars.CLIENT.getCalendarDaysInMonth();
                Deadline end = Deadline.read(true, ORIGIN.getLong(null), now);
                return end == null || length <= 0 ? null : new Clock(now, length, end);
            } catch (IllegalAccessException unavailable) {
                return null;
            }
        }

        Component date(long ticks) {
            return ICalendar.getTimeAndDate(ticks, monthLength);
        }
    }

    private static Component word(String key) {
        return Component.translatable("tfcr_timepage." + key);
    }

    private static final class Leaf extends AbstractButton {
        private boolean open;

        Leaf(CalendarScreen screen) {
            super(screen.getGuiLeft() + 103, screen.getGuiTop() + 4, 48, 14, word("open"));
        }

        @Override public void onPress() {
            open = !open;
            setMessage(word(open ? "back" : "open"));
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
            Clock c = open ? Clock.read() : null;
            if (c != null) {
                out.add(NarratedElementType.HINT, Component.translatable("tfcr_timepage.read",
                        c.deadline.days(), word(c.deadline.label()), c.date(c.now), c.date(c.deadline.target())));
            }
        }

        // The parent paints its label layer after widgets. Paint the leaf in the final screen pass.
        @Override protected void renderWidget(GuiGraphics gui, int x, int y, float delta) {}

        void paint(GuiGraphics gui, Clock c) {
            visible = active = c != null;
            if (!visible) {
                if (open) onPress();
                return;
            }
            int x = getX(), y = getY();
            boolean focus = isHoveredOrFocused();
            gui.fill(x, y, x+48, y+14, focus ? 0xffffe5a4 : 0xff503c2a);
            gui.fill(x+1, y+1, x+47, y+13, focus ? 0xff82442a : 0xff493327);
            gui.fill(x+2, y+1, x+46, y+2, 0xffa6764b);
            gui.fill(x+3, y+6, x+6, y+9, 0xffff973e);
            line(gui, getMessage(), x+8, y+3, 38, 0xffffe2af);
            if (open) panel(gui, x-96, y+15, c);
        }

        private void panel(GuiGraphics gui, int x, int y, Clock c) {
            // Native calendar labels occupy y=22..63. Stop well above the player's slots.
            gui.fill(x, y, x+162, y+48, 0xff493429);
            gui.fill(x+1, y+1, x+161, y+47, 0xff99704c);
            gui.fill(x+2, y+2, x+160, y+46, 0xff281f1a);
            gui.fill(x+3, y+3, x+59, y+45, 0xff38221b);
            gui.fill(x+59, y+4, x+60, y+44, 0xff765437);
            gui.fill(x+64, y+23, x+156, y+24, 0xff604332);
            Cinders.draw(gui::fill, x+31, y+6, c.deadline.days());
            line(gui, word(c.deadline.label()), x+4, y+34, 54, 0xffffd59e);
            line(gui, word("today"), x+63, y+3, 94, 0xffdbc3a3);
            line(gui, c.date(c.now), x+63, y+13, 94, 0xfffff5dd);
            line(gui, word("due"), x+63, y+25, 94, 0xffefac6e);
            line(gui, c.date(c.deadline.target()), x+63, y+35, 94, 0xffffe2ab);
        }

        private static void line(GuiGraphics gui, Component text, int x, int y, int width, int color) {
            Font font = Minecraft.getInstance().font;
            int size = font.width(text);
            float scale = Math.min(1f, (float) width / Math.max(1, size));
            gui.pose().pushPose();
            gui.pose().translate(x + (width - size * scale) / 2, y + (1 - scale) * 4, 0);
            gui.pose().scale(scale, scale, 1);
            gui.drawString(font, text, 0, 0, color, false);
            gui.pose().popPose();
        }
    }
}
