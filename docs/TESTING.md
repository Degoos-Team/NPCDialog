# Testing Guide

**Last Updated:** 2026-06-03  
**Test Coverage:** 0% (No automated test suite exists)  
**Test Framework:** None configured

## Current Testing State

NPCDialog has **no automated test infrastructure**. All testing is currently performed manually by running the compiled plugin on a live Hytale server. The build system includes only production dependencies:

```kotlin
dependencies {
    compileOnly(files(hytaleServerExecutablePath))
    implementation(kotlin("stdlib"))
}
```

**No test framework**, test source directories, or coverage tools are present in the project.

---

## Manual Testing on Hytale Server

### Prerequisites

1. **Hytale Server** — Update 5 (2026.03.26) or later
2. **NPCDialog Plugin** — Compiled shadow JAR (`NPCDialog-1.3.0.jar`)
3. **Admin permissions** — Required for NPC creation and admin UI access

### Build & Deploy

```bash
# Build the plugin JAR
./gradlew shadowJar

# Output: build/libs/NPCDialog-1.3.0.jar

# Deploy to Hytale server
cp build/libs/NPCDialog-1.3.0.jar /path/to/hytale/server/plugins/
```

### Server Startup

On first launch, the plugin creates three configuration files in the server's plugin data directory:

```
plugins/data/NPCDialog/
├── config.json                      # Core settings
├── playerPermissionCommands.json    # Player command permissions
└── consoleCommands.json             # Console-only command list
```

Watch the server console for initialization logs:

```
[INFO] NPC Dialog plugin initialized successfully!
```

---

## Test Scenarios

### Scenario 1: NPC Creation

**Objective:** Verify that admins can create NPCs with basic properties.

**Steps:**

1. Login as admin (with `npcdialog.admin` permission)
2. Execute `/npcdialog` command
3. In the NPC Admin Page:
   - Click "Create NPC"
   - Enter NPC name (e.g., "Greetings Master")
   - Enter display title (e.g., "Merchant")
   - Select an entity in the world (e.g., a humanoid model)
4. Click "Save NPC"

**Expected Results:**

- [ ] NPC Admin Page opens without errors
- [ ] Create button is clickable
- [ ] NPC is created with a unique UUID
- [ ] Entity is bound to the NPC (checked in npcs.json)
- [ ] Server logs show: `"Created NPC: [name]"`
- [ ] npcs.json file is updated with new NPC entry

**Verification:**

Check `plugins/data/NPCDialog/npcs/npcs.json`:

```json
{
  "npcs": [
    {
      "npcId": "uuid-string",
      "entityId": "uuid-string",
      "name": "Greetings Master",
      "displayTitle": "Merchant",
      ...
    }
  ]
}
```

---

### Scenario 2: Dialog Flow Creation

**Objective:** Verify that dialog pages and branching navigation work correctly.

**Steps:**

1. In NPC Admin Page, select an existing NPC
2. Create a multi-page dialog:
   - **Page 1 (First):** "Hello! What would you like?"
     - Answer 1: "Tell me about quests" → Navigate to Page 2
     - Answer 2: "Never mind" → Close dialog
   - **Page 2:** "We have dangerous work if you're interested."
     - Answer 1: "I'm interested" → Close dialog
     - Answer 2: "Not right now" → Navigate back to Page 1
3. Save the NPC

**Expected Results:**

- [ ] Dialog pages are saved in npcs.json under the NPC's `pages` array
- [ ] `firstPageId` points to Page 1
- [ ] Page UUIDs are consistent across saves
- [ ] Navigation IDs are stored correctly in `nextPageId` fields
- [ ] Server logs show no serialization errors

**Verification:**

Check `npcs.json` for the `pages` array with proper navigation structure:

```json
"pages": [
  {
    "pageId": "uuid-page-1",
    "title": "Hello! What would you like?",
    "answers": [
      {
        "answerId": "uuid-answer-1",
        "text": "Tell me about quests",
        "nextPageId": "uuid-page-2"
      }
    ]
  },
  {
    "pageId": "uuid-page-2",
    "title": "We have dangerous work...",
    "answers": [...]
  }
]
```

---

### Scenario 3: Player Dialog Interaction

**Objective:** Verify that players can see and navigate dialog trees.

**Steps:**

1. Create an NPC with a simple 2-page dialog (see Scenario 2)
2. Bind the NPC to an entity in the world
3. As a regular (non-admin) player:
   - Look at the NPC entity
   - Press F to interact
4. Verify dialog page displays correctly
5. Select different answers to navigate pages
6. Verify dialog closes when expected

**Expected Results:**

- [ ] NPCDialogViewPage opens without errors
- [ ] First page displays with correct title and content
- [ ] All answer choices render as clickable buttons
- [ ] Clicking an answer navigates to the correct next page
- [ ] Dialog closes gracefully when expected
- [ ] Server logs show no interaction handling errors

**Verification:**

Server logs should show:

```
[INFO] Found NPC for entity: [uuid] (NPC: [name], ...)
[INFO] Restored interactions for NPC: [name] (Entity: [uuid])
```

---

### Scenario 4: Quest Requirements & Rewards

**Objective:** Verify that requirements (items, custom checks) and rewards (items, commands) work correctly.

**Steps:**

1. Create an NPC with a quest dialog
2. On a dialog answer, attach:
   - **Requirement:** Player must have 10 Iron Ore (item requirement)
   - **Reward:** Give player 100 gold (console command: `give @s gold 100`)
3. Test as a player:
   - **Without requirement:** Try to click the answer
     - Should either be disabled or show a requirement-fail message
   - **With requirement:** Give yourself 10 Iron Ore, then click the answer
     - Should execute the reward command
     - Should give you 100 gold

**Expected Results:**

- [ ] Requirements are serialized correctly in npcs.json
- [ ] Rewards are serialized correctly in npcs.json
- [ ] Requirement checks evaluate correctly at runtime
- [ ] Rewards execute only when requirements are met
- [ ] Command execution respects permission and console command configuration
- [ ] Server logs show no requirement/reward evaluation errors

**Verification:**

Check `npcs.json` for requirement and reward structure:

```json
"nextButtonRequirement": {
  "itemRequirements": [
    {
      "itemId": "iron_ore",
      "amount": 10
    }
  ]
},
"nextButtonReward": {
  "consoleCommands": [
    "give @s gold 100"
  ]
}
```

---

### Scenario 5: Admin UI Controls

**Objective:** Verify that all admin UI buttons and form controls work correctly.

**Test the following admin features:**

1. **NPC List & Selection**
   - [ ] List displays all created NPCs
   - [ ] Selecting an NPC loads its properties
   - [ ] Properties update when NPC is modified

2. **Entity Selection**
   - [ ] "Select Entity" button works
   - [ ] Entity selector allows choosing a world entity
   - [ ] Selected entity is bound to the NPC (checked in npcs.json)

3. **Animation Configuration**
   - [ ] "Select Idle Animation" button shows available animations
   - [ ] Selected animation is saved
   - [ ] Animation plays correctly on entity (verify by reloading world)

4. **Page Management**
   - [ ] "Add Page" creates new dialog page
   - [ ] Pages appear in the list
   - [ ] "Edit Page" opens page editor
   - [ ] "Delete Page" removes page from NPC
   - [ ] Navigation is reassigned if first page is deleted

5. **Button Requirements/Rewards**
   - [ ] All 6 button types can have requirements/rewards:
     - Next button
     - Previous button
     - Close button
     - Custom button 1
     - Custom button 2
   - [ ] Item requirements/rewards can be added
   - [ ] Console commands can be added
   - [ ] Custom requirement/reward IDs can be set

**Expected Results:**

- [ ] No UI crashes when interacting with controls
- [ ] All changes are persisted to npcs.json
- [ ] Server logs show no admin UI errors
- [ ] Changes take effect immediately (or after reload as expected)

---

### Scenario 6: Interaction Restore After Server Restart

**Objective:** Verify that NPCs regain their interactions after server restart or world reload.

**Steps:**

1. Create and bind several NPCs to entities
2. Note their locations and names
3. Restart the Hytale server
4. Wait for world to load (usually 30-60 seconds)
5. Verify all NPCs can still be interacted with:
   - Look at each NPC
   - Press F to open dialog
   - Navigate dialog pages

**Expected Results:**

- [ ] All NPCs are automatically re-bound to their entities on startup
- [ ] Server logs show: `"Restored interactions for NPC: [name]"`
- [ ] No NPCs are missing or unresponsive
- [ ] Dialog content is identical before and after restart
- [ ] Entity properties (frozen, invulnerable, animations) are restored

**Verification:**

Server startup logs should show:

```
[INFO] Loaded N NPCs
[INFO] Found NPC for entity: [uuid] (NPC: [name], ...)
[INFO] Restored interactions for NPC: [name] (Entity: [uuid])
```

---

### Scenario 7: Configuration Changes

**Objective:** Verify that configuration changes are applied correctly.

**Steps:**

1. Create an NPC with a long dialog
2. In `config.json`, reduce `maxDialogPages` from 20 to 5
3. Restart the server
4. Try to add more pages to the NPC (beyond the limit)

**Expected Results:**

- [ ] Configuration is loaded on startup
- [ ] Dialog creation respects the `maxDialogPages` limit
- [ ] Dialog text respects `maxDialogTextLength` limit
- [ ] Answer count respects `maxAnswersPerPage` limit

**Verification:**

Check server logs for configuration load message:

```
[INFO] Loaded player permission commands config from: ...
[INFO] Loaded console commands config from: ...
```

---

### Scenario 8: Entity Protection

**Objective:** Verify that NPC entities cannot be accidentally deleted or damaged.

**Steps:**

1. Create and bind an NPC to an entity
2. Try the following as admin:
   - Attempt to kill the NPC entity: `/kill @e[name=NPCName]`
   - Attempt to set gamemode to creative and punch the entity
   - Attempt to apply damage effects

**Expected Results:**

- [ ] NPC entity remains invulnerable (cannot take damage)
- [ ] Entity cannot be killed with `/kill` command
- [ ] Entity cannot be punched into deletion
- [ ] Entity properties (frozen, etc.) remain stable

**Verification:**

Entity should not die or disappear. Check npcs.json to verify `invulnerable: true` is set for the NPC.

---

### Scenario 9: Idle Animation Detection & Playback

**Objective:** Verify that idle animations are detected and played correctly.

**Steps:**

1. Create an NPC bound to an entity with an idle animation in its model
2. Enable idle animation in NPC admin UI: `enableIdleAnimation: true`
3. Save the NPC
4. Reload the world or restart the server
5. Observe the NPC's animation

**Expected Results:**

- [ ] Idle animation is automatically detected (checked in logs)
- [ ] Animation plays on the NPC entity
- [ ] Animation name is saved in `detectedIdleAnimation` field
- [ ] Animation persists across server restarts
- [ ] No errors in server logs related to animation playback

**Verification:**

Server logs should show:

```
[INFO] Restoring idle animation for NPC: [name] (Entity: [uuid]), detectedIdleAnimation: [animName]
[INFO] Played idle animation '[animName]' for NPC: [name] (Entity: [uuid])
```

---

### Scenario 10: Extension API Usage

**Objective:** Verify that addon plugins can register custom requirement checkers and reward providers.

**Steps:**

(Requires creating a simple addon plugin that extends NPCDialog)

1. Create an addon plugin with a custom requirement checker:
   ```kotlin
   class CustomRequirement : RequirementChecker {
       override fun checkRequirement(player: Player, id: String): Boolean {
           // Check if player has "custom" permission
           return player.hasPermission("custom.requirement")
       }
   }
   ```

2. Register it in the addon's setup():
   ```kotlin
   val npcDialog = NPCDialogPlugin.getInstance()
   npcDialog?.registerRequirementChecker("has_custom_perm", CustomRequirement())
   ```

3. Create an NPC with a dialog button that uses `customRequirements: ["has_custom_perm"]`

4. Test as a player:
   - Without permission: Verify requirement blocks the answer
   - With permission: Verify answer is available

**Expected Results:**

- [ ] Custom requirement checker is registered without errors
- [ ] Custom requirement ID appears in admin UI
- [ ] Custom requirement is evaluated correctly at runtime
- [ ] Dialog respects the custom requirement result

---

## What to Check After Any Code Changes

When modifying NPCDialog code, verify these critical paths:

### 1. NPC Serialization (after model changes)

Create an NPC with complex configuration and verify round-trip:

```json
{
  "npcId": "uuid",
  "entityId": "uuid",
  "name": "Test NPC",
  "displayTitle": "Title",
  "frozen": true,
  "invulnerable": true,
  "enableIdleAnimation": true,
  "selectedIdleAnimation": "IdleAnimation",
  "pages": [
    {
      "pageId": "uuid",
      "title": "Page Title",
      "content": "Page content",
      "nextButtonRequirement": {
        "itemRequirements": [{"itemId": "item", "amount": 5}]
      },
      "nextButtonReward": {
        "consoleCommands": ["give @s item 10"]
      }
    }
  ]
}
```

- [ ] Save and reload — data is identical
- [ ] No fields are lost during serialization
- [ ] Complex nested structures preserve integrity

### 2. Dialog Flow (after navigation changes)

Create a branching dialog with multiple paths:

```
Page 1
├─ Answer A → Page 2
├─ Answer B → Page 3
└─ Answer C → Close

Page 2
├─ Answer 1 → Page 3
└─ Answer 2 → Page 1 (loop)

Page 3
└─ Answer X → Close
```

- [ ] All navigation works correctly
- [ ] No dead ends or unintended loops
- [ ] Can loop back through earlier pages

### 3. Admin UI (after UI code changes)

- [ ] All form inputs are editable
- [ ] No validation errors on reasonable input
- [ ] Save button persists all changes
- [ ] Error messages are clear

### 4. Entity Binding (after interaction changes)

- [ ] Entities can be selected and bound
- [ ] Interaction hint displays correctly
- [ ] Player F key interaction opens dialog
- [ ] No entity reference leaks after unbinding

### 5. Requirement/Reward Evaluation (after logic changes)

- [ ] Item requirements check player inventory correctly
- [ ] Custom requirements evaluate based on registered checkers
- [ ] Commands execute with correct permissions
- [ ] Rewards apply only when all requirements pass

---

## Automated Testing Recommendations

Currently, no automated tests exist. To add test coverage, the following steps are required:

### 1. Update build.gradle.kts

Add test dependencies:

```kotlin
dependencies {
    compileOnly(files(hytaleServerExecutablePath))
    implementation(kotlin("stdlib"))

    // Test dependencies
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.0")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.1.0")
    testImplementation("org.mockito:mockito-core:5.8.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.10.0")
}

tasks.test {
    useJUnitPlatform()
}
```

### 2. High-Priority Unit Tests

These classes have zero dependencies on Hytale APIs and can be tested without mocking:

#### Model Classes

| Class | Test Focus | Complexity |
|-------|-----------|-----------|
| `NPC.kt` | Page management, firstPageId reassignment, getOrCreateRequirementPage logic | Medium |
| `DialogPage.kt` | Button requirement/reward accessors, answer list management | Low |
| `DialogAnswer.kt` | Text and navigation ID storage | Low |
| `QuestRequirement.kt` | Requirement predicates (hasAnyRequirements, etc.) | Low |
| `QuestReward.kt` | Reward predicates, command deduplication | Low |

**High-value test targets:**

1. **NPC.removePage()** — Verify `firstPageId` is reassigned correctly when first page is deleted
2. **QuestRequirement.hasItemRequirements()** — Boundary cases (empty list, null)
3. **QuestReward.addConsoleCommand()** — Verify deduplication works

#### Utility Classes

| Class | Test Focus | Complexity |
|-------|-----------|-----------|
| `DialogTextFormatter.kt` | Tag parsing ({b}, {i}, {m}, {#HEX}, {/}), nesting, color expansion, malformed tags | High |

**High-value test targets:**

1. **DialogTextFormatter.format()** — Test all tag types individually and in combination
2. **DialogTextFormatter.stripFormatting()** — Verify regex removes all tags cleanly

### 3. Medium-Priority Integration Tests

These classes require mocking Hytale APIs but test critical data flow:

| Class | Dependencies | Test Focus |
|-------|-----------|-----------|
| `NPCManager.kt` | File I/O, JSON serialization | Load/save round-trips, backward compatibility with old JSON schema |
| `NPCInteractionTracker.kt` | File I/O, JSON parsing | Recording interactions, file persistence, crash recovery |
| `NPCDialogConfig.kt` | File I/O, JSON parsing | Load with missing keys, corrupted JSON, default fallback |

**Suggested approach:**

- Create temporary test files instead of using the real data directory
- Mock the Hytale-specific interfaces (World, EntityStore, etc.)
- Test file I/O paths and error handling

### 4. Example Unit Test

Here's a template for testing a model class:

```kotlin
// src/test/kotlin/com/hytale/npcdialog/model/NPCTest.kt

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import java.util.UUID

class NPCTest {

    @Test
    fun `getFirstPage returns pages[0] when firstPageId is null`() {
        val npc = NPC(UUID.randomUUID(), UUID.randomUUID(), "Test", "Title")
        val page = DialogPage(UUID.randomUUID(), "Page 1", "Content")
        npc.addPage(page)

        assertEquals(page, npc.getFirstPage())
    }

    @Test
    fun `removePage reassigns firstPageId when first page is deleted`() {
        val npc = NPC(UUID.randomUUID(), UUID.randomUUID(), "Test", "Title")
        val page1 = DialogPage(UUID.randomUUID(), "Page 1", "Content")
        val page2 = DialogPage(UUID.randomUUID(), "Page 2", "Content")
        npc.addPage(page1)
        npc.addPage(page2)

        assertEquals(page1.pageId, npc.firstPageId)
        npc.removePage(page1.pageId!!)
        assertEquals(page2.pageId, npc.firstPageId)
    }

    @Test
    fun `getOrCreateRequirementPage creates page with default values`() {
        val npc = NPC(UUID.randomUUID(), UUID.randomUUID(), "Test", "Title")
        val page = npc.getOrCreateRequirementPage()

        assertNotNull(page)
        assertEquals("Requirements Not Met", page.title)
    }
}
```

### 5. Test Framework Recommendation

- **Test Runner:** JUnit 5 (Jupiter)
- **Mocking:** Mockito-Kotlin for Hytale API stubs
- **Coverage Tool:** JaCoCo (optional, for metrics)

Add to build.gradle.kts:

```kotlin
plugins {
    // ... existing plugins
    jacoco
}

tasks.jacoco {
    toolVersion = "0.8.11"
}

tasks.jacocoTestReport {
    reports {
        xml.required.set(true)
        csv.required.set(true)
        html.required.set(true)
    }
}
```

---

## Testing Checklist

Before releasing a new version, verify:

- [ ] All NPCs created in previous versions load correctly
- [ ] Dialogs navigate without errors
- [ ] Admin UI is responsive and saves all changes
- [ ] Players can interact with NPCs and complete dialogs
- [ ] Entity properties (frozen, invulnerable, animations) persist after restart
- [ ] Configuration changes are applied correctly
- [ ] Custom requirement/reward extensions work as expected
- [ ] No console errors or stack traces during normal operation
- [ ] Plugin logs show expected initialization and runtime messages

---

## Known Limitations & Future Work

### Current Limitations

1. **No automated tests** — All verification is manual
2. **Synchronous file I/O** — NPC saves may block the server thread
3. **No distributed state** — Each server instance maintains separate NPC data
4. **Hard-coded UI files** — Dialog UI depends on Hytale `.ui` resource files
5. **Limited quest system** — Requires external handler for full quest integration

### Future Testing Improvements

1. Add JUnit 5 test framework
2. Write unit tests for all model classes (target 80%+ coverage)
3. Create integration tests for NPC manager serialization
4. Build a test Hytale server stub for testing UI interactions
5. Add pre-commit hooks to run tests automatically
6. Create CI/CD pipeline (GitHub Actions) for automated testing on PR

---

## Troubleshooting Manual Tests

### Plugin Doesn't Load

**Symptom:** Server logs don't show "NPC Dialog plugin initialized"

**Checklist:**

- [ ] JAR is in `plugins/` directory
- [ ] Hytale server version matches Update 5 (2026.03.26)
- [ ] JVM version is 25 or higher
- [ ] No console errors during plugin initialization

**Solution:** Check server logs for initialization errors. Common causes:
- Missing Hytale server JAR (check `hytale.path` in gradle.properties)
- Incompatible server version
- Missing config.json in plugins/data/NPCDialog/

### Admin UI Crashes

**Symptom:** `/npcdialog` command causes server to crash or player disconnect

**Checklist:**

- [ ] Player has `npcdialog.admin` permission
- [ ] NPC admin UI file exists in resources
- [ ] No errors in server logs related to UI

**Solution:** Check server logs for UI rendering errors. Verify that all NPCs have valid data (valid UUIDs, non-null names).

### NPCs Unresponsive After Restart

**Symptom:** NPCs exist in npcs.json but don't respond to interaction after server restart

**Checklist:**

- [ ] Server logs show "Restored interactions for NPC: [name]"
- [ ] Entity is loaded in the world (check entity list)
- [ ] Entity UUID matches the NPC's entityId in npcs.json

**Solution:** Check if entities are properly loaded. If entities are in unloaded chunks, interactions won't be restored until the chunk loads. Reload the world or move the entity closer to spawn.

---

**For more information on architecture and configuration, see:**
- `docs/ARCHITECTURE.md` — System design and data flow
- `docs/CONFIGURATION.md` — Plugin settings reference
- `README.md` — Project overview and command reference
