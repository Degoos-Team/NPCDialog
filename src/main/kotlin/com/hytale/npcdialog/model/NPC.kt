package com.hytale.npcdialog.model

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import java.util.UUID

class NPC {
    var npcId: UUID? = null
    var entityId: UUID? = null
    var name: String? = null
    var displayTitle: String? = null
    var firstPageId: UUID? = null
    var pages: MutableList<DialogPage> = ArrayList()
    var isPreventCloseUntilLastPage: Boolean = false
    var isFrozen: Boolean = false
    var isNonHostile: Boolean = false
    var isInvulnerable: Boolean = true
    var isEnableIdleAnimation: Boolean = false
    var detectedIdleAnimation: String? = null
    var selectedIdleAnimation: String? = null
    var interactionHint: String? = null
    var isShowNameplate: Boolean = false
    var nameplateText: String? = null
    var npcPrerequisiteFailureMessage: String? = null
    var requirementsNotMetTitle: String? = null
    var requirementPage: DialogPage? = null
    var finishedPage: DialogPage? = null

    constructor()

    constructor(npcId: UUID, entityId: UUID, name: String, displayTitle: String) {
        this.npcId = npcId
        this.entityId = entityId
        this.name = name
        this.displayTitle = displayTitle
    }

    fun getFirstPage(): DialogPage? {
        return if (firstPageId == null && pages.isNotEmpty()) {
            pages[0]
        } else {
            pages.stream().filter { it.pageId == firstPageId }.findFirst().orElse(null)
        }
    }

    fun getPage(pageId: UUID): DialogPage? {
        return pages.stream().filter { it.pageId == pageId }.findFirst().orElse(null)
    }

    fun addPage(page: DialogPage) {
        pages.add(page)
        if (firstPageId == null) {
            firstPageId = page.pageId
        }
    }

    fun removePage(pageId: UUID) {
        pages.removeIf { it.pageId == pageId }
        if (firstPageId != null && firstPageId == pageId && pages.isNotEmpty()) {
            firstPageId = pages[0].pageId
        } else if (pages.isEmpty()) {
            firstPageId = null
        }
    }

    fun getOrCreateRequirementPage(): DialogPage {
        if (requirementPage == null) {
            requirementPage = DialogPage(UUID(0L, 0L), "Requirements Not Met", "")
        }
        return requirementPage!!
    }

    fun getOrCreateFinishedPage(): DialogPage {
        if (finishedPage == null) {
            var title = requirementsNotMetTitle
            if (title == null || title.trim().isEmpty()) {
                title = if (requirementPage != null && requirementPage!!.title != null && !requirementPage!!.title!!.trim().isEmpty()) {
                    requirementPage!!.title
                } else {
                    "Interaction Finished"
                }
            }

            var content = npcPrerequisiteFailureMessage
            if (content == null || content.trim().isEmpty()) {
                content = if (requirementPage != null && requirementPage!!.content != null && !requirementPage!!.content!!.trim().isEmpty()) {
                    requirementPage!!.content
                } else {
                    "You have already completed this interaction."
                }
            }

            var closeButtonText: String? = null
            if (requirementPage != null) {
                closeButtonText = requirementPage!!.closeButtonText
            }

            finishedPage = DialogPage(UUID(0L, 1L), title!!, content!!)
            if (closeButtonText != null && !closeButtonText.trim().isEmpty()) {
                finishedPage!!.closeButtonText = closeButtonText
            }
        }
        return finishedPage!!
    }

    companion object {
        @JvmStatic
        fun fromJson(json: JsonObject): NPC {
            val npc = NPC()
            if (json.has("npcId")) npc.npcId = UUID.fromString(json.get("npcId").asString)
            if (json.has("entityId")) npc.entityId = UUID.fromString(json.get("entityId").asString)
            if (json.has("name")) npc.name = json.get("name").asString
            if (json.has("displayTitle")) npc.displayTitle = json.get("displayTitle").asString
            if (json.has("firstPageId")) npc.firstPageId = UUID.fromString(json.get("firstPageId").asString)
            if (json.has("preventCloseUntilLastPage")) npc.isPreventCloseUntilLastPage = json.get("preventCloseUntilLastPage").asBoolean
            if (json.has("frozen")) npc.isFrozen = json.get("frozen").asBoolean
            if (json.has("nonHostile")) npc.isNonHostile = json.get("nonHostile").asBoolean
            if (json.has("invulnerable")) npc.isInvulnerable = json.get("invulnerable").asBoolean
            if (json.has("enableIdleAnimation")) npc.isEnableIdleAnimation = json.get("enableIdleAnimation").asBoolean
            if (json.has("detectedIdleAnimation")) npc.detectedIdleAnimation = json.get("detectedIdleAnimation").asString
            if (json.has("selectedIdleAnimation")) npc.selectedIdleAnimation = json.get("selectedIdleAnimation").asString
            if (json.has("interactionHint")) npc.interactionHint = json.get("interactionHint").asString
            if (json.has("showNameplate")) npc.isShowNameplate = json.get("showNameplate").asBoolean
            if (json.has("nameplateText")) npc.nameplateText = json.get("nameplateText").asString
            if (json.has("npcPrerequisiteFailureMessage")) npc.npcPrerequisiteFailureMessage = json.get("npcPrerequisiteFailureMessage").asString
            if (json.has("requirementsNotMetTitle")) npc.requirementsNotMetTitle = json.get("requirementsNotMetTitle").asString
            if (json.has("requirementPage") && json.get("requirementPage").isJsonObject)
                npc.requirementPage = DialogPage.fromJson(json.getAsJsonObject("requirementPage"))
            if (json.has("finishedPage") && json.get("finishedPage").isJsonObject)
                npc.finishedPage = DialogPage.fromJson(json.getAsJsonObject("finishedPage"))
            if (json.has("pages") && json.get("pages").isJsonArray) {
                for (el in json.getAsJsonArray("pages"))
                    npc.pages.add(DialogPage.fromJson(el.asJsonObject))
            }
            return npc
        }
    }

    fun toJsonObject(): JsonObject {
        val json = JsonObject()
        npcId?.let { json.addProperty("npcId", it.toString()) }
        entityId?.let { json.addProperty("entityId", it.toString()) }
        json.addProperty("name", name)
        json.addProperty("displayTitle", displayTitle)
        firstPageId?.let { json.addProperty("firstPageId", it.toString()) }
        json.addProperty("preventCloseUntilLastPage", isPreventCloseUntilLastPage)
        json.addProperty("frozen", isFrozen)
        json.addProperty("nonHostile", isNonHostile)
        json.addProperty("invulnerable", isInvulnerable)
        json.addProperty("enableIdleAnimation", isEnableIdleAnimation)
        detectedIdleAnimation?.let { json.addProperty("detectedIdleAnimation", it) }
        selectedIdleAnimation?.let { json.addProperty("selectedIdleAnimation", it) }
        interactionHint?.let { json.addProperty("interactionHint", it) }
        json.addProperty("showNameplate", isShowNameplate)
        nameplateText?.let { json.addProperty("nameplateText", it) }
        npcPrerequisiteFailureMessage?.let { json.addProperty("npcPrerequisiteFailureMessage", it) }
        requirementsNotMetTitle?.let { json.addProperty("requirementsNotMetTitle", it) }
        requirementPage?.let { json.add("requirementPage", it.toJsonObject()) }
        finishedPage?.let { json.add("finishedPage", it.toJsonObject()) }
        val pagesArray = JsonArray()
        for (page in pages) pagesArray.add(page.toJsonObject())
        json.add("pages", pagesArray)
        return json
    }
}
