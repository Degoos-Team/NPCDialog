package com.hytale.npcdialog.commands

import com.hypixel.hytale.component.Ref
import com.hypixel.hytale.component.Store
import com.hypixel.hytale.logger.HytaleLogger
import com.hypixel.hytale.server.core.Message
import com.hypixel.hytale.server.core.command.system.AbstractCommand
import com.hypixel.hytale.server.core.command.system.CommandContext
import com.hypixel.hytale.server.core.entity.entities.Player
import com.hypixel.hytale.server.core.universe.PlayerRef
import com.hypixel.hytale.server.core.universe.Universe
import com.hypixel.hytale.server.core.universe.world.World
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore
import com.hytale.npcdialog.NPCDialogPlugin
import com.hytale.npcdialog.ui.NPCAdminPage
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.logging.Level

class NPCDialogCommand(private val plugin: NPCDialogPlugin) : AbstractCommand("npcdialog", "Open NPC Dialog admin GUI") {

    init {
        setAllowsExtraArguments(true)
        requirePermission("npcdialog.admin")
    }

    @Suppress("UNCHECKED_CAST", "OVERRIDE_DEPRECATION")
    override fun execute(context: CommandContext): CompletableFuture<Void?>? {
        if (!context.isPlayer()) {
            context.sendMessage(Message.translation("server.commands.error.onlyPlayers"))
            return CompletableFuture.completedFuture(null)
        }
        return try {
            val playerUUID: UUID = context.sender().uuid   // Kotlin property; see Pitfall 5
            val inputString: String? = context.inputString
            val args = inputString?.trim()?.split("\\s+".toRegex()) ?: emptyList()
            val isQuestCommand = args.size > 1 &&
                (args[1].equals("quest", ignoreCase = true) || args[1].equals("npcquest", ignoreCase = true))

            val universe = Universe.get() ?: run {
                context.sender().sendMessage(Message.raw("Universe not available. Please try again."))
                return CompletableFuture.completedFuture(null)
            }

            // KT-10: type the raw Map
            @Suppress("UNCHECKED_CAST")
            val worldsMap: Map<String, World> = (universe.getWorlds() as? Map<String, World>) ?: emptyMap()
            if (worldsMap.isEmpty()) {
                context.sender().sendMessage(Message.raw("No worlds available. Please try again."))
                return CompletableFuture.completedFuture(null)
            }

            for ((_, world) in worldsMap) {
                val tryWorld: World = world
                try {
                    // Use entityStore to obtain a typed Ref<EntityStore> for component access
                    val entityRef: Ref<EntityStore>? = tryWorld.entityStore.getRefFromUUID(playerUUID)
                    if (entityRef != null && entityRef.isValid()) {
                        tryWorld.execute {
                            try {
                                val ref: Ref<EntityStore> = tryWorld.entityStore.getRefFromUUID(playerUUID)
                                    ?: return@execute
                                if (!ref.isValid()) return@execute
                                val store: Store<EntityStore> = tryWorld.entityStore.store
                                val playerRef = store.getComponent(ref, PlayerRef.getComponentType()) as? PlayerRef
                                    ?: return@execute
                                if (isQuestCommand) {
                                    context.sender().sendMessage(Message.raw("Use the command /npcquest instead of /npcdialog quest."))
                                    return@execute
                                }
                                val playerEntity = store.getComponent(ref, Player.getComponentType()) as? Player
                                    ?: return@execute
                                val adminPage = NPCAdminPage(playerRef, plugin)
                                playerEntity.pageManager.openCustomPage(ref, store, adminPage)
                            } catch (e: Exception) {
                                (plugin.logger.at(Level.SEVERE).withCause(e) as HytaleLogger.Api)
                                    .log("Failed to open NPC Dialog admin GUI on world ${tryWorld.name}")
                            }
                        }
                        break
                    }
                } catch (e: Exception) {
                    (plugin.logger.at(Level.FINE).withCause(e) as HytaleLogger.Api)
                        .log("Error checking world ${tryWorld.name} for player")
                }
            }
            CompletableFuture.completedFuture(null)
        } catch (e: Exception) {
            context.sender().sendMessage(Message.raw("Failed to open NPC Dialog admin: ${e.message}"))
            (plugin.logger.at(Level.SEVERE).withCause(e) as HytaleLogger.Api)
                .log("Failed to execute NPCDialog command")
            CompletableFuture.completedFuture(null)
        }
    }
}
