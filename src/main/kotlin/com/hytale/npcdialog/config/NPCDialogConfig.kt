package com.hytale.npcdialog.config

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException

class NPCDialogConfig {
    var enableEntityInteraction: Boolean = true
    var maxDialogPages: Int = 20
    var maxAnswersPerPage: Int = 6
    var maxDialogTextLength: Int = 500

    companion object {
        private val GSON: Gson = GsonBuilder().setPrettyPrinting().create()

        @JvmStatic
        @Throws(IOException::class)
        fun load(configFile: File): NPCDialogConfig {
            if (!configFile.exists()) {
                val config = NPCDialogConfig()
                config.save(configFile)
                return config
            }
            return FileReader(configFile).use { reader ->
                val json = JsonParser.parseReader(reader).asJsonObject
                val config = NPCDialogConfig()
                if (json.has("enableEntityInteraction")) config.enableEntityInteraction = json.get("enableEntityInteraction").asBoolean
                if (json.has("maxDialogPages")) config.maxDialogPages = json.get("maxDialogPages").asInt
                if (json.has("maxAnswersPerPage")) config.maxAnswersPerPage = json.get("maxAnswersPerPage").asInt
                if (json.has("maxDialogTextLength")) config.maxDialogTextLength = json.get("maxDialogTextLength").asInt
                config.save(configFile)
                config
            }
        }
    }

    @Throws(IOException::class)
    fun save(configFile: File) {
        FileWriter(configFile).use { writer ->
            GSON.toJson(this, writer)
        }
    }
}
