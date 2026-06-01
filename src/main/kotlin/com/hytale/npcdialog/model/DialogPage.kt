package com.hytale.npcdialog.model

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import java.util.UUID

class DialogPage {
    var pageId: UUID? = null
    var title: String? = null
    var content: String? = null
    var answers: MutableList<DialogAnswer> = ArrayList()
    var nextButtonText: String? = null
    var nextButtonCommand: String? = null
    var previousButtonText: String? = null
    var closeButtonText: String? = null
    var closeButtonCommand: String? = null
    var isEnablePreviousButton: Boolean = true
    var customButton1Text: String? = null
    var customButton1Command: String? = null
    var isEnableCustomButton1: Boolean = false
    var customButton2Text: String? = null
    var customButton2Command: String? = null
    var isEnableCustomButton2: Boolean = false
    var nextButtonRequirement: QuestRequirement? = null
    var nextButtonReward: QuestReward? = null
    var previousButtonRequirement: QuestRequirement? = null
    var previousButtonReward: QuestReward? = null
    var closeButtonRequirement: QuestRequirement? = null
    var closeButtonReward: QuestReward? = null
    var customButton1Requirement: QuestRequirement? = null
    var customButton1Reward: QuestReward? = null
    var customButton2Requirement: QuestRequirement? = null
    var customButton2Reward: QuestReward? = null
    var isNextButtonLast: Boolean = false
    var isPreviousButtonLast: Boolean = false
    var isCloseButtonLast: Boolean = false
    var isCustomButton1Last: Boolean = false
    var isCustomButton2Last: Boolean = false

    constructor()

    constructor(pageId: UUID, title: String, content: String) {
        this.pageId = pageId
        this.title = title
        this.content = content
    }

    fun addAnswer(answer: DialogAnswer) {
        answers.add(answer)
    }

    fun removeAnswer(answerId: UUID) {
        answers.removeIf { it.answerId == answerId }
    }

    fun hasNextButtonRequirement(): Boolean =
        nextButtonRequirement != null && nextButtonRequirement!!.hasAnyRequirements()

    fun hasNextButtonReward(): Boolean =
        nextButtonReward != null && nextButtonReward!!.hasAnyRewards()

    fun hasPreviousButtonRequirement(): Boolean =
        previousButtonRequirement != null && previousButtonRequirement!!.hasAnyRequirements()

    fun hasPreviousButtonReward(): Boolean =
        previousButtonReward != null && previousButtonReward!!.hasAnyRewards()

    fun hasCloseButtonRequirement(): Boolean =
        closeButtonRequirement != null && closeButtonRequirement!!.hasAnyRequirements()

    fun hasCloseButtonReward(): Boolean =
        closeButtonReward != null && closeButtonReward!!.hasAnyRewards()

    fun getButtonRequirement(buttonName: String?): QuestRequirement? {
        if (buttonName == null) return null
        return when (buttonName.lowercase()) {
            "next" -> nextButtonRequirement
            "previous" -> previousButtonRequirement
            "close" -> closeButtonRequirement
            "custombutton1" -> customButton1Requirement
            "custombutton2" -> customButton2Requirement
            else -> null
        }
    }

    fun getButtonReward(buttonName: String?): QuestReward? {
        if (buttonName == null) return null
        return when (buttonName.lowercase()) {
            "next" -> nextButtonReward
            "previous" -> previousButtonReward
            "close" -> closeButtonReward
            "custombutton1" -> customButton1Reward
            "custombutton2" -> customButton2Reward
            else -> null
        }
    }

    fun setButtonRequirement(buttonName: String?, requirement: QuestRequirement?) {
        if (buttonName == null) return
        when (buttonName.lowercase()) {
            "next" -> nextButtonRequirement = requirement
            "previous" -> previousButtonRequirement = requirement
            "close" -> closeButtonRequirement = requirement
            "custombutton1" -> customButton1Requirement = requirement
            "custombutton2" -> customButton2Requirement = requirement
        }
    }

    fun setButtonReward(buttonName: String?, reward: QuestReward?) {
        if (buttonName == null) return
        when (buttonName.lowercase()) {
            "next" -> nextButtonReward = reward
            "previous" -> previousButtonReward = reward
            "close" -> closeButtonReward = reward
            "custombutton1" -> customButton1Reward = reward
            "custombutton2" -> customButton2Reward = reward
        }
    }

    fun isButtonLast(buttonName: String?): Boolean {
        if (buttonName == null) return false
        return when (buttonName.lowercase()) {
            "next" -> isNextButtonLast
            "previous" -> isPreviousButtonLast
            "close" -> isCloseButtonLast
            "custombutton1" -> isCustomButton1Last
            "custombutton2" -> isCustomButton2Last
            else -> false
        }
    }

    fun setButtonLast(buttonName: String?, isLast: Boolean) {
        if (buttonName == null) return
        when (buttonName.lowercase()) {
            "next" -> isNextButtonLast = isLast
            "previous" -> isPreviousButtonLast = isLast
            "close" -> isCloseButtonLast = isLast
            "custombutton1" -> isCustomButton1Last = isLast
            "custombutton2" -> isCustomButton2Last = isLast
        }
    }

    companion object {
        @JvmStatic
        fun fromJson(json: JsonObject): DialogPage {
            val page = DialogPage()
            if (json.has("pageId")) page.pageId = UUID.fromString(json.get("pageId").asString)
            if (json.has("title")) page.title = json.get("title").asString
            if (json.has("content")) page.content = json.get("content").asString
            if (json.has("nextButtonText")) page.nextButtonText = json.get("nextButtonText").asString
            if (json.has("nextButtonCommand")) page.nextButtonCommand = json.get("nextButtonCommand").asString
            if (json.has("previousButtonText")) page.previousButtonText = json.get("previousButtonText").asString
            if (json.has("closeButtonText")) page.closeButtonText = json.get("closeButtonText").asString
            if (json.has("closeButtonCommand")) page.closeButtonCommand = json.get("closeButtonCommand").asString
            if (json.has("enablePreviousButton")) page.isEnablePreviousButton = json.get("enablePreviousButton").asBoolean
            if (json.has("customButton1Text")) page.customButton1Text = json.get("customButton1Text").asString
            if (json.has("customButton1Command")) page.customButton1Command = json.get("customButton1Command").asString
            if (json.has("enableCustomButton1")) page.isEnableCustomButton1 = json.get("enableCustomButton1").asBoolean
            if (json.has("customButton2Text")) page.customButton2Text = json.get("customButton2Text").asString
            if (json.has("customButton2Command")) page.customButton2Command = json.get("customButton2Command").asString
            if (json.has("enableCustomButton2")) page.isEnableCustomButton2 = json.get("enableCustomButton2").asBoolean
            if (json.has("nextButtonRequirement") && json.get("nextButtonRequirement").isJsonObject)
                page.nextButtonRequirement = QuestRequirement.fromJson(json.getAsJsonObject("nextButtonRequirement"))
            if (json.has("nextButtonReward") && json.get("nextButtonReward").isJsonObject)
                page.nextButtonReward = QuestReward.fromJson(json.getAsJsonObject("nextButtonReward"))
            if (json.has("previousButtonRequirement") && json.get("previousButtonRequirement").isJsonObject)
                page.previousButtonRequirement = QuestRequirement.fromJson(json.getAsJsonObject("previousButtonRequirement"))
            if (json.has("previousButtonReward") && json.get("previousButtonReward").isJsonObject)
                page.previousButtonReward = QuestReward.fromJson(json.getAsJsonObject("previousButtonReward"))
            if (json.has("closeButtonRequirement") && json.get("closeButtonRequirement").isJsonObject)
                page.closeButtonRequirement = QuestRequirement.fromJson(json.getAsJsonObject("closeButtonRequirement"))
            if (json.has("closeButtonReward") && json.get("closeButtonReward").isJsonObject)
                page.closeButtonReward = QuestReward.fromJson(json.getAsJsonObject("closeButtonReward"))
            if (json.has("customButton1Requirement") && json.get("customButton1Requirement").isJsonObject)
                page.customButton1Requirement = QuestRequirement.fromJson(json.getAsJsonObject("customButton1Requirement"))
            if (json.has("customButton1Reward") && json.get("customButton1Reward").isJsonObject)
                page.customButton1Reward = QuestReward.fromJson(json.getAsJsonObject("customButton1Reward"))
            if (json.has("customButton2Requirement") && json.get("customButton2Requirement").isJsonObject)
                page.customButton2Requirement = QuestRequirement.fromJson(json.getAsJsonObject("customButton2Requirement"))
            if (json.has("customButton2Reward") && json.get("customButton2Reward").isJsonObject)
                page.customButton2Reward = QuestReward.fromJson(json.getAsJsonObject("customButton2Reward"))
            if (json.has("isNextButtonLast")) page.isNextButtonLast = json.get("isNextButtonLast").asBoolean
            if (json.has("isPreviousButtonLast")) page.isPreviousButtonLast = json.get("isPreviousButtonLast").asBoolean
            if (json.has("isCloseButtonLast")) page.isCloseButtonLast = json.get("isCloseButtonLast").asBoolean
            if (json.has("isCustomButton1Last")) page.isCustomButton1Last = json.get("isCustomButton1Last").asBoolean
            if (json.has("isCustomButton2Last")) page.isCustomButton2Last = json.get("isCustomButton2Last").asBoolean
            if (json.has("answers") && json.get("answers").isJsonArray) {
                for (el in json.getAsJsonArray("answers"))
                    page.answers.add(DialogAnswer.fromJson(el.asJsonObject))
            }
            return page
        }
    }

    fun toJsonObject(): JsonObject {
        val json = JsonObject()
        pageId?.let { json.addProperty("pageId", it.toString()) }
        json.addProperty("title", title)
        json.addProperty("content", content)
        nextButtonText?.let { json.addProperty("nextButtonText", it) }
        nextButtonCommand?.let { json.addProperty("nextButtonCommand", it) }
        previousButtonText?.let { json.addProperty("previousButtonText", it) }
        closeButtonText?.let { json.addProperty("closeButtonText", it) }
        closeButtonCommand?.let { json.addProperty("closeButtonCommand", it) }
        json.addProperty("enablePreviousButton", isEnablePreviousButton)
        customButton1Text?.let { json.addProperty("customButton1Text", it) }
        customButton1Command?.let { json.addProperty("customButton1Command", it) }
        json.addProperty("enableCustomButton1", isEnableCustomButton1)
        customButton2Text?.let { json.addProperty("customButton2Text", it) }
        customButton2Command?.let { json.addProperty("customButton2Command", it) }
        json.addProperty("enableCustomButton2", isEnableCustomButton2)
        nextButtonRequirement?.let { json.add("nextButtonRequirement", it.toJsonObject()) }
        nextButtonReward?.let { json.add("nextButtonReward", it.toJsonObject()) }
        previousButtonRequirement?.let { json.add("previousButtonRequirement", it.toJsonObject()) }
        previousButtonReward?.let { json.add("previousButtonReward", it.toJsonObject()) }
        closeButtonRequirement?.let { json.add("closeButtonRequirement", it.toJsonObject()) }
        closeButtonReward?.let { json.add("closeButtonReward", it.toJsonObject()) }
        customButton1Requirement?.let { json.add("customButton1Requirement", it.toJsonObject()) }
        customButton1Reward?.let { json.add("customButton1Reward", it.toJsonObject()) }
        customButton2Requirement?.let { json.add("customButton2Requirement", it.toJsonObject()) }
        customButton2Reward?.let { json.add("customButton2Reward", it.toJsonObject()) }
        json.addProperty("isNextButtonLast", isNextButtonLast)
        json.addProperty("isPreviousButtonLast", isPreviousButtonLast)
        json.addProperty("isCloseButtonLast", isCloseButtonLast)
        json.addProperty("isCustomButton1Last", isCustomButton1Last)
        json.addProperty("isCustomButton2Last", isCustomButton2Last)
        val answersArray = JsonArray()
        for (answer in answers) answersArray.add(answer.toJsonObject())
        json.add("answers", answersArray)
        return json
    }
}
