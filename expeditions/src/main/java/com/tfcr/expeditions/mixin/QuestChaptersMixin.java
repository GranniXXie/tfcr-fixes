package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tfcr.expeditions.ChapterSet;
import dev.ftb.mods.ftbquests.quest.BaseQuestFile;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BaseQuestFile.class, remap = false)
public abstract class QuestChaptersMixin {
    @WrapOperation(method = "readDataFull", at = @At(value = "INVOKE",
        target = "Ljava/nio/file/Files;list(Ljava/nio/file/Path;)Ljava/util/stream/Stream;"), require = 1)
    private Stream<Path> tfcr$selectChapters(Path folder, Operation<Stream<Path>> list) {
        Stream<Path> files = list.call(folder);
        if (!"chapters".equals(folder.getFileName().toString()) || !((Object)this instanceof ServerQuestFile quests))
            return files;
        return files.filter(path -> ChapterSet.include(quests.server, path.getFileName().toString()));
    }
}
