# NPCDialog

A Hytale server plugin that enables NPC conversation flows and quest systems. Server admins configure dialog trees and quest requirements through in-game admin UIs; players interact with NPCs to trigger dialogs and earn quest rewards. The plugin integrates deeply with the Hytale ECS entity and UI systems.

**Plugin Version:** 1.3.0  
**Target Server:** Hytale Update 5 (2026.03.26)  
**Language:** Kotlin (fully migrated from Java)

## Features

- **NPC Management** — Create, edit, and delete NPCs with persistent entity binding
- **Dialog Trees** — Multi-page dialog flows with branching answers and conditional navigation
- **Quest Requirements** — Attach requirements (items, custom conditions, NPC prerequisites) to dialog buttons
- **Quest Rewards** — Award items, execute commands, or trigger custom reward handlers on button clicks
- **Admin UI** — In-game pages for managing NPCs and quest dialogs (no config files required)
- **Player UI** — Custom dialog view with answer choices, quest tracking, and interaction history
- **Extension API** — Register custom requirement checkers and reward providers from addon plugins
- **Entity Protection** — Prevents accidental deletion of NPC entities
- **Interaction Restore** — Automatically restores all NPC interactions after server restart

## Project Structure

```
src/main/kotlin/com/hytale/npcdialog/
├── NPCDialogPlugin.kt                      # Plugin entry point, service locator, subsystem initialization
├── api/                                    # Extension interfaces for addon plugins
│   ├── QuestHandler.kt                     # Quest system integration (registered by addons)
│   ├── RequirementChecker.kt               # Custom requirement evaluation
│   └── RewardProvider.kt                   # Custom reward distribution
├── commands/                               # Hytale command implementations
│   └── NPCDialogCommand.kt                 # /npcdialog and /npcquest commands
├── config/                                 # JSON-backed configuration classes
│   ├── NPCDialogConfig.kt                  # Main plugin config
│   ├── CommandsConfig.kt                   # Player command permissions
│   └── ConsoleCommandsConfig.kt            # Console-only command storage
├── interaction/                            # Hytale interaction framework bridge
│   └── NPCDialogInteractionSupplier.kt     # Handles "click NPC" → "open dialog" flow
├── manager/                                # Business logic and data persistence
│   ├── NPCManager.kt                       # NPC CRUD, JSON serialization, entity binding
│   └── NPCInteractionTracker.kt            # Quest progress tracking (which NPCs have been talked to)
├── model/                                  # Domain model objects (no framework dependencies)
│   ├── NPC.kt                              # NPC entity definition
│   ├── DialogPage.kt                       # Single page in a dialog tree
│   ├── DialogAnswer.kt                     # Player choice within a dialog
│   ├── QuestRequirement.kt                 # Requirement attached to dialog buttons
│   └── QuestReward.kt                      # Reward given when requirement is met
├── systems/                                # Hytale ECS system implementations
│   ├── NPCInteractionRestoreSystem.kt      # Re-attaches all NPC interactions on entity load
│   └── NPCEntityProtectionSystem.kt        # Prevents NPC entity death
├── ui/                                     # Server-side Hytale custom UI pages
│   ├── NPCDialogViewPage.kt                # Player dialog view
│   ├── NPCAdminPage.kt                     # NPC editor admin page
│   ├── QuestAdminPage.kt                   # Quest/dialog editor admin page
│   ├── npcadmin/
│   │   └── NPCAdminPageHandlers.kt         # Event handlers for NPC admin UI
│   └── questadmin/
│       └── QuestAdminPageHandlers.kt       # Event handlers for quest admin UI
└── util/
    ├── DialogTextFormatter.kt              # Text formatting utilities
    └── PlayerCompat.kt                     # Compatibility helper for Update 5 Player API
```

## Building

### Prerequisites

- **JDK 25** (specified in build.gradle)
- **Kotlin 2.1.21** compiler (managed by Gradle)
- **Hytale Server** (Update 5) — set `hytale.path` in `~/.gradle/gradle.properties`

### Build Command

```bash
./gradlew shadowJar
```

Output: `build/libs/NPCDialog-1.3.0.jar`

The shadow JAR includes all Kotlin dependencies and is ready to drop into a Hytale server's `plugins/` directory.

### Gradle Configuration

The build requires a local Hytale Update 5 installation. Configure the path in `~/.gradle/gradle.properties`:

```properties
hytale.path=/path/to/hytale/installation
```

The build process will:
1. Compile all Kotlin source files
2. Link against the Hytale server JAR as a `compileOnly` dependency
3. Shade all Kotlin stdlib classes into the final JAR
4. Produce a single `NPCDialog-1.3.0.jar` ready for deployment

## Plugin Lifecycle

### Startup (`setup()`)

1. Initialize thread pool for animation scheduling
2. Load configuration from `config.json`
3. Load NPC definitions from `npcs.json`
4. Register ECS systems (interaction restore, entity protection)
5. Register the `/npcdialog` command
6. Register the `NPCDialog_OpenUI` interaction with Hytale framework
7. Restore all NPC interactions to their entities

### Shutdown (`shutdown()`)

1. Save all NPC definitions to disk
2. Shutdown the scheduled executor
3. Clean up plugin instance

## Configuration

### `config.json`

Main plugin configuration, created automatically on first run at `plugins/data/NPCDialog/config.json`.

### `npcs.json`

NPC definitions (created/edited through in-game admin UI), stored at `plugins/data/NPCDialog/npcs.json`.

### `playerPermissionCommands.json`

Tracks which players can execute which NPC commands, stored at `plugins/data/NPCDialog/playerPermissionCommands.json`.

### `consoleCommands.json`

Console-only command definitions, stored at `plugins/data/NPCDialog/consoleCommands.json`.

## Commands

### Player Commands

- `/npcdialog` — Open the dialog system help menu
- `/npcquest` — View active quests

### Admin Commands

- `/npcdialog admin npc` — Open NPC editor
- `/npcdialog admin quest` — Open quest editor

### Console Commands

Configured in `consoleCommands.json`. Format:
```json
{
  "commandId": "string_command_to_execute"
}
```

## Extension API

Addon plugins can register custom requirement checkers and reward providers:

```kotlin
// Register a custom requirement
plugin.registerRequirementChecker("myRequirement", object : RequirementChecker {
    override fun checkRequirement(player: Player, id: String): Boolean {
        // Your logic
    }
})

// Register a custom reward
plugin.registerRewardProvider("myReward", object : RewardProvider {
    override fun giveReward(player: Player, id: String, amount: Double) {
        // Your logic
    }
})

// Or register a quest handler (if implementing quest system integration)
plugin.registerQuestHandler(object : QuestHandler {
    // Implement all required methods
})
```

## Architecture Notes

### Data Models

- **NPC** — Contains UUID, entity binding, list of dialog pages, and special page IDs (first, requirement fail, quest complete)
- **DialogPage** — Multi-button structure with up to 6 player-selectable answers; each button can have requirements and rewards
- **QuestRequirement** — Union of item requirements, custom requirements, or NPC prerequisites
- **QuestReward** — Union of item rewards, custom rewards, or console commands

### Thread Safety

- **NPCManager** uses `ConcurrentHashMap` for NPC storage
- **NPCInteractionTracker** uses `ConcurrentHashMap<UUID, ConcurrentHashSet<UUID>>` for thread-safe interaction history
- Plugin uses a single-threaded `ScheduledExecutorService` for all scheduled tasks

### ECS Integration

- **NPCInteractionRestoreSystem** — Listens to entity load events and re-attaches all NPC interaction components
- **NPCEntityProtectionSystem** — Removes `DeathComponent` every tick to keep NPCs alive

## Development

### Code Style

- Idiomatic Kotlin with null safety (`?:` null coalescing, proper `null` checks)
- Data classes for model objects
- Object singletons for utilities
- Extension functions for compatibility helpers
- No mutable global state except for the plugin instance reference

### Build Output

```
NPCDialog/
├── build/
│   ├── classes/
│   ├── libs/
│   │   └── NPCDialog-1.3.0.jar              # Final plugin JAR
│   └── resources/
└── gradle/
```

## Recent Changes

The codebase has been fully migrated to Kotlin with the following improvements:

- **Type Safety** — Eliminated raw types and unchecked casts where possible
- **Null Safety** — Proper null handling throughout (removed unnecessary `!!` operators)
- **Thread Safety** — Fixed race conditions in NPC interaction restore and tracking
- **API Compatibility** — Updated all call sites for Hytale Update 5 breaking changes
- **Modern Kotlin Patterns** — Coroutine-ready scheduler, data classes, sealed types for requirements/rewards

## License & Attribution

Created by Hyronix for the Hytale community.

---

For architecture details, see `.planning/codebase/ARCHITECTURE.md`  
For Kotlin migration status, see `.planning/phases/02-kotlin-foundation/`
