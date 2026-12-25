package com.tfcr.tfcrfixes;

import java.lang.ref.WeakReference;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.filter.AbstractFilter;

/** TFC Alloy Extension 0.1.0-beta logs a display-stack lookup on every IE
 * processing tick. Only these two exact diagnostic formats may be dropped. */
final class AlloyDisplayLog extends AbstractFilter {
    private static final String NAME = "TFC Alloy Extension";

    private static WeakReference<LoggerConfig> registered = new WeakReference<>(null);

    static void register() {
        attach();
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> attach());
    }

    // Logger.addFilter creates a child config which can lose the parent's
    // appenders. Leave routing alone, including on integrated-server restarts.
    private static synchronized void attach() {
        if (LogManager.getLogger(NAME) instanceof org.apache.logging.log4j.core.Logger log) {
            LoggerConfig active = log.getContext().getConfiguration().getLoggerConfig(NAME);
            if (active != registered.get()) {
                active.addFilter(new AlloyDisplayLog());
                registered = new WeakReference<>(active);
            }
        }
    }

    @Override public Result filter(LogEvent event) {
        if (event.getLevel() != Level.INFO || !NAME.equals(event.getLoggerName()) || event.getMessage() == null)
            return Result.NEUTRAL;
        String format = event.getMessage().getFormat();
        return "[IE] getDisplayStack input={} hasOrigin={}".equals(format)
                || "[IE] getDisplayStack wrote origin={} to display".equals(format) ? Result.DENY : Result.NEUTRAL;
    }
}
