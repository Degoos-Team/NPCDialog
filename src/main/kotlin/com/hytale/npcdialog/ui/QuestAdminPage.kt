package com.hytale.npcdialog.ui

import com.hypixel.hytale.codec.Codec
import com.hypixel.hytale.codec.KeyedCodec
import com.hypixel.hytale.codec.builder.BuilderCodec
import com.hypixel.hytale.component.Ref
import com.hypixel.hytale.component.Store
import com.hypixel.hytale.logger.HytaleLogger
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType
import com.hypixel.hytale.server.core.Message
import com.hypixel.hytale.server.core.entity.entities.Player
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage
import com.hypixel.hytale.server.core.ui.DropdownEntryInfo
import com.hypixel.hytale.server.core.ui.LocalizableString
import com.hypixel.hytale.server.core.ui.builder.EventData
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder
import com.hypixel.hytale.server.core.universe.PlayerRef
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore
import com.hytale.npcdialog.NPCDialogPlugin
import com.hytale.npcdialog.model.NPC
import com.hytale.npcdialog.ui.questadmin.buildQuestPageDetails
import com.hytale.npcdialog.ui.questadmin.handleAddConsoleCommand
import com.hytale.npcdialog.ui.questadmin.handleAddCustomRequirement
import com.hytale.npcdialog.ui.questadmin.handleAddCustomReward
import com.hytale.npcdialog.ui.questadmin.handleAddItemRequirement
import com.hytale.npcdialog.ui.questadmin.handleAddItemReward
import com.hytale.npcdialog.ui.questadmin.handleAddNPCPrerequisite
import com.hytale.npcdialog.ui.questadmin.handleRemoveConsoleCommand
import com.hytale.npcdialog.ui.questadmin.handleRemoveCustomRequirement
import com.hytale.npcdialog.ui.questadmin.handleRemoveCustomReward
import com.hytale.npcdialog.ui.questadmin.handleRemoveItemRequirement
import com.hytale.npcdialog.ui.questadmin.handleRemoveItemReward
import com.hytale.npcdialog.ui.questadmin.handleRemoveNPCPrerequisite
import com.hytale.npcdialog.ui.questadmin.handleSaveRequirement
import java.util.UUID
import java.util.logging.Level

// QuestAdminData is top-level (not inner/data class) per plan D-04 requirement.
class QuestAdminData {
    var Action: String? = null
    var NPCId: String? = null
    var PageId: String? = null
    var SelectedNPCId: String? = null
    var SelectedPageId: String? = null
    var RequiredItemId: String? = null
    var RequiredItemQuantity: String? = null
    var ConsumeItems: Boolean? = null
    var CustomRequirementIds: String? = null
    var ItemRequirementIndex: String? = null
    var CustomRequirementIndex: String? = null
    var NewCustomRequirementId: String? = null
    var NewItemId: String? = null
    var NewItemQuantity: String? = null
    var NewItemConsume: Boolean? = null
    var RequiredNPCPrerequisiteId: String? = null
    var SelectedButton: String? = null
    var NewItemRewardId: String? = null
    var NewItemRewardQuantity: String? = null
    var NewCustomRewardId: String? = null
    var NewCustomRewardAmount: String? = null
    var ItemRewardIndex: String? = null
    var CustomRewardIndex: String? = null
    var NewCustomRequirementAmount: String? = null
    var NewConsoleCommand: String? = null
    var ConsoleCommandIndex: String? = null
    var NewNPCPrerequisiteId: String? = null
    var NPCPrerequisiteIndex: String? = null
    var NPCPrerequisiteFailureMessage: String? = null
    var RequirementsNotMetTitle: String? = null
    var RequirementCloseButtonText: String? = null

    companion object {
        // Explicit type annotation prevents star-projection (Pitfall 1)
        val CODEC: BuilderCodec<QuestAdminData> = BuilderCodec.builder(QuestAdminData::class.java) { QuestAdminData() }
            .addField(
                KeyedCodec("Action", Codec.STRING),
                { d, v -> (d as QuestAdminData).Action = v as? String },
                { d -> (d as QuestAdminData).Action }
            )
            .addField(
                KeyedCodec("NPCId", Codec.STRING),
                { d, v -> (d as QuestAdminData).NPCId = v as? String },
                { d -> (d as QuestAdminData).NPCId }
            )
            .addField(
                KeyedCodec("PageId", Codec.STRING),
                { d, v -> (d as QuestAdminData).PageId = v as? String },
                { d -> (d as QuestAdminData).PageId }
            )
            .addField(
                KeyedCodec("@SelectedNPCId", Codec.STRING),
                { d, v -> (d as QuestAdminData).SelectedNPCId = v as? String },
                { d -> (d as QuestAdminData).SelectedNPCId }
            )
            .addField(
                KeyedCodec("@SelectedPageId", Codec.STRING),
                { d, v -> (d as QuestAdminData).SelectedPageId = v as? String },
                { d -> (d as QuestAdminData).SelectedPageId }
            )
            .addField(
                KeyedCodec("ItemRequirementIndex", Codec.STRING),
                { d, v -> (d as QuestAdminData).ItemRequirementIndex = v as? String },
                { d -> (d as QuestAdminData).ItemRequirementIndex }
            )
            .addField(
                KeyedCodec("CustomRequirementIndex", Codec.STRING),
                { d, v -> (d as QuestAdminData).CustomRequirementIndex = v as? String },
                { d -> (d as QuestAdminData).CustomRequirementIndex }
            )
            .addField(
                KeyedCodec("NewCustomRequirementId", Codec.STRING),
                { d, v -> (d as QuestAdminData).NewCustomRequirementId = v as? String },
                { d -> (d as QuestAdminData).NewCustomRequirementId }
            )
            .addField(
                KeyedCodec("@NewItemId", Codec.STRING),
                { d, v -> (d as QuestAdminData).NewItemId = v as? String },
                { d -> (d as QuestAdminData).NewItemId }
            )
            .addField(
                KeyedCodec("@NewItemQuantity", Codec.INTEGER),
                { d, v ->
                    val data = d as QuestAdminData
                    data.NewItemQuantity = when (v) {
                        is Number -> v.toInt().toString()
                        is String -> v
                        else -> null
                    }
                },
                { d ->
                    try { Integer.parseInt((d as QuestAdminData).NewItemQuantity) }
                    catch (_: NumberFormatException) { 1 }
                }
            )
            .addField(
                KeyedCodec("@NewItemConsume", Codec.BOOLEAN),
                { d, v ->
                    val data = d as QuestAdminData
                    data.NewItemConsume = when (v) {
                        is Boolean -> v
                        is String -> v.toBoolean()
                        else -> null
                    }
                },
                { d -> (d as QuestAdminData).NewItemConsume }
            )
            .addField(
                KeyedCodec("@NewCustomRequirementId", Codec.STRING),
                { d, v -> (d as QuestAdminData).NewCustomRequirementId = v as? String },
                { d -> (d as QuestAdminData).NewCustomRequirementId }
            )
            .addField(
                KeyedCodec("@NewCustomRequirementAmount", Codec.DOUBLE),
                { d, v ->
                    val data = d as QuestAdminData
                    data.NewCustomRequirementAmount = when (v) {
                        is Number -> v.toDouble().toString()
                        is String -> v
                        else -> null
                    }
                },
                { d ->
                    try { java.lang.Double.parseDouble((d as QuestAdminData).NewCustomRequirementAmount) }
                    catch (_: NumberFormatException) { 0.0 }
                }
            )
            .addField(
                KeyedCodec("NewItemId", Codec.STRING),
                { d, v -> (d as QuestAdminData).NewItemId = v as? String },
                { d -> (d as QuestAdminData).NewItemId }
            )
            .addField(
                KeyedCodec("NewItemQuantity", Codec.STRING),
                { d, v -> (d as QuestAdminData).NewItemQuantity = v as? String },
                { d -> (d as QuestAdminData).NewItemQuantity }
            )
            .addField(
                KeyedCodec("NewItemConsume", Codec.BOOLEAN),
                { d, v ->
                    val data = d as QuestAdminData
                    data.NewItemConsume = when (v) {
                        is Boolean -> v
                        is String -> v.toBoolean()
                        else -> true
                    }
                },
                { d -> (d as QuestAdminData).NewItemConsume ?: true }
            )
            .addField(
                KeyedCodec("@RequiredItemId", Codec.STRING),
                { d, v -> (d as QuestAdminData).RequiredItemId = v as? String },
                { d -> (d as QuestAdminData).RequiredItemId }
            )
            .addField(
                KeyedCodec("@RequiredItemQuantity", Codec.INTEGER),
                { d, v ->
                    val data = d as QuestAdminData
                    data.RequiredItemQuantity = when (v) {
                        is Number -> v.toInt().toString()
                        is String -> v
                        else -> null
                    }
                },
                { d ->
                    try { Integer.parseInt((d as QuestAdminData).RequiredItemQuantity) }
                    catch (_: NumberFormatException) { 1 }
                }
            )
            .addField(
                KeyedCodec("@ConsumeItems", Codec.BOOLEAN),
                { d, v ->
                    val data = d as QuestAdminData
                    data.ConsumeItems = when (v) {
                        is Boolean -> v
                        is String -> v.toBoolean()
                        else -> null
                    }
                },
                { d -> (d as QuestAdminData).ConsumeItems }
            )
            .addField(
                KeyedCodec("@CustomRequirementIds", Codec.STRING),
                { d, v -> (d as QuestAdminData).CustomRequirementIds = v as? String },
                { d -> (d as QuestAdminData).CustomRequirementIds }
            )
            .addField(
                KeyedCodec("RequiredItemId", Codec.STRING),
                { d, v -> (d as QuestAdminData).RequiredItemId = v as? String },
                { d -> (d as QuestAdminData).RequiredItemId }
            )
            .addField(
                KeyedCodec("RequiredItemQuantity", Codec.STRING),
                { d, v -> (d as QuestAdminData).RequiredItemQuantity = v as? String },
                { d -> (d as QuestAdminData).RequiredItemQuantity }
            )
            .addField(
                KeyedCodec("CustomRequirementIds", Codec.STRING),
                { d, v -> (d as QuestAdminData).CustomRequirementIds = v as? String },
                { d -> (d as QuestAdminData).CustomRequirementIds }
            )
            .addField(
                KeyedCodec("ConsumeItems", Codec.BOOLEAN),
                { d, v ->
                    val data = d as QuestAdminData
                    data.ConsumeItems = when (v) {
                        is Boolean -> v
                        is String -> v.toBoolean()
                        else -> true
                    }
                },
                { d -> (d as QuestAdminData).ConsumeItems ?: true }
            )
            .addField(
                KeyedCodec("RequiredNPCPrerequisiteId", Codec.STRING),
                { d, v -> (d as QuestAdminData).RequiredNPCPrerequisiteId = v as? String },
                { d -> (d as QuestAdminData).RequiredNPCPrerequisiteId }
            )
            .addField(
                KeyedCodec("@RequiredNPCPrerequisiteId", Codec.STRING),
                { d, v -> (d as QuestAdminData).RequiredNPCPrerequisiteId = v as? String },
                { d -> (d as QuestAdminData).RequiredNPCPrerequisiteId }
            )
            .addField(
                KeyedCodec("@SelectedButton", Codec.STRING),
                { d, v -> (d as QuestAdminData).SelectedButton = v as? String },
                { d -> (d as QuestAdminData).SelectedButton }
            )
            .addField(
                KeyedCodec("@NewItemRewardId", Codec.STRING),
                { d, v -> (d as QuestAdminData).NewItemRewardId = v as? String },
                { d -> (d as QuestAdminData).NewItemRewardId }
            )
            .addField(
                KeyedCodec("@NewItemRewardQuantity", Codec.INTEGER),
                { d, v ->
                    val data = d as QuestAdminData
                    data.NewItemRewardQuantity = when (v) {
                        is Number -> v.toInt().toString()
                        is String -> v
                        else -> null
                    }
                },
                { d ->
                    try { Integer.parseInt((d as QuestAdminData).NewItemRewardQuantity) }
                    catch (_: NumberFormatException) { 1 }
                }
            )
            .addField(
                KeyedCodec("@NewCustomRewardId", Codec.STRING),
                { d, v -> (d as QuestAdminData).NewCustomRewardId = v as? String },
                { d -> (d as QuestAdminData).NewCustomRewardId }
            )
            .addField(
                KeyedCodec("@NewCustomRewardAmount", Codec.DOUBLE),
                { d, v ->
                    val data = d as QuestAdminData
                    data.NewCustomRewardAmount = when (v) {
                        is Number -> v.toDouble().toString()
                        is String -> v
                        else -> null
                    }
                },
                { d ->
                    try { java.lang.Double.parseDouble((d as QuestAdminData).NewCustomRewardAmount) }
                    catch (_: NumberFormatException) { 1.0 }
                }
            )
            .addField(
                KeyedCodec("ItemRewardIndex", Codec.STRING),
                { d, v -> (d as QuestAdminData).ItemRewardIndex = v as? String },
                { d -> (d as QuestAdminData).ItemRewardIndex }
            )
            .addField(
                KeyedCodec("CustomRewardIndex", Codec.STRING),
                { d, v -> (d as QuestAdminData).CustomRewardIndex = v as? String },
                { d -> (d as QuestAdminData).CustomRewardIndex }
            )
            .addField(
                KeyedCodec("@NewConsoleCommand", Codec.STRING),
                { d, v -> (d as QuestAdminData).NewConsoleCommand = v as? String },
                { d -> (d as QuestAdminData).NewConsoleCommand }
            )
            .addField(
                KeyedCodec("ConsoleCommandIndex", Codec.STRING),
                { d, v -> (d as QuestAdminData).ConsoleCommandIndex = v as? String },
                { d -> (d as QuestAdminData).ConsoleCommandIndex }
            )
            .addField(
                KeyedCodec("@NewNPCPrerequisiteId", Codec.STRING),
                { d, v -> (d as QuestAdminData).NewNPCPrerequisiteId = v as? String },
                { d -> (d as QuestAdminData).NewNPCPrerequisiteId }
            )
            .addField(
                KeyedCodec("NPCPrerequisiteIndex", Codec.STRING),
                { d, v -> (d as QuestAdminData).NPCPrerequisiteIndex = v as? String },
                { d -> (d as QuestAdminData).NPCPrerequisiteIndex }
            )
            .addField(
                KeyedCodec("@NPCPrerequisiteFailureMessage", Codec.STRING),
                { d, v -> (d as QuestAdminData).NPCPrerequisiteFailureMessage = v as? String },
                { d -> (d as QuestAdminData).NPCPrerequisiteFailureMessage }
            )
            .addField(
                KeyedCodec("@RequirementsNotMetTitle", Codec.STRING),
                { d, v -> (d as QuestAdminData).RequirementsNotMetTitle = v as? String },
                { d -> (d as QuestAdminData).RequirementsNotMetTitle }
            )
            .addField(
                KeyedCodec("@RequirementCloseButtonText", Codec.STRING),
                { d, v -> (d as QuestAdminData).RequirementCloseButtonText = v as? String },
                { d -> (d as QuestAdminData).RequirementCloseButtonText }
            )
            .build()
    }
}

class QuestAdminPage(playerRef: PlayerRef, val plugin: NPCDialogPlugin)
    : InteractiveCustomUIPage<QuestAdminData>(playerRef, CustomPageLifetime.CanDismiss, QuestAdminData.CODEC) {

    val playerId: UUID = playerRef.uuid

    // Internal delegators — expose inherited protected members for questadmin extension functions
    internal fun doRebuild() = rebuild()
    internal val pagePlayerRef: PlayerRef get() = playerRef

    var selectedNPCId: String? = null
    var selectedPageId: String? = null
    var selectedButton: String = "next"

    override fun build(
        ref: Ref<EntityStore>,
        commandBuilder: UICommandBuilder,
        eventBuilder: UIEventBuilder,
        store: Store<EntityStore>
    ) {
        commandBuilder.append("Pages/NPCDialog_Quest.ui")
        val npcs: Map<UUID, NPC> = plugin.getNPCManager()?.getAllNPCs() ?: emptyMap()

        // Build NPC dropdown
        try {
            val npcEntries: MutableList<DropdownEntryInfo> = ArrayList()
            npcEntries.add(DropdownEntryInfo(LocalizableString.fromString("(Select NPC)"), ""))
            val sortedNPCs: List<NPC> = npcs.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name ?: "" })
            for (npc in sortedNPCs) {
                npcEntries.add(DropdownEntryInfo(LocalizableString.fromString(npc.name ?: "Unnamed NPC"), npc.npcId.toString()))
            }
            if (npcEntries.isNotEmpty()) {
                commandBuilder.set("#NPCSelect.Entries", npcEntries)
            }
            val npcSelectValue = selectedNPCId?.takeUnless { it.isBlank() } ?: ""
            commandBuilder.set("#NPCSelect.Value", npcSelectValue)
        } catch (e: Exception) {
            (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                .log("Failed to populate NPC dropdown in Quest Admin")
        }

        if (!selectedNPCId.isNullOrBlank()) {
            // Delegate all page/button/requirement/reward UI building to handler file
            buildQuestPageDetails(commandBuilder, eventBuilder)
        } else {
            commandBuilder.set("#PageSelect.Visible", false)
            commandBuilder.set("#ButtonSelect.Visible", false)
            selectedPageId = null
            selectedButton = "next"
            commandBuilder.clear("#ItemRequirementsList")
            commandBuilder.clear("#CustomRequirementsList")
            commandBuilder.clear("#NPCPrerequisitesList")
            commandBuilder.clear("#ItemRewardsList")
            commandBuilder.clear("#CustomRewardsList")
            commandBuilder.clear("#ConsoleCommandsList")
        }

        // Reset new-entry fields
        commandBuilder.set("#NewItemId.Value", "")
        commandBuilder.set("#NewItemQuantity.Value", 1)
        commandBuilder.set("#NewItemConsume.Value", true)
        commandBuilder.set("#NewCustomRequirementId.Value", "")
        commandBuilder.set("#NewCustomRequirementAmount.Value", 0)
        commandBuilder.set("#NewItemRewardId.Value", "")
        commandBuilder.set("#NewItemRewardQuantity.Value", 1)
        commandBuilder.set("#NewCustomRewardId.Value", "")
        commandBuilder.set("#NewCustomRewardAmount.Value", 1)
        commandBuilder.set("#NewConsoleCommand.Value", "")
        commandBuilder.set("#NewNPCPrerequisiteId.Value", "")

        // Register event bindings
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NPCSelect", EventData.of("@SelectedNPCId", "#NPCSelect.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#PageSelect", EventData.of("@SelectedPageId", "#PageSelect.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#ButtonSelect", EventData.of("@SelectedButton", "#ButtonSelect.Value"), false)
        eventBuilder.addEventBinding(
            CustomUIEventBindingType.Activating, "#SaveRequirementsButton",
            EventData.of("Action", "save")
                .append("@SelectedNPCId", "#NPCSelect.Value")
                .append("@SelectedPageId", "#PageSelect.Value")
                .append("@SelectedButton", "#ButtonSelect.Value")
                .append("@NPCPrerequisiteFailureMessage", "#NPCPrerequisiteFailureMessage.Value")
                .append("@RequirementsNotMetTitle", "#RequirementsNotMetTitle.Value")
                .append("@RequirementCloseButtonText", "#RequirementCloseButtonText.Value"),
            false
        )
        eventBuilder.addEventBinding(
            CustomUIEventBindingType.Activating, "#AddItemRequirementButton",
            EventData.of("Action", "addItemRequirement")
                .append("@NewItemId", "#NewItemId.Value")
                .append("@NewItemQuantity", "#NewItemQuantity.Value")
                .append("@NewItemConsume", "#NewItemConsume.Value"),
            false
        )
        eventBuilder.addEventBinding(
            CustomUIEventBindingType.Activating, "#AddCustomRequirementButton",
            EventData.of("Action", "addCustomRequirement")
                .append("@NewCustomRequirementId", "#NewCustomRequirementId.Value")
                .append("@NewCustomRequirementAmount", "#NewCustomRequirementAmount.Value"),
            false
        )
        eventBuilder.addEventBinding(
            CustomUIEventBindingType.Activating, "#AddItemRewardButton",
            EventData.of("Action", "addItemReward")
                .append("@NewItemRewardId", "#NewItemRewardId.Value")
                .append("@NewItemRewardQuantity", "#NewItemRewardQuantity.Value"),
            false
        )
        eventBuilder.addEventBinding(
            CustomUIEventBindingType.Activating, "#AddCustomRewardButton",
            EventData.of("Action", "addCustomReward")
                .append("@NewCustomRewardId", "#NewCustomRewardId.Value")
                .append("@NewCustomRewardAmount", "#NewCustomRewardAmount.Value"),
            false
        )
        eventBuilder.addEventBinding(
            CustomUIEventBindingType.Activating, "#AddConsoleCommandButton",
            EventData.of("Action", "addConsoleCommand")
                .append("@NewConsoleCommand", "#NewConsoleCommand.Value"),
            false
        )
        eventBuilder.addEventBinding(
            CustomUIEventBindingType.Activating, "#AddNPCPrerequisiteButton",
            EventData.of("Action", "addNPCPrerequisite")
                .append("@NewNPCPrerequisiteId", "#NewNPCPrerequisiteId.Value"),
            false
        )
    }

    override fun handleDataEvent(ref: Ref<EntityStore>, store: Store<EntityStore>, data: QuestAdminData) {
        super.handleDataEvent(ref, store, data)

        // Button selection change
        val incomingButton = data.SelectedButton?.trim()?.takeUnless { it.isEmpty() }?.lowercase()
        if (incomingButton != null && incomingButton != selectedButton) {
            selectedButton = incomingButton
            doRebuild()
            return
        }

        // NPC selection change — supports both legacy NPCId and @SelectedNPCId fields
        val incomingNpcId = data.NPCId?.trim()?.takeUnless { it.isEmpty() }
            ?: data.SelectedNPCId?.trim()?.takeUnless { it.isEmpty() }
        if (incomingNpcId != null) {
            if (incomingNpcId != selectedNPCId) {
                selectedNPCId = incomingNpcId
                selectedPageId = null
                selectedButton = "next"
                doRebuild()
            }
        } else if ((data.NPCId?.trim()?.isEmpty() == true) ||
                   (data.SelectedNPCId?.trim()?.isEmpty() == true)) {
            selectedNPCId = null
            selectedPageId = null
            selectedButton = "next"
            doRebuild()
        }

        // Page selection change — supports both legacy PageId and @SelectedPageId fields
        val incomingPageId = data.PageId?.trim()?.takeUnless { it.isEmpty() }
            ?: data.SelectedPageId?.trim()?.takeUnless { it.isEmpty() }
        if (incomingPageId != null && incomingPageId != selectedPageId) {
            selectedPageId = incomingPageId
            doRebuild()
        }

        // Dispatch action handlers
        if (data.Action != null) {
            when (data.Action) {
                "save" -> handleSaveRequirement(ref, store, data)
                "addItemRequirement" -> handleAddItemRequirement(ref, store, data)
                "removeItemRequirement" -> {
                    val idx = data.ItemRequirementIndex?.toIntOrNull() ?: return
                    handleRemoveItemRequirement(ref, store, idx)
                }
                "addCustomRequirement" -> handleAddCustomRequirement(ref, store, data)
                "removeCustomRequirement" -> {
                    val idx = data.CustomRequirementIndex?.toIntOrNull() ?: return
                    handleRemoveCustomRequirement(ref, store, idx)
                }
                "addItemReward" -> handleAddItemReward(ref, store, data)
                "removeItemReward" -> {
                    val idx = data.ItemRewardIndex?.toIntOrNull() ?: return
                    handleRemoveItemReward(ref, store, idx)
                }
                "addCustomReward" -> handleAddCustomReward(ref, store, data)
                "removeCustomReward" -> {
                    val idx = data.CustomRewardIndex?.toIntOrNull() ?: return
                    handleRemoveCustomReward(ref, store, idx)
                }
                "addConsoleCommand" -> handleAddConsoleCommand(ref, store, data)
                "removeConsoleCommand" -> {
                    val idx = data.ConsoleCommandIndex?.toIntOrNull() ?: return
                    handleRemoveConsoleCommand(ref, store, idx)
                }
                "addNPCPrerequisite" -> handleAddNPCPrerequisite(ref, store, data)
                "removeNPCPrerequisite" -> {
                    val idx = data.NPCPrerequisiteIndex?.toIntOrNull() ?: return
                    handleRemoveNPCPrerequisite(ref, store, idx)
                }
            }
        }
    }
}
