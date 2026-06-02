package com.hytale.npcdialog.ui.questadmin

import com.hypixel.hytale.component.Ref
import com.hypixel.hytale.component.Store
import com.hypixel.hytale.logger.HytaleLogger
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType
import com.hypixel.hytale.server.core.Message
import com.hypixel.hytale.server.core.entity.entities.Player
import com.hypixel.hytale.server.core.ui.DropdownEntryInfo
import com.hypixel.hytale.server.core.ui.LocalizableString
import com.hypixel.hytale.server.core.ui.builder.EventData
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore
import com.hytale.npcdialog.model.DialogPage
import com.hytale.npcdialog.model.NPC
import com.hytale.npcdialog.model.QuestRequirement
import com.hytale.npcdialog.model.QuestReward
import com.hytale.npcdialog.ui.QuestAdminData
import com.hytale.npcdialog.ui.QuestAdminPage
import java.util.UUID
import java.util.logging.Level

// Extension functions on QuestAdminPage — internal visibility (Kotlin module boundary).
// QuestAdminPage.kt must explicitly import each function from this package (Pitfall 2).
// Inherited protected members (playerRef, rebuild()) are accessed via internal
// delegators doRebuild() and pagePlayerRef declared in QuestAdminPage.

// Helper: resolve the requirement page UUID (all-zero UUID)
private val REQUIREMENT_PAGE_ID: UUID = UUID(0L, 0L)

// Helper: get the page for editing — returns requirement page if pageId is zero UUID, else looks up regular page
internal fun QuestAdminPage.getPageForEditing(npc: NPC, pageId: UUID): DialogPage? {
    return if (pageId == REQUIREMENT_PAGE_ID) npc.getOrCreateRequirementPage() else npc.getPage(pageId)
}

// Builds all page/button/requirement/reward UI for the selected NPC.
// Called from build() when an NPC is selected.
internal fun QuestAdminPage.buildQuestPageDetails(
    commandBuilder: UICommandBuilder,
    eventBuilder: UIEventBuilder
) {
    val npcIdStr = selectedNPCId?.takeUnless { it.isBlank() } ?: return
    try {
        val npcId = UUID.fromString(npcIdStr)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return

        // Prerequisite fields (visible only on requirement page)
        val currentPageIdCheck = selectedPageId?.takeUnless { it.isBlank() }?.let {
            try { UUID.fromString(it) } catch (_: IllegalArgumentException) { REQUIREMENT_PAGE_ID }
        } ?: REQUIREMENT_PAGE_ID
        val showPrereqFields = currentPageIdCheck == REQUIREMENT_PAGE_ID

        if (showPrereqFields) {
            commandBuilder.set("#NPCPrerequisiteFailureMessage.Value", npc.npcPrerequisiteFailureMessage ?: "")
            commandBuilder.set("#NPCPrerequisiteFailureMessage.Visible", true)
            commandBuilder.set("#RequirementsNotMetTitle.Value", npc.requirementsNotMetTitle ?: "")
            commandBuilder.set("#RequirementsNotMetTitle.Visible", true)
            val reqPage = npc.requirementPage
            commandBuilder.set("#RequirementCloseButtonText.Value", reqPage?.closeButtonText ?: "")
            commandBuilder.set("#RequirementCloseButtonText.Visible", true)
        } else {
            commandBuilder.set("#NPCPrerequisiteFailureMessage.Visible", false)
            commandBuilder.set("#RequirementsNotMetTitle.Visible", false)
            commandBuilder.set("#RequirementCloseButtonText.Visible", false)
        }

        // Page dropdown
        val pageEntries: MutableList<DropdownEntryInfo> = ArrayList()
        pageEntries.add(DropdownEntryInfo(LocalizableString.fromString("Requirement page"), REQUIREMENT_PAGE_ID.toString()))
        val pages = ArrayList(npc.pages)
        for ((i, page) in pages.withIndex()) {
            var pageLabel = "Page ${i + 1}"
            if (!page.title.isNullOrBlank()) pageLabel += ": ${page.title}"
            pageEntries.add(DropdownEntryInfo(LocalizableString.fromString(pageLabel), page.pageId.toString()))
        }

        if (pageEntries.isEmpty()) {
            commandBuilder.set("#PageSelect.Visible", false)
        } else {
            commandBuilder.set("#PageSelect.Entries", pageEntries)
            commandBuilder.set("#PageSelect.Visible", true)
            val currentSelPageId = selectedPageId
            if (!currentSelPageId.isNullOrBlank()) {
                val pageId = try { UUID.fromString(currentSelPageId) } catch (_: IllegalArgumentException) { null }
                val pageExists = pageId != null && (pageId == REQUIREMENT_PAGE_ID || npc.getPage(pageId) != null)
                if (pageExists) {
                    commandBuilder.set("#PageSelect.Value", currentSelPageId)
                } else {
                    val fallback = REQUIREMENT_PAGE_ID.toString()
                    selectedPageId = fallback
                    commandBuilder.set("#PageSelect.Value", fallback)
                }
            } else {
                val fallback = REQUIREMENT_PAGE_ID.toString()
                selectedPageId = fallback
                commandBuilder.set("#PageSelect.Value", fallback)
            }
        }

        // Button dropdown
        buildButtonDropdown(commandBuilder, npc, pages)

        // Requirements/rewards lists
        buildRequirementsAndRewardLists(commandBuilder, eventBuilder, npc)

    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to build quest page details")
    }
}

// Builds the button select dropdown for the current page.
private fun QuestAdminPage.buildButtonDropdown(
    commandBuilder: UICommandBuilder,
    npc: NPC,
    pages: List<DialogPage>
) {
    if (selectedPageId.isNullOrBlank()) {
        commandBuilder.set("#ButtonSelect.Visible", false)
        selectedButton = "next"
        return
    }
    try {
        val pageId = UUID.fromString(selectedPageId)
        val isRequirementPage = pageId == REQUIREMENT_PAGE_ID
        if (isRequirementPage) {
            val buttonEntries: MutableList<DropdownEntryInfo> = ArrayList()
            buttonEntries.add(DropdownEntryInfo(LocalizableString.fromString("Close Button"), "close"))
            commandBuilder.set("#ButtonSelect.Entries", buttonEntries)
            commandBuilder.set("#ButtonSelect.Visible", true)
            if (selectedButton.isBlank() || selectedButton != "close") {
                selectedButton = "close"
            }
            commandBuilder.set("#ButtonSelect.Value", selectedButton)
            commandBuilder.clear("#ItemRequirementsList")
            commandBuilder.clear("#CustomRequirementsList")
            commandBuilder.clear("#NPCPrerequisitesList")
            commandBuilder.clear("#ItemRewardsList")
            commandBuilder.clear("#CustomRewardsList")
            commandBuilder.clear("#ConsoleCommandsList")
        } else {
            val page = getPageForEditing(npc, pageId) ?: return
            val buttonEntries: MutableList<DropdownEntryInfo> = ArrayList()
            val buttonValues: MutableList<String> = ArrayList()
            var currentPageIndex = -1
            for ((i, p) in pages.withIndex()) {
                if (p.pageId == page.pageId) { currentPageIndex = i; break }
            }
            val hasNext = currentPageIndex >= 0 && currentPageIndex < pages.size - 1
            val hasPrevious = currentPageIndex > 0
            if (hasNext) {
                buttonEntries.add(DropdownEntryInfo(LocalizableString.fromString("Next Button"), "next"))
                buttonValues.add("next")
            }
            if (hasPrevious && page.isEnablePreviousButton) {
                buttonEntries.add(DropdownEntryInfo(LocalizableString.fromString("Previous Button"), "previous"))
                buttonValues.add("previous")
            }
            buttonEntries.add(DropdownEntryInfo(LocalizableString.fromString("Close Button"), "close"))
            buttonValues.add("close")
            if (buttonEntries.isEmpty()) {
                commandBuilder.set("#ButtonSelect.Visible", false)
                selectedButton = "next"
            } else {
                commandBuilder.set("#ButtonSelect.Entries", buttonEntries)
                commandBuilder.set("#ButtonSelect.Visible", true)
                if (selectedButton.isBlank()) {
                    selectedButton = buttonValues[0]
                }
                if (!buttonValues.contains(selectedButton) && buttonValues.isNotEmpty()) {
                    selectedButton = buttonValues[0]
                }
                commandBuilder.set("#ButtonSelect.Value", selectedButton)
            }
        }
    } catch (_: Exception) {
    }
}

// Builds the requirements and rewards lists for the current page/button.
private fun QuestAdminPage.buildRequirementsAndRewardLists(
    commandBuilder: UICommandBuilder,
    eventBuilder: UIEventBuilder,
    npc: NPC
) {
    if (selectedPageId.isNullOrBlank() || selectedButton.isBlank()) {
        commandBuilder.clear("#ItemRequirementsList")
        commandBuilder.clear("#CustomRequirementsList")
        commandBuilder.clear("#ItemRewardsList")
        commandBuilder.clear("#CustomRewardsList")
        commandBuilder.clear("#NPCPrerequisitesList")
        return
    }
    try {
        val pageId = UUID.fromString(selectedPageId)
        val isRequirementPage = pageId == REQUIREMENT_PAGE_ID
        if (!isRequirementPage) return
        val page = npc.getOrCreateRequirementPage()
        val requirement = page.getButtonRequirement(selectedButton)
        val reward = page.getButtonReward(selectedButton)
        commandBuilder.clear("#ItemRequirementsList")
        commandBuilder.clear("#CustomRequirementsList")
        commandBuilder.clear("#ItemRewardsList")
        commandBuilder.clear("#CustomRewardsList")
        if (requirement != null) {
            for ((i, itemReq) in requirement.itemRequirements.withIndex()) {
                if (!itemReq.isValid()) continue
                commandBuilder.append("#ItemRequirementsList", "Pages/NPCDialog_Quest_ItemEntry.ui")
                val itemInfo = "${itemReq.itemId}: ${itemReq.quantity}"
                commandBuilder.set("#ItemRequirementsList[$i] #ItemInfo.Text", itemInfo)
                val consumeInfo = if (itemReq.isConsume) "Consume: Yes" else "Consume: No"
                commandBuilder.set("#ItemRequirementsList[$i] #ConsumeInfo.Text", consumeInfo)
                eventBuilder.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    "#ItemRequirementsList[$i] #RemoveButton",
                    EventData.of("Action", "removeItemRequirement").append("ItemRequirementIndex", i.toString()),
                    false
                )
            }
            for ((i, customReq) in requirement.customRequirements.withIndex()) {
                if (!customReq.isValid()) continue
                commandBuilder.append("#CustomRequirementsList", "Pages/NPCDialog_Quest_CustomEntry.ui")
                commandBuilder.set("#CustomRequirementsList[$i] #RequirementId.Text", customReq.requirementId ?: "")
                if (customReq.amount > 0.0) {
                    commandBuilder.set("#CustomRequirementsList[$i] #AmountInfo.Text", "Amount: ${customReq.amount}")
                } else {
                    commandBuilder.set("#CustomRequirementsList[$i] #AmountInfo.Text", "")
                }
                eventBuilder.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    "#CustomRequirementsList[$i] #RemoveButton",
                    EventData.of("Action", "removeCustomRequirement").append("CustomRequirementIndex", i.toString()),
                    false
                )
            }
            for ((i, npcPrereqId) in requirement.requiredNPCPrerequisiteIds.withIndex()) {
                commandBuilder.append("#NPCPrerequisitesList", "Pages/NPCDialog_Quest_NPCPrerequisiteEntry.ui")
                commandBuilder.set("#NPCPrerequisitesList[$i] #NPCId.Text", npcPrereqId.toString())
                eventBuilder.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    "#NPCPrerequisitesList[$i] #RemoveButton",
                    EventData.of("Action", "removeNPCPrerequisite").append("NPCPrerequisiteIndex", i.toString()),
                    false
                )
            }
        }
        if (reward != null) {
            for ((i, itemReward) in reward.itemRewards.withIndex()) {
                if (!itemReward.isValid()) continue
                commandBuilder.append("#ItemRewardsList", "Pages/NPCDialog_Quest_ItemRewardEntry.ui")
                val itemInfo = "${itemReward.itemId}: ${itemReward.quantity}"
                commandBuilder.set("#ItemRewardsList[$i] #ItemInfo.Text", itemInfo)
                eventBuilder.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    "#ItemRewardsList[$i] #RemoveButton",
                    EventData.of("Action", "removeItemReward").append("ItemRewardIndex", i.toString()),
                    false
                )
            }
            for ((i, customReward) in reward.customRewards.withIndex()) {
                if (!customReward.isValid()) continue
                commandBuilder.append("#CustomRewardsList", "Pages/NPCDialog_Quest_CustomRewardEntry.ui")
                val rewardInfo = "${customReward.rewardId}: ${customReward.amount}"
                commandBuilder.set("#CustomRewardsList[$i] #RewardInfo.Text", rewardInfo)
                eventBuilder.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    "#CustomRewardsList[$i] #RemoveButton",
                    EventData.of("Action", "removeCustomReward").append("CustomRewardIndex", i.toString()),
                    false
                )
            }
            for ((i, command) in reward.consoleCommands.withIndex()) {
                if (command.isBlank()) continue
                commandBuilder.append("#ConsoleCommandsList", "Pages/NPCDialog_Quest_ConsoleCommandEntry.ui")
                commandBuilder.set("#ConsoleCommandsList[$i] #CommandInfo.Text", command)
                eventBuilder.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    "#ConsoleCommandsList[$i] #RemoveButton",
                    EventData.of("Action", "removeConsoleCommand").append("ConsoleCommandIndex", i.toString()),
                    false
                )
            }
        }
    } catch (_: Exception) {
    }
}

// Handler: save requirement/reward metadata
internal fun QuestAdminPage.handleSaveRequirement(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    data: QuestAdminData
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank() || selectedButton.isBlank()) {
        pagePlayerRef.sendMessage(Message.raw("Please select an NPC, Page, and Button first."))
        return
    }
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val isRequirementPage = pageId == REQUIREMENT_PAGE_ID

        if (isRequirementPage) {
            val reqPage = npc.getOrCreateRequirementPage()
            var requirement = reqPage.getButtonRequirement(selectedButton)
            if (requirement == null) {
                requirement = QuestRequirement()
                reqPage.setButtonRequirement(selectedButton, requirement)
            }
            data.NPCPrerequisiteFailureMessage?.let { msg ->
                val trimmed = msg.trim()
                npc.npcPrerequisiteFailureMessage = if (trimmed.isEmpty()) null else trimmed
            }
            data.RequirementsNotMetTitle?.let { title ->
                val trimmed = title.trim()
                npc.requirementsNotMetTitle = if (trimmed.isEmpty()) null else trimmed
            }
            data.RequirementCloseButtonText?.let { btnText ->
                val trimmed = btnText.trim()
                reqPage.closeButtonText = if (trimmed.isEmpty()) null else trimmed
            }
            plugin.getNPCManager()?.saveNPCs()
        } else {
            val reqPage = getPageForEditing(npc, pageId) ?: return
            var requirement = reqPage.getButtonRequirement(selectedButton)
            if (requirement == null) {
                requirement = QuestRequirement()
                reqPage.setButtonRequirement(selectedButton, requirement)
            }
            data.NPCPrerequisiteFailureMessage?.let { msg ->
                val trimmed = msg.trim()
                npc.npcPrerequisiteFailureMessage = if (trimmed.isEmpty()) null else trimmed
            }
            data.RequirementsNotMetTitle?.let { title ->
                val trimmed = title.trim()
                npc.requirementsNotMetTitle = if (trimmed.isEmpty()) null else trimmed
            }
            plugin.getNPCManager()?.saveNPCs()
        }

        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) {
            pagePlayerRef.sendMessage(Message.raw("§aQuest requirements saved successfully!"))
        }
        doRebuild()
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to save quest requirement")
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) {
            pagePlayerRef.sendMessage(Message.raw("Failed to save quest requirements: ${e.message}"))
        }
    }
}

// Handler: add item requirement
internal fun QuestAdminPage.handleAddItemRequirement(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    data: QuestAdminData
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank()) {
        pagePlayerRef.sendMessage(Message.raw("Please select an NPC and Page first."))
        return
    }
    val itemId = data.NewItemId?.trim() ?: ""
    if (itemId.isEmpty()) {
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Please enter an Item ID."))
        return
    }
    val quantityStr = data.NewItemQuantity?.trim() ?: "1"
    val consume = data.NewItemConsume ?: true
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val page = getPageForEditing(npc, pageId) ?: return
        if (selectedButton.isBlank()) return
        var requirement = page.getButtonRequirement(selectedButton)
        if (requirement == null) {
            requirement = QuestRequirement()
            page.setButtonRequirement(selectedButton, requirement)
        }
        val quantity = try { Integer.parseInt(quantityStr) } catch (_: NumberFormatException) { 1 }
        if (quantity <= 0) {
            val player = store.getComponent(ref, Player.getComponentType()) as? Player
            if (player != null) pagePlayerRef.sendMessage(Message.raw("Quantity must be greater than 0."))
            return
        }
        requirement.addItemRequirement(QuestRequirement.ItemRequirement(itemId, quantity, consume))
        plugin.getNPCManager()?.saveNPCs()
        doRebuild()
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to add item requirement")
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Failed to add item requirement: ${e.message}"))
    }
}

// Handler: remove item requirement
internal fun QuestAdminPage.handleRemoveItemRequirement(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    index: Int
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank()) return
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val page = getPageForEditing(npc, pageId) ?: return
        if (selectedButton.isBlank()) return
        val requirement = page.getButtonRequirement(selectedButton)
        if (requirement != null) {
            requirement.removeItemRequirement(index)
            plugin.getNPCManager()?.saveNPCs()
            doRebuild()
        }
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to remove item requirement")
    }
}

// Handler: add custom requirement
internal fun QuestAdminPage.handleAddCustomRequirement(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    data: QuestAdminData
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank()) {
        pagePlayerRef.sendMessage(Message.raw("Please select an NPC and Page first."))
        return
    }
    val requirementId = data.NewCustomRequirementId?.trim() ?: ""
    if (requirementId.isEmpty()) {
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Please enter a Requirement ID."))
        return
    }
    val amountStr = data.NewCustomRequirementAmount?.trim() ?: "0"
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val page = getPageForEditing(npc, pageId) ?: return
        if (selectedButton.isBlank()) return
        var requirement = page.getButtonRequirement(selectedButton)
        if (requirement == null) {
            requirement = QuestRequirement()
            page.setButtonRequirement(selectedButton, requirement)
        }
        val amount = try { java.lang.Double.parseDouble(amountStr) } catch (_: NumberFormatException) { 0.0 }
        requirement.addCustomRequirement(QuestRequirement.CustomRequirement(requirementId, amount))
        plugin.getNPCManager()?.saveNPCs()
        doRebuild()
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to add custom requirement")
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Failed to add custom requirement: ${e.message}"))
    }
}

// Handler: remove custom requirement
internal fun QuestAdminPage.handleRemoveCustomRequirement(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    index: Int
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank()) return
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val page = getPageForEditing(npc, pageId) ?: return
        if (selectedButton.isBlank()) return
        val requirement = page.getButtonRequirement(selectedButton)
        if (requirement != null && requirement.hasCustomRequirements()) {
            requirement.removeCustomRequirement(index)
            plugin.getNPCManager()?.saveNPCs()
            doRebuild()
        }
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to remove custom requirement")
    }
}

// Handler: add item reward
internal fun QuestAdminPage.handleAddItemReward(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    data: QuestAdminData
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank() || selectedButton.isBlank()) {
        pagePlayerRef.sendMessage(Message.raw("Please select an NPC, Page, and Button first."))
        return
    }
    val itemId = data.NewItemRewardId?.trim() ?: ""
    if (itemId.isEmpty()) {
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Please enter an Item ID."))
        return
    }
    val quantityStr = data.NewItemRewardQuantity?.trim() ?: "1"
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val page = getPageForEditing(npc, pageId) ?: return
        var reward = page.getButtonReward(selectedButton)
        if (reward == null) {
            reward = QuestReward()
            page.setButtonReward(selectedButton, reward)
        }
        val quantity = try { Integer.parseInt(quantityStr) } catch (_: NumberFormatException) { 1 }
        if (quantity <= 0) {
            val player = store.getComponent(ref, Player.getComponentType()) as? Player
            if (player != null) pagePlayerRef.sendMessage(Message.raw("Quantity must be greater than 0."))
            return
        }
        reward.addItemReward(QuestReward.ItemReward(itemId, quantity))
        plugin.getNPCManager()?.saveNPCs()
        doRebuild()
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to add item reward")
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Failed to add item reward: ${e.message}"))
    }
}

// Handler: remove item reward
internal fun QuestAdminPage.handleRemoveItemReward(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    index: Int
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank() || selectedButton.isBlank()) return
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val page = getPageForEditing(npc, pageId) ?: return
        val reward = page.getButtonReward(selectedButton)
        if (reward != null && reward.hasItemRewards()) {
            reward.removeItemReward(index)
            plugin.getNPCManager()?.saveNPCs()
            doRebuild()
        }
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to remove item reward")
    }
}

// Handler: add custom reward
internal fun QuestAdminPage.handleAddCustomReward(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    data: QuestAdminData
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank() || selectedButton.isBlank()) {
        pagePlayerRef.sendMessage(Message.raw("Please select an NPC, Page, and Button first."))
        return
    }
    val rewardId = data.NewCustomRewardId?.trim() ?: ""
    if (rewardId.isEmpty()) {
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Please enter a Reward ID."))
        return
    }
    val amountStr = data.NewCustomRewardAmount?.trim() ?: "1"
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val page = getPageForEditing(npc, pageId) ?: return
        var reward = page.getButtonReward(selectedButton)
        if (reward == null) {
            reward = QuestReward()
            page.setButtonReward(selectedButton, reward)
        }
        val amount = try { java.lang.Double.parseDouble(amountStr) } catch (_: NumberFormatException) { 1.0 }
        if (amount <= 0.0) {
            val player = store.getComponent(ref, Player.getComponentType()) as? Player
            if (player != null) pagePlayerRef.sendMessage(Message.raw("Amount must be greater than 0."))
            return
        }
        reward.addCustomReward(QuestReward.CustomReward(rewardId, amount))
        plugin.getNPCManager()?.saveNPCs()
        doRebuild()
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to add custom reward")
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Failed to add custom reward: ${e.message}"))
    }
}

// Handler: remove custom reward
internal fun QuestAdminPage.handleRemoveCustomReward(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    index: Int
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank() || selectedButton.isBlank()) return
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val page = getPageForEditing(npc, pageId) ?: return
        val reward = page.getButtonReward(selectedButton)
        if (reward != null && reward.hasCustomRewards()) {
            reward.removeCustomReward(index)
            plugin.getNPCManager()?.saveNPCs()
            doRebuild()
        }
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to remove custom reward")
    }
}

// Handler: add console command
internal fun QuestAdminPage.handleAddConsoleCommand(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    data: QuestAdminData
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank() || selectedButton.isBlank()) {
        pagePlayerRef.sendMessage(Message.raw("Please select an NPC, Page, and Button first."))
        return
    }
    val command = data.NewConsoleCommand?.trim() ?: ""
    if (command.isEmpty()) {
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Please enter a command."))
        return
    }
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val page = getPageForEditing(npc, pageId) ?: return
        var reward = page.getButtonReward(selectedButton)
        if (reward == null) {
            reward = QuestReward()
            page.setButtonReward(selectedButton, reward)
        }
        reward.addConsoleCommand(command)
        plugin.getNPCManager()?.saveNPCs()
        doRebuild()
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to add console command")
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Failed to add console command: ${e.message}"))
    }
}

// Handler: remove console command
internal fun QuestAdminPage.handleRemoveConsoleCommand(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    index: Int
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank() || selectedButton.isBlank()) return
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val page = getPageForEditing(npc, pageId) ?: return
        val reward = page.getButtonReward(selectedButton)
        if (reward != null && reward.hasConsoleCommands()) {
            reward.removeConsoleCommand(index)
            plugin.getNPCManager()?.saveNPCs()
            doRebuild()
        }
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to remove console command")
    }
}

// Handler: add NPC prerequisite
internal fun QuestAdminPage.handleAddNPCPrerequisite(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    data: QuestAdminData
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank() || selectedButton.isBlank()) {
        pagePlayerRef.sendMessage(Message.raw("Please select an NPC, Page, and Button first."))
        return
    }
    val npcPrereqIdStr = data.NewNPCPrerequisiteId?.trim() ?: ""
    if (npcPrereqIdStr.isEmpty()) {
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Please enter an NPC ID."))
        return
    }
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val page = getPageForEditing(npc, pageId) ?: return
        var requirement = page.getButtonRequirement(selectedButton)
        if (requirement == null) {
            requirement = QuestRequirement()
            page.setButtonRequirement(selectedButton, requirement)
        }
        val npcPrereqId = UUID.fromString(npcPrereqIdStr)
        requirement.addNPCPrerequisiteId(npcPrereqId)
        plugin.getNPCManager()?.saveNPCs()
        doRebuild()
    } catch (e: IllegalArgumentException) {
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Invalid NPC ID format. Please use a valid UUID."))
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to add NPC prerequisite")
        val player = store.getComponent(ref, Player.getComponentType()) as? Player
        if (player != null) pagePlayerRef.sendMessage(Message.raw("Failed to add NPC prerequisite: ${e.message}"))
    }
}

// Handler: remove NPC prerequisite
internal fun QuestAdminPage.handleRemoveNPCPrerequisite(
    ref: Ref<EntityStore>,
    store: Store<EntityStore>,
    index: Int
) {
    if (selectedNPCId.isNullOrBlank() || selectedPageId.isNullOrBlank() || selectedButton.isBlank()) return
    try {
        val npcId = UUID.fromString(selectedNPCId)
        val pageId = UUID.fromString(selectedPageId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val page = getPageForEditing(npc, pageId) ?: return
        val requirement = page.getButtonRequirement(selectedButton)
        if (requirement != null && requirement.hasNPCPrerequisite()) {
            requirement.removeNPCPrerequisiteId(index)
            plugin.getNPCManager()?.saveNPCs()
            doRebuild()
        }
    } catch (e: Exception) {
        (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
            .log("Failed to remove NPC prerequisite")
    }
}
