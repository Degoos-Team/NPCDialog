# Configuration Guide

**Last Updated:** 2026-06-03

This guide describes all configuration files and options available in the NPC Dialog plugin.

## Quick Start

Configuration files are automatically created with sensible defaults when the plugin first loads. They are stored in the plugin's data directory:

```
plugins/NPC_Dialog/
├── config.json                      # Core NPC Dialog settings
├── playerPermissionCommands.json    # Player-level command permissions
└── consoleCommands.json             # Commands to execute as console
```

After modifying any configuration file, **reload or restart the server** to apply changes.

---

## Core Configuration (config.json)

Controls fundamental NPC Dialog behavior.

### File Location
```
plugins/NPC_Dialog/config.json
```

### Default Configuration
```json
{
  "enableEntityInteraction": true,
  "maxDialogPages": 20,
  "maxAnswersPerPage": 6,
  "maxDialogTextLength": 500
}
```

### Configuration Options

| Option | Type | Default | Description |
|--------|------|---------|-------------|
| `enableEntityInteraction` | Boolean | `true` | Enable/disable NPC dialog interactions. When `false`, players cannot interact with NPCs via dialog. |
| `maxDialogPages` | Integer | `20` | Maximum number of dialog pages a single NPC conversation can have. Limits conversation length. |
| `maxAnswersPerPage` | Integer | `6` | Maximum number of answer choices available per dialog page. Limits UI space. |
| `maxDialogTextLength` | Integer | `500` | Maximum character length for dialog text content on a single page. Prevents overly long text blocks. |

### Example Configuration

To create shorter, more focused dialogs with fewer options:
```json
{
  "enableEntityInteraction": true,
  "maxDialogPages": 10,
  "maxAnswersPerPage": 4,
  "maxDialogTextLength": 300
}
```

To allow longer, more detailed conversations:
```json
{
  "enableEntityInteraction": true,
  "maxDialogPages": 50,
  "maxAnswersPerPage": 8,
  "maxDialogTextLength": 1000
}
```

---

## Player Permission Commands (playerPermissionCommands.json)

Maps player commands to required permission nodes. Commands listed here require players to have specific permissions to execute them through NPC dialog.

### File Location
```
plugins/NPC_Dialog/playerPermissionCommands.json
```

### Default Configuration
```json
{
  "playerPermissionCommands": {
    "warps": "warp.list",
    "spawn": "spawn.use"
  }
}
```

### Configuration Format

```json
{
  "playerPermissionCommands": {
    "command_name": "permission.node"
  }
}
```

### How It Works

- **Command Name**: The command word that requires permission (case-insensitive, trimmed)
- **Permission Node**: The permission string players must have to execute the command

When a player triggers a command through NPC dialog:
1. The command is checked against this configuration
2. If found, the player's permission is verified
3. If the player lacks the permission, the command is blocked
4. If not found in this list, the command is not permission-restricted (but may be restricted as a console-only command)

### Default Behavior

By default, two commands require permissions:
- `warps` - requires `warp.list` permission
- `spawn` - requires `spawn.use` permission

### Adding Custom Permission Restrictions

To restrict additional commands, add entries to the `playerPermissionCommands` object:

```json
{
  "playerPermissionCommands": {
    "warps": "warp.list",
    "spawn": "spawn.use",
    "teleport": "teleport.use",
    "setbase": "admin.commands.setbase"
  }
}
```

### Removing Permission Restrictions

To allow a command without permission checking, remove it from this configuration:

```json
{
  "playerPermissionCommands": {
    "warps": "warp.list"
  }
}
```

Now `spawn` can be executed by any player without permission checks.

---

## Console Commands (consoleCommands.json)

Specifies which commands should be executed as the console (server) rather than the player. This is used for commands that should not be executed with player permissions or context.

### File Location
```
plugins/NPC_Dialog/consoleCommands.json
```

### Default Configuration
```json
{
  "consoleCommands": [
    "give",
    "tp",
    "teleport",
    "kill",
    "gamemode",
    "weather",
    "time"
  ]
}
```

### Configuration Format

```json
{
  "consoleCommands": [
    "command_name_1",
    "command_name_2"
  ]
}
```

### How It Works

When a player executes a command through NPC dialog:
1. The command is checked against this list (case-insensitive)
2. If the command starts with one of these names, it is executed as the **console** (with console permissions)
3. If not listed, the command is executed as the **player** (with player permissions)

### Default Console Commands

By default, these commands run as console:

| Command | Reason |
|---------|--------|
| `give` | Inventory manipulation requires admin/console context |
| `tp` / `teleport` | Teleportation is restricted to console to prevent abuse |
| `kill` | Damage/killing requires console context |
| `gamemode` | Gamemode changes require console permission |
| `weather` | World modification requires console |
| `time` | World time manipulation requires console |

### Examples

#### Example 1: Add More Console Commands

To also execute `xp` and `effect` as console:

```json
{
  "consoleCommands": [
    "give",
    "tp",
    "teleport",
    "kill",
    "gamemode",
    "weather",
    "time",
    "xp",
    "effect"
  ]
}
```

#### Example 2: Minimal Console Commands

For a more permissive setup where only truly dangerous commands run as console:

```json
{
  "consoleCommands": [
    "give",
    "kill"
  ]
}
```

#### Example 3: Custom Commands

If your server has custom commands, add them to ensure they execute with appropriate permissions:

```json
{
  "consoleCommands": [
    "give",
    "tp",
    "teleport",
    "kill",
    "gamemode",
    "weather",
    "time",
    "myplugin:giveitem",
    "customreward"
  ]
}
```

---

## Command Execution Flow

This diagram shows how NPC Dialog routes commands based on configuration:

```
Player executes command via NPC dialog
    ↓
Check against playerPermissionCommands
    ├─ Found in list → Verify player has permission
    │   ├─ Has permission → Continue
    │   └─ No permission → BLOCKED
    └─ Not in list → Check console commands
        ↓
        Check against consoleCommands
        ├─ Found in list → Execute as CONSOLE
        └─ Not in list → Execute as PLAYER
```

---

## Configuration Best Practices

### 1. Security

- **Console Commands**: Always include potentially dangerous commands like `give`, `kill`, and `gamemode`
- **Permissions**: Use `playerPermissionCommands` to restrict powerful commands to authorized players
- **Whitelist Approach**: Consider starting with a limited set of allowed commands and adding more as needed

### 2. Dialog Quality

- Keep `maxDialogTextLength` reasonable (300-500 characters) for readability
- Use `maxAnswersPerPage` to match your UI design (4-6 is typical)
- Avoid setting `maxDialogPages` too high to prevent excessively long conversations

### 3. Performance

- The plugin auto-saves configuration on load
- Changes only take effect after server reload/restart
- Configuration files are human-readable JSON for easy editing

### 4. Testing Changes

After modifying configuration:
1. Edit the JSON file
2. Reload or restart the server
3. Test the affected functionality
4. Check server logs for any configuration-related messages

---

## Troubleshooting

### Configuration Files Don't Exist

**Symptom**: Plugin creates default files on first load
**Solution**: No action needed—the plugin automatically generates default configs

### Changes Not Taking Effect

**Symptom**: Modified config.json but behavior unchanged
**Solution**: Restart the server or reload the plugin for changes to take effect

### Invalid JSON Syntax

**Symptom**: Server logs show parsing errors
**Solution**: Validate JSON syntax using a JSON validator tool, then restart

### Commands Not Executing Properly

**Symptom**: Commands fail or execute with wrong permissions
**Solution**: Review `playerPermissionCommands.json` and `consoleCommands.json` configurations; ensure command names match exactly (case-insensitive matching is applied)

---

## Configuration Classes Reference

For developers integrating with NPC Dialog:

- **NPCDialogConfig** — Core dialog behavior settings
- **CommandsConfig** — Player permission command mappings
- **ConsoleCommandsConfig** — Console command list

All configs support:
- Loading from JSON files via `load(File)`
- Saving to JSON files via `save(File)`
- Automatic pretty-printing
- Safe fallback to defaults on parse errors

Access plugin configs via:
```kotlin
val plugin = NPCDialogPlugin.getInstance()
val dialogConfig = plugin?.getConfig()
val commandsConfig = plugin?.getCommandsConfig()
val consoleConfig = plugin?.getConsoleCommandsConfig()
```
