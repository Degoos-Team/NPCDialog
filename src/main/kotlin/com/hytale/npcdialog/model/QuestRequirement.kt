package com.hytale.npcdialog.model

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import java.util.UUID

class QuestRequirement {
    var itemRequirements: MutableList<ItemRequirement> = ArrayList()
    var customRequirements: MutableList<CustomRequirement> = ArrayList()
    var requiredNPCPrerequisiteIds: MutableList<UUID> = ArrayList()

    constructor()

    constructor(requiredItemId: String?, requiredItemQuantity: Int) {
        if (requiredItemId != null && !requiredItemId.trim().isEmpty() && requiredItemQuantity > 0) {
            itemRequirements.add(ItemRequirement(requiredItemId, requiredItemQuantity, true))
        }
    }

    fun addItemRequirement(requirement: ItemRequirement?) {
        if (requirement != null && requirement.isValid()) {
            itemRequirements.add(requirement)
        }
    }

    fun removeItemRequirement(index: Int) {
        if (index >= 0 && index < itemRequirements.size) {
            itemRequirements.removeAt(index)
        }
    }

    @Deprecated("Use itemRequirements list directly")
    fun getRequiredItemId(): String? =
        if (itemRequirements.isNotEmpty()) itemRequirements[0].itemId else null

    @Deprecated("Use itemRequirements list directly")
    fun setRequiredItemId(requiredItemId: String?) {
        if (itemRequirements.isEmpty() && requiredItemId != null && !requiredItemId.trim().isEmpty()) {
            itemRequirements.add(ItemRequirement(requiredItemId, 1, true))
        } else if (itemRequirements.isNotEmpty()) {
            itemRequirements[0].itemId = requiredItemId
        }
    }

    @Deprecated("Use itemRequirements list directly")
    fun getRequiredItemQuantity(): Int =
        if (itemRequirements.isNotEmpty()) itemRequirements[0].quantity else 0

    @Deprecated("Use itemRequirements list directly")
    fun setRequiredItemQuantity(requiredItemQuantity: Int) {
        if (itemRequirements.isEmpty() && requiredItemQuantity > 0) {
            itemRequirements.add(ItemRequirement("", requiredItemQuantity, true))
        } else if (itemRequirements.isNotEmpty()) {
            itemRequirements[0].quantity = requiredItemQuantity
        }
    }

    @Deprecated("Use itemRequirements list directly")
    fun isConsumeItems(): Boolean =
        if (itemRequirements.isNotEmpty()) itemRequirements[0].isConsume else true

    @Deprecated("Use itemRequirements list directly")
    fun setConsumeItems(consumeItems: Boolean) {
        if (itemRequirements.isEmpty() && consumeItems) {
            itemRequirements.add(ItemRequirement("", 1, true))
        } else if (itemRequirements.isNotEmpty()) {
            itemRequirements[0].isConsume = consumeItems
        }
    }

    fun addCustomRequirement(requirement: CustomRequirement?) {
        if (requirement != null && requirement.isValid()) {
            customRequirements.add(requirement)
        }
    }

    fun removeCustomRequirement(index: Int) {
        if (index >= 0 && index < customRequirements.size) {
            customRequirements.removeAt(index)
        }
    }

    @Deprecated("Use customRequirements list directly")
    fun getCustomRequirementIds(): MutableList<String> {
        val ids: MutableList<String> = ArrayList()
        for (req in customRequirements) {
            if (req.isValid()) {
                ids.add(req.requirementId!!)
            }
        }
        return ids
    }

    @Deprecated("Use customRequirements list directly")
    fun addCustomRequirementId(requirementId: String?) {
        if (requirementId != null && !requirementId.trim().isEmpty()) {
            addCustomRequirement(CustomRequirement(requirementId, 0.0))
        }
    }

    @Deprecated("Use customRequirements list directly")
    fun removeCustomRequirementId(requirementId: String) {
        customRequirements.removeIf { req -> req.requirementId == requirementId }
    }

    fun addNPCPrerequisiteId(npcId: UUID?) {
        if (npcId != null && !requiredNPCPrerequisiteIds.contains(npcId)) {
            requiredNPCPrerequisiteIds.add(npcId)
        }
    }

    fun removeNPCPrerequisiteId(index: Int) {
        if (index >= 0 && index < requiredNPCPrerequisiteIds.size) {
            requiredNPCPrerequisiteIds.removeAt(index)
        }
    }

    @Deprecated("Use requiredNPCPrerequisiteIds list directly")
    fun getRequiredNPCPrerequisiteId(): UUID? =
        if (requiredNPCPrerequisiteIds.isNotEmpty()) requiredNPCPrerequisiteIds[0] else null

    @Deprecated("Use requiredNPCPrerequisiteIds list directly")
    fun setRequiredNPCPrerequisiteId(requiredNPCPrerequisiteId: UUID?) {
        requiredNPCPrerequisiteIds.clear()
        if (requiredNPCPrerequisiteId != null) {
            requiredNPCPrerequisiteIds.add(requiredNPCPrerequisiteId)
        }
    }

    fun hasItemRequirements(): Boolean =
        itemRequirements.isNotEmpty() && itemRequirements.any { it.isValid() }

    fun hasCustomRequirements(): Boolean =
        customRequirements.isNotEmpty() && customRequirements.any { it.isValid() }

    fun hasNPCPrerequisite(): Boolean =
        requiredNPCPrerequisiteIds.isNotEmpty()

    fun hasAnyRequirements(): Boolean =
        hasItemRequirements() || hasCustomRequirements() || hasNPCPrerequisite()

    @Deprecated("Use hasItemRequirements() instead")
    fun hasItemRequirement(): Boolean = hasItemRequirements()

    companion object {
        @JvmStatic
        fun fromJson(json: JsonObject): QuestRequirement {
            val req = QuestRequirement()
            if (json.has("itemRequirements") && json.get("itemRequirements").isJsonArray) {
                req.itemRequirements.clear()
                for (el in json.getAsJsonArray("itemRequirements"))
                    req.itemRequirements.add(ItemRequirement.fromJson(el.asJsonObject))
            }
            if (json.has("customRequirements") && json.get("customRequirements").isJsonArray) {
                req.customRequirements.clear()
                for (el in json.getAsJsonArray("customRequirements"))
                    req.customRequirements.add(CustomRequirement.fromJson(el.asJsonObject))
            }
            if (json.has("requiredNPCPrerequisiteIds") && json.get("requiredNPCPrerequisiteIds").isJsonArray) {
                req.requiredNPCPrerequisiteIds.clear()
                for (el in json.getAsJsonArray("requiredNPCPrerequisiteIds"))
                    req.requiredNPCPrerequisiteIds.add(UUID.fromString(el.asString))
            }
            return req
        }
    }

    fun toJsonObject(): JsonObject {
        val json = JsonObject()
        val itemArray = JsonArray()
        for (item in itemRequirements) itemArray.add(item.toJsonObject())
        json.add("itemRequirements", itemArray)
        val customArray = JsonArray()
        for (custom in customRequirements) customArray.add(custom.toJsonObject())
        json.add("customRequirements", customArray)
        val prereqArray = JsonArray()
        for (id in requiredNPCPrerequisiteIds) prereqArray.add(id.toString())
        json.add("requiredNPCPrerequisiteIds", prereqArray)
        return json
    }

    class ItemRequirement {
        var itemId: String? = null
        var quantity: Int = 0
        var isConsume: Boolean = true

        constructor()

        constructor(itemId: String, quantity: Int, isConsume: Boolean) {
            this.itemId = itemId
            this.quantity = quantity
            this.isConsume = isConsume
        }

        fun isValid(): Boolean =
            itemId != null && !itemId!!.trim().isEmpty() && quantity > 0

        companion object {
            @JvmStatic
            fun fromJson(json: JsonObject): ItemRequirement {
                val item = ItemRequirement()
                if (json.has("itemId")) item.itemId = json.get("itemId").asString
                if (json.has("quantity")) item.quantity = json.get("quantity").asInt
                if (json.has("consume")) item.isConsume = json.get("consume").asBoolean
                return item
            }
        }

        fun toJsonObject(): JsonObject {
            val json = JsonObject()
            json.addProperty("itemId", itemId)
            json.addProperty("quantity", quantity)
            json.addProperty("consume", isConsume)
            return json
        }
    }

    class CustomRequirement {
        var requirementId: String? = null
        var amount: Double = 0.0

        constructor()

        constructor(requirementId: String, amount: Double) {
            this.requirementId = requirementId
            this.amount = amount
        }

        fun isValid(): Boolean =
            requirementId != null && !requirementId!!.trim().isEmpty()

        companion object {
            @JvmStatic
            fun fromJson(json: JsonObject): CustomRequirement {
                val custom = CustomRequirement()
                if (json.has("requirementId")) custom.requirementId = json.get("requirementId").asString
                if (json.has("amount")) custom.amount = json.get("amount").asDouble
                return custom
            }
        }

        fun toJsonObject(): JsonObject {
            val json = JsonObject()
            json.addProperty("requirementId", requirementId)
            json.addProperty("amount", amount)
            return json
        }
    }
}
