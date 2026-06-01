package com.hytale.npcdialog.config

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException

class ConsoleCommandsConfig {
    var consoleCommands: MutableList<String> = mutableListOf("give", "tp", "teleport", "kill", "gamemode", "weather", "time")

    companion object {
        private val GSON: Gson = GsonBuilder().setPrettyPrinting().create()

        @JvmStatic
        @Throws(IOException::class)
        fun load(configFile: File): ConsoleCommandsConfig {
            if (!configFile.exists()) {
                val config = ConsoleCommandsConfig()
                config.save(configFile)
                return config
            }
            return FileReader(configFile).use { reader ->
                val json = JsonParser.parseReader(reader).asJsonObject
                val config = ConsoleCommandsConfig()
                if (json.has("consoleCommands") && json.get("consoleCommands").isJsonArray) {
                    config.consoleCommands = mutableListOf()
                    for (el in json.getAsJsonArray("consoleCommands")) {
                        if (el.isJsonPrimitive && el.asJsonPrimitive.isString) {
                            config.consoleCommands.add(el.asString)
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

    fun shouldExecuteAsConsole(command: String?): Boolean {
        if (command == null || command.trim().isEmpty()) return false
        val commandLower = command.trim().lowercase()
        for (consoleCommand in consoleCommands) {
            if (consoleCommand.trim().isNotEmpty()) {
                val cc = consoleCommand.trim().lowercase()
                if (commandLower.startsWith("$cc ") || commandLower == cc) {
                    return true
                }
            }
        }
        return false
    }
}
