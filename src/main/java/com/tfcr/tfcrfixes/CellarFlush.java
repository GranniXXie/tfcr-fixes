package com.tfcr.tfcrfixes;

import com.yukimods.firmalifehardcore.attachment.CellarAttachment;
import com.yukimods.firmalifehardcore.event.CellarEventHandler;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.level.LevelEvent;

/** Uses HardCore's own snapshot format. No second file, extra world save or global flag. */
public interface CellarFlush {
    boolean tfcr$preparedRooms();

    static boolean prepare(ServerLevel level) {
        if (!level.hasData(CellarAttachment.CELLAR_TRACKER.get())) return false;
        // Invoke just the upstream handler. Posting the level event here would double-save other mods.
        CellarEventHandler.onLevelSave(new LevelEvent.Save(level));
        return true;
    }
}
