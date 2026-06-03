# Getting Started with NPCDialog

**Last Updated:** 2026-06-03  
**Plugin Version:** 1.3.0  
**Target Server:** Hytale Update 5 (2026.03.26)

This guide walks you through building the NPCDialog plugin JAR, installing it on a Hytale server, and creating your first interactive NPC.

## Prerequisites

Before you begin, ensure you have the following installed on your system:

### Required Software

- **JDK 25** — Required for Kotlin compilation and plugin execution
  - Download from [Oracle JDK 25](https://www.oracle.com/java/technologies/javase/jdk25-archive-downloads.html) or use [OpenJDK 25](https://jdk.java.net/25/)
  - Verify installation: `java -version` (should show JDK 25.x.x)

- **Gradle** — Build system (automatically managed by `gradlew`)
  - The repository includes `gradlew` (Gradle wrapper) for easy builds
  - No separate installation required

- **Hytale Server Update 5** — The plugin targets Hytale Update 5 (2026.03.26)
  - Download from [Hytale Downloads](https://hytale.com/news)
  - Extract to a local directory (e.g., `/path/to/hytale/`)

- **Text Editor or IDE** — For editing configuration files
  - Recommended: IntelliJ IDEA, VS Code, or any JSON-capable editor

### System Requirements

- **OS:** Windows, macOS, or Linux
- **RAM:** 4GB minimum (8GB+ recommended for development)
- **Disk Space:** 2GB minimum (for Hytale server + build artifacts)
- **Network:** Internet connection for initial Gradle dependency download

---

## Building the Plugin JAR

### Step 1: Configure Hytale Path

The build process needs to know where your Hytale server is installed. Set the `hytale.path` property in your Gradle configuration.

#### On Linux/macOS:

Create or edit `~/.gradle/gradle.properties`:

```properties
hytale.path=/path/to/hytale/server
```

Replace `/path/to/hytale/server` with your actual Hytale installation directory.

#### On Windows:

Create or edit `%USERPROFILE%\.gradle\gradle.properties` (e.g., `C:\Users\YourName\.gradle\gradle.properties`):

```properties
hytale.path=C:\\path\\to\\hytale\\server
```

Or use forward slashes:
```properties
hytale.path=C:/path/to/hytale/server
```

### Step 2: Verify the Build Configuration

Open the `build.gradle.kts` file in the project root and confirm it references the Hytale server JAR:

```kotlin
val hytaleServerExecutablePath = "$hytaleInstallationPath/Server/HytaleServer.jar"
```

This should exist at:
- **Linux/macOS:** `/path/to/hytale/Server/HytaleServer.jar`
- **Windows:** `C:\path\to\hytale\Server\HytaleServer.jar`

### Step 3: Build the Shadow JAR

Navigate to the project root directory and run:

#### On Linux/macOS:

```bash
./gradlew shadowJar
```

#### On Windows (PowerShell):

```powershell
.\gradlew.bat shadowJar
```

Or directly with Gradle:

```powershell
gradle shadowJar
```

### Step 4: Verify Build Output

The build should complete successfully and produce:

```
build/libs/NPCDialog-1.3.0.jar
```

**Output:**
- File size: ~500KB - 1MB (includes all Kotlin dependencies)
- Status: "JAR signature verified" (if signed)

If the build fails:
- Check that JDK 25 is in your PATH: `java -version`
- Verify `hytale.path` is correctly set in `gradle.properties`
- Ensure the Hytale server JAR exists at the configured path
- Check for disk space and network connectivity for dependency downloads

---

## Installing the Plugin on a Hytale Server

### Step 1: Prepare Plugin Directory

On your Hytale server, create the plugin directory if it doesn't exist:

```
plugins/
├── NPCDialog-1.3.0.jar          # (you will place this here)
└── (other plugins...)
```

### Step 2: Deploy the JAR

Copy the built JAR to the server's plugin directory:

#### Copy from build output:

```bash
# Linux/macOS
cp build/libs/NPCDialog-1.3.0.jar /path/to/hytale/plugins/

# Windows PowerShell
Copy-Item "build/libs/NPCDialog-1.3.0.jar" -Destination "C:\path\to\hytale\plugins\"
```

### Step 3: Start/Restart the Server

Start the Hytale server. The plugin will load automatically during server startup:

```bash
java -jar Server/HytaleServer.jar
```

### Step 4: Verify Plugin Load

Check the server console for initialization messages:

```
[INFO] NPC Dialog plugin initialized successfully!
```

If you see an error instead:
- Check server logs for the full error message
- Verify the JAR is in the `plugins/` directory
- Ensure JDK 25 is being used by the server
- Review configuration file issues (see Troubleshooting below)

---

## Post-Installation Configuration

### Configuration Files

After the server starts, the plugin automatically creates three configuration files in:

```
plugins/data/NPCDialog/
├── config.json                      # Core NPC Dialog settings
├── playerPermissionCommands.json    # Player command permissions
└── consoleCommands.json             # Console-only commands
```

### Initial Setup

1. **Stop the server** (allow graceful shutdown)
2. **Review and edit** `plugins/data/NPCDialog/config.json` if needed:
   ```json
   {
     "enableEntityInteraction": true,
     "maxDialogPages": 20,
     "maxAnswersPerPage": 6,
     "maxDialogTextLength": 500
   }
   ```
3. **Start the server** again to apply changes

For detailed configuration options, see [CONFIGURATION.md](./CONFIGURATION.md).

---

## Creating Your First NPC

### Prerequisites for Admin

1. **Admin Permission** — You must have the `npcdialog.admin` permission
2. **Online on Server** — Join the Hytale server with your admin account
3. **Entity Ready** — Have an entity (mob, NPC model) in the world to bind to

### Step 1: Open the NPC Admin Panel

In-game, execute the command:

```
/npcdialog
```

This opens the **NPC Dialog Admin Panel** where you can create and manage NPCs.

**If the command doesn't work:**
- Verify you have `npcdialog.admin` permission in your server's permission plugin
- Check server logs for permission errors
- Restart the server if you recently added the permission

### Step 2: Create a New NPC

In the Admin Panel:

1. Click **"Create New NPC"** button
2. Fill in the NPC details:
   - **Name** — Display name (e.g., "Merchant", "Guard")
   - **Title** — Secondary title shown below name (e.g., "Item Seller")
   - **Hint** — Interaction hint (e.g., "Press [F] to talk")
   - **Frozen** — Prevent movement (recommended: ON)
   - **Non-Hostile** — Prevent attacking (recommended: ON)
   - **Invulnerable** — Prevent taking damage (recommended: ON)
3. Click **"Save & Continue"**

### Step 3: Select or Create a Dialog Page

The NPC starts with one default dialog page. To customize it:

1. In the Admin Panel, select your newly created NPC
2. Navigate to the **"Pages"** section
3. Edit the default page or add new pages:
   - **Title** — Heading text displayed to players
   - **Content** — Main dialog text (up to 500 characters)
   - **Answers** — Player response options (up to 6 per page)

### Step 4: Add Dialog Answers

For each dialog page, add player response options:

1. Click **"Add Answer"**
2. Enter the answer text (e.g., "I'm interested in buying")
3. **Optional:** Select the next page to navigate to
4. **Optional:** Add requirements (items, custom conditions)
5. **Optional:** Add rewards (items, commands)
6. Click **"Save"**

### Step 5: Bind NPC to Entity

To make the NPC interactive in-world:

1. In the Admin Panel, select your NPC from the list
2. Click **"Select Entity"**
3. In-world, look at the entity (mob, statue, etc.) you want to be the NPC
4. Click **"Bind to This Entity"**
5. The entity is now bound to your NPC

**Note:** The entity must be alive and loaded in the world. NPCs are automatically protected from death.

### Step 6: Test the NPC

1. Close the Admin Panel (click outside or press Escape)
2. Walk up to your bound entity and press **F** to interact
3. You should see the NPC's dialog box with:
   - NPC name and title
   - Dialog text
   - Player response buttons
4. Click a response button to navigate dialogs or close the dialog

---

## Next Steps

### Add More Complex Dialogs

Create branching conversations by:
1. Adding multiple dialog pages
2. Setting each answer to navigate to a different page
3. Using requirements to gate certain responses (e.g., "only for players with 10+ gold coins")

### Set Up Quest Requirements and Rewards

If you want NPCs to require items or grant rewards:

1. Edit the answer in the Admin Panel
2. Under **"Requirements"**, add:
   - Item requirements (player must have)
   - Custom requirements (third-party plugin checks)
   - NPC prerequisites (player must talk to other NPCs first)
3. Under **"Rewards"**, add:
   - Item rewards (give items to player)
   - Custom rewards (third-party plugin rewards)
   - Console commands (execute commands as server)

### Configure Idle Animations

To make NPCs more dynamic:

1. In the Admin Panel, select your NPC
2. Under **"Animation"** section:
   - Toggle **"Enable Idle Animation"**
   - Select or auto-detect an idle animation from the entity's model
3. The NPC will play the animation continuously when not interacting

### Extend with Custom Plugins

Other plugins can hook into NPCDialog to:
- Register custom requirement checkers
- Provide custom reward handlers
- Integrate with quest systems

See [ARCHITECTURE.md](./ARCHITECTURE.md) for the Extension API.

---

## Troubleshooting

### Plugin Fails to Load

**Symptom:** No "NPC Dialog plugin initialized" message in console

**Solutions:**
1. Verify `NPCDialog-1.3.0.jar` is in `plugins/` directory
2. Check JDK version: `java -version` (must be JDK 25)
3. Review server console for stack traces
4. Check file permissions on `plugins/data/NPCDialog/` directory

### Configuration Files Missing

**Symptom:** Plugin doesn't create `config.json` or other config files

**Solutions:**
1. Ensure `plugins/data/NPCDialog/` directory is writable
2. Stop the server and manually create the directory:
   ```bash
   mkdir -p plugins/data/NPCDialog/
   ```
3. Restart the server; plugin will auto-generate defaults

### Admin Command `/npcdialog` Returns Error

**Symptom:** "You do not have permission" or "command not found"

**Solutions:**
1. Verify you have `npcdialog.admin` permission assigned
2. Check with your permission plugin (e.g., LuckPerms): `/luckperms user <you> permission set npcdialog.admin true`
3. Restart the server to apply new permissions
4. Ensure your account is in the admin role/group

### NPC Not Responding to Clicks

**Symptom:** Pressing F on NPC entity does nothing

**Solutions:**
1. Verify the entity is bound to an NPC (check Admin Panel entity selector)
2. Ensure the entity is alive and loaded (not in unloaded chunks)
3. Check that `enableEntityInteraction` is `true` in `config.json`
4. Server logs may show entity binding issues

### Dialog Text Not Displaying Correctly

**Symptom:** Text appears garbled, truncated, or missing formatting

**Solutions:**
1. Check dialog text length (default max: 500 characters)
2. Verify special characters are properly escaped in JSON
3. Increase `maxDialogTextLength` in `config.json` if needed:
   ```json
   {
     "maxDialogTextLength": 1000
   }
   ```
4. Restart the server to apply changes

### Build Fails with "Cannot find hytale.path"

**Symptom:** Gradle build error about missing Hytale server JAR

**Solutions:**
1. Verify `hytale.path` is set in `~/.gradle/gradle.properties`
2. Confirm the path points to correct Hytale installation:
   - File must exist: `{hytale.path}/Server/HytaleServer.jar`
3. On Windows, use forward slashes or escape backslashes:
   - Good: `hytale.path=C:/hytale/server`
   - Good: `hytale.path=C:\\hytale\\server`
   - Bad: `hytale.path=C:\hytale\server`
4. Restart Gradle: `./gradlew clean` then retry build

### Commands in NPC Dialog Don't Execute

**Symptom:** Answer buttons that should execute commands do nothing

**Solutions:**
1. Verify command is in `consoleCommands.json` if it needs console permissions
2. Verify player/admin has permission for the command
3. Check `playerPermissionCommands.json` for permission requirements
4. Review server logs for command execution errors
5. Restart server after config changes

---

## Common Tasks

### Update an Existing NPC

1. Execute `/npcdialog`
2. Select the NPC from the list
3. Edit fields as needed
4. Click **"Save"**
5. Changes are immediately reflected in-game

### Delete an NPC

1. Execute `/npcdialog`
2. Select the NPC
3. Click **"Delete NPC"** button
4. Confirm deletion

### View All NPCs

NPCs are stored in:
```
plugins/data/NPCDialog/npcs/npcs.json
```

This file can be edited directly, but changes require server restart.

### Restore NPC Interactions After Server Restart

NPCDialog automatically restores all NPC entity bindings on server startup. If an NPC doesn't respond after restart:
1. Check server logs for restore system messages
2. Verify the entity is still in the world
3. Manually re-bind the NPC in the Admin Panel if needed

---

## Performance Tips

1. **Limit Dialog Pages** — Use `maxDialogPages` to prevent overly long conversations
2. **Batch Edits** — Close and re-open Admin Panel once to apply multiple changes
3. **Monitor Entity Load** — Ensure NPC entities are in loaded chunks
4. **Disable Unused Animations** — Idle animations consume thread resources; disable if not needed

---

## Security Notes

1. **Admin Permission Required** — Only players with `npcdialog.admin` can modify NPCs
2. **Console Commands** — Dangerous commands (e.g., `give`, `kill`) should execute as console, not player
3. **Custom Requirements** — Third-party requirement checkers should validate input safely
4. **No Direct Access** — Players cannot directly edit NPC data; all changes go through admin UI

---

## Getting Help

If you encounter issues not covered here:

1. **Check server logs** — Most errors are logged with context
2. **Review CONFIGURATION.md** — For config-related questions
3. **Review ARCHITECTURE.md** — For technical details
4. **Verify prerequisites** — JDK 25, Hytale Update 5, permissions

---

**Next:** Read [ARCHITECTURE.md](./ARCHITECTURE.md) for technical deep-dives and [CONFIGURATION.md](./CONFIGURATION.md) for advanced setup.
