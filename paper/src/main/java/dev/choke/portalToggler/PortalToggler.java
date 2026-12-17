package dev.choke.portalToggler;

import dev.choke.portalToggler.api.PortalLockReleasedEvent;
import dev.choke.portalToggler.api.PortalTogglerAPI;
import dev.choke.portalToggler.commands.PortalCommand;
import dev.choke.portalToggler.common.LockRegistry;
import dev.choke.portalToggler.common.PlatformLogger;
import dev.choke.portalToggler.common.PortalGuard;
import dev.choke.portalToggler.common.Sender;
import dev.choke.portalToggler.common.command.PortalCommandHandler;
import dev.choke.portalToggler.common.config.Messages;
import dev.choke.portalToggler.common.config.PortalConfig;
import dev.choke.portalToggler.config.BukkitConfigFile;
import dev.choke.portalToggler.internal.ApiTypes;
import dev.choke.portalToggler.internal.PortalTogglerAPIImpl;
import dev.choke.portalToggler.listeners.PortalManager;
import dev.choke.portalToggler.platform.BukkitSender;
import dev.choke.portalToggler.platform.JulLogger;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class PortalToggler extends JavaPlugin {
    private static PortalToggler instance;

    private PortalConfig config;
    private LockRegistry locks;

    public static PortalToggler getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        PlatformLogger logger = new JulLogger(getLogger());

        config = new PortalConfig(() -> BukkitConfigFile.load(this, "config.yml", false));
        Messages messages = new Messages(() -> BukkitConfigFile.load(this, "messages.yml", true), logger);

        locks = new LockRegistry(config, logger, this::fireLockReleased);
        PortalTogglerAPIImpl api = new PortalTogglerAPIImpl(locks);
        getServer().getPluginManager().registerEvents(api, this);
        getServer().getServicesManager().register(PortalTogglerAPI.class, api, this, ServicePriority.Normal);

        PortalGuard guard = new PortalGuard(locks, config, messages, logger);
        getServer().getPluginManager().registerEvents(new PortalManager(guard), this);

        PortalCommandHandler handler = new PortalCommandHandler(config, messages, locks, true);
        Objects.requireNonNull(getCommand("portal")).setExecutor(new PortalCommand(handler));

        getLogger().info("Enabled " + getName() + " v" + getDescription().getVersion());
    }

    @Override
    public void onDisable() {
        getServer().getServicesManager().unregisterAll(this);
        if (locks != null) {
            locks.clear();
        }

        if (config != null) {
            config.save();
        }

        getLogger().info("PortalToggler has been disabled!");
    }

    private void fireLockReleased(String owner, dev.choke.portalToggler.common.PortalType portal,
                                  dev.choke.portalToggler.common.PortalAction action, String lockReason, Sender releasedBy) {
        getServer().getPluginManager().callEvent(new PortalLockReleasedEvent(
                owner, ApiTypes.toApi(portal), ApiTypes.toApi(action), lockReason,
                PortalLockReleasedEvent.Reason.ADMIN,
                releasedBy instanceof BukkitSender bukkit ? bukkit.handle() : null));
    }
}
