package com.hytale.npcdialog.model

import com.google.gson.JsonArray
import com.google.gson.JsonObject

class QuestReward {
    var itemRewards: MutableList<ItemReward> = ArrayList()
    var customRewards: MutableList<CustomReward> = ArrayList()
    var consoleCommands: MutableList<String> = ArrayList()

    fun addItemReward(reward: ItemReward?) {
        if (reward != null && reward.isValid()) {
            itemRewards.add(reward)
        }
    }

    fun removeItemReward(index: Int) {
        if (index >= 0 && index < itemRewards.size) {
            itemRewards.removeAt(index)
        }
    }

    fun addCustomReward(reward: CustomReward?) {
        if (reward != null && reward.isValid()) {
            customRewards.add(reward)
        }
    }

    fun removeCustomReward(index: Int) {
        if (index >= 0 && index < customRewards.size) {
            customRewards.removeAt(index)
        }
    }

    fun hasItemRewards(): Boolean =
        itemRewards.isNotEmpty() && itemRewards.any { it.isValid() }

    fun hasCustomRewards(): Boolean =
        customRewards.isNotEmpty() && customRewards.any { it.isValid() }

    fun addConsoleCommand(command: String?) {
        if (command != null && !command.trim().isEmpty() && !consoleCommands.contains(command)) {
            consoleCommands.add(command.trim())
        }
    }

    fun removeConsoleCommand(index: Int) {
        if (index >= 0 && index < consoleCommands.size) {
            consoleCommands.removeAt(index)
        }
    }

    fun hasConsoleCommands(): Boolean = consoleCommands.isNotEmpty()

    fun hasAnyRewards(): Boolean =
        hasItemRewards() || hasCustomRewards() || hasConsoleCommands()

    companion object {
        @JvmStatic
        fun fromJson(json: JsonObject): QuestReward {
            val reward = QuestReward()
            if (json.has("itemRewards") && json.get("itemRewards").isJsonArray) {
                reward.itemRewards.clear()
                for (el in json.getAsJsonArray("itemRewards"))
                    reward.itemRewards.add(ItemReward.fromJson(el.asJsonObject))
            }
            if (json.has("customRewards") && json.get("customRewards").isJsonArray) {
                reward.customRewards.clear()
                for (el in json.getAsJsonArray("customRewards"))
                    reward.customRewards.add(CustomReward.fromJson(el.asJsonObject))
            }
            if (json.has("consoleCommands") && json.get("consoleCommands").isJsonArray) {
                reward.consoleCommands.clear()
                for (el in json.getAsJsonArray("consoleCommands"))
                    reward.consoleCommands.add(el.asString)
            }
            return reward
        }
    }

    fun toJsonObject(): JsonObject {
        val json = JsonObject()
        val itemArray = JsonArray()
        for (item in itemRewards) itemArray.add(item.toJsonObject())
        json.add("itemRewards", itemArray)
        val customArray = JsonArray()
        for (custom in customRewards) customArray.add(custom.toJsonObject())
        json.add("customRewards", customArray)
        val commandsArray = JsonArray()
        for (cmd in consoleCommands) commandsArray.add(cmd)
        json.add("consoleCommands", commandsArray)
        return json
    }

    class ItemReward {
        var itemId: String? = null
        var quantity: Int = 0

        constructor()

        constructor(itemId: String, quantity: Int) {
            this.itemId = itemId
            this.quantity = quantity
        }

        fun isValid(): Boolean =
            itemId != null && !itemId!!.trim().isEmpty() && quantity > 0

        companion object {
            @JvmStatic
            fun fromJson(json: JsonObject): ItemReward {
                val item = ItemReward()
                if (json.has("itemId")) item.itemId = json.get("itemId").asString
                if (json.has("quantity")) item.quantity = json.get("quantity").asInt
                return item
            }
        }

        fun toJsonObject(): JsonObject {
            val json = JsonObject()
            json.addProperty("itemId", itemId)
            json.addProperty("quantity", quantity)
            return json
        }
    }

    class CustomReward {
        var rewardId: String? = null
        var amount: Double = 0.0

        constructor()

        constructor(rewardId: String, amount: Double) {
            this.rewardId = rewardId
            this.amount = amount
        }

        fun isValid(): Boolean =
            rewardId != null && !rewardId!!.trim().isEmpty() && amount > 0.0

        companion object {
            @JvmStatic
            fun fromJson(json: JsonObject): CustomReward {
                val custom = CustomReward()
                if (json.has("rewardId")) custom.rewardId = json.get("rewardId").asString
                if (json.has("amount")) custom.amount = json.get("amount").asDouble
                return custom
            }
        }

        fun toJsonObject(): JsonObject {
            val json = JsonObject()
            json.addProperty("rewardId", rewardId)
            json.addProperty("amount", amount)
            return json
        }
    }
}
