package com.tfcr.tfcrfixes;

import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModInfo;

/**
 * API 1.2 walks every jar seven times and calls Class.forName before isEnum().
 * FML has already indexed the direct superclass of each class. A real Java enum
 * directly extends java.lang.Enum, even when an interface is added by a mixin.
 * Leave class loading, assignability, ownership and material discovery to the API.
 */
public final class RegistryEnumIndex {
    private RegistryEnumIndex() {}

    public static Stream<Path> paths(Path root, FileVisitOption[] options, IModInfo mod) throws IOException {
        if (!Boolean.getBoolean("tfcr.fullRegistryScan") && ModList.get() != null) {
            var api = ModList.get().getModFileById("tfcregistryapi");
            var source = ModList.get().getModFileById(mod.getModId());
            if (api != null && source != null && api.getMods().stream().anyMatch(m ->
                    m.getModId().equals("tfcregistryapi") && m.getVersion().toString().equals("1.2"))) {
                var scan = source.getFile().getScanResult();
                if (scan != null && !scan.getClasses().isEmpty()) {
                    return scan.getClasses().stream()
                            .filter(c -> c.parent() != null && "java/lang/Enum".equals(c.parent().getInternalName()))
                            .map(c -> root.resolve(c.clazz().getInternalName() + ".class"))
                            .filter(Files::isRegularFile);
                }
            }
        }
        return Files.walk(root, options);
    }
}
