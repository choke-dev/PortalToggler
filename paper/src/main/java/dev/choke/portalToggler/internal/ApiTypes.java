package dev.choke.portalToggler.internal;

import dev.choke.portalToggler.api.PortalTogglerAPI;
import dev.choke.portalToggler.common.PortalAction;
import dev.choke.portalToggler.common.PortalType;

/**
 * Converts between the public API's enums, which must keep their names for binary
 * compatibility, and the shared code's enums. Not part of the public API.
 */
public final class ApiTypes {
    private ApiTypes() {
    }

    public static PortalType toCommon(PortalTogglerAPI.PortalType portal) {
        return PortalType.valueOf(portal.name());
    }

    public static PortalAction toCommon(PortalTogglerAPI.Action action) {
        return PortalAction.valueOf(action.name());
    }

    public static PortalTogglerAPI.PortalType toApi(PortalType portal) {
        return PortalTogglerAPI.PortalType.valueOf(portal.name());
    }

    public static PortalTogglerAPI.Action toApi(PortalAction action) {
        return PortalTogglerAPI.Action.valueOf(action.name());
    }
}
