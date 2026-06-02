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
import com.hytale.npcdialog.ui.npcadmin.buildEntityList
import com.hytale.npcdialog.ui.npcadmin.buildNPCDetails
import com.hytale.npcdialog.ui.npcadmin.handleAddPage
import com.hytale.npcdialog.ui.npcadmin.handleCreateNPC
import com.hytale.npcdialog.ui.npcadmin.handleDeleteNPC
import com.hytale.npcdialog.ui.npcadmin.handleSaveNPC
import com.hytale.npcdialog.ui.npcadmin.handleSelectAnimation
import com.hytale.npcdialog.ui.npcadmin.handleSelectEntity
import java.util.UUID
import java.util.logging.Level

// NPCAdminData is top-level (not inner/data class) per plan D-04 requirement.
// Declared before NPCAdminPage so it can be used as the generic type argument.
class NPCAdminData {
    var Action: String? = null
    var SelectedNPCId: String? = null
    var SelectedPageId: String? = null
    var NPCName: String? = null
    var NPCTitle: String? = null
    var InteractionHint: String? = null
    var DialogContent: String? = null
    var EntityId: String? = null
    var NextButtonText: String? = null
    var NextButtonCommand: String? = null
    var PreviousButtonText: String? = null
    var CloseButtonText: String? = null
    var PreventCloseUntilLastPage: Boolean? = null
    var CloseButtonCommand: String? = null
    var EnablePreviousButton: Boolean? = null
    var Frozen: Boolean? = null
    var NonHostile: Boolean? = null
    var Invulnerable: Boolean? = null
    var ShowNameplate: Boolean? = null
    var NameplateText: String? = null
    var EnableIdleAnimation: Boolean? = null
    var AnimationName: String? = null
    var CustomButton1Text: String? = null
    var CustomButton1Command: String? = null
    var EnableCustomButton1: Boolean? = null
    var CustomButton2Text: String? = null
    var CustomButton2Command: String? = null
    var EnableCustomButton2: Boolean? = null

    companion object {
        // Explicit type annotation prevents star-projection (Pitfall 1)
        val CODEC: BuilderCodec<NPCAdminData> = BuilderCodec.builder(NPCAdminData::class.java) { NPCAdminData() }
            .addField(
                KeyedCodec("Action", Codec.STRING),
                { d, v -> (d as NPCAdminData).Action = v as? String },
                { d -> (d as NPCAdminData).Action }
            )
            .addField(
                KeyedCodec("@SelectedNPCId", Codec.STRING),
                { d, v -> (d as NPCAdminData).SelectedNPCId = v as? String },
                { d -> (d as NPCAdminData).SelectedNPCId }
            )
            .addField(
                KeyedCodec("@NPCName", Codec.STRING),
                { d, v -> (d as NPCAdminData).NPCName = v as? String },
                { d -> (d as NPCAdminData).NPCName }
            )
            .addField(
                KeyedCodec("@NPCTitle", Codec.STRING),
                { d, v -> (d as NPCAdminData).NPCTitle = v as? String },
                { d -> (d as NPCAdminData).NPCTitle }
            )
            .addField(
                KeyedCodec("@InteractionHint", Codec.STRING),
                { d, v -> (d as NPCAdminData).InteractionHint = v as? String },
                { d -> (d as NPCAdminData).InteractionHint }
            )
            .addField(
                KeyedCodec("@DialogContent", Codec.STRING),
                { d, v -> (d as NPCAdminData).DialogContent = v as? String },
                { d -> (d as NPCAdminData).DialogContent }
            )
            .addField(
                KeyedCodec("@SelectedPageId", Codec.STRING),
                { d, v -> (d as NPCAdminData).SelectedPageId = v as? String },
                { d -> (d as NPCAdminData).SelectedPageId }
            )
            .addField(
                KeyedCodec("EntityId", Codec.STRING),
                { d, v -> (d as NPCAdminData).EntityId = v as? String },
                { d -> (d as NPCAdminData).EntityId }
            )
            .addField(
                KeyedCodec("@NextButtonText", Codec.STRING),
                { d, v -> (d as NPCAdminData).NextButtonText = v as? String },
                { d -> (d as NPCAdminData).NextButtonText }
            )
            .addField(
                KeyedCodec("@NextButtonCommand", Codec.STRING),
                { d, v -> (d as NPCAdminData).NextButtonCommand = v as? String },
                { d -> (d as NPCAdminData).NextButtonCommand }
            )
            .addField(
                KeyedCodec("@PreviousButtonText", Codec.STRING),
                { d, v -> (d as NPCAdminData).PreviousButtonText = v as? String },
                { d -> (d as NPCAdminData).PreviousButtonText }
            )
            .addField(
                KeyedCodec("@CloseButtonText", Codec.STRING),
                { d, v -> (d as NPCAdminData).CloseButtonText = v as? String },
                { d -> (d as NPCAdminData).CloseButtonText }
            )
            .addField(
                KeyedCodec("@PreventCloseUntilLastPage", Codec.BOOLEAN),
                { d, v ->
                    val data = d as NPCAdminData
                    data.PreventCloseUntilLastPage = when (v) {
                        is Boolean -> v
                        is String  -> v.toBoolean()
                        else       -> false
                    }
                },
                { d -> (d as NPCAdminData).PreventCloseUntilLastPage }
            )
            .addField(
                KeyedCodec("@CloseButtonCommand", Codec.STRING),
                { d, v -> (d as NPCAdminData).CloseButtonCommand = v as? String },
                { d -> (d as NPCAdminData).CloseButtonCommand }
            )
            .addField(
                KeyedCodec("@EnablePreviousButton", Codec.BOOLEAN),
                { d, v ->
                    val data = d as NPCAdminData
                    data.EnablePreviousButton = when (v) {
                        is Boolean -> v
                        is String  -> v.toBoolean()
                        else       -> true
                    }
                },
                { d -> (d as NPCAdminData).EnablePreviousButton }
            )
            .addField(
                KeyedCodec("@Frozen", Codec.BOOLEAN),
                { d, v ->
                    val data = d as NPCAdminData
                    data.Frozen = when (v) {
                        is Boolean -> v
                        is String  -> v.toBoolean()
                        else       -> false
                    }
                },
                { d -> (d as NPCAdminData).Frozen }
            )
            .addField(
                KeyedCodec("@NonHostile", Codec.BOOLEAN),
                { d, v ->
                    val data = d as NPCAdminData
                    data.NonHostile = when (v) {
                        is Boolean -> v
                        is String  -> v.toBoolean()
                        else       -> false
                    }
                },
                { d -> (d as NPCAdminData).NonHostile }
            )
            .addField(
                KeyedCodec("@Invulnerable", Codec.BOOLEAN),
                { d, v ->
                    val data = d as NPCAdminData
                    data.Invulnerable = when (v) {
                        is Boolean -> v
                        is String  -> v.toBoolean()
                        else       -> true
                    }
                },
                { d -> (d as NPCAdminData).Invulnerable }
            )
            .addField(
                KeyedCodec("@ShowNameplate", Codec.BOOLEAN),
                { d, v ->
                    val data = d as NPCAdminData
                    data.ShowNameplate = when (v) {
                        is Boolean -> v
                        is String  -> v.toBoolean()
                        else       -> false
                    }
                },
                { d -> (d as NPCAdminData).ShowNameplate }
            )
            .addField(
                KeyedCodec("@NameplateText", Codec.STRING),
                { d, v -> (d as NPCAdminData).NameplateText = v as? String },
                { d -> (d as NPCAdminData).NameplateText }
            )
            .addField(
                KeyedCodec("@EnableIdleAnimation", Codec.BOOLEAN),
                { d, v ->
                    val data = d as NPCAdminData
                    data.EnableIdleAnimation = when (v) {
                        is Boolean -> v
                        is String  -> v.toBoolean()
                        else       -> false
                    }
                },
                { d -> (d as NPCAdminData).EnableIdleAnimation }
            )
            .addField(
                KeyedCodec("AnimationName", Codec.STRING),
                { d, v -> (d as NPCAdminData).AnimationName = v as? String },
                { d -> (d as NPCAdminData).AnimationName }
            )
            .addField(
                KeyedCodec("@CustomButton1Text", Codec.STRING),
                { d, v -> (d as NPCAdminData).CustomButton1Text = v as? String },
                { d -> (d as NPCAdminData).CustomButton1Text }
            )
            .addField(
                KeyedCodec("@CustomButton1Command", Codec.STRING),
                { d, v -> (d as NPCAdminData).CustomButton1Command = v as? String },
                { d -> (d as NPCAdminData).CustomButton1Command }
            )
            .addField(
                KeyedCodec("@EnableCustomButton1", Codec.BOOLEAN),
                { d, v ->
                    val data = d as NPCAdminData
                    data.EnableCustomButton1 = when (v) {
                        is Boolean -> v
                        is String  -> v.toBoolean()
                        else       -> false
                    }
                },
                { d -> (d as NPCAdminData).EnableCustomButton1 }
            )
            .addField(
                KeyedCodec("@CustomButton2Text", Codec.STRING),
                { d, v -> (d as NPCAdminData).CustomButton2Text = v as? String },
                { d -> (d as NPCAdminData).CustomButton2Text }
            )
            .addField(
                KeyedCodec("@CustomButton2Command", Codec.STRING),
                { d, v -> (d as NPCAdminData).CustomButton2Command = v as? String },
                { d -> (d as NPCAdminData).CustomButton2Command }
            )
            .addField(
                KeyedCodec("@EnableCustomButton2", Codec.BOOLEAN),
                { d, v ->
                    val data = d as NPCAdminData
                    data.EnableCustomButton2 = when (v) {
                        is Boolean -> v
                        is String  -> v.toBoolean()
                        else       -> false
                    }
                },
                { d -> (d as NPCAdminData).EnableCustomButton2 }
            )
            .build()
    }
}

class NPCAdminPage(playerRef: PlayerRef, val plugin: NPCDialogPlugin)
    : InteractiveCustomUIPage<NPCAdminData>(playerRef, CustomPageLifetime.CanDismiss, NPCAdminData.CODEC) {

    val playerId: UUID = playerRef.uuid

    // Internal delegators — expose inherited protected members for use by npcadmin extension functions
    internal fun doRebuild() = rebuild()
    internal val pagePlayerRef: PlayerRef get() = playerRef

    var selectedNPCId: String? = null
    var selectedPageId: String? = null
    var storedNPCName: String = ""
    var storedNPCTitle: String = ""
    var storedInteractionHint: String = ""
    var storedDialogContent: String = ""
    var storedNextButtonText: String = ""
    var storedNextButtonCommand: String = ""
    var storedPreviousButtonText: String = ""
    var storedCloseButtonText: String = ""
    var storedCloseButtonCommand: String = ""
    var storedPreventCloseUntilLastPage: Boolean = false
    var storedEnablePreviousButton: Boolean = true
    var storedFrozen: Boolean = false
    var storedNonHostile: Boolean = false
    var storedInvulnerable: Boolean = true
    var storedEnableIdleAnimation: Boolean = false
    var storedSelectedIdleAnimation: String? = null
    var storedCustomButton1Text: String = ""
    var storedCustomButton1Command: String = ""
    var storedEnableCustomButton1: Boolean = false
    var storedCustomButton2Text: String = ""
    var storedCustomButton2Command: String = ""
    var storedEnableCustomButton2: Boolean = false
    var storedShowNameplate: Boolean = false
    var storedNameplateText: String = ""

    override fun build(
        ref: Ref<EntityStore>,
        commandBuilder: UICommandBuilder,
        eventBuilder: UIEventBuilder,
        store: Store<EntityStore>
    ) {
        commandBuilder.append("Pages/NPCDialog_Admin.ui")
        val npcs: Map<UUID, NPC> = plugin.getNPCManager()?.getAllNPCs() ?: emptyMap()

        // Build NPC dropdown
        try {
            val npcEntries: MutableList<DropdownEntryInfo> = ArrayList()
            npcEntries.add(DropdownEntryInfo(LocalizableString.fromString("(New NPC)"), ""))
            val sortedNPCs: List<NPC> = npcs.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name ?: "" })
            for (npc in sortedNPCs) {
                try {
                    val label = LocalizableString.fromString(npc.name ?: "Unnamed NPC")
                    npcEntries.add(DropdownEntryInfo(label, npc.npcId.toString()))
                } catch (ex: Exception) {
                    (plugin.logger.at(Level.WARNING).withCause(ex) as HytaleLogger.Api)
                        .log("Failed to create dropdown entry for NPC: ${npc.npcId}")
                }
            }
            if (npcEntries.isNotEmpty()) {
                commandBuilder.set("#NPCSelect.Entries", npcEntries)
            }
            val npcSelectValue = selectedNPCId?.takeUnless { it.isBlank() } ?: ""
            commandBuilder.set("#NPCSelect.Value", npcSelectValue)
        } catch (e: Exception) {
            (plugin.logger.at(Level.SEVERE).withCause(e) as HytaleLogger.Api)
                .log("Failed to populate NPC dropdown")
        }

        commandBuilder.set("#NPCCount.Text", "${npcs.size} NPCs configured")

        // Build page dropdown
        val currentNPCId = selectedNPCId?.takeUnless { it.isBlank() }
        if (currentNPCId != null) {
            try {
                val npcId = UUID.fromString(currentNPCId)
                val npc = plugin.getNPCManager()?.getNPC(npcId)
                if (npc != null) {
                    val pageEntries: MutableList<DropdownEntryInfo> = ArrayList()
                    val pages = ArrayList(npc.pages)
                    for ((index, page) in pages.withIndex()) {
                        var label = "Page ${index + 1}"
                        if (!page.title.isNullOrBlank()) label += ": ${page.title}"
                        pageEntries.add(DropdownEntryInfo(LocalizableString.fromString(label), page.pageId.toString()))
                    }
                    if (pageEntries.isNotEmpty()) {
                        commandBuilder.set("#PageSelect.Entries", pageEntries)
                        commandBuilder.set("#PageSelect.Visible", true)
                        val currentPageId = selectedPageId?.takeUnless { it.isBlank() }
                        val resolvedPageId: String = if (currentPageId != null &&
                            npc.getPage(UUID.fromString(currentPageId)) != null
                        ) {
                            currentPageId
                        } else {
                            pages[0].pageId.toString().also { selectedPageId = it }
                        }
                        commandBuilder.set("#PageSelect.Value", resolvedPageId)
                    } else {
                        commandBuilder.set("#PageSelect.Visible", false)
                        selectedPageId = null
                    }
                }
            } catch (e: Exception) {
                commandBuilder.set("#PageSelect.Visible", false)
                selectedPageId = null
            }
        } else {
            commandBuilder.set("#PageSelect.Visible", false)
            selectedPageId = null
        }

        // Fill NPC detail fields and nearby entity list (delegates to handler file)
        buildNPCDetails(commandBuilder, eventBuilder, ref, store)
        buildEntityList(commandBuilder, eventBuilder, ref, store)

        // Register event bindings
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NPCName", EventData.of("@NPCName", "#NPCName.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NPCTitle", EventData.of("@NPCTitle", "#NPCTitle.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#InteractionHint", EventData.of("@InteractionHint", "#InteractionHint.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#DialogContent", EventData.of("@DialogContent", "#DialogContent.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NextButtonText", EventData.of("@NextButtonText", "#NextButtonText.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NextButtonCommand", EventData.of("@NextButtonCommand", "#NextButtonCommand.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#PreviousButtonText", EventData.of("@PreviousButtonText", "#PreviousButtonText.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CloseButtonText", EventData.of("@CloseButtonText", "#CloseButtonText.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CloseButtonCommand", EventData.of("@CloseButtonCommand", "#CloseButtonCommand.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#PreventCloseUntilLastPage", EventData.of("@PreventCloseUntilLastPage", "#PreventCloseUntilLastPage.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#EnablePreviousButton", EventData.of("@EnablePreviousButton", "#EnablePreviousButton.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#Frozen", EventData.of("@Frozen", "#Frozen.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NonHostile", EventData.of("@NonHostile", "#NonHostile.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#Invulnerable", EventData.of("@Invulnerable", "#Invulnerable.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#ShowNameplate", EventData.of("@ShowNameplate", "#ShowNameplate.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NameplateText", EventData.of("@NameplateText", "#NameplateText.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#IdleAnimation", EventData.of("@EnableIdleAnimation", "#IdleAnimation.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CustomButton1Text", EventData.of("@CustomButton1Text", "#CustomButton1Text.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CustomButton1Command", EventData.of("@CustomButton1Command", "#CustomButton1Command.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#EnableCustomButton1", EventData.of("@EnableCustomButton1", "#EnableCustomButton1.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CustomButton2Text", EventData.of("@CustomButton2Text", "#CustomButton2Text.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CustomButton2Command", EventData.of("@CustomButton2Command", "#CustomButton2Command.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#EnableCustomButton2", EventData.of("@EnableCustomButton2", "#EnableCustomButton2.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CreateNPCButton", EventData.of("Action", "create"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#SaveNPCButton", EventData.of("Action", "save").append("@SelectedNPCId", "#NPCSelect.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#AddPageButton", EventData.of("Action", "addPage").append("@SelectedNPCId", "#NPCSelect.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#DeleteNPCButton", EventData.of("Action", "delete").append("@SelectedNPCId", "#NPCSelect.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NPCSelect", EventData.of("@SelectedNPCId", "#NPCSelect.Value"), false)
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#PageSelect", EventData.of("@SelectedPageId", "#PageSelect.Value"), false)
    }

    override fun handleDataEvent(ref: Ref<EntityStore>, store: Store<EntityStore>, data: NPCAdminData) {
        super.handleDataEvent(ref, store, data)
        val player = store.getComponent(ref, Player.getComponentType()) as? Player ?: return

        // Update stored fields from incoming data
        data.NPCName?.let { storedNPCName = it }
        data.NPCTitle?.let { storedNPCTitle = it }
        data.InteractionHint?.let { storedInteractionHint = it }
        data.DialogContent?.let { storedDialogContent = it }
        data.NextButtonText?.let { storedNextButtonText = it }
        data.PreventCloseUntilLastPage?.let { storedPreventCloseUntilLastPage = it }
        data.CloseButtonCommand?.let { storedCloseButtonCommand = it }
        data.EnablePreviousButton?.let { storedEnablePreviousButton = it }
        data.NextButtonCommand?.let { storedNextButtonCommand = it }
        data.PreviousButtonText?.let { storedPreviousButtonText = it }
        data.CloseButtonText?.let { storedCloseButtonText = it }
        data.Frozen?.let { storedFrozen = it }
        data.NonHostile?.let { storedNonHostile = it }
        data.Invulnerable?.let { storedInvulnerable = it }
        data.ShowNameplate?.let { storedShowNameplate = it }
        data.NameplateText?.let { storedNameplateText = it }
        data.EnableIdleAnimation?.let { storedEnableIdleAnimation = it }
        data.CustomButton1Text?.let { storedCustomButton1Text = it }
        data.CustomButton1Command?.let { storedCustomButton1Command = it }
        data.EnableCustomButton1?.let { storedEnableCustomButton1 = it }
        data.CustomButton2Text?.let { storedCustomButton2Text = it }
        data.CustomButton2Command?.let { storedCustomButton2Command = it }
        data.EnableCustomButton2?.let { storedEnableCustomButton2 = it }

        // Page selection change
        val incomingPageId = data.SelectedPageId?.trim()?.takeUnless { it.isEmpty() }
        if (incomingPageId != null && incomingPageId != selectedPageId) {
            selectedPageId = incomingPageId
            rebuild()
        }

        // NPC selection change
        val incomingNPCId = data.SelectedNPCId?.trim()
        if (incomingNPCId != null && incomingNPCId.isNotEmpty()) {
            if (data.Action == null) {
                if (incomingNPCId != selectedNPCId) {
                    selectedNPCId = incomingNPCId
                    selectedPageId = null
                    rebuild()
                } else {
                    selectedNPCId = incomingNPCId
                }
            } else if (incomingNPCId != selectedNPCId) {
                selectedNPCId = incomingNPCId
                selectedPageId = null
            }
        } else if (data.SelectedNPCId?.trim()?.isEmpty() == true && selectedNPCId != null && data.Action.isNullOrEmpty()) {
            selectedNPCId = null
            selectedPageId = null
            rebuild()
        }

        // Dispatch actions
        when (data.Action) {
            "create" -> handleCreateNPC(player, data)
            "save" -> handleSaveNPC(player, data, ref, store)
            "addPage" -> handleAddPage(player, data)
            "delete" -> handleDeleteNPC(player, data)
            "selectEntity" -> handleSelectEntity(player, data, ref, store)
            "selectAnimation" -> handleSelectAnimation(player, data)
        }
    }
}
