package com.tfcr.fieldnotes;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.EnumMap;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.common.player.IPlayerInfo;
import net.dries007.tfc.util.tracker.WeatherHelpers;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import static com.tfcr.fieldnotes.TrailTip.*;

final class TrailClient {
    static final KeyMapping KEY = new KeyMapping("key.tfcr_field_notes.tips", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F7, "key.categories.tfcr_field_notes");
    private static final TagKey<Item> STONES = TagKey.create(Registries.ITEM, ResourceLocation.parse("tfc:rock_knapping"));
    private static final EnumMap<TrailTip, Integer> queue = new EnumMap<>(TrailTip.class);
    private static final boolean TEMP = ModList.get().isLoaded("cold_sweat");
    private static final boolean FISHING = ModList.get().isLoaded("handson_tfc_fishing");
    static final int DURATION = 220;
    private static int flags, clock, next, age, grace;
    private static boolean synced;
    private static TrailTip active, last;

    private TrailClient() {}

    static void init(IEventBus bus) {
        bus.addListener(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent.class, e -> e.register(KEY));
        NeoForge.EVENT_BUS.addListener(TrailClient::tick);
        NeoForge.EVENT_BUS.addListener(TrailClient::render);
        NeoForge.EVENT_BUS.addListener(TrailClient::logout);
        Guidance.receive = TrailClient::load;
    }

    private static void load(int mask) {
        flags = mask;
        clock = age = next = 0;
        grace = 55;
        queue.clear();
        active = last = null;
        synced = true;
    }
    private static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        load(0);
        synced = false;
    }
    static boolean seen(TrailTip t) { return (flags & t.bit) != 0; }
    static boolean muted() { return (flags & Guidance.MUTE) != 0; }
    static void toggle() {
        flags ^= Guidance.MUTE;
        queue.clear();
        active = null;
        next = clock + 50;
        save();
    }
    static void backToGuide() { Minecraft.getInstance().setScreen(new TrailScreen(last)); }
    private static void save() {
        if (synced && Minecraft.getInstance().getConnection() != null)
            PacketDistributor.sendToServer(new Guidance.Read(flags));
    }
    private static void remember(TrailTip tip) {
        if (!seen(tip)) {
            flags |= tip.bit;
            save();
        }
    }
    static void open(TrailTip tip) {
        last = tip;
        remember(tip);
        if (ModList.get().isLoaded("ftbquests") && BookLink.open(tip.quest)) return;
        var mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(text("missing"), true);
        if (!(mc.screen instanceof TrailScreen)) backToGuide();
    }
    // Optional mods are linked only when installed.
    private static final class BookLink {
        static boolean open(long id) {
            if (!dev.ftb.mods.ftbquests.client.ClientQuestFile.exists()) return false;
            var file = dev.ftb.mods.ftbquests.client.ClientQuestFile.INSTANCE;
            if (!(file.get(id) instanceof dev.ftb.mods.ftbquests.quest.Quest q)) return false;
            return dev.ftb.mods.ftbquests.client.ClientQuestFile.openGui(q, true) != null;
        }
    }
    private static final class Body {
        static double temperature(LocalPlayer p) {
            return com.momosoftworks.coldsweat.api.util.Temperature.get(p,
                com.momosoftworks.coldsweat.api.util.Temperature.Trait.BODY);
        }
    }
    private static final class Rod {
        static boolean cast(LocalPlayer p) {
            return dev.travelboy.handson_tfc_fishing.tackle.AnglerLink.fishing(p);
        }
    }
    private static boolean playable(Minecraft m) {
        return m.level != null && m.player != null && m.player.isAlive() && !m.player.isSpectator()
            && !m.player.isCreative() && !m.player.isSleeping() && !m.options.hideGui
            && !m.getDebugOverlay().showDebugScreen() && m.getOverlay() == null && m.screen == null
            && (!FISHING || !Rod.cast(m.player));
    }
    private static void tick(ClientTickEvent.Post event) {
        Minecraft m = Minecraft.getInstance();
        while (KEY.consumeClick()) {
            if (m.player == null || m.screen != null || !synced) continue;
            TrailTip tip = active;
            if (tip != null) { last = tip; remember(tip); }
            active = null;
            next = clock + 100;
            if (tip == null || Screen.hasShiftDown()) backToGuide();
            else open(tip);
        }
        if (!synced || muted() || !playable(m)) return;
        if (grace > 0) { --grace; return; }
        clock++;
        if (active != null) {
            ++age;
            if (age == 30) remember(active);
            if (age >= DURATION) {
                active = null;
                next = clock + 110;
            }
        }
        if (clock % 10 != 0 || (flags & Guidance.VALID) == Guidance.VALID) return;
        observe(m, m.player);
        TrailTip candidate = null;
        var entries = queue.entrySet().iterator();
        while (entries.hasNext()) {
            var e = entries.next();
            if (e.getValue() < clock || seen(e.getKey())) { entries.remove(); continue; }
            if (candidate == null || e.getKey().priority > candidate.priority) candidate = e.getKey();
        }
        if (candidate == null || clock < next && candidate.priority < 3) return;
        if (active != null) {
            if (candidate.priority != 3 || active.priority == 3 || age < 15) return;
            if (!seen(active)) queue.put(active, clock + 350);
        }
        queue.remove(candidate);
        age = 0;
        active = last = candidate;
    }
    private static void offer(TrailTip tip) {
        if (!seen(tip) && active != tip) queue.put(tip, clock + (tip.priority >= 2 ? 50 : 440));
    }
    private static void observe(Minecraft m, LocalPlayer p) {
        if (TEMP && (!seen(COLD) || !seen(HEAT))) {
            double body = Body.temperature(p);
            if (body <= -35) offer(COLD);
            else if (body >= 45) offer(HEAT);
        }
        if (!seen(THIRST) && p.getFoodData() instanceof IPlayerInfo f && f.getThirst() <= 30) offer(THIRST);
        if (!seen(WATER) && p.isInWater() && !p.isPassenger()) offer(WATER);
        if (!seen(RAIN) && !p.isInWater() && p.level().dimension() == Level.OVERWORLD) {
            var pos = p.blockPosition();
            if (p.level().canSeeSky(pos) && p.level().getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY()
                    && WeatherHelpers.getPrecipitationAt(p.level(), pos, Biome.Precipitation.NONE) == Biome.Precipitation.RAIN)
                offer(RAIN);
        }
        if (!seen(PLANT) && m.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var key = BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(hit.getBlockPos()).getBlock());
            var path = key.getPath();
            if ((key.getNamespace().equals("tfc") || key.getNamespace().equals("firmalife") || key.getNamespace().equals("afc"))
                    && (path.startsWith("wild_crop/") || path.startsWith("plant/")
                    && !path.startsWith("plant/potted/") && !path.endsWith("_grass") && !path.endsWith("_branch")
                    && !path.endsWith("_sapling"))) offer(PLANT);
        }
        if (!seen(ANIMAL) && active != ANIMAL && clock % 20 == 0) {
            var start = p.getEyePosition();
            var ray = p.getLookAngle().scale(12);
            var hit = ProjectileUtil.getEntityHitResult(p, start, start.add(ray),
                p.getBoundingBox().expandTowards(ray).inflate(0.4), e -> e instanceof Mob && e.isAlive()
                    && e.isPickable() && !e.isInvisibleTo(p), 144);
            if (hit != null && p.hasLineOfSight(hit.getEntity())) {
                var type = BuiltInRegistries.ENTITY_TYPE.getKey(hit.getEntity().getType());
                if (type.getNamespace().equals("tfc") || type.getNamespace().equals("untamedwilds")) offer(ANIMAL);
            }
        }
        if (clock % 20 != 0 || seen(STONE) && seen(MEAL) && seen(FIRE) && seen(MINING) && seen(PAIL) && seen(MAIL) && seen(FLIGHT) && (!FISHING || seen(ANGLING))) return;
        for (var stack : p.getInventory().items) {
            if (stack.isEmpty()) continue;
            if (!seen(STONE) && stack.is(STONES)) offer(STONE);
            if (!seen(MINING) && stack.is(net.minecraft.tags.ItemTags.PICKAXES)) offer(MINING);
            if (!seen(MEAL) && FoodCapability.has(stack) && !FoodCapability.isRotten(stack)) offer(MEAL);
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (id.getNamespace().equals("tfc")) {
                if (id.getPath().equals("firestarter")) offer(FIRE);
                if (id.getPath().equals("wooden_bucket")) offer(PAIL);
            }
            if (FISHING && id.getNamespace().equals("handson_tfc_fishing") && id.getPath().equals("rod")) offer(ANGLING);
            if (id.getNamespace().equals("firmapost") && id.getPath().startsWith("post_box/")) offer(MAIL);
            if (id.getNamespace().equals("aeronautics") && (id.getPath().endsWith("_envelope")
                || id.getPath().endsWith("_propeller"))) offer(FLIGHT);
        }
    }
    private static void render(RenderGuiEvent.Post event) {
        if (active != null && playable(Minecraft.getInstance()))
            TrailScreen.card(event.getGuiGraphics(), active, age);
    }
}
