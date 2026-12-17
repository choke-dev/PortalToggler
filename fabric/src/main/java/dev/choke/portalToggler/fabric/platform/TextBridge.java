package dev.choke.portalToggler.fabric.platform;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.ComponentSerialization;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Converts Adventure components (what MiniMessage produces) to Minecraft's own text components. */
public final class TextBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("PortalToggler");

    private TextBridge() {
    }

    public static net.minecraft.network.chat.Component toNative(Component component, HolderLookup.Provider registries) {
        JsonElement json = GsonComponentSerializer.gson().serializeToTree(component);
        return ComponentSerialization.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), json)
                .resultOrPartial(error -> LOGGER.warn("Could not convert message {}: {}", json, error))
                .orElseGet(() -> net.minecraft.network.chat.Component.literal(
                        PlainTextComponentSerializer.plainText().serialize(component)));
    }
}
