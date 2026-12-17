# PortalToggler

> A simple plugin and mod to control Nether and End portal entry and creation on Paper and Fabric.

## Description

PortalToggler lets server admins easily enable or disable Nether/End portal entry and creation. It's lightweight, easy to configure, and great for events, minigames, or any server that needs tight portal control.

## Supported Versions

| Platform | Minecraft | Notes |
|----------|-----------|-------|
| Paper (and forks such as Purpur) | 1.18.2 – 26.4 | One jar: `PortalToggler-paper-<version>.jar` |
| Fabric | 26.1.2 – 26.4 | One jar: `PortalToggler-fabric-<version>.jar`. Requires [Fabric API](https://modrinth.com/mod/fabric-api) 0.149.0 or newer. Only needed on the server. |

## Features

- Toggle Nether/End entry and creation separately
- Bypass permissions for trusted players
- Fully customizable MiniMessage messages
- Reload config without restarting
- Built-in debug mode
- Tab completion for all commands
- Lightweight and simple to set up

## Usage

### Commands

<> = required, [] = optional

| Command | Description | Permission |
|---------|-------------|------------|
| `/portal` or `/portaltoggler` | Main plugin command | `portaltoggler.admin` |
| `/portal help` | Display command help | `portaltoggler.admin` |
| `/portal reload` | Reload configuration files | `portaltoggler.admin` |
| `/portal toggle <nether\|end> <entry\|creation>` | Toggle portal state | `portaltoggler.admin` |
| `/portal status [nether\|end]` | Check portal status (all or specific) | `portaltoggler.admin` |
| `/portal enable <nether\|end> <entry\|creation>` | Enable specific portal function | `portaltoggler.admin` |
| `/portal disable <nether\|end> <entry\|creation>` | Disable specific portal function | `portaltoggler.admin` |
| `/portal unlock <nether\|end> <entry\|creation> [plugin]` | Remove locks other plugins placed via the API (one plugin, or all) | `portaltoggler.admin.unlock` |

`/portal status` shows each portal's config value, its effective state, and any plugins currently locking it (with their reasons). A portal is only open when the config enables it **and** no plugin holds a lock.

## Configuration

### config.yml

The main configuration file controls portal states and debug settings:

```yaml
# PortalToggler Configuration

# Debug Settings
debug: false

# Portal Settings
portals:
  nether:
    entry:
      enabled: true
    creation:
      enabled: true
  end:
    entry:
      enabled: true
    creation:
      enabled: true
```

**Configuration Options:**

| Option | Type | Default | Description |
|--------|------|---------|-------------|
| `debug` | boolean | `false` | Enable debug logging for troubleshooting |
| `portals.nether.entry.enabled` | boolean | `true` | Allow players to enter nether portals |
| `portals.nether.creation.enabled` | boolean | `true` | Allow players to create nether portals |
| `portals.end.entry.enabled` | boolean | `true` | Allow players to enter end portals |
| `portals.end.creation.enabled` | boolean | `true` | Allow players to create end portals (place eyes of ender) |

### messages.yml

Customize all plugin messages with MiniMessage formatting:

```yaml
prefix: "<dark_gray>[</dark_gray><gradient:#ff55ff:#5555ff>PortalToggler</gradient><dark_gray>]</dark_gray>"

# Status Messages
status-enabled: "<green>Enabled</green>"
status-disabled: "<red>Disabled</red>"

# Portal Messages
portal-disabled: "<red>Disabled {portal} portal {mode}."
portal-enabled: "<green>Enabled {portal} portal {mode}."

disabled-portal-attempt: "<red>You cannot enter the {portal} as portal entry is disabled."
disabled-end-portal-creation: "<red>You cannot insert an eye of ender into an {portal} portal frame while it is disabled."
disabled-nether-portal-creation: "<red>You cannot create a {portal} portal while it is disabled."

# Command Messages
no-permission: "<red>You don't have permission to use this command."
reload-success: "<green>Configuration reloaded successfully!"
```

**MiniMessage Formatting:**
- Supports gradients, colors, hover text, and more
- Learn more at [MiniMessage Documentation](https://docs.advntr.dev/minimessage/format.html)

### Command Examples

```
# Toggle nether portal entry
/portal toggle nether entry

# Disable end portal creation
/portal disable end creation

# Check all portal statuses
/portal status

# Check only nether portal status
/portal status nether

# Reload configuration
/portal reload
```

## Permissions

On Fabric the same permissions are checked through Fabric API's permission API, with a colon after `portaltoggler` (for example `portaltoggler:admin` and `portaltoggler:bypass.enter.nether`). Without a permissions mod, only operators at level 4 have them.

| Permission | Description | Default |
|------------|-------------|---------|
| `portaltoggler.admin` | Access to all plugin commands except `unlock` | op |
| `portaltoggler.admin.unlock` | Remove plugin locks with `/portal unlock` | op |
| `portaltoggler.bypass.enter.nether` | Bypass nether portal entry restrictions | op |
| `portaltoggler.bypass.enter.end` | Bypass end portal entry restrictions | op |
| `portaltoggler.bypass.create.nether` | Bypass nether portal creation restrictions | op |
| `portaltoggler.bypass.create.end` | Bypass end portal creation restrictions | op |

### Permission Examples

**LuckPerms:**
```
# Grant admin access to a group
/lp group admin permission set portaltoggler.admin true

# Allow VIP players to bypass nether portal restrictions
/lp group vip permission set portaltoggler.bypass.enter.nether true
/lp group vip permission set portaltoggler.bypass.create.nether true
```

**PermissionsEx:**
```
/pex group admin add portaltoggler.admin
/pex group vip add portaltoggler.bypass.enter.nether
```

## Fabric Differences

- Config files are in `config/portaltoggler/` instead of `plugins/PortalToggler/`. They have the same format.
- There is no developer API on Fabric yet, so `/portal unlock` is not available there.
- Portal entry is checked as soon as a player or mob steps into the portal, so a blocked player never starts the portal animation.

## API for Developers (Paper)

Other plugins can temporarily disable a portal action. Locks are per plugin, in memory only (never written to `config.yml`), and released automatically when your plugin is disabled. Compile against the PortalToggler jar as `compileOnly` and add `softdepend: [PortalToggler]` (or `depend`) to your `plugin.yml`.

```java
RegisteredServiceProvider<PortalTogglerAPI> rsp =
        Bukkit.getServicesManager().getRegistration(PortalTogglerAPI.class);
if (rsp != null) {
    PortalTogglerAPI api = rsp.getProvider();
    api.disable(this, PortalTogglerAPI.PortalType.END, PortalTogglerAPI.Action.ENTRY, "Dragon event running");
    // ... later
    api.release(this, PortalTogglerAPI.PortalType.END, PortalTogglerAPI.Action.ENTRY);
}
```

- `isEnabled(portal, action)`: `true` only if the config enables it and no plugin holds a lock.
- `apiVersion()`: the running API version, for feature checks.
- Admins can remove your lock with `/portal unlock`. PortalToggler then fires `PortalLockReleasedEvent` (reason `ADMIN`); call `disable()` again if you need the lock back.

## Building from Source

### Prerequisites

- Java Development Kit (JDK) 25 or higher
- Git

### Build Steps

1. Clone the repository:
```bash
git clone https://github.com/chokedd/PortalToggler.git
cd PortalToggler
```

2. Build with Gradle:
```bash
./gradlew build
```

3. The jars are written to `paper/build/libs/PortalToggler-paper-<version>.jar` and `fabric/build/libs/PortalToggler-fabric-<version>.jar`.

### Project Layout

- `common/`: logic shared by both platforms (config, messages, commands, portal rules, locks). Compiled for Java 17 against the Adventure version in Paper 1.18.2, so the Paper jar keeps running there.
- `paper/`: the Paper plugin and its public API, compiled against the Paper 1.18.2 API.
- `fabric/`: the Fabric mod, compiled against Minecraft 26.1.2 with Mojang's names (no remapping).

To check the Fabric code still compiles on a newer version, override the versions in `gradle.properties`, for example:
```bash
./gradlew :fabric:compileJava -Pminecraft_version=26.4 -Pfabric_api_version=0.169.4+26.4 -Pfabric_loader_version=0.20.1
```

## Use Cases

- **Event Servers:** Temporarily disable portal access during special events
- **Minigame Servers:** Control portal functionality for specific game modes
- **Survival Servers:** Prevent nether/end access until certain conditions are met
- **Creative Servers:** Disable portal creation to prevent unwanted structures
- **Hub Servers:** Completely disable portals in lobby areas

## Contributing

Contributions are welcome! If you'd like to contribute to PortalToggler:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add some amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

Please ensure your code follows the existing style and includes appropriate documentation.

## Support

If you encounter any issues or have questions:

1. Check the [Issues](https://github.com/chokedd/PortalToggler/issues) page
2. Create a new issue with detailed information about your problem
3. Include your server version, plugin version, and any error messages

## License

PortalToggler is licensed under the MIT License. See [LICENSE](./LICENSE) for details.