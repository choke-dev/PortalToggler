package dev.choke.portalToggler.fabric.platform;

import dev.choke.portalToggler.common.PlatformLogger;
import org.slf4j.Logger;

/** The mod's SLF4J logger, for the shared code. */
public record Slf4jLogger(Logger handle) implements PlatformLogger {
    @Override
    public void info(String message) {
        handle.info(message);
    }

    @Override
    public void warn(String message) {
        handle.warn(message);
    }

    @Override
    public void error(String message, Throwable error) {
        handle.error(message, error);
    }
}
