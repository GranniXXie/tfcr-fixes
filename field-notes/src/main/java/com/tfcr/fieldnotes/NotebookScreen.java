package com.tfcr.fieldnotes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** No live entities or references to a server world are kept after the screen closes. */
final class NotebookScreen extends Screen {
    private static final int GREEN = 0xff214a43, PAPER = 0xfff8efd7, INK = 0xff233833, TAN = 0xffd9c69c;
    private static final int RUST = 0xff923f24, FAINT = 0xff615845, GOLD = 0xffedbe65;
    private static final int[] SEASONS = {0xff45754e, 0xff96610e, 0xffa14922, 0xff37627c};
    private static final String[] FILTERS = {"all", "animals", "plants"};
    private static final String[] SEASON_KEYS = {"spring", "summer", "autumn", "winter"};
    private static final int ROW = 16;
    private final FieldNotes.Pages pages;
    private final List<Entry> records = new ArrayList<>();
    private final List<Entry> matches = new ArrayList<>();
    private EditBox query;
    private Entry current;
    private Mob preview;
    private String[] fishHabitat;
    private int habitatWidth;
    private final ItemStack catchFilter = new ItemStack(BuiltInRegistries.ITEM.getOptional(
            ResourceLocation.parse("tfc:food/cod")).orElse(Items.COD));
    private ItemStack illustration = ItemStack.EMPTY;
    private int x, y, w, h, spine, scroll, filter, rows, first, tabWidth;
    private String find = "";

    private record Entry(String key, ResourceLocation id, String name, boolean plant, CompoundTag page) {}

    NotebookScreen(FieldNotes.Pages pages) {
        super(label("title"));
        this.pages = pages;
        for (String key : pages.content().getAllKeys()) {
            var page = pages.content().getCompound(key);
            var id = ResourceLocation.tryParse(page.getString("id"));
            if (id == null) continue;
            boolean flora = page.getBoolean("plant");
            String text;
            if (flora) {
                var block = BuiltInRegistries.BLOCK.getOptional(id);
                if (block.isEmpty()) continue;
                text = block.get().getName().getString();
            } else {
                var kind = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
                if (kind.isEmpty()) continue;
                text = kind.get().getDescription().getString();
            }
            String local = "notes." + id.getNamespace() + "." + id.getPath() + "." + page.getInt("variant");
            if (I18n.exists(local)) text = I18n.get(local);
            if (text.startsWith("entity.") || text.startsWith("block."))
                text = id.getPath().substring(id.getPath().lastIndexOf('/') + 1).replace('_',' ');
            records.add(new Entry(key, id, text, flora, page));
        }
        records.sort(Comparator.<Entry>comparingLong(r -> r.page.getLong("time")).reversed().thenComparing(Entry::name));
    }

    private static Component label(String key, Object... args) {
        return Component.translatable("notes.tfcr_field_notes." + key, args);
    }

    @Override protected void init() {
        w = Math.min(width - 16, 428);
        h = Math.min(height - 14, 256);
        x = (width - w) / 2;
        y = (height - h) / 2;
        spine = x + (int)(w * 0.43);
        tabWidth = (spine - x - 20) / 3;
        first = y + 64;
        rows = Math.max(1, (h - 85) / ROW);
        query = new EditBox(font, x + 16, y + 48, spine - x - 52, 12, label("search"));
        query.setBordered(false);
        query.setTextShadow(false);
        query.setTextColor(INK);
        query.setMaxLength(36);
        query.setValue(find);
        query.setResponder(value -> { find = value; filter(""); });
        addRenderableWidget(query);
        filter(current == null ? pages.focus() : current.key);
    }

    private void filter(String select) {
        matches.clear();
        String needle = find.strip().toLowerCase(Locale.ROOT);
        for (Entry entry : records) {
            if ((filter == 1 && entry.plant) || (filter == 2 && !entry.plant)
                    || (filter == 3 && entry.page.getInt("caught") == 0)) continue;
            if (!entry.name.toLowerCase(Locale.ROOT).contains(needle) && !entry.id.toString().contains(needle)) {
                // Only recorded flora reach this list. Share the old berry name with the recipe browser.
                if (!entry.plant || !entry.id.toString().equals("tfc:plant/gooseberry_bush")
                        || !I18n.exists("alias.tfcr.gooseberry.old")
                        || !I18n.get("alias.tfcr.gooseberry.old").toLowerCase(Locale.ROOT).contains(needle)) continue;
            }
            matches.add(entry);
        }
        Entry mark = matches.stream().filter(a -> a.key.equals(select)).findFirst().orElse(matches.isEmpty() ? null : matches.getFirst());
        scroll = 0;
        select(mark);
    }

    private void select(Entry selected) {
        current = selected;
        preview = null;
        fishHabitat = null;
        illustration = ItemStack.EMPTY;
        if (selected == null) return;
        int index = matches.indexOf(selected);
        if (index < scroll) scroll = index;
        if (index >= scroll + rows) scroll = index - rows + 1;
        if (current.plant) {
            illustration = new ItemStack(BuiltInRegistries.BLOCK.get(current.id).asItem());
            if (illustration.isEmpty() && current.id.getPath().startsWith("wild_crop/")) {
                var seeds = current.id.withPath(current.id.getPath().replace("wild_crop/", "seeds/"));
                illustration = new ItemStack(BuiltInRegistries.ITEM.get(seeds));
            }
        } else if (minecraft.level != null) {
            if ("tfc".equals(current.id.getNamespace())) {
                var fish = "pufferfish".equals(current.id.getPath()) ? ResourceLocation.withDefaultNamespace("pufferfish")
                    : current.id.withPrefix("food/");
                String clue = "journal.handson_tfc_fishing.place." + fish.toLanguageKey().replace('/', '.');
                if (I18n.exists(clue)) {
                    var item = BuiltInRegistries.ITEM.getOptional(fish);
                    if (item.isPresent()) {
                        // The GUI entity render treats fish as stranded. Show the
                        // actual catch beside the habitat from the fishing journal.
                        illustration = new ItemStack(item.get());
                        fishHabitat = I18n.get(clue).split(" · ", 4);
                        habitatWidth = 0;
                        for (String line : fishHabitat) habitatWidth = Math.max(habitatWidth, font.width(line));
                        return;
                    }
                }
            }
            var entity = BuiltInRegistries.ENTITY_TYPE.get(current.id).create(minecraft.level);
            if (entity instanceof Mob mob) {
                if (current.id.getNamespace().equals("untamedwilds")) WildVariants.preview(mob, current.page.getInt("variant"));
                preview = mob;
            }
        }
    }

    private void step(int direction) {
        if (matches.isEmpty()) return;
        select(matches.get(Mth.clamp(matches.indexOf(current) + direction, 0, matches.size()-1)));
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            if (mx >= x+w-20 && mx < x+w && my >= y && my < y+23) { onClose(); return true; }
            if (mx >= spine-29 && mx < spine-10 && my >= y+44 && my < y+60) {
                filter = filter == 3 ? 0 : 3;
                filter("");
                return true;
            }
            if (mx >= x+10 && mx < x+10+3*tabWidth && my >= y+25 && my < y+41) {
                filter = (int)(mx-x-10) / tabWidth;
                setFocused(null);
                filter("");
                return true;
            }
            if (mx >= x+9 && mx < spine-6 && my >= first && my < first+rows*ROW) {
                int index = scroll + (int)(my-first) / ROW;
                if (index < matches.size()) select(matches.get(index));
                setFocused(null);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (mx >= x && mx < spine && my >= y && my < y+h && dy != 0) {
            scroll = Mth.clamp(scroll - (int)Math.signum(dy) * 2, 0, Math.max(0, matches.size()-rows));
            return true;
        }
        return super.mouseScrolled(mx,my,dx,dy);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE || (!query.isFocused() && NotebookClient.KEY.matches(key, scan))) {
            onClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) { step(key==GLFW.GLFW_KEY_UP?-1:1); return true; }
        if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN) { step(key==GLFW.GLFW_KEY_PAGE_UP?-rows:rows); return true; }
        if (key == GLFW.GLFW_KEY_ENTER) { setFocused(null); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {}

    private void text(GuiGraphics g, String s, int left, int top, int colour, int limit) {
        String fit = font.width(s)>limit ? font.plainSubstrByWidth(s,Math.max(0,limit-font.width("…")))+"…" : s;
        g.drawString(font,fit,left,top,colour,false);
    }

    private void center(GuiGraphics g, Component label, int cx, int top, int colour, int limit) {
        int dx = Math.min(limit,font.width(label));
        text(g, label.getString(), cx-dx/2, top, colour, limit);
    }

    private void paper(GuiGraphics g) {
        g.fill(0,0,width,height,0x830b1716);
        int b = y+h, r = x+w;
        g.fill(x-3,y-2,r+4,b+6,0x88090f0c);
        g.fill(x-3,y-4,r+3,b+3,0xff112e2c);
        g.fill(x-1,y-2,r+1,b+1,GREEN);
        g.fill(x+4,y+4,r-4,b-2,0xffa7895c);
        g.fill(x+4,y+2,r-4,b-4,PAPER);
        g.fill(x+4,y+2,spine-1,b-4,0xffefe2c3);
        g.fill(x+4,y+2,r-4,y+22,GREEN);
        g.fill(x+4,y+21,r-4,y+22,0xffbd8e48);
        g.fill(spine-2,y+22,spine+3,b-4,TAN);
        g.fill(spine,y+22,spine+1,b-4,0xffae9467);
        for (int i = y+34; i<b-10; i+=23) {
            g.fill(spine-5,i,spine+6,i+3,0xff70583a);
            g.fill(spine-4,i,spine+5,i+1,0xfff3db9a);
        }
        text(g,title.getString(),x+12,y+8,GOLD,spine-x-17);
        String summary = label("count", records.size()).getString();
        text(g,summary,spine+10,y+8,0xfff5e8c9,r-spine-33);
        g.drawString(font,"×",r-16,y+8,PAPER,false);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float p) {
        paper(g);
        for(int i=0;i<3;i++) {
            int left=x+10+i*tabWidth;
            g.fill(left,y+25,left+tabWidth-1,y+41,filter==i?GREEN:TAN);
            center(g,label(FILTERS[i]),left+tabWidth/2,y+29,filter==i?PAPER:INK,tabWidth-4);
        }
        g.fill(x+10,y+44,spine-31,y+59,0xfffff9e9);
        if (!query.isFocused() && query.getValue().isEmpty())
            text(g, label("search").getString(), x+16, y+48, FAINT, spine-x-51);
        g.fill(spine-29,y+44,spine-10,y+60,filter==3?GREEN:TAN);
        g.renderItem(catchFilter,spine-27,y+44);
        g.fill(x+10,y+59,spine-31,y+60,query.isFocused()?GREEN:TAN);
        for(int i=0;i<rows && scroll+i<matches.size();i++) {
            Entry item=matches.get(scroll+i);
            int top=first+i*ROW;
            if (current==item) {
                g.fill(x+10,top,spine-12,top+ROW-1,0xffccdbbd);
                g.fill(x+10,top,x+12,top+ROW-1,GREEN);
            } else if (mx>=x+10&&mx<spine-12&&my>=top&&my<top+ROW) g.fill(x+10,top,spine-12,top+ROW-1,PAPER);
            int ink=item.page.getInt("caught")!=0?0xff256983:item.plant?0xff3f7051:0xff9e5933;
            g.fill(x+15,top+6,x+19,top+10,ink);
            text(g,item.name,x+23,top+4,INK,spine-x-40);
        }
        if (matches.size()>rows) {
            int rail=rows*ROW, bar=Math.max(6,rail*rows/matches.size());
            int offset=(rail-bar)*scroll/(matches.size()-rows);
            g.fill(spine-10,first,spine-8,first+rail,TAN);
            g.fill(spine-10,first+offset,spine-8,first+offset+bar,GREEN);
        }
        center(g,Component.literal(matches.isEmpty()?"0 / 0":(scroll+1)+"–"+Math.min(scroll+rows,matches.size())+" / "+matches.size()),
                (x+spine)/2, y+h-16,FAINT,spine-x-16);
        if(current!=null) detail(g,mx,my,p); else empty(g);
        super.render(g,mx,my,p);
        if (mx>=spine-29 && mx<spine-10 && my>=y+44 && my<y+60)
            g.renderTooltip(font, label("catches"), mx, my);
    }

    private void stamp(GuiGraphics g,ItemStack stack,int cx,int cy,float size) {
        g.pose().pushPose();
        g.pose().translate(cx-size*8,cy-size*8,0);
        g.pose().scale(size,size,1f);
        g.renderItem(stack,0,0);
        g.pose().popPose();
    }


    private void fishCard(GuiGraphics g, int left, int top, int width, int height, int mx, int my) {
        int right = left + width;
        int bottom = top + height;
        int image = Mth.clamp(width - habitatWidth - 12, 35, Math.min(height + 4, width * 2 / 5));
        int margin = left + image + 6;
        int allowance = right - margin - 4;
        g.fill(left, top, right, bottom, 0xffdae9e2);
        g.fill(left, bottom, right, bottom + 2, 0xff7faea4);
        g.fillGradient(left, top, left + image, bottom, 0xffb1d8d1, 0xff73abb2);
        int midX = left + image / 2, midY = (top + bottom) / 2;
        if (height >= 43) {
            for (int k = 0; k < 3; k++) {
                int x1 = left + 3 + k * 4;
                g.fill(x1, top + 3 + k * 2, x1 + 6 + k * 2, top + 4 + k * 2, 0xffe0f4eb);
                int x2 = left + image - k * 4 - 4;
                g.fill(x2 - 8, bottom - 5 - k * 2, x2, bottom - 4 - k * 2, 0xffafd8d0);
            }
        }
        float scale = Mth.clamp((Math.min(image, height) - 6) / 16f, 1.0f, 4.5f);
        stamp(g, illustration, midX, midY, scale);
        int n = fishHabitat.length;
        int step = Mth.clamp((height - 2) / n, 9, 14);
        int firstY = midY - ((n - 1) * step + 8) / 2;
        for (int i = 0; i < n; i++) {
            text(g, fishHabitat[i], margin, firstY + step * i, i == 0 ? 0xff095865 : INK, allowance);
        }
        if (habitatWidth > allowance && mx >= left && mx < right && my >= top && my < bottom) {
            g.renderComponentTooltip(font, java.util.Arrays.stream(fishHabitat)
                .<Component>map(Component::literal).toList(), mx, my);
        }
    }

    private void empty(GuiGraphics g) {
        int l=spine+13,r=x+w-13,cx=(l+r)/2,b=y+h-12;
        boolean empty = records.isEmpty();
        stamp(g,new ItemStack(Items.WRITABLE_BOOK),cx,y+43,1.7f);
        center(g,label(empty?"first":"no_result"),cx,y+64,GREEN,r-l);
        int py=y+81;
        var hint = empty ? label("hint",NotebookClient.KEY.getTranslatedKeyMessage()) : label("refine");
        for(var line:font.split(hint,r-l-2)){
            if(py+9>b)break;
            g.drawString(font,line,l+1,py,INK,false);
            py+=12;
        }
    }

    private void detail(GuiGraphics g,int mx,int my,float partial) {
        var data=current.page;
        int l=spine+13,r=x+w-13,cx=(l+r)/2,b=y+h-9, span=r-l;
        boolean compact=h<202;
        int base=b-(compact?63:81);
        int top=y+43;
        String name = current.name;
        if (pages.fresh() && current.key.equals(pages.focus()) && font.width(name)+font.width(label("new"))+14<span) {
            text(g,name,l,y+29,GREEN,span);
            text(g,label("new").getString(),r-font.width(label("new")),y+29,RUST,span);
        } else center(g,Component.literal(name),cx,y+29,GREEN,span);
        g.fill(l,top,r,base-3,0xffe5e7ce);
        g.fill(l,base-5,r,base-3,0xffb0c19f);
        int depth=base-top-5;
        if (fishHabitat != null) {
            fishCard(g, l, top, span, depth, mx, my);
        } else if (preview != null) {
            double size=Math.max(0.3,Math.max(preview.getBbWidth(),preview.getBbHeight()));
            int pixels=(int)Math.max(5,Math.min(50,(depth-7)/size));
            float angle = -1.52f+Mth.clamp((mx-cx)/(float)span,-0.5f,0.5f)*0.85f;
            InventoryScreen.renderEntityInInventoryFollowsAngle(g,l,top,r,base-4,pixels,0,angle,-.23f,preview);
        } else stamp(g,illustration.isEmpty()?new ItemStack(Items.SPYGLASS):illustration,cx,top+depth/2,
                     Math.max(1,Math.min(3.5f,(depth-6)/16f)));
        int mask=data.getInt("seen"), slot=span/4;
        for(int i=0;i<4;i++){
            int sx=l+i*slot;
            boolean seen=(mask & (1<<i))!=0;
            g.fill(sx,base,sx+slot-2,base+15,seen?SEASONS[i]:0xffe4d7b8);
            center(g,label(SEASON_KEYS[i]),sx+slot/2-1,base+4,seen?PAPER:FAINT,slot-4);
            if ((data.getInt("caught") & (1 << i)) != 0)
                g.fill(sx,base,sx+slot-2,base+2,0xff56ccf7);
            if (i==data.getInt("season")) g.fill(sx,base+15,sx+slot-2,base+16,INK);
        }
        int yy=base+20;
        Component date=label("date",data.getLong("year"),data.getInt("month"),data.getInt("day"));
        text(g,date.getString(),l,yy,INK,span);
        String temp=String.format(Locale.ROOT,"%.1f",data.getInt("temp")/10f);
        text(g,label("climate",temp,data.getInt("rain")).getString(),l,yy+11,INK,span);
        text(g,label("height",data.getInt("height"),data.getInt("visits")).getString(),l,yy+22,INK,span);
        String stage=data.getString("stage");
        if (!compact) {
            g.fill(l,yy+35,r,yy+36,TAN);
            String hint;
            if (data.getInt("caught") != 0) hint="landed";
            else if (!stage.isBlank() && I18n.exists("notes.tfcr_field_notes.stage."+stage)) hint="stage."+stage;
            else hint = mask==15 ? "complete" : "revisit";
            text(g,label(hint).getString(),l,yy+42,RUST,span);
        }
        if (mx>=l&&mx<r && my>=y+24&&my<top && font.width(name)>span)
            g.renderTooltip(font,Component.literal(name),mx,my);
        if (mx>=l && mx<l+4*slot && my>=base && my<=base+16) {
            int i=(mx-l)/slot, bit=1<<i;
            String tip=(data.getInt("caught")&bit)!=0 ? "catch_season" : (data.getInt("fruit")&bit)!=0 ? "fruit" : (data.getInt("flowers")&bit)!=0 ? "flower" :
                    (mask&bit)!=0 ? "noted" : "missing";
            g.renderTooltip(font,label(tip,label(SEASON_KEYS[i])),mx,my);
        }
    }
}
