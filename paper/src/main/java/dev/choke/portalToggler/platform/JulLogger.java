package dev.choke.portalToggler.platform;

import dev.choke.portalToggler.common.PlatformLogger;

import java.util.logging.Level;
import java.util.logging.Logger;

/** The plugin's java.util.logging logger, for the shared code. */
public record JulLogger(Logger handle) implements PlatformLogger {
    @Override
    public void info(String message) {
        handle.info(message);
    }

    @Override
    public void warn(String message) {
        handle.warning(message);
    }

    @Override
    public void error(String message, Throwable error) {
        handle.log(Level.SEVERE, message, error);
    }
}
