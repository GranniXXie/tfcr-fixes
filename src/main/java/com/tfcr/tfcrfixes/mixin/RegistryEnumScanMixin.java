package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.RegistryEnumIndex;
import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;
import net.neoforged.neoforgespi.language.IModInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "tfcregistryapi.util.Helpers", remap = false)
abstract class RegistryEnumScanMixin {
    @Redirect(method = "lambda$discoverRegistryEnums$2",
            at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;walk(Ljava/nio/file/Path;[Ljava/nio/file/FileVisitOption;)Ljava/util/stream/Stream;"),
            require = 0)
    private static Stream<Path> tfcr$enumPaths(Path root, FileVisitOption[] options,
                                               Class<?> iface, Map<?, ?> result, IModInfo mod) throws IOException {
        return RegistryEnumIndex.paths(root, options, mod);
    }
}
