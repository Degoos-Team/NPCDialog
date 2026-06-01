package com.hytale.npcdialog.config

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException

class CommandsConfig {
    var playerPermissionCommands: MutableMap<String, String> = mutableMapOf("warps" to "warp.list", "spawn" to "spawn.use")

    companion object {
        private val GSON: Gson = GsonBuilder().setPrettyPrinting().create()

        @JvmStatic
        @Throws(IOException::class)
        fun load(configFile: File): CommandsConfig {
            if (!configFile.exists()) {
                val config = CommandsConfig()
                config.save(configFile)
                return config
            }
            return FileReader(configFile).use { reader ->
                val json = JsonParser.parseReader(reader).asJsonObject
                val config = CommandsConfig()
                if (json.has("playerPermissionCommands") && json.get("playerPermissionCommands").isJsonObject) {
                    val permissionsObj = json.getAsJsonObject("playerPermissionCommands")
                    config.playerPermissionCommands = mutableMapOf()
                    for (entry in permissionsObj.entrySet()) {
                        if (entry.value.isJsonPrimitive && entry.value.asJsonPrimitive.isString) {
                            config.playerPermissionCommands[entry.key] = entry.value.asString
                        }
                    }
                }
                config.save(configFile)
                config
            }
        }
    }

    @Throws(IOException::class)
    fun save(configFile: File) {
        val parentDir = configFile.parentFile
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs()
        }
        FileWriter(configFile).use { writer ->
            GSON.toJson(this, writer)
        }
    }

    fun getPermissionForCommand(command: String?): String? {
        if (command == null || command.trim().isEmpty()) return null
        val commandLower = command.trim().lowercase()
        if (playerPermissionCommands.containsKey(commandLower)) {
            val permission = playerPermissionCommands[commandLower]!!
            return permission.replace("{command}", commandLower)
        }
        for (entry in playerPermissionCommands.entries) {
            if (commandLower.startsWith(entry.key + " ")) {
                return entry.value.replace("{command}", entry.key)
            }
        }
        return null
    }

    fun requiresPlayerPermission(command: String?): Boolean {
        return getPermissionForCommand(command) != null
    }
}
