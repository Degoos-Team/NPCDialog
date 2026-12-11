package com.hytale.npcdialog.util

import com.hypixel.hytale.logger.HytaleLogger
import com.hypixel.hytale.server.core.HytaleServer
import com.hypixel.hytale.server.core.command.system.CommandManager
import com.hypixel.hytale.server.core.console.ConsoleSender
import com.hypixel.hytale.component.Store
import com.hypixel.hytale.server.core.entity.entities.Player
import com.hypixel.hytale.server.core.universe.PlayerRef
import com.hypixel.hytale.server.core.universe.world.World
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore
import com.hytale.npcdialog.NPCDialogPlugin
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.logging.Level
import java.util.regex.Matcher

/**
 * Shared command execution logic, extracted from [com.hytale.npcdialog.ui.NPCDialogViewPage]
 * so that [com.hytale.npcdialog.ui.NPCDialogCommandConfirmPage] can reuse the same
 * player-selector replacement, console-routing, and LuckPerms permission-grant flow
 * without inheritance coupling.
 *
 * All functions are top-level and stateless; callers supply the [PlayerRef] and
 * [NPCDialogPlugin] they already hold.
 */

/**
 * Executes [command] as the player identified by [playerRef], applying selector replacement
 * (`{player}`, `@p`, `@s`), console-routing via [ConsoleCommandsConfig], and temporary
 * LuckPerms permission grant if the command requires it.
 *
 * Swallows all exceptions and logs a warning on failure. No `!!` used (KT-09).
 */
fun executeDialogCommand(
    plugin: NPCDialogPlugin,
    player: Player,
    playerRef: PlayerRef,
    command: String
) {
    if (command.isBlank()) return
    try {
        val commandManager = CommandManager.get() ?: return
        val playerName = playerRef.uuid.toString().trim()
        if (playerName.isEmpty()) {
            plugin.logger.at(Level.WARNING).log("Player name is empty, cannot replace selectors")
            return
        }
        // Strip the leading '/' if present — Hytale's CommandManager.handleCommand expects
        // commands without the slash prefix (e.g. "warp lobby" not "/warp lobby").
        // Clickable COMMAND targets always start with '/' by definition (D-09), so this fix
        // ensures they execute correctly. Button commands stored without '/' are unaffected.
        val rawCommand = command.trimStart().let { if (it.startsWith("/")) it.substring(1) else it }
        var processedCommand = rawCommand.replace("{player}", playerName)
        val baseCommand = processedCommand.trim().split("\\s+".toRegex())[0].lowercase()
        val consoleCommandsConfig = plugin.getConsoleCommandsConfig()
        val shouldExecuteAsConsole = consoleCommandsConfig != null &&
            (consoleCommandsConfig.shouldExecuteAsConsole(processedCommand) ||
                consoleCommandsConfig.shouldExecuteAsConsole(baseCommand))
        processedCommand = processedCommand.replace(
            Regex("@p(\\[.*?\\])?(?=\\s|\$)"), Matcher.quoteReplacement(playerName)
        )
        processedCommand = processedCommand.replace(
            Regex("@s(\\[.*?\\])?(?=\\s|\$)"), Matcher.quoteReplacement(playerName)
        )
        processedCommand = processedCommand.replace("@p", playerName)
        processedCommand = processedCommand.replace("@s", playerName)
        val finalProcessedCommand = processedCommand
        val finalCommandManager = commandManager
        if (shouldExecuteAsConsole) {
            finalCommandManager.handleCommand(ConsoleSender.INSTANCE, finalProcessedCommand)
        } else {
            val commandsConfig = plugin.getCommandsConfig()
            val needsPermission = commandsConfig != null &&
                commandsConfig.requiresPlayerPermission(finalProcessedCommand)
            if (needsPermission && commandsConfig != null) {
                val permission = commandsConfig.getPermissionForCommand(finalProcessedCommand)
                grantPermissionTemporarilyViaCommand(plugin, playerRef, permission) {
                    finalCommandManager.handleCommand(playerRef, finalProcessedCommand)
                }
            } else {
                finalCommandManager.handleCommand(playerRef, finalProcessedCommand)
            }
        }
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to execute command: $command")
    }
}

/**
 * Schedules [command] to run 200 ms after this call, optionally dispatching onto the
 * world thread when a [World] is available from [store]. This deferred pattern ensures
 * any preceding `close()` packet is sent before the command executes.
 */
fun executeDialogCommandDeferred(
    plugin: NPCDialogPlugin,
    player: Player,
    playerRef: PlayerRef,
    command: String,
    store: Store<EntityStore>
) {
    if (command.isBlank()) return
    var world: World? = null
    try {
        val ext = store.externalData
        if (ext is EntityStore) {
            world = ext.world
        }
    } catch (_: Exception) {}
    val w: World? = world
    HytaleServer.get().getTaskScheduler().schedule({
        if (w != null) {
            w.execute { executeDialogCommand(plugin, player, playerRef, command) }
        } else {
            executeDialogCommand(plugin, player, playerRef, command)
        }
    }, 200L, TimeUnit.MILLISECONDS)
}

/**
 * Temporarily grants [permission] to the player identified by [playerRef] via a LuckPerms
 * `/lp` console command, runs [callback], then schedules permission revocation 500 ms later.
 *
 * If the player already has the permission, or if the permission string is blank,
 * [callback] is run immediately without touching LuckPerms.
 */
fun grantPermissionTemporarilyViaCommand(
    plugin: NPCDialogPlugin,
    playerRef: PlayerRef,
    permission: String?,
    callback: Runnable
) {
    if (permission.isNullOrBlank()) {
        callback.run()
        return
    }
    val playerUuid = playerRef.uuid
    val commandManager = CommandManager.get()
    if (commandManager == null) {
        callback.run()
        return
    }
    if (playerRef.hasPermission(permission)) {
        callback.run()
        return
    }
    val console = ConsoleSender.INSTANCE
    val finalCommandManager = commandManager
    try {
        val grantCommand = "lp user $playerUuid permission set $permission true"
        commandManager.handleCommand(console, grantCommand)
        try {
            Thread.sleep(100L)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        callback.run()
        CompletableFuture.runAsync {
            try {
                Thread.sleep(500L)
                val revokeCommand = "lp user $playerUuid permission unset $permission"
                finalCommandManager.handleCommand(console, revokeCommand)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            } catch (e: Exception) {
                (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                    .log("Failed to revoke temporary permission: $permission")
            }
        }
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to grant temporary permission via LuckPerms /lp command: $permission")
        callback.run()
    }
}
