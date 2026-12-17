package dev.choke.portalToggler.common;

import java.util.Locale;

/** Which portal behaviour a setting, lock or check refers to. */
public enum PortalAction {
    /** Entities and players travelling through the portal. */
    ENTRY,
    /** Lighting a nether portal / inserting eyes of ender into an end portal frame. */
    CREATION;

    /** @return the lower-case id used in config paths and commands, e.g. {@code entry} */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @return the matching constant, or {@code null} if {@code value} is not an action id */
    public static PortalAction parse(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "entry" -> ENTRY;
            case "creation" -> CREATION;
            default -> null;
        };
    }
}
