package com.tfcr.tfcrfixes;

import java.util.concurrent.atomic.AtomicLongArray;
import java.util.concurrent.atomic.AtomicReferenceArray;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.filter.AbstractFilter;

/**
 * Eratosthenes 4.0.1 writes an INFO record for every discarded point.
 * Keep the first of each kind and give the totals when the world closes.
 * No global log level change, region mixin or world-generation config change.
 */
final class ProjectionMessages extends AbstractFilter {
    private static final String SOURCE = "net.dries007.tfc.world.region.Region$Point";
    private final AtomicLongArray counts = new AtomicLongArray(3);
    private final AtomicReferenceArray<String> examples = new AtomicReferenceArray<>(3);

    static void register() {
        if (Boolean.getBoolean("tfcr.verboseProjection")) return;
        if (LogManager.getLogger(SOURCE) instanceof Logger target) {
            var filter = new ProjectionMessages();
            filter.start();
            target.addFilter(filter);
            NeoForge.EVENT_BUS.addListener(filter::report);
        }
    }

    @Override
    public Result filter(LogEvent event) {
        if (event.getLevel() != Level.INFO || !SOURCE.equals(event.getLoggerName())
                || event.getMessage() == null || event.getThrown() != null) return Result.NEUTRAL;
        String format = event.getMessage().getFormat();
        if (format == null) return Result.NEUTRAL;
        int kind = switch (format) {
            case "canceled land at point: {} {} {}" -> 0;
            case "canceled island at point: {} {} {}" -> 1;
            case "canceled mountain at point: {} {} {}" -> 2;
            default -> -1;
        };
        if (kind < 0) return Result.NEUTRAL;
        if (counts.getAndIncrement(kind) == 0) {
            examples.set(kind, event.getMessage().getFormattedMessage());
        }
        return Result.DENY;
    }

    private void report(ServerStoppedEvent event) {
        String[] kinds = {"land", "island", "mountain"};
        for (int i = 0; i < kinds.length; i++) {
            long count = counts.getAndSet(i, 0);
            String example = examples.getAndSet(i, null);
            if (count > 0) {
                LogManager.getLogger("TFCR").info("Projection {} records: {}. First example: {}",
                        kinds[i], count, example);
            }
        }
    }
}
