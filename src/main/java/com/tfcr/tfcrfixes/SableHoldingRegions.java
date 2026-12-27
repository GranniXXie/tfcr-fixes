package com.tfcr.tfcrfixes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;

/** Sable 2.0.7 uses one four-byte sector span per holding chunk. */
public final class SableHoldingRegions {
    private static final byte[] EMPTY = new byte[32 * 32 * Integer.BYTES];

    private SableHoldingRegions() {}

    public static boolean empty(Path path) {
        try {
            if (Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) return true;
            // Existing worlds can contain header-only files created by old reads.
            // A zero span has no pointer, including to external payloads.
            var info = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            if (!info.isRegularFile() || info.size() != EMPTY.length) return false;
            try (var in = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
                return Arrays.equals(EMPTY, in.readNBytes(EMPTY.length + 1));
            }
        } catch (IOException | SecurityException | UnsupportedOperationException ignored) {
            return false; // Let Sable handle an inconclusive read.
        }
    }
}
