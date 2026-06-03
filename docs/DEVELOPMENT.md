# Development Guide

**Last Updated:** 2026-06-03  
**Language:** Kotlin (fully migrated from Java)  
**Target:** Hytale Server Update 5 (2026.03.26)

## Quick Start

### Prerequisites

1. **JDK 25** — NPCDialog requires Java 25 toolchain (specified in `build.gradle.kts`)
2. **Kotlin 2.1.21** — Managed by Gradle
3. **Hytale Server Update 5** — Local installation required for compilation
4. **Gradle** — Wrapper included (`gradlew` / `gradlew.bat`)

### Setting Up Your Environment

#### Step 1: Install JDK 25

Download JDK 25 from your preferred distribution (Oracle, Amazon Corretto, Eclipse Temurin, etc.). Gradle's `jvmToolchain(25)` in `build.gradle.kts` will auto-detect it.

#### Step 2: Configure Hytale Path

Create or edit `~/.gradle/gradle.properties` (in your user home directory):

```properties
hytale.path=/path/to/hytale/server
```

The build system uses this path to locate `Server/HytaleServer.jar` for compilation.

**On Windows:**
```properties
hytale.path=C:/path/to/hytale/server
```

**On macOS/Linux:**
```properties
hytale.path=/opt/hytale/server
```

#### Step 3: Build the Plugin

```bash
./gradlew shadowJar
```

Output: `build/libs/NPCDialog-1.3.0.jar`

The shadow JAR includes all Kotlin stdlib dependencies and is ready for deployment.

#### Step 4: Deploy

Copy `build/libs/NPCDialog-1.3.0.jar` to your Hytale server's `plugins/` directory and restart the server.

## Project Structure

```
NPCDialog/
├── src/main/kotlin/com/hytale/npcdialog/
│   ├── NPCDialogPlugin.kt                    # Plugin lifecycle, service locator
│   ├── api/                                  # Extension interfaces
│   │   ├── QuestHandler.kt                   # Quest system integration
│   │   ├── RequirementChecker.kt             # Custom requirement evaluation
│   │   └── RewardProvider.kt                 # Custom reward distribution
│   ├── commands/
│   │   └── NPCDialogCommand.kt               # /npcdialog and /npcquest handlers
│   ├── config/                               # JSON configuration classes
│   │   ├── NPCDialogConfig.kt
│   │   ├── CommandsConfig.kt
│   │   └── ConsoleCommandsConfig.kt
│   ├── interaction/
│   │   └── NPCDialogInteractionSupplier.kt   # Handles entity interaction trigger
│   ├── manager/                              # Business logic & persistence
│   │   ├── NPCManager.kt
│   │   └── NPCInteractionTracker.kt
│   ├── model/                                # Domain objects (no framework deps)
│   │   ├── NPC.kt
│   │   ├── DialogPage.kt
│   │   ├── DialogAnswer.kt
│   │   ├── QuestRequirement.kt
│   │   └── QuestReward.kt
│   ├── systems/                              # Hytale ECS systems
│   │   ├── NPCInteractionRestoreSystem.kt
│   │   └── NPCEntityProtectionSystem.kt
│   ├── ui/                                   # Custom UI pages
│   │   ├── NPCDialogViewPage.kt              # Player dialog view
│   │   ├── NPCAdminPage.kt                   # NPC editor
│   │   ├── QuestAdminPage.kt                 # Quest editor (if quest handler)
│   │   ├── npcadmin/
│   │   │   └── NPCAdminPageHandlers.kt
│   │   └── questadmin/
│   │       └── QuestAdminPageHandlers.kt
│   └── util/                                 # Stateless utilities
│       ├── DialogTextFormatter.kt
│       └── PlayerCompat.kt
├── src/main/resources/
│   ├── manifest.json                         # Plugin metadata
│   ├── config.json                           # Default configuration
│   └── Common/UI/Custom/Pages/               # UI templates
│       ├── NPCDialog_Dialog.ui
│       ├── NPCDialog_Admin.ui
│       └── NPCDialog_EntityEntry.ui
├── build.gradle.kts                          # Gradle build configuration
└── settings.gradle.kts
```

## Build Commands

### Full Build (with JAR)

```bash
./gradlew shadowJar
```

Compiles all Kotlin sources, shades Kotlin stdlib, produces `NPCDialog-1.3.0.jar`.

### Compile Only

```bash
./gradlew compileKotlin
```

Checks syntax without producing JAR.

### Clean

```bash
./gradlew clean
```

Removes `build/` directory.

### Build with Verbose Output

```bash
./gradlew shadowJar -i
```

Shows detailed compilation messages.

## Coding Conventions

The following conventions are observed throughout the codebase and should be followed when adding new features.

### Language Features

- **Kotlin 2.1.21** — Full language features available (coroutines, extension functions, data classes, etc.)
- **JVM Target:** Java 25 bytecode
- **Null Safety:** Use proper null handling (`?.`, `?:`, null checks)

### Naming Conventions

#### Classes

- **PascalCase**, descriptive noun-based names
- Plugin entry: `NPCDialogPlugin`
- Managers: `NPCManager`, `NPCInteractionTracker`
- Models: `NPC`, `DialogPage`, `DialogAnswer`
- Handlers: `NPCAdminPageHandlers`, `QuestAdminPageHandlers`

#### Interfaces

- **PascalCase**, capability-based names (no `I` prefix)
- `QuestHandler`, `RequirementChecker`, `RewardProvider`

#### Methods

- **camelCase**
- Boolean accessors: `is` prefix (`isFrozen()`, `isInvulnerable()`)
- Presence checks: `has` prefix (`hasItemRewards()`)
- Factory methods: `getOrCreate` prefix (`getOrCreateRequirementPage()`)

#### Fields

- **camelCase** for regular fields
- **UPPER_SNAKE_CASE** for static final constants (`TAG_PATTERN`, `REQUIREMENT_PAGE_ID`)
- Boolean flags: descriptive names (`enableIdleAnimation`, `preventCloseUntilLastPage`)

#### Packages

- `api` — Interfaces for external plugin integration
- `commands` — Command handlers
- `config` — Configuration classes
- `interaction` — Hytale interaction suppliers
- `manager` — Stateful business logic
- `model` — Plain domain objects
- `systems` — ECS systems
- `ui` — Custom UI pages
- `util` — Stateless utilities

### File Organization

**Philosophy:** Many small, focused files > Few large files

- **Target:** 200-400 lines per file
- **Maximum:** 800 lines (with justification)
- **Single Responsibility:** Each class handles one domain/concern
- **Package Structure:** Organize by feature/domain, not by type

**Example:** `NPCAdminPageHandlers` is split from `NPCAdminPage` (handlers in separate file) to reduce coupling and improve maintainability.

### Data Classes and Models

- Use **data classes** for models when appropriate (auto-generates `equals()`, `hashCode()`, `toString()`, `copy()`)
- Models should be **immutable** — use `val` fields and constructor initialization
- If mutability is required, document why and use setter patterns
- Collection fields should return **defensive copies** to prevent external mutation

Example:
```kotlin
data class NPC(
    val npcId: UUID,
    val name: String,
    val pages: List<DialogPage> = emptyList()
) {
    fun getAllPages(): List<DialogPage> = pages.toList()  // defensive copy
}
```

### Thread Safety

- **NPCManager** uses `ConcurrentHashMap` for thread-safe NPC storage
- **NPCInteractionTracker** uses `ConcurrentHashMap` for player interaction history
- **NPCDialogPlugin** uses `ConcurrentHashMap` for extension registries (`requirementCheckers`, `rewardProviders`)
- **Scheduled Tasks:** All animation scheduling uses a single-threaded `ScheduledExecutorService`
- **World Operations:** All entity component access must occur within `world.execute {}` blocks (Hytale requirement)

### Error Handling

**Pattern:** Catch, log with context, gracefully degrade (no silent failures)

```kotlin
try {
    // Operation that might fail
} catch (e: IOException) {
    logger.at(Level.WARNING).withCause(e).log("Failed to save NPCs")
    // Continue without crashing
}
```

**Severity Levels:**
- `Level.SEVERE` — Plugin initialization failures, unrecoverable errors
- `Level.WARNING` — Recoverable failures (save/load errors, missing entities)
- `Level.INFO` — Successful operations, state transitions, counts
- `Level.FINE` — Debug traces (per-entity, per-interaction details)

**Logging Format:**
```kotlin
// Include context: entity IDs, NPC names, counts
logger.at(Level.INFO).log("Loaded ${npcs.size} NPCs")
logger.at(Level.WARNING).withCause(e).log("Failed to restore interactions for NPC: ${npc.name}")
```

### Null Safety

- **Annotations:** Use `@Nonnull` and `@Nullable` on public API method signatures
- **Runtime Checks:** Use Kotlin's `?.`, `?:`, and early-return guards
- **Optional Fields:** Document which fields can be null and when

```kotlin
interface RequirementChecker {
    fun checkRequirement(player: Player, requirementId: String): Boolean
    fun getErrorMessage(requirementId: String): String? = null  // Nullable return
}
```

### Immutability

- Prefer **immutable objects** (use `val`, data classes, sealed types)
- When returning collections, return **defensive copies**:
  ```kotlin
  fun getAllNPCs(): Map<UUID, NPC> = HashMap(npcs)  // Copy, not reference
  ```
- Avoid mutable global state (exception: static plugin instance reference)
- For shared mutable state, use thread-safe collections (`ConcurrentHashMap`)

## Adding New Features

### 1. Define the Model

Create immutable domain objects in `src/main/kotlin/com/hytale/npcdialog/model/`:

```kotlin
data class MyFeature(
    val id: UUID,
    val name: String,
    val enabled: Boolean = true
)
```

### 2. Add Configuration (if needed)

Create a config class in `src/main/kotlin/com/hytale/npcdialog/config/`:

```kotlin
class MyFeatureConfig {
    var myFeatureEnabled: Boolean = false
    
    companion object {
        fun load(file: File): MyFeatureConfig { ... }
        fun save(feature: MyFeatureConfig, file: File) { ... }
    }
}
```

### 3. Implement Business Logic

Create a manager or handler in `src/main/kotlin/com/hytale/npcdialog/manager/`:

```kotlin
class MyFeatureManager(private val plugin: NPCDialogPlugin) {
    fun processFeature(feature: MyFeature) {
        try {
            // Implementation
        } catch (e: Exception) {
            plugin.logger.at(Level.WARNING).withCause(e).log("Failed to process feature: ${feature.name}")
        }
    }
}
```

### 4. Register with Plugin

Update `NPCDialogPlugin.setup()` to initialize the manager:

```kotlin
override fun setup() {
    super.setup()
    // ... existing code ...
    val myFeatureManager = MyFeatureManager(this)
    // Use the manager
}
```

### 5. Add UI (if player-facing)

Create a custom UI page in `src/main/kotlin/com/hytale/npcdialog/ui/`:

```kotlin
class MyFeaturePage(private val plugin: NPCDialogPlugin) : InteractiveCustomUIPage<MyFeatureData>() {
    override fun build(): UICommandBuffer {
        // Build UI components
    }
    
    override fun onEvent(event: CustomUIEvent) {
        // Handle user interactions
    }
}
```

### 6. Serialize/Deserialize

Implement JSON serialization in the manager using GSON:

```kotlin
private fun serializeFeature(feature: MyFeature): JsonObject {
    val obj = JsonObject()
    obj.addProperty("id", feature.id.toString())
    obj.addProperty("name", feature.name)
    return obj
}

private fun deserializeFeature(obj: JsonObject): MyFeature {
    return MyFeature(
        id = UUID.fromString(obj.get("id").asString),
        name = obj.get("name").asString
    )
}
```

## Extension API

Addon plugins can extend NPCDialog functionality by implementing the extension interfaces.

### 1. Custom Requirements (RequirementChecker)

Implement the `RequirementChecker` interface to add custom requirement evaluation:

```kotlin
class MyRequirementChecker : RequirementChecker {
    override fun checkRequirement(player: Player, requirementId: String): Boolean {
        return when (requirementId) {
            "myCustomCheck" -> {
                // Check if player meets requirement
                player.inventory.size > 10
            }
            else -> false
        }
    }
    
    override fun getErrorMessage(requirementId: String): String? {
        return when (requirementId) {
            "myCustomCheck" -> "You need more inventory space!"
            else -> null
        }
    }
}

// Register with NPCDialog plugin
val npcdialogPlugin = NPCDialogPlugin.getInstance()
npcdialogPlugin?.registerRequirementChecker("myCustom", MyRequirementChecker())
```

### 2. Custom Rewards (RewardProvider)

Implement the `RewardProvider` interface to add custom reward distribution:

```kotlin
class MyRewardProvider : RewardProvider {
    override fun giveReward(player: Player, rewardId: String, amount: Double): Boolean {
        return when (rewardId) {
            "myCustomReward" -> {
                // Apply reward to player
                player.sendMessage("You received a custom reward!")
                true
            }
            else -> false
        }
    }
    
    override fun getRewardMessage(rewardId: String, amount: Double): String {
        return when (rewardId) {
            "myCustomReward" -> "You earned $amount custom rewards!"
            else -> "Unknown reward"
        }
    }
}

// Register with NPCDialog plugin
val npcdialogPlugin = NPCDialogPlugin.getInstance()
npcdialogPlugin?.registerRewardProvider("myCustom", MyRewardProvider())
```

### 3. Quest Integration (QuestHandler)

Implement the `QuestHandler` interface for full quest system integration:

```kotlin
class MyQuestHandler : QuestHandler {
    override fun checkButtonRequirements(player: Player, page: DialogPage, buttonName: String): Boolean {
        // Check if player meets quest requirements for this button
        return true
    }
    
    override fun giveButtonRewards(player: Player, page: DialogPage, buttonName: String) {
        // Apply quest rewards to player
    }
    
    override fun checkNPCPrerequisites(player: Player, npcId: UUID): Boolean {
        // Check if player meets prerequisites to interact with NPC
        return true
    }
    
    override fun recordNPCInteraction(playerId: UUID, npcId: UUID) {
        // Track that player interacted with NPC
    }
    
    override fun hasTalkedToNPC(playerId: UUID, npcId: UUID): Boolean {
        // Return true if player has previously interacted with NPC
        return false
    }
    
    override fun isQuestSystemAvailable(): Boolean = true
    
    override fun getInteractionTracker(): Any? = null  // Return quest tracker if available
    
    override fun markInteractionAsFinished(playerId: UUID, npcId: UUID) {
        // Mark NPC interaction as complete
    }
    
    override fun isInteractionFinished(playerId: UUID, npcId: UUID): Boolean {
        // Return true if interaction is complete
        return false
    }
}

// Register with NPCDialog plugin
val npcdialogPlugin = NPCDialogPlugin.getInstance()
npcdialogPlugin?.registerQuestHandler(MyQuestHandler())
```

**API Interfaces Location:** `src/main/kotlin/com/hytale/npcdialog/api/`

**Registration Methods (in NPCDialogPlugin):**
- `registerRequirementChecker(id: String, checker: RequirementChecker)`
- `registerRewardProvider(id: String, provider: RewardProvider)`
- `registerQuestHandler(handler: QuestHandler)`

## Configuration Files

Configuration is automatically created with defaults on first plugin load. All files are stored in `plugins/NPCDialog/`.

### config.json

Core dialog system settings:
```json
{
  "enableEntityInteraction": true,
  "maxDialogPages": 20,
  "maxAnswersPerPage": 6,
  "maxDialogTextLength": 500
}
```

### playerPermissionCommands.json

Maps player commands to permission nodes:
```json
{
  "playerPermissionCommands": {
    "warps": "warp.list",
    "spawn": "spawn.use"
  }
}
```

### consoleCommands.json

Commands that should execute as console (not player):
```json
{
  "consoleCommands": [
    "give", "tp", "teleport", "kill", "gamemode", "weather", "time"
  ]
}
```

For detailed configuration options, see `docs/CONFIGURATION.md`.

## Plugin Lifecycle

### Startup (setup())

1. Initialize scheduled executor for animation scheduling
2. Load configuration from `config.json`
3. Load NPC definitions from `npcs.json`
4. Register ECS systems (interaction restore, entity protection)
5. Register `/npcdialog` command
6. Register `NPCDialog_OpenUI` interaction with Hytale framework
7. Schedule restoration of all NPC interactions to their entities
8. Wait 3 seconds, then restore interactions (to ensure entity store is ready)

### Shutdown (shutdown())

1. Shutdown the scheduled executor (cancel pending tasks)
2. Save all NPC definitions to disk
3. Clean up plugin instance reference

**File:** `src/main/kotlin/com/hytale/npcdialog/NPCDialogPlugin.kt`

## Key Modules Reference

### NPCManager

**File:** `src/main/kotlin/com/hytale/npcdialog/manager/NPCManager.kt`

Handles all NPC CRUD operations and persistence:

```kotlin
// Loading
loadNPCs()                              // Load from npcs.json
saveNPCs()                              // Save to npcs.json

// CRUD
getNPC(npcId: UUID): NPC?               // Get by NPC ID
getNPCByEntityId(entityId: UUID): NPC?  // Get by entity ID
getAllNPCs(): Map<UUID, NPC>            // Get all (defensive copy)
addNPC(npc: NPC)                        // Create/update and save
removeNPC(npcId: UUID): Boolean         // Delete and save

// Entity Binding
addInteractionToEntity(...)             // Bind NPC to entity
removeInteractionFromEntity(...)        // Unbind NPC from entity
restoreInteractionsForAllNPCs()         // Restore all bindings on load
```

**Thread Safety:** Uses `ConcurrentHashMap` for NPC storage

### NPCInteractionTracker

**File:** `src/main/kotlin/com/hytale/npcdialog/manager/NPCInteractionTracker.kt`

Tracks player-NPC interactions for quest system:

```kotlin
recordInteraction(playerId: UUID, npcId: UUID)     // Record interaction
hasTalkedToNPC(playerId: UUID, npcId: UUID): Boolean
markInteractionAsFinished(playerId: UUID, npcId: UUID)
getPlayerInteractions(playerId: UUID?): Set<UUID>  // Defensive copy
```

### DialogTextFormatter

**File:** `src/main/kotlin/com/hytale/npcdialog/util/DialogTextFormatter.kt`

Utility for parsing dialog text with formatting tags:

```kotlin
fun format(input: String?): Message        // Apply formatting
fun stripFormatting(text: String): String  // Remove all tags

// Supported tags: {b}, {i}, {m}, {#HEXCOLOR}
```

### ECS Systems

**NPCInteractionRestoreSystem:** Re-attaches NPC interactions when entities load
**NPCEntityProtectionSystem:** Prevents NPC entities from dying

Both extend Hytale's `ISystem<EntityStore>` and are registered during plugin setup.

## Debugging

### Enable Debug Logging

Set logging level to `Level.FINE` in the plugin or server configuration to see debug traces:

```kotlin
plugin.logger.at(Level.FINE).log("Debug message")
```

### Common Issues

#### Build Fails: "hytale.path not set"

**Solution:** Add `hytale.path=/path/to/hytale` to `~/.gradle/gradle.properties`

#### JVM Toolchain 25 Not Found

**Solution:** Install JDK 25. Gradle will auto-detect it.

#### NPCs Don't Appear After Restart

**Issue:** Interaction restore may not have run (universe not ready)
**Solution:** Check server logs for "Failed to restore interactions" messages; plugin retries automatically after 3 seconds

#### Custom Requirement Not Evaluated

**Issue:** Requirement checker not registered
**Solution:** Call `plugin.registerRequirementChecker(id, checker)` during addon plugin setup

## Kotlin Migration Notes

The codebase has been fully migrated from Java to Kotlin (as of version 1.3.0). Key improvements:

- **Null Safety:** Proper nullable/non-nullable types (`String?` vs `String`)
- **Extension Functions:** Used for compatibility helpers (`PlayerCompat.kt`)
- **Data Classes:** Models use Kotlin data classes where appropriate
- **Idiomatic Patterns:** Coroutine-ready executor, scope functions (`use`, `apply`, `let`)
- **Type Safety:** Eliminated raw type uses where possible

### Kotlin/Java Interop

All classes are Kotlin but interoperate fully with Hytale's Java APIs:

- `override` works with Java base classes
- Collections seamlessly convert (Kotlin `List` → Java `List`)
- Null safety enforced at compile time but respected at runtime
- `@JvmStatic` used for Kotlin static members accessed from Java

## Performance Considerations

### Serialization

- NPCs are loaded once at startup and cached in memory (`ConcurrentHashMap`)
- Save operations are synchronous and block (TODO: consider async persistence)
- JSON serialization uses GSON for readability over performance

### Entity Binding

- Restoring 1000+ NPC interactions may take time on startup
- Done asynchronously after 3-second delay to let server initialize

### UI Rendering

- Dialog pages are rendered on-demand (not pre-cached)
- Requirement checks are evaluated per button click
- Reward application is synchronous

## Clickable Dialog Content

NPC dialog pages support inline clickable elements — URL links and player-executable commands —
authored directly in the existing dialog page content field. There is **no separate control,
toolbar, or CRUD form** for clickable elements (D-06, D-10): admins type the markdown syntax
directly into the same text field they have always used. The admin UI is otherwise unchanged.

### Syntax

Two forms are supported:

| Form | Example | Description |
|------|---------|-------------|
| `[label](target)` | `[Our wiki](https://example.com)` | Labeled clickable — the text inside `[…]` is the visible label; the value inside `(…)` is the target |
| `<target>` | `<https://example.com>` | Auto-link — the target is also used as the visible label |

The raw delimiter characters (`[`, `]`, `(`, `)`, `<`, `>`) are **never shown to the player**.
Only the label text is rendered as a styled clickable span.

If the label inside `[…]` is blank (e.g. `[](https://x.com)`), the target is used as the
visible label automatically.

### Classification: LINK vs COMMAND (D-09)

The type of clickable element is determined entirely by the first character of the target
value (after trimming whitespace):

| Target starts with | Kind | Behavior |
|--------------------|------|----------|
| `/` | **COMMAND** | Opens a confirmation modal showing the command text; on Confirm the command runs as the clicking player; on Cancel the dialog view stays open with no side effects |
| Anything else | **LINK** | Opens Hytale's built-in URL confirmation modal |

**LINK examples:**

```
[Our wiki](https://example.com)          → LINK — opens URL modal
<https://example.com>                    → LINK — auto-link, same behavior
[Our wiki](https://example.com/a/b/c)   → LINK — full URL works
```

**COMMAND examples:**

```
[Heal me](/heal {player})     → COMMAND — runs /heal {player} as the player
[Go to spawn](/spawn)         → COMMAND — runs /spawn
</spawn>                      → COMMAND — auto-link, same detection rule
<  /warp town  >              → COMMAND — leading / after trim drives detection
```

### No Model Change and No Migration

Clickable elements are encoded inside the existing `DialogPage.content` field as plain text.
No new field has been added to `DialogPage`, no serialization change has been made, and no
data migration is required. Existing NPC dialog pages load and render correctly without any
modification — plain text pages produce no clickable segments.

### Parsing

`DialogMarkdownParser.parse(content)` (in package `com.hytale.npcdialog.util`) is the single
source of truth for the syntax. It returns an ordered list of `DialogSegment` values
(`PlainText` or `Clickable`) consumed by the player-view renderer at display time. Parsing is
performed at render time — the stored text remains the raw markdown string (D-11).

Malformed or unterminated syntax (e.g. `[label](no-close` or `<unclosed`) is emitted as
literal plain text and never causes an exception.

### Deferred Features

The following are explicitly **out of scope** for this phase and have not been implemented:

- Rich text formatting (bold, italic) inside clickable labels
- Per-element permission checks
- Insert-link toolbar or visual markdown assistant in the admin UI
- Pre-processing or validation of markdown at save time

## Related Documentation

- **Architecture:** `docs/ARCHITECTURE.md` — Component design and data flow
- **Configuration:** `docs/CONFIGURATION.md` — Config file reference and examples
- **README:** `README.md` — Feature overview and usage

---

**Last Updated:** 2026-06-04  
**Version:** 1.3.0  
**Language:** Kotlin 2.1.21 (JVM 25)
