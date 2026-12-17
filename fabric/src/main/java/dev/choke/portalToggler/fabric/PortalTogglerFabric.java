package dev.choke.portalToggler.fabric;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import dev.choke.portalToggler.common.LockRegistry;
import dev.choke.portalToggler.common.PlatformLogger;
import dev.choke.portalToggler.common.PortalGuard;
import dev.choke.portalToggler.common.command.PortalCommandHandler;
import dev.choke.portalToggler.common.config.Messages;
import dev.choke.portalToggler.common.config.PortalConfig;
import dev.choke.portalToggler.fabric.platform.CommandSender;
import dev.choke.portalToggler.fabric.platform.PlayerSender;
import dev.choke.portalToggler.fabric.platform.Slf4jLogger;
import dev.choke.portalToggler.fabric.platform.YamlConfigFile;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;

/** Fabric entry point: wires the shared logic to Fabric API events and the mixins. */
public final class PortalTogglerFabric implements ModInitializer {
    private static PortalGuard guard;

    private PortalConfig config;
    private Messages messages;
    private LockRegistry locks;
    private PortalCommandHandler commands;

    /** @return the portal rules, for the mixins */
    public static PortalGuard guard() {
        return guard;
    }

    @Override
    public void onInitialize() {
        PlatformLogger logger = new Slf4jLogger(LoggerFactory.getLogger("PortalToggler"));
        Path configDir = FabricLoader.getInstance().getConfigDir().resolve("portaltoggler");

        config = new PortalConfig(() -> YamlConfigFile.load(configDir, "config.yml", false, logger));
        messages = new Messages(() -> YamlConfigFile.load(configDir, "messages.yml", true, logger), logger);
        // There is no public API on Fabric yet, so nothing can place a lock: the registry stays
        // empty and /portal unlock is left out.
        locks = new LockRegistry(config, logger, (owner, portal, action, reason, releasedBy) -> { });
        guard = new PortalGuard(locks, config, messages, logger);
        commands = new PortalCommandHandler(config, messages, locks, false);

        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> registerCommands(dispatcher));
        UseBlockCallback.EVENT.register(this::onUseBlock);

        // Singleplayer can start several servers in one session: pick up edits made in between.
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            config.reload();
            messages.reload();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            locks.clear();
            config.save();
        });
    }

    /**
     * Builds {@code /portal} from fixed words only. Free-text argument types differ between
     * Minecraft versions (26.4 rejects Brigadier's own string type), while literal nodes work on
     * every supported version and give native client-side completion. Each node passes the
     * words so far to the shared handler, which checks permissions and prints usage or help.
     */
    private void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        String[] portals = {"nether", "end"};
        String[] modes = {"entry", "creation"};
        for (String name : new String[]{"portal", "portaltoggler"}) {
            LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(name).executes(this::run);
            root.then(word("help")).then(word("reload"));

            LiteralArgumentBuilder<CommandSourceStack> status = word("status");
            for (String portal : portals) {
                status.then(word(portal));
            }
            root.then(status);

            for (String sub : new String[]{"toggle", "enable", "disable"}) {
                LiteralArgumentBuilder<CommandSourceStack> subNode = word(sub);
                for (String portal : portals) {
                    LiteralArgumentBuilder<CommandSourceStack> portalNode = word(portal);
                    for (String mode : modes) {
                        portalNode.then(word(mode));
                    }
                    subNode.then(portalNode);
                }
                root.then(subNode);
            }
            dispatcher.register(root);
        }
    }

    private LiteralArgumentBuilder<CommandSourceStack> word(String literal) {
        return Commands.literal(literal).executes(this::run);
    }

    /** Runs the handler with the words typed after the command name. */
    private int run(CommandContext<CommandSourceStack> context) {
        List<ParsedCommandNode<CommandSourceStack>> nodes = context.getNodes();
        String[] args = new String[Math.max(0, nodes.size() - 1)];
        for (int i = 1; i < nodes.size(); i++) {
            args[i - 1] = nodes.get(i).getNode().getName();
        }
        commands.execute(new CommandSender(context.getSource()), args);
        return Command.SINGLE_SUCCESS;
    }

    /** Eyes of ender into end portal frames. */
    private InteractionResult onUseBlock(net.minecraft.world.entity.player.Player player, net.minecraft.world.level.Level level,
                                         net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (!(player instanceof ServerPlayer serverPlayer)
                || player.getItemInHand(hand).getItem() != Items.ENDER_EYE
                || level.getBlockState(hit.getBlockPos()).getBlock() != Blocks.END_PORTAL_FRAME) {
            return InteractionResult.PASS;
        }
        return guard.allowEndPortalCreation(new PlayerSender(serverPlayer)) ? InteractionResult.PASS : InteractionResult.FAIL;
    }
}
