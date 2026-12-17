package dev.choke.portalToggler.common;

/** The platform's logger, so shared code logs under the plugin's or mod's name. */
public interface PlatformLogger {
    void info(String message);

    void warn(String message);

    void error(String message, Throwable error);
}
