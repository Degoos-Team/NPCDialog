package com.hytale.npcdialog.manager

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import com.hypixel.hytale.logger.HytaleLogger
import com.hytale.npcdialog.NPCDialogPlugin
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException
import java.nio.file.Files
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.logging.Level

class NPCInteractionTracker(private val plugin: NPCDialogPlugin) {

    private val gson = GsonBuilder().setPrettyPrinting().create()
    private val dataFile: File
    private val playerInteractions: ConcurrentHashMap<UUID, MutableSet<UUID>> = ConcurrentHashMap()

    init {
        val pluginFolder = plugin.dataDirectory
        if (pluginFolder != null && !Files.exists(pluginFolder)) {
            try {
                Files.createDirectories(pluginFolder)
            } catch (e: IOException) {
                (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                    .log("Failed to create plugin data directory")
            }
        }

        dataFile = pluginFolder?.resolve("interactionHistory.json")?.toFile()
            ?: File("interactionHistory.json")

        try {
            loadInteractionHistory()
        } catch (e: IOException) {
            (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                .log("Failed to load NPC interaction history, starting with empty history")
        }
    }

    fun recordInteraction(playerId: UUID?, npcId: UUID?) {
        if (playerId == null || npcId == null) return
        playerInteractions.computeIfAbsent(playerId) { ConcurrentHashMap.newKeySet<UUID>() }.add(npcId)
        saveInteractionHistoryAsync()
    }

    fun hasTalkedToNPC(playerId: UUID?, npcId: UUID?): Boolean {
        if (playerId == null || npcId == null) return false
        return playerInteractions[playerId]?.contains(npcId) ?: false
    }

    fun getPlayerInteractions(playerId: UUID?): Set<UUID> {
        if (playerId == null) return emptySet()
        val interactions = playerInteractions[playerId]
        return if (interactions != null) HashSet(interactions) else emptySet()
    }

    fun clearPlayerInteractions(playerId: UUID?) {
        if (playerId == null) return
        playerInteractions.remove(playerId)
        saveInteractionHistoryAsync()
    }

    fun clearAllInteractions() {
        playerInteractions.clear()
        saveInteractionHistoryAsync()
    }

    @Throws(IOException::class)
    private fun loadInteractionHistory() {
        if (!dataFile.exists()) {
            saveInteractionHistory()
            return
        }
        if (dataFile.length() == 0L) {
            saveInteractionHistory()
            return
        }

        try {
            FileReader(dataFile).use { reader ->
                val parsed = JsonParser.parseReader(reader)
                if (parsed != null && parsed.isJsonObject) {
                    val root = parsed.asJsonObject
                    if (!root.has("interactions") || !root.get("interactions").isJsonObject) {
                        plugin.logger.at(Level.WARNING)
                            .log("Invalid interaction history file format, recreating file: ${dataFile.absolutePath}")
                        saveInteractionHistory()
                        return
                    }

                    val interactionsObj = root.getAsJsonObject("interactions")
                    for (playerIdStr in interactionsObj.keySet()) {
                        try {
                            val playerId = UUID.fromString(playerIdStr)
                            val playerElement = interactionsObj.get(playerIdStr)
                            if (playerElement != null && playerElement.isJsonArray) {
                                val npcIdsArray = playerElement.asJsonArray
                                val npcIds: MutableSet<UUID> = ConcurrentHashMap.newKeySet()
                                for (npcIdElement in npcIdsArray) {
                                    if (npcIdElement != null && npcIdElement.isJsonPrimitive) {
                                        try {
                                            npcIds.add(UUID.fromString(npcIdElement.asString))
                                        } catch (_: IllegalArgumentException) {
                                        }
                                    }
                                }
                                if (npcIds.isNotEmpty()) {
                                    playerInteractions[playerId] = npcIds
                                }
                            }
                        } catch (_: IllegalArgumentException) {
                        }
                    }
                    return
                }

                plugin.logger.at(Level.WARNING)
                    .log("Invalid interaction history file format, recreating file: ${dataFile.absolutePath}")
                saveInteractionHistory()
            }
        } catch (e: JsonSyntaxException) {
            (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                .log("Failed to parse interaction history file, recreating file: ${dataFile.absolutePath}")
            saveInteractionHistory()
        }
    }

    @Throws(IOException::class)
    private fun saveInteractionHistory() {
        val parentDir = dataFile.parentFile
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs()
        }

        val root = JsonObject()
        val interactionsObj = JsonObject()

        for (playerId in playerInteractions.keys) {
            val npcIds = playerInteractions[playerId]
            if (npcIds == null || npcIds.isEmpty()) continue
            val npcIdsArray = JsonArray()
            for (npcId in npcIds) {
                npcIdsArray.add(npcId.toString())
            }
            interactionsObj.add(playerId.toString(), npcIdsArray)
        }

        root.add("interactions", interactionsObj)

        FileWriter(dataFile).use { writer ->
            gson.toJson(root, writer)
        }
    }

    private fun saveInteractionHistoryAsync() {
        CompletableFuture.runAsync {
            try {
                saveInteractionHistory()
            } catch (e: IOException) {
                (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                    .log("Failed to save NPC interaction history")
            }
        }
    }
}
