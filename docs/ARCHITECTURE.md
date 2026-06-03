# NPCDialog Architecture

**Last Updated:** 2026-06-03  
**Version:** 1.3.0  
**Language:** Kotlin (JVM 25)  
**Build System:** Gradle with ShadowJar

## Overview

NPCDialog is a Hytale server plugin that provides a comprehensive NPC dialogue system. It enables server administrators to create interactive NPCs with customizable dialogue trees, quest integration, rewards, and requirements. The plugin integrates with the Hytale server's entity and UI systems to deliver dialogue interactions to players.

## Entry Points

| File | Purpose |
|------|---------|
| `NPCDialogPlugin.kt` | Plugin initialization, configuration loading, manager coordination |
| `NPCDialogCommand.kt` | `/npcdialog` command for admin GUI access |
| `NPCDialogInteractionSupplier.kt` | Interaction handler for custom UI page creation |

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────┐
│                    NPCDialogPlugin (Init)                   │
│  - Coordinates all subsystems                               │
│  - Registers commands & interactions                        │
│  - Manages configuration lifecycle                          │
└────────────┬──────────────────────────────────┬─────────────┘
             │                                  │
             ▼                                  ▼
    ┌─────────────────┐            ┌──────────────────────┐
    │   NPCManager    │            │  Extension APIs      │
    │  - Load/Save    │            │  - QuestHandler      │
    │  - CRUD ops     │            │  - RequirementChecks │
    │  - Interaction  │            │  - RewardProviders   │
    │    restore      │            │  - Custom handlers   │
    └─────────┬───────┘            └──────────────────────┘
              │
       ┌──────┴────────┐
       │               │
       ▼               ▼
   ┌─────────┐   ┌──────────────┐
   │  NPCs   │   │DialogPages & │
   │ (Model) │   │  Answers     │
   └────┬────┘   └──────────────┘
        │
        ▼
  ┌──────────────────┐
  │  Entity System   │
  │  - Interactions  │
  │  - Components    │
  │  - Animations    │
  └──────────────────┘
        │
        ▼
  ┌──────────────────┐
  │   UI System      │
  │  - Admin Page    │
  │  - Dialog View   │
  │  - Event Handler │
  └──────────────────┘
```

## Core Modules

### 1. Plugin & Configuration

| Class | Responsibility |
|-------|-----------------|
| `NPCDialogPlugin` | Lifecycle management, system registration, config loading |
| `NPCDialogConfig` | Plugin-wide configuration (limits, entity interaction flags) |
| `CommandsConfig` | Player permission commands mapping |
| `ConsoleCommandsConfig` | Console-executable commands |

**Configuration Flow:**
```
setup() → loadConfig() → 3 JSON files loaded from plugin data directory
  ├─ config.json (game settings)
  ├─ playerPermissionCommands.json (command permissions)
  └─ consoleCommands.json (command registry)
```

### 2. Data Model

| Class | Purpose |
|-------|---------|
| `NPC` | Core NPC entity with all dialogue/behavioral properties |
| `DialogPage` | Single page in an NPC's dialogue tree |
| `DialogAnswer` | Player response option on a page |
| `QuestRequirement` | Item/custom/NPC prerequisites for button actions |
| `QuestReward` | Item/custom rewards and console commands after actions |
| `DialogAnswer` | Single answer option presented to player |

**Model Relationships:**
```
NPC (1) ───────── (N) DialogPage
  ├─ firstPageId
  ├─ requirementPage
  ├─ finishedPage
  └─ pages[]

DialogPage (1) ─── (N) DialogAnswer
  ├─ nextButtonRequirement/Reward
  ├─ previousButtonRequirement/Reward
  ├─ closeButtonRequirement/Reward
  ├─ customButton1/2Requirement/Reward
  └─ answers[]

QuestRequirement ──┬─ itemRequirements[] (ItemRequirement)
                   ├─ customRequirements[] (CustomRequirement)
                   └─ requiredNPCPrerequisiteIds[] (UUID)

QuestReward ──┬─ itemRewards[] (ItemReward)
              ├─ customRewards[] (CustomReward)
              └─ consoleCommands[] (String)
```

### 3. Management

#### NPCManager
- **Responsibility:** CRUD operations on NPCs, persistence, entity-to-NPC mapping
- **Key Methods:**
  - `loadNPCs()` - Loads from `npcs/npcs.json`
  - `saveNPCs()` - Persists all NPCs to JSON
  - `addNPC/updateNPC/removeNPC` - Update model and save
  - `addInteractionToEntity()` - Binds NPC to entity component
  - `removeInteractionFromEntity()` - Unbinds NPC from entity
  - `restoreInteractionsForAllNPCs()` - Replays all entity bindings
- **Storage:** `ConcurrentHashMap<UUID, NPC>` (by NPC ID) + `ConcurrentHashMap<UUID, NPC>` (by Entity ID)

#### NPCInteractionTracker
- **Responsibility:** Track player-NPC interactions for quest system (if enabled)
- **Storage:** `playerInteractions: Map<PlayerId, Set<NpcId>>`
- **Data File:** `interactionHistory.json`
- **Methods:**
  - `recordInteraction()` - Add NPC to player's interaction history
  - `hasTalkedToNPC()` - Check if player has interacted
  - `getPlayerInteractions()` - Get set of NPCs player has interacted with
  - `clearPlayerInteractions()` - Clear player's interaction history

### 4. Extension Points (API)

| Interface | Purpose |
|-----------|---------|
| `QuestHandler` | Optional external quest system integration |
| `RequirementChecker` | Custom requirement evaluation logic |
| `RewardProvider` | Custom reward application logic |

**Plugin stores maps of extensions:**
```kotlin
private val requirementCheckers: MutableMap<String, RequirementChecker>
private val rewardProviders: MutableMap<String, RewardProvider>
private var questHandler: QuestHandler?
```

**Registration:**
```kotlin
plugin.registerRequirementChecker(id, checker)
plugin.registerRewardProvider(id, provider)
plugin.registerQuestHandler(handler)
```

### 5. Systems

#### NPCInteractionRestoreSystem
- **Type:** ECS RefSystem listening for entity additions
- **Trigger:** When entity loaded into world
- **Actions:**
  - Looks up NPC by entity UUID
  - Binds Interactable component
  - Sets Interactions with "NPCDialog" ID
  - Applies nameplate, frozen, invulnerable states
  - Detects & plays idle animation
  - Registers Invulnerable if needed

#### NPCEntityProtectionSystem
- **Type:** ECS RefSystem
- **Purpose:** Protects NPC entities from unintended modifications
- *Implementation details in separate file*

### 6. UI Layer

#### NPCDialogViewPage
- **Extends:** `InteractiveCustomUIPage<DialogPageData>`
- **Trigger:** Player uses (Press F) interaction on NPC entity
- **Responsibilities:**
  - Load NPC from manager
  - Check quest prerequisites (if handler available)
  - Build and render current dialogue page
  - Handle player button clicks
  - Evaluate requirements/apply rewards
  - Manage dialogue flow (page navigation)

**Page Types:**
1. **Normal Page** - Regular dialogue with answers/buttons
2. **Requirement Page** - Shown when NPC prerequisites not met
3. **Finished Page** - Shown after interaction marked complete

**Dialogue Flow:**
```
Player interacts
    ↓
Check if quest handler available
    ↓
Load first page (or requirementPage if blocked, or finishedPage if done)
    ↓
Render with answers & buttons
    ↓
On button click: evaluate requirement → apply reward → navigate/close
```

#### NPCAdminPage
- **Extends:** `InteractiveCustomUIPage<NPCAdminData>`
- **Trigger:** `/npcdialog` command
- **Features:**
  - NPC list with entity selector
  - Create new NPCs
  - Edit NPC properties (name, title, hint, etc.)
  - Manage dialogue pages
  - Configure requirements & rewards
  - Select idle animations
  - Save changes

**Handler Functions** (in `npcadmin/`):
- `handleCreateNPC()` - New NPC from form data
- `handleSaveNPC()` - Update existing NPC
- `handleDeleteNPC()` - Remove NPC
- `handleSelectEntity()` - Bind NPC to entity
- `handleSelectAnimation()` - Set idle animation
- `handleAddPage()` - Create new dialogue page

#### QuestAdminPage
- **Extends:** `InteractiveCustomUIPage<QuestAdminData>`
- **Trigger:** `/npcquest` command
- **Purpose:** Quest-specific UI if quest handler registered
- **Handler Functions** (in `questadmin/`):
  - Manage quest progression
  - View player requirements
  - Apply rewards manually

### 7. Utilities

| Class | Purpose |
|-------|---------|
| `DialogTextFormatter` | Parse & format dialogue text with tags ({b}, {i}, {m}, {#HEX}) |
| `PlayerCompat` | Player compatibility utilities |

## Data Flow Scenarios

### Scenario 1: Player Opens Dialogue

```
1. Player looks at NPC entity and presses F
2. NPCDialogInteractionSupplier.tryCreate() called
   ├─ Get entity UUID from component
   ├─ Lookup NPC by entity UUID via NPCManager
   └─ Create NPCDialogViewPage with NPC ID
3. NPCDialogViewPage.build() called
   ├─ Load NPC from NPCManager
   ├─ Check quest handler if available
   │  ├─ Check if interaction finished → show finishedPage
   │  ├─ Check prerequisites → show requirementPage
   │  └─ Record interaction
   ├─ Render first/current page
   └─ Build button/answer event handlers
4. Player selects answer or clicks button
5. NPCDialogViewPage.onEvent() evaluates:
   ├─ Requirement check (items, custom, NPCs)
   ├─ Reward application (items, custom, commands)
   └─ Navigation to next page or close
```

### Scenario 2: Admin Creates NPC

```
1. Admin executes /npcdialog
2. NPCDialogCommand finds player, gets entity store
3. Opens NPCAdminPage(playerRef, plugin)
4. Admin fills form → clicks "Create NPC"
5. handleCreateNPC() executes:
   ├─ Create new NPC with UUID
   ├─ Set properties from form data
   ├─ Create initial dialogue page
   └─ NPCManager.addNPC() → save to JSON
6. Admin selects target entity
7. handleSelectEntity() calls:
   ├─ Update NPC.entityId
   ├─ NPCManager.addInteractionToEntity(ref, world)
   │  └─ Binds components (Interactable, Interactions, etc.)
   └─ Save NPC
```

### Scenario 3: Idle Animation Detection & Playback

```
1. NPCInteractionRestoreSystem detects entity added
2. Looks up NPC by entity UUID
3. If enableIdleAnimation = true:
   ├─ Use selectedIdleAnimation if set
   ├─ Otherwise scan model for common names (Idle, idle, IDLE, etc.)
   ├─ Fallback to any animation with "idle" in name
   └─ Store detectedIdleAnimation
4. If animation found & exists in model:
   └─ AnimationUtils.playAnimation() with AnimationSlot.Status
```

## JSON Schema

### npcs.json
```json
{
  "npcs": [
    {
      "npcId": "UUID",
      "entityId": "UUID (optional)",
      "name": "string",
      "displayTitle": "string",
      "frozen": boolean,
      "nonHostile": boolean,
      "invulnerable": boolean,
      "enableIdleAnimation": boolean,
      "detectedIdleAnimation": "string (optional)",
      "selectedIdleAnimation": "string (optional)",
      "interactionHint": "string (optional)",
      "showNameplate": boolean,
      "nameplateText": "string (optional)",
      "preventCloseUntilLastPage": boolean,
      "npcPrerequisiteFailureMessage": "string (optional)",
      "requirementsNotMetTitle": "string (optional)",
      "firstPageId": "UUID (optional)",
      "pages": [
        {
          "pageId": "UUID",
          "title": "string",
          "content": "string",
          "answers": [
            {
              "answerId": "UUID",
              "text": "string",
              "nextPageId": "UUID (optional)",
              "command": "string (optional)"
            }
          ],
          "nextButtonRequirement/Reward": {},
          "previousButtonRequirement/Reward": {},
          "closeButtonRequirement/Reward": {},
          "customButton1/2Requirement/Reward": {}
        }
      ],
      "requirementPage": {} // DialogPage,
      "finishedPage": {} // DialogPage
    }
  ]
}
```

## Threading Model

- **Plugin Setup:** Single-threaded during `JavaPlugin.setup()`
- **NPC Loading/Saving:** Synchronized at persistence level; storage uses `ConcurrentHashMap`
- **Entity Store Access:** Executed within `world.execute {}` blocks (Hytale ECS requirement)
- **Idle Animation Scheduler:** Single-threaded `ScheduledExecutor` (NPCDialog-AnimScheduler daemon thread)
- **UI Interactions:** Handled within world context via `InteractiveCustomUIPage` framework
- **REST Calls:** Not applicable (server-side plugin only)

## Component Integration

### Hytale Components Used

| Component | Used By | Purpose |
|-----------|---------|---------|
| `Interactable` | NPCManager, Systems | Marks entity as interactive |
| `Interactions` | NPCManager, Systems | Stores interaction IDs & hints |
| `UUIDComponent` | NPCManager, Systems | Entity UUID lookup |
| `ModelComponent` | NPCManager, Systems | Model reference for animations |
| `Nameplate` | NPCManager, Systems | Display name above entity |
| `Frozen` | NPCManager, Systems | Prevent entity movement |
| `Invulnerable` | NPCManager, Systems | Block damage |
| `TransformComponent` | Admin UI | Entity position (animation direction) |

### Custom UI Framework

- Uses Hytale's `InteractiveCustomUIPage` framework
- Builds UI via `UICommandBuilder` (XML-like commands)
- Binds events via `UIEventBuilder` and `CustomUIEventBindingType`
- Renders `.ui` files from resources (`Pages/NPCDialog_*.ui`)
- Data codec: `BuilderCodec` for serialization

## Security & Access Control

- `/npcdialog` command requires `npcdialog.admin` permission
- `/npcquest` routed to quest handler if registered
- No player-facing write permissions; dialogue is read-only
- Requirement/Reward evaluation delegated to external handlers (security boundary)
- Entity component modifications isolated to world execution context

## Extensibility Points

### 1. Custom Requirements
```kotlin
class MyRequirement : RequirementChecker {
    override fun check(player: Player, data: String): Boolean { ... }
}

plugin.registerRequirementChecker("my_requirement_id", MyRequirement())
```

### 2. Custom Rewards
```kotlin
class MyReward : RewardProvider {
    override fun provide(player: Player, amount: Double) { ... }
}

plugin.registerRewardProvider("my_reward_id", MyReward())
```

### 3. Quest Integration
```kotlin
class MyQuestHandler : QuestHandler {
    override fun checkButtonRequirements(player, page, button) { ... }
    override fun giveButtonRewards(player, page, button) { ... }
    override fun checkNPCPrerequisites(player, npcId) { ... }
    // ... etc
}

plugin.registerQuestHandler(MyQuestHandler())
```

## Known Limitations

1. **Single-threaded serialization:** All NPC save operations are synchronous and can block
2. **No distributed caching:** Each server instance maintains separate NPC state
3. **Limited quest system:** Requires external handler; built-in tracker is simple
4. **Entity binding:** Requires entity to exist in world; unloaded chunks break bindings
5. **UI file dependency:** Admin/dialogue UI hard-coded to `.ui` resource files

## Performance Characteristics

| Operation | Complexity | Notes |
|-----------|-----------|-------|
| Load NPCs | O(n) | Full file parse, single load at startup |
| Save NPCs | O(n) | Full JSON write, blocks during call |
| NPC lookup by ID | O(1) | ConcurrentHashMap |
| NPC lookup by Entity | O(1) | ConcurrentHashMap |
| Restore interactions | O(n*m) | n=NPCs, m=worlds searched |
| Dialogue page render | O(1) | Simple data fetch |
| Requirement check | O(c) | c=custom requirement count |

## File Organization

```
src/main/kotlin/com/hytale/npcdialog/
├── NPCDialogPlugin.kt              # Lifecycle root
├── api/
│   ├── QuestHandler.kt             # Extension interface
│   ├── RequirementChecker.kt
│   └── RewardProvider.kt
├── model/
│   ├── NPC.kt                      # Core domain
│   ├── DialogPage.kt
│   ├── DialogAnswer.kt
│   ├── QuestRequirement.kt
│   └── QuestReward.kt
├── manager/
│   ├── NPCManager.kt               # Persistence & CRUD
│   └── NPCInteractionTracker.kt    # Quest tracking
├── commands/
│   └── NPCDialogCommand.kt         # Command handler
├── interaction/
│   └── NPCDialogInteractionSupplier.kt  # UI entry point
├── systems/
│   ├── NPCInteractionRestoreSystem.kt   # ECS system
│   └── NPCEntityProtectionSystem.kt
├── ui/
│   ├── NPCDialogViewPage.kt        # Player dialogue UI
│   ├── NPCAdminPage.kt             # Admin panel UI
│   ├── QuestAdminPage.kt           # Quest admin UI (if handler)
│   ├── npcadmin/
│   │   └── NPCAdminPageHandlers.kt # UI event handlers
│   └── questadmin/
│       └── QuestAdminPageHandlers.kt
├── config/
│   ├── NPCDialogConfig.kt
│   ├── CommandsConfig.kt
│   └── ConsoleCommandsConfig.kt
└── util/
    ├── DialogTextFormatter.kt      # Rich text formatting
    └── PlayerCompat.kt

src/main/resources/
├── config.json                     # Default config
├── Common/UI/Custom/Pages/         # UI templates
│   ├── NPCDialog_Dialog.ui        # Dialogue display
│   ├── NPCDialog_Admin.ui         # Admin panel
│   └── NPCDialog_EntityEntry.ui   # Entity selector
├── Interactions/                   # Interaction definitions
└── manifest.json                   # Plugin metadata
```

## Build & Deployment

**Build:** `./gradlew shadowJar` produces `build/libs/NPCDialog-1.3.0.jar`

**Dependencies:**
- Kotlin stdlib (included in shadowJar)
- Hytale Server API (compileOnly, provided by server)
- GSON (from Hytale)

**Runtime Requirements:**
- Hytale Server (version compatible with plugins)
- JVM 25+
- Plugin folder with read/write access to `plugins/NPCDialog/`

## Change History

- **1.3.0:** Kotlin plugin upgrade, NPC Dialog, Quest Admin, Entity protection systems
- **Previous:** Java implementations being migrated to Kotlin

---

**Documentation Generated:** 2026-06-03  
**Source Code Repository:** Hytale NPCDialog Plugin
