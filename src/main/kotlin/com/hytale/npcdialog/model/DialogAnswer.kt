package com.hytale.npcdialog.model

import com.google.gson.JsonObject
import java.util.UUID

class DialogAnswer {
    var answerId: UUID? = null
    var text: String? = null
    var nextPageId: UUID? = null
    var command: String? = null

    constructor()

    constructor(answerId: UUID, text: String, nextPageId: UUID) {
        this.answerId = answerId
        this.text = text
        this.nextPageId = nextPageId
    }

    companion object {
        @JvmStatic
        fun fromJson(json: JsonObject): DialogAnswer {
            val answer = DialogAnswer()
            if (json.has("answerId")) answer.answerId = UUID.fromString(json.get("answerId").asString)
            if (json.has("text")) answer.text = json.get("text").asString
            if (json.has("nextPageId")) answer.nextPageId = UUID.fromString(json.get("nextPageId").asString)
            if (json.has("command")) answer.command = json.get("command").asString
            return answer
        }
    }

    fun toJsonObject(): JsonObject {
        val json = JsonObject()
        answerId?.let { json.addProperty("answerId", it.toString()) }
        json.addProperty("text", text)
        nextPageId?.let { json.addProperty("nextPageId", it.toString()) }
        command?.let { json.addProperty("command", it) }
        return json
    }
}
