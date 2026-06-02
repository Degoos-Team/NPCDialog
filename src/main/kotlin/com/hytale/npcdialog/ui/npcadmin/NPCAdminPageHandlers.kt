package com.hytale.npcdialog.ui.npcadmin

import com.hypixel.hytale.component.Ref
import com.hypixel.hytale.component.Store
import com.hypixel.hytale.logger.HytaleLogger
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType
import com.hypixel.hytale.server.core.Message
import com.hypixel.hytale.server.core.asset.type.model.config.Model
import com.hypixel.hytale.server.core.entity.UUIDComponent
import com.hypixel.hytale.server.core.entity.entities.Player
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent
import com.hypixel.hytale.server.core.ui.builder.EventData
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder
import com.hypixel.hytale.server.core.universe.PlayerRef
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore
import com.hypixel.hytale.server.core.util.TargetUtil
import com.hytale.npcdialog.model.DialogPage
import com.hytale.npcdialog.model.NPC
import com.hytale.npcdialog.ui.NPCAdminData
import com.hytale.npcdialog.ui.NPCAdminPage
import java.util.Objects
import java.util.UUID
import java.util.logging.Level

// Extension functions on NPCAdminPage — internal visibility (Kotlin module boundary).
// NPCAdminPage.kt must explicitly import each function from this package (Pitfall 2).
// Inherited protected members (playerRef, rebuild()) are accessed via internal
// delegators doRebuild() and pagePlayerRef declared in NPCAdminPage.

internal fun NPCAdminPage.handleCreateNPC(player: Player, data: NPCAdminData) {
    val npcId = UUID.randomUUID()
    // Use no-arg constructor + properties since secondary constructor requires non-null UUID for entityId
    val npc = NPC()
    npc.npcId = npcId
    npc.name = storedNPCName.takeUnless { it.isBlank() } ?: "New NPC"
    npc.displayTitle = storedNPCTitle
    if (storedInteractionHint.isNotBlank()) {
        npc.interactionHint = storedInteractionHint
    }
    if (storedDialogContent.isNotBlank()) {
        val pageId = UUID.randomUUID()
        val firstPage = DialogPage(pageId, storedNPCTitle, storedDialogContent)
        applyPageFieldsToNewPage(firstPage)
        npc.addPage(firstPage)
    }
    npc.isPreventCloseUntilLastPage = storedPreventCloseUntilLastPage
    npc.isFrozen = storedFrozen
    npc.isNonHostile = storedNonHostile
    npc.isInvulnerable = storedInvulnerable
    npc.isShowNameplate = storedShowNameplate
    npc.nameplateText = storedNameplateText.takeUnless { it.isBlank() }
    npc.isEnableIdleAnimation = storedEnableIdleAnimation
    storedSelectedIdleAnimation?.let { npc.selectedIdleAnimation = it }
    plugin.getNPCManager()?.addNPC(npc)
    pagePlayerRef.sendMessage(Message.raw("§aNPC created successfully!"))
    selectedNPCId = npcId.toString()
    doRebuild()
}

internal fun NPCAdminPage.handleSaveNPC(
    player: Player,
    data: NPCAdminData,
    ref: Ref<EntityStore>,
    store: Store<EntityStore>
) {
    val npcIdStr = selectedNPCId?.takeUnless { it.isBlank() } ?: data.SelectedNPCId?.takeUnless { it.isBlank() }
    if (npcIdStr == null) {
        pagePlayerRef.sendMessage(Message.raw("Please select an NPC first!"))
        return
    }
    try {
        val npcId = UUID.fromString(npcIdStr)
        val npc = plugin.getNPCManager()?.getNPC(npcId)
        if (npc == null) {
            pagePlayerRef.sendMessage(Message.raw("NPC not found!"))
            return
        }
        if (storedNPCName.isNotBlank()) npc.name = storedNPCName
        npc.displayTitle = storedNPCTitle
        npc.interactionHint = storedInteractionHint.takeUnless { it.trim().isEmpty() }
        npc.isPreventCloseUntilLastPage = storedPreventCloseUntilLastPage
        npc.isFrozen = storedFrozen
        npc.isNonHostile = storedNonHostile
        npc.isInvulnerable = storedInvulnerable
        npc.isShowNameplate = storedShowNameplate
        npc.nameplateText = storedNameplateText.takeUnless { it.isBlank() }
        npc.isEnableIdleAnimation = storedEnableIdleAnimation
        storedSelectedIdleAnimation?.let { npc.selectedIdleAnimation = it }

        var targetPage: DialogPage? = null
        val currentPageIdStr = selectedPageId?.takeUnless { it.isBlank() }
        if (currentPageIdStr != null) {
            try {
                targetPage = npc.getPage(UUID.fromString(currentPageIdStr))
            } catch (_: IllegalArgumentException) {
            }
        }
        if (targetPage == null) targetPage = npc.getFirstPage()

        if (targetPage != null) {
            targetPage.title = storedNPCTitle
            targetPage.content = storedDialogContent
            targetPage.nextButtonText = storedNextButtonText.takeUnless { it.trim().isEmpty() }
            targetPage.nextButtonCommand = storedNextButtonCommand.takeUnless { it.trim().isEmpty() }
            targetPage.previousButtonText = storedPreviousButtonText.takeUnless { it.trim().isEmpty() }
            targetPage.closeButtonText = storedCloseButtonText.takeUnless { it.trim().isEmpty() }
            targetPage.closeButtonCommand = storedCloseButtonCommand.takeUnless { it.trim().isEmpty() }
            targetPage.isEnablePreviousButton = storedEnablePreviousButton
            targetPage.customButton1Text = storedCustomButton1Text.takeUnless { it.trim().isEmpty() }
            targetPage.customButton1Command = storedCustomButton1Command.takeUnless { it.trim().isEmpty() }
            targetPage.isEnableCustomButton1 = storedEnableCustomButton1
            targetPage.customButton2Text = storedCustomButton2Text.takeUnless { it.trim().isEmpty() }
            targetPage.customButton2Command = storedCustomButton2Command.takeUnless { it.trim().isEmpty() }
            targetPage.isEnableCustomButton2 = storedEnableCustomButton2
        } else {
            val pageId = UUID.randomUUID()
            val newPage = DialogPage(pageId, storedNPCTitle, storedDialogContent)
            applyPageFieldsToNewPage(newPage)
            npc.addPage(newPage)
            if (npc.firstPageId == null) npc.firstPageId = pageId
            selectedPageId = pageId.toString()
        }

        plugin.getNPCManager()?.addNPC(npc)
        val entityId = npc.entityId
        if (entityId != null) {
            val entityStore = store.externalData as? EntityStore ?: return
            val world = entityStore.world
            if (world != null) {
                plugin.getNPCManager()?.addInteractionToEntity(
                    world.entityStore.getRefFromUUID(entityId),
                    world
                )
            }
        }
        pagePlayerRef.sendMessage(Message.raw("§aNPC saved successfully!"))
        doRebuild()
    } catch (_: IllegalArgumentException) {
        pagePlayerRef.sendMessage(Message.raw("Invalid NPC ID!"))
    }
}

internal fun NPCAdminPage.handleAddPage(player: Player, data: NPCAdminData) {
    val npcIdStr = (selectedNPCId?.takeUnless { it.isBlank() } ?: data.SelectedNPCId)
        ?.takeUnless { it == "(New NPC)" }
    if (npcIdStr.isNullOrBlank()) {
        val currentSel = selectedNPCId ?: "null"
        val dataSel = data.SelectedNPCId ?: "null"
        pagePlayerRef.sendMessage(Message.raw("Please select an NPC first! (Current selection: $currentSel, Data selection: $dataSel)"))
        return
    }
    try {
        val npcId = UUID.fromString(npcIdStr)
        val npc = plugin.getNPCManager()?.getNPC(npcId)
        if (npc == null) {
            pagePlayerRef.sendMessage(Message.raw("NPC not found! Selected NPC ID: $npcIdStr"))
            return
        }
        val pageId = UUID.randomUUID()
        val pageTitle = storedNPCTitle.takeUnless { it.isBlank() } ?: "New Page"
        val newPage = DialogPage(pageId, pageTitle, storedDialogContent)
        applyPageFieldsToNewPage(newPage)
        npc.addPage(newPage)
        if (npc.firstPageId == null) npc.firstPageId = pageId
        plugin.getNPCManager()?.addNPC(npc)
        selectedPageId = pageId.toString()
        pagePlayerRef.sendMessage(Message.raw("§aDialog page added!"))
        doRebuild()
    } catch (e: IllegalArgumentException) {
        pagePlayerRef.sendMessage(Message.raw("Invalid NPC ID: $npcIdStr Error: ${e.message}"))
    }
}

internal fun NPCAdminPage.handleDeleteNPC(player: Player, data: NPCAdminData) {
    val npcIdStr = selectedNPCId?.takeUnless { it.isBlank() }
    if (npcIdStr == null) {
        pagePlayerRef.sendMessage(Message.raw("Please select an NPC to delete first!"))
        return
    }
    try {
        val npcId = UUID.fromString(npcIdStr)
        val npc = plugin.getNPCManager()?.getNPC(npcId)
        if (npc == null) {
            pagePlayerRef.sendMessage(Message.raw("NPC not found!"))
            return
        }
        val npcName = npc.name ?: "Unnamed NPC"
        plugin.getNPCManager()?.removeNPC(npcId)
        selectedNPCId = null
        storedNPCName = ""
        storedNPCTitle = ""
        storedInteractionHint = ""
        storedDialogContent = ""
        pagePlayerRef.sendMessage(Message.raw("§aNPC deleted: $npcName"))
        doRebuild()
    } catch (_: IllegalArgumentException) {
        pagePlayerRef.sendMessage(Message.raw("Invalid NPC ID!"))
    }
}

internal fun NPCAdminPage.handleSelectEntity(
    player: Player,
    data: NPCAdminData,
    ref: Ref<EntityStore>,
    store: Store<EntityStore>
) {
    val entityIdStr = data.EntityId?.takeUnless { it.isBlank() } ?: return
    try {
        val entityUuid = UUID.fromString(entityIdStr)
        val npcIdStr = (selectedNPCId ?: data.SelectedNPCId)?.takeUnless { it.isBlank() }
        if (npcIdStr == null) {
            pagePlayerRef.sendMessage(Message.raw("Please select an NPC from the dropdown first!"))
            return
        }
        val npcId = UUID.fromString(npcIdStr)
        val npc = plugin.getNPCManager()?.getNPC(npcId)
        if (npc == null) {
            pagePlayerRef.sendMessage(Message.raw("NPC not found! Please select a valid NPC first."))
            return
        }
        npc.entityId = entityUuid
        npc.isFrozen = storedFrozen
        npc.isNonHostile = storedNonHostile
        npc.isInvulnerable = storedInvulnerable
        npc.isShowNameplate = storedShowNameplate
        npc.nameplateText = storedNameplateText.takeUnless { it.isBlank() }
        npc.isEnableIdleAnimation = storedEnableIdleAnimation
        storedSelectedIdleAnimation?.let { npc.selectedIdleAnimation = it }
        val entityStore = store.externalData as? EntityStore ?: return
        val world = entityStore.world
        val entityRef = world.entityStore.getRefFromUUID(entityUuid)
        if (entityRef != null && entityRef.isValid) {
            plugin.getNPCManager()?.addNPC(npc)
            plugin.getNPCManager()?.addInteractionToEntity(entityRef, world)
        }
        pagePlayerRef.sendMessage(Message.raw("§aEntity linked to NPC: ${npc.name}"))
        doRebuild()
    } catch (_: IllegalArgumentException) {
        pagePlayerRef.sendMessage(Message.raw("Invalid entity ID!"))
    }
}

internal fun NPCAdminPage.handleSelectAnimation(player: Player, data: NPCAdminData) {
    val animName = data.AnimationName?.takeUnless { it.isBlank() } ?: return
    storedSelectedIdleAnimation = animName
    val npcIdStr = selectedNPCId?.takeUnless { it.isBlank() }
    if (npcIdStr != null) {
        try {
            val npcId = UUID.fromString(npcIdStr)
            val npc = plugin.getNPCManager()?.getNPC(npcId)
            npc?.selectedIdleAnimation = animName
        } catch (_: IllegalArgumentException) {
        }
    }
    doRebuild()
}

internal fun NPCAdminPage.buildNPCDetails(
    commandBuilder: UICommandBuilder,
    eventBuilder: UIEventBuilder,
    ref: Ref<EntityStore>,
    store: Store<EntityStore>
) {
    val currentNPCId = selectedNPCId?.takeUnless { it.isBlank() }
    if (currentNPCId == null) {
        commandBuilder.set("#NPCName.Value", "")
        commandBuilder.set("#NPCTitle.Value", "")
        commandBuilder.set("#InteractionHint.Value", "")
        commandBuilder.set("#DialogContent.Value", "")
        commandBuilder.set("#NextButtonText.Value", "")
        commandBuilder.set("#NextButtonCommand.Value", "")
        commandBuilder.set("#PreviousButtonText.Value", "")
        commandBuilder.set("#CloseButtonText.Value", "")
        commandBuilder.set("#CloseButtonCommand.Value", "")
        commandBuilder.set("#PreventCloseUntilLastPage.Value", false)
        commandBuilder.set("#EnablePreviousButton.Value", true)
        commandBuilder.set("#Frozen.Value", false)
        commandBuilder.set("#NonHostile.Value", false)
        commandBuilder.set("#Invulnerable.Value", true)
        commandBuilder.set("#ShowNameplate.Value", false)
        commandBuilder.set("#NameplateText.Value", "")
        commandBuilder.set("#IdleAnimation.Value", false)
        storedNPCName = ""
        storedNPCTitle = ""
        storedInteractionHint = ""
        storedDialogContent = ""
        storedNextButtonText = ""
        storedNextButtonCommand = ""
        storedPreviousButtonText = ""
        storedCloseButtonText = ""
        storedCloseButtonCommand = ""
        storedPreventCloseUntilLastPage = false
        storedEnablePreviousButton = true
        storedFrozen = false
        storedNonHostile = false
        storedInvulnerable = true
        storedShowNameplate = false
        storedNameplateText = ""
        storedEnableIdleAnimation = false
        storedCustomButton1Text = ""
        storedCustomButton1Command = ""
        storedEnableCustomButton1 = false
        storedCustomButton2Text = ""
        storedCustomButton2Command = ""
        storedEnableCustomButton2 = false
        return
    }
    try {
        val npcId = UUID.fromString(currentNPCId)
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val name = npc.name ?: ""
        commandBuilder.set("#NPCName.Value", name)
        storedNPCName = name
        val title = npc.displayTitle ?: ""
        commandBuilder.set("#NPCTitle.Value", title)
        storedNPCTitle = title
        val interactionHint = npc.interactionHint ?: ""
        commandBuilder.set("#InteractionHint.Value", interactionHint)
        storedInteractionHint = interactionHint

        var selectedPage: DialogPage? = null
        val currentPageIdStr = selectedPageId?.takeUnless { it.isBlank() }
        if (currentPageIdStr != null) {
            try {
                selectedPage = npc.getPage(UUID.fromString(currentPageIdStr))
            } catch (_: IllegalArgumentException) {
            }
        }
        if (selectedPage == null) selectedPage = npc.getFirstPage()

        var content = ""
        if (selectedPage != null) {
            content = selectedPage.content ?: ""
            if (!selectedPage.title.isNullOrBlank()) {
                val pageTitle = selectedPage.title ?: ""
                commandBuilder.set("#NPCTitle.Value", pageTitle)
                storedNPCTitle = pageTitle
            }
            val nextBtnText = selectedPage.nextButtonText ?: ""
            commandBuilder.set("#NextButtonText.Value", nextBtnText)
            storedNextButtonText = nextBtnText
            val prevBtnText = selectedPage.previousButtonText ?: ""
            commandBuilder.set("#PreviousButtonText.Value", prevBtnText)
            storedPreviousButtonText = prevBtnText
            val closeBtnText = selectedPage.closeButtonText ?: ""
            commandBuilder.set("#CloseButtonText.Value", closeBtnText)
            storedCloseButtonText = closeBtnText
        }
        commandBuilder.set("#DialogContent.Value", content)
        storedDialogContent = content
        commandBuilder.set("#PreventCloseUntilLastPage.Value", npc.isPreventCloseUntilLastPage)
        storedPreventCloseUntilLastPage = npc.isPreventCloseUntilLastPage

        if (selectedPage != null) {
            val nextCmd = selectedPage.nextButtonCommand ?: ""
            commandBuilder.set("#NextButtonCommand.Value", nextCmd)
            storedNextButtonCommand = nextCmd
            val closeCmd = selectedPage.closeButtonCommand ?: ""
            commandBuilder.set("#CloseButtonCommand.Value", closeCmd)
            storedCloseButtonCommand = closeCmd
            commandBuilder.set("#EnablePreviousButton.Value", selectedPage.isEnablePreviousButton)
            storedEnablePreviousButton = selectedPage.isEnablePreviousButton
            val cb1Text = selectedPage.customButton1Text ?: ""
            commandBuilder.set("#CustomButton1Text.Value", cb1Text)
            storedCustomButton1Text = cb1Text
            val cb1Cmd = selectedPage.customButton1Command ?: ""
            commandBuilder.set("#CustomButton1Command.Value", cb1Cmd)
            storedCustomButton1Command = cb1Cmd
            commandBuilder.set("#EnableCustomButton1.Value", selectedPage.isEnableCustomButton1)
            storedEnableCustomButton1 = selectedPage.isEnableCustomButton1
            val cb2Text = selectedPage.customButton2Text ?: ""
            commandBuilder.set("#CustomButton2Text.Value", cb2Text)
            storedCustomButton2Text = cb2Text
            val cb2Cmd = selectedPage.customButton2Command ?: ""
            commandBuilder.set("#CustomButton2Command.Value", cb2Cmd)
            storedCustomButton2Command = cb2Cmd
            commandBuilder.set("#EnableCustomButton2.Value", selectedPage.isEnableCustomButton2)
            storedEnableCustomButton2 = selectedPage.isEnableCustomButton2
        } else {
            commandBuilder.set("#NextButtonCommand.Value", "")
            storedNextButtonCommand = ""
            commandBuilder.set("#CloseButtonCommand.Value", "")
            storedCloseButtonCommand = ""
            commandBuilder.set("#EnablePreviousButton.Value", true)
            storedEnablePreviousButton = true
            commandBuilder.set("#CustomButton1Text.Value", "")
            storedCustomButton1Text = ""
            commandBuilder.set("#CustomButton1Command.Value", "")
            storedCustomButton1Command = ""
            commandBuilder.set("#EnableCustomButton1.Value", false)
            storedEnableCustomButton1 = false
            commandBuilder.set("#CustomButton2Text.Value", "")
            storedCustomButton2Text = ""
            commandBuilder.set("#CustomButton2Command.Value", "")
            storedCustomButton2Command = ""
            commandBuilder.set("#EnableCustomButton2.Value", false)
            storedEnableCustomButton2 = false
        }

        commandBuilder.set("#Frozen.Value", npc.isFrozen)
        storedFrozen = npc.isFrozen
        commandBuilder.set("#NonHostile.Value", npc.isNonHostile)
        storedNonHostile = npc.isNonHostile
        commandBuilder.set("#Invulnerable.Value", npc.isInvulnerable)
        storedInvulnerable = npc.isInvulnerable
        commandBuilder.set("#ShowNameplate.Value", npc.isShowNameplate)
        storedShowNameplate = npc.isShowNameplate
        commandBuilder.set("#NameplateText.Value", npc.nameplateText ?: "")
        storedNameplateText = npc.nameplateText ?: ""
        commandBuilder.set("#IdleAnimation.Value", npc.isEnableIdleAnimation)
        storedEnableIdleAnimation = npc.isEnableIdleAnimation
        storedSelectedIdleAnimation = npc.selectedIdleAnimation

        val entityUuid = npc.entityId
        if (entityUuid != null) {
            buildAnimationList(commandBuilder, eventBuilder, store, entityUuid, npc.selectedIdleAnimation)
        }
    } catch (_: IllegalArgumentException) {
    }
}

internal fun NPCAdminPage.buildAnimationList(
    commandBuilder: UICommandBuilder,
    eventBuilder: UIEventBuilder,
    store: Store<EntityStore>,
    entityUuid: UUID,
    selectedAnimation: String?
) {
    try {
        val entityStore = store.externalData as? EntityStore ?: return
        val world = entityStore.world
        val entityRef = world.entityStore.getRefFromUUID(entityUuid)
        if (entityRef == null || !entityRef.isValid) return
        val entityWorldStore = entityRef.store ?: return
        val modelComponent = entityWorldStore.getComponent(entityRef, ModelComponent.getComponentType()) as? ModelComponent ?: return
        val model: Model = modelComponent.model ?: return
        @Suppress("UNCHECKED_CAST")
        val animationSetMap = model.animationSetMap as? Map<String, Any> ?: return
        commandBuilder.clear("#AnimationList")
        if (animationSetMap.isEmpty()) return
        val sortedAnimations = animationSetMap.keys.sortedWith(String.CASE_INSENSITIVE_ORDER)
        for ((animIndex, animationName) in sortedAnimations.withIndex()) {
            val escapedName = animationName.replace("\\", "\\\\").replace("\"", "\\\"")
            val buttonText = if (animationName == selectedAnimation) "* $escapedName" else escapedName
            val bgColor = if (animationName == selectedAnimation) "#4a90e2(1)" else "#2a2a2a(1)"
            val groupId = "AnimationGroup$animIndex"
            commandBuilder.appendInline(
                "#AnimationList",
                "Group #$groupId { LayoutMode: Left; Anchor: (Height: 30); Padding: (Bottom: 2); TextButton #AnimationButton$animIndex { Text: \"$buttonText\"; Anchor: (Height: 28, Width: 200); Style: (Default: (Background: (Color: $bgColor), LabelStyle: (TextColor: #ffffff(1))), Hovered: (Background: (Color: #3a3a3a(1)), LabelStyle: (TextColor: #ffffff(1)))); } }"
            )
            eventBuilder.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#$groupId #AnimationButton$animIndex",
                EventData.of("Action", "selectAnimation").append("AnimationName", animationName),
                false
            )
        }
    } catch (e: Exception) {
        (plugin.logger.at(Level.FINE).withCause(e) as HytaleLogger.Api)
            .log("Failed to load animations for entity")
    }
}

internal fun NPCAdminPage.buildEntityList(
    commandBuilder: UICommandBuilder,
    eventBuilder: UIEventBuilder,
    ref: Ref<EntityStore>,
    store: Store<EntityStore>
) {
    try {
        store.getComponent(ref, Player.getComponentType()) as? Player ?: return
        val transform = store.getComponent(ref, TransformComponent.getComponentType()) as? TransformComponent ?: return
        val playerPos = transform.position
        val nearbyEntities = TargetUtil.getAllEntitiesInSphere(playerPos, 5.0, store)
        commandBuilder.clear("#EntityList")
        var index = 0
        for (entityRef in nearbyEntities) {
            if (entityRef == null || !entityRef.isValid || Objects.equals(entityRef, ref)) continue
            try {
                val uuidComponent = store.getComponent(entityRef, UUIDComponent.getComponentType()) as? UUIDComponent ?: continue
                val entityUuid: UUID = uuidComponent.uuid
                var entityName = "Entity"
                var entityType = "Unknown"
                val entityPlayerRef = store.getComponent(entityRef, PlayerRef.getComponentType()) as? PlayerRef
                if (entityPlayerRef != null) {
                    entityName = "Player ${entityUuid.toString().substring(0, 8)}"
                    entityType = "Player"
                } else {
                    val model = store.getComponent(entityRef, ModelComponent.getComponentType()) as? ModelComponent
                    if (model != null && model.model != null) {
                        entityType = model.model.modelAssetId
                        entityName = entityType.substring(entityType.lastIndexOf('/') + 1)
                    }
                }
                val linkedNPC = plugin.getNPCManager()?.getNPCByEntityId(entityUuid)
                val linkStatus: String
                val buttonText: String
                if (linkedNPC != null) {
                    linkStatus = "Linked to: ${linkedNPC.name ?: "Unnamed NPC"}"
                    buttonText = "Re-link"
                } else {
                    linkStatus = "Not linked"
                    buttonText = "Link"
                }
                commandBuilder.append("#EntityList", "Pages/NPCDialog_EntityEntry.ui")
                commandBuilder.set("#EntityList[$index] #EntityName.Text", entityName)
                commandBuilder.set("#EntityList[$index] #EntityType.Text", entityType)
                commandBuilder.set("#EntityList[$index] #NPCLinkStatus.Text", linkStatus)
                commandBuilder.set("#EntityList[$index] #SelectButton.Text", buttonText)
                eventBuilder.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    "#EntityList[$index] #SelectButton",
                    EventData.of("Action", "selectEntity")
                        .append("EntityId", entityUuid.toString())
                        .append("@SelectedNPCId", "#NPCSelect.Value"),
                    false
                )
                index++
                if (index >= 50) break
            } catch (e: Exception) {
                (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                    .log("Failed to add entity to list")
            }
        }
        if (index == 0) {
            commandBuilder.appendInline(
                "#EntityList",
                "Label { Text: \"No entities nearby\"; Style: (TextColor: #96a9be, FontSize: 14, HorizontalAlignment: Center); Anchor: (Top: 20); }"
            )
        }
    } catch (e: Exception) {
        (plugin.logger.at(Level.SEVERE).withCause(e) as HytaleLogger.Api)
            .log("Failed to populate entity list")
    }
}

// Helper: apply all stored page fields to a newly created DialogPage.
internal fun NPCAdminPage.applyPageFieldsToNewPage(page: DialogPage) {
    page.nextButtonText = storedNextButtonText.takeUnless { it.isBlank() }
    page.nextButtonCommand = storedNextButtonCommand.takeUnless { it.isBlank() }
    page.previousButtonText = storedPreviousButtonText.takeUnless { it.isBlank() }
    page.closeButtonText = storedCloseButtonText.takeUnless { it.isBlank() }
    page.closeButtonCommand = storedCloseButtonCommand.takeUnless { it.isBlank() }
    page.isEnablePreviousButton = storedEnablePreviousButton
    page.customButton1Text = storedCustomButton1Text.takeUnless { it.isBlank() }
    page.customButton1Command = storedCustomButton1Command.takeUnless { it.isBlank() }
    page.isEnableCustomButton1 = storedEnableCustomButton1
    page.customButton2Text = storedCustomButton2Text.takeUnless { it.isBlank() }
    page.customButton2Command = storedCustomButton2Command.takeUnless { it.isBlank() }
    page.isEnableCustomButton2 = storedEnableCustomButton2
}
