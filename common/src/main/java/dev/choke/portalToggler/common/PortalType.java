package dev.choke.portalToggler.common;

import java.util.Locale;

/** Which portal a setting, lock or check refers to. */
public enum PortalType {
    NETHER,
    END;

    /** @return the lower-case id used in config paths and commands, e.g. {@code nether} */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @return the capitalised name used in messages, e.g. {@code Nether} */
    public String displayName() {
        String id = id();
        return id.substring(0, 1).toUpperCase(Locale.ROOT) + id.substring(1);
    }

    /** @return the matching constant, or {@code null} if {@code value} is not a portal id */
    public static PortalType parse(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "nether" -> NETHER;
            case "end" -> END;
            default -> null;
        };
    }
}
