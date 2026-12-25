package com.tfcr.fieldnotes;

import dev.travelboy.handson_tfc_fishing.api.FishLandedEvent;
import dev.travelboy.handson_tfc_fishing.tfc.CatchTable;
import dev.travelboy.handson_tfc_fishing.tfc.TfcCatch;
import dev.travelboy.handson_tfc_fishing.tfc.WaterType;
import java.util.HashSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Record a landed species, never a purchase, a kill, or a fish merely picked up.
 * The fishing mod retains sole ownership of the catch, weight, stars and XP. */
final class CatchNotes {
    private static final ResourceLocation SHORES = ResourceLocation.fromNamespaceAndPath(FieldNotes.ID, "two_shores");

    static void init() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, CatchNotes::land);
    }

    private static void land(FishLandedEvent event) {
        if (!(event.getAngler() instanceof ServerPlayer p) || p instanceof FakePlayer || !p.isAlive()
                || p.isSpectator() || p.isCreative() || p.level().dimension() != Level.OVERWORLD) return;
        var logged = new HashSet<EntityType<?>>();
        for (var stack : event.getItems()) {
            if (stack.isEmpty()) continue;
            var species = TfcCatch.entityFor(stack.getItem()).orElse(null);
            if (species == null || !logged.add(species)) continue;
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(species);
            if (!id.getNamespace().equals("tfc")) continue;
            Journal.recordCatch(p, id);
            // The API reports the angler and items, not the float coordinates.
            // Credit a habitat only if the species belongs exclusively to that group.
            boolean fresh = false, salt = false;
            for (var file : CatchTable.entries()) {
                var entry = file.getValue();
                if (TfcCatch.entityType(entry) != species || !entry.allowsMethod("rod")) continue;
                fresh |= entry.allowsWater(WaterType.FRESH) || entry.allowsWater(WaterType.RIVER);
                salt |= entry.allowsWater(WaterType.SALT);
            }
            if (fresh == salt) continue;
            var task = p.server.getAdvancements().get(SHORES);
            if (task != null) p.getAdvancements().award(task, fresh ? "inland" : "sea");
        }
    }

    private CatchNotes() {}
}
