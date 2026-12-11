package com.hytale.npcdialog.manager

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.hypixel.hytale.component.ArchetypeChunk
import com.hypixel.hytale.component.CommandBuffer
import com.hypixel.hytale.component.Ref
import com.hypixel.hytale.component.Store
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore
import com.hypixel.hytale.logger.HytaleLogger
import com.hypixel.hytale.server.core.HytaleServer
import java.util.concurrent.TimeUnit
import com.hypixel.hytale.protocol.AnimationSlot
import com.hypixel.hytale.protocol.InteractionType
import com.hypixel.hytale.server.core.asset.type.model.config.Model
import com.hypixel.hytale.server.core.entity.AnimationUtils
import com.hypixel.hytale.server.core.entity.Frozen
import com.hypixel.hytale.server.core.entity.UUIDComponent
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate
import com.hypixel.hytale.server.core.modules.entity.component.Interactable
import com.hypixel.hytale.server.core.modules.entity.component.Invulnerable
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent
import com.hypixel.hytale.server.core.modules.interaction.Interactions
import com.hypixel.hytale.server.core.universe.Universe
import com.hypixel.hytale.server.core.universe.world.World
import com.hytale.npcdialog.NPCDialogPlugin
import com.hytale.npcdialog.model.DialogAnswer
import com.hytale.npcdialog.model.DialogPage
import com.hytale.npcdialog.model.NPC
import com.hytale.npcdialog.model.QuestRequirement
import com.hytale.npcdialog.model.QuestReward
import com.hytale.npcdialog.util.DialogTextFormatter
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException
import java.nio.file.Files
import java.util.ArrayList
import java.util.HashMap
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.logging.Level

class NPCManager(private val plugin: NPCDialogPlugin) {

    private val npcs: ConcurrentHashMap<UUID, NPC> = ConcurrentHashMap()
    private val npcsByEntityId: ConcurrentHashMap<UUID, NPC> = ConcurrentHashMap()

    @Throws(IOException::class)
    fun loadNPCs() {
        val npcsDir = plugin.dataDirectory.resolve("npcs")
        if (!Files.exists(npcsDir)) {
            Files.createDirectories(npcsDir)
        }

        val npcsFile = npcsDir.resolve("npcs.json")
        if (!Files.exists(npcsFile)) {
            createDefaultNPCs(npcsFile.toFile())
        }

        FileReader(npcsFile.toFile()).use { reader ->
            val json = JsonParser.parseReader(reader).asJsonObject
            val npcsArray = json.getAsJsonArray("npcs")
            npcs.clear()
            npcsByEntityId.clear()
            for (element in npcsArray) {
                val npc = deserializeNPC(element.asJsonObject)
                npcs[npc.npcId!!] = npc // npcId must be set before deserialization completes
                npc.entityId?.let { npcsByEntityId[it] = npc }
            }
            plugin.logger.at(Level.INFO).log("Loaded ${npcs.size} NPCs")
        }
    }

    @Throws(IOException::class)
    fun saveNPCs() {
        val npcsFile = plugin.dataDirectory.resolve("npcs").resolve("npcs.json")
        val gson = GsonBuilder().setPrettyPrinting().create()
        val root = JsonObject()
        val npcsArray = JsonArray()
        for (npc in npcs.values) {
            npcsArray.add(serializeNPC(npc))
        }
        root.add("npcs", npcsArray)
        FileWriter(npcsFile.toFile()).use { writer ->
            gson.toJson(root, writer)
        }
    }

    fun getNPC(npcId: UUID): NPC? = npcs[npcId]

    fun getNPCByEntityId(entityId: UUID): NPC? = npcsByEntityId[entityId]

    fun getAllNPCs(): Map<UUID, NPC> = HashMap(npcs)

    fun addNPC(npc: NPC) {
        npcs[npc.npcId!!] = npc // npcId must be set before calling addNPC
        npc.entityId?.let { npcsByEntityId[it] = npc }
        try {
            saveNPCs()
        } catch (e: IOException) {
            (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                .log("Failed to save NPCs after adding NPC")
        }
    }

    fun removeNPC(npcId: UUID) {
        val npc = npcs.remove(npcId)
        val entityId = npc?.entityId
        if (entityId != null) {
            npcsByEntityId.remove(entityId)
            removeInteractionFromEntity(entityId)
        }
        try {
            saveNPCs()
        } catch (e: IOException) {
            (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                .log("Failed to save NPCs after removing NPC")
        }
    }

    fun updateNPC(npc: NPC) {
        npcs[npc.npcId!!] = npc // npcId must be set before calling updateNPC
        npc.entityId?.let { npcsByEntityId[it] = npc }
        try {
            saveNPCs()
        } catch (e: IOException) {
            (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                .log("Failed to save NPCs after updating NPC")
        }
    }

    fun addInteractionToEntity(entityRef: Ref<*>?, world: World) {
        if (entityRef?.isValid() != true) return
        val validRef = entityRef
        world.execute {
            val worldStore = world.entityStore.store
            val animationToPlay = arrayOfNulls<String>(1)
            @Suppress("UNCHECKED_CAST")
            val animationRef = arrayOfNulls<Ref<EntityStore>>(1)
            try {
              worldStore.forEachEntityParallel(UUIDComponent.getComponentType()) { index, archetypeChunk, commandBuffer ->
                val ref = (archetypeChunk as ArchetypeChunk).getReferenceTo(index)
                val uuidComp = (commandBuffer as CommandBuffer).getComponent(ref, UUIDComponent.getComponentType()) as? UUIDComponent
                if (uuidComp != null && ref.equals(validRef)) {
                    val entityNPC = getNPCByEntityId(uuidComp.uuid)
                    if (commandBuffer.getComponent(ref, Interactable.getComponentType()) == null) {
                        commandBuffer.putComponent(ref, Interactable.getComponentType(), Interactable.INSTANCE)
                    }

                    var interactions = commandBuffer.getComponent(ref, Interactions.getComponentType()) as? Interactions
                    if (interactions == null) {
                        interactions = Interactions()
                        commandBuffer.putComponent(ref, Interactions.getComponentType(), interactions)
                    }

                    for (interactionType in InteractionType.values()) {
                        if (interactions.getInteractionId(interactionType) != null &&
                            interactions.getInteractionId(interactionType) != "NPCDialog") {
                            @Suppress("NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")
                            interactions.setInteractionId(interactionType, null as String)
                        }
                    }

                    val rootInteractionId = "NPCDialog"
                    interactions.setInteractionId(InteractionType.Use, rootInteractionId)
                    val hint = entityNPC?.interactionHint
                    val hintText = if (!hint.isNullOrBlank()) {
                        DialogTextFormatter.stripFormatting(hint)
                    } else {
                        "Press F to interact"
                    }
                    interactions.setInteractionHint(hintText)

                    if (entityNPC != null) {
                        if (entityNPC.isInvulnerable) {
                            if (commandBuffer.getComponent(ref, Invulnerable.getComponentType()) == null) {
                                commandBuffer.putComponent(ref, Invulnerable.getComponentType(), Invulnerable.INSTANCE)
                            }
                        } else if (commandBuffer.getComponent(ref, Invulnerable.getComponentType()) != null) {
                            commandBuffer.removeComponent(ref, Invulnerable.getComponentType())
                        }

                        try {
                            val frozenType = Frozen.getComponentType()
                            val frozenComp = commandBuffer.getComponent(ref, frozenType) as? Frozen
                            if (entityNPC.isFrozen) {
                                if (frozenComp == null) {
                                    commandBuffer.putComponent(ref, frozenType, Frozen.get())
                                }
                            } else if (frozenComp != null) {
                                commandBuffer.removeComponent(ref, frozenType)
                            }
                        } catch (e: Exception) {
                            (plugin.logger.at(Level.FINE).withCause(e) as HytaleLogger.Api)
                                .log("Frozen component not available for entity: ${uuidComp.uuid}")
                        }

                        // isNonHostile: no action currently (kept for future use)

                        if (entityNPC.isEnableIdleAnimation) {
                            try {
                                var idleAnimationName = entityNPC.selectedIdleAnimation
                                if (idleAnimationName == null || idleAnimationName.trim().isEmpty()) {
                                    idleAnimationName = entityNPC.detectedIdleAnimation
                                }

                                if (idleAnimationName == null || idleAnimationName.trim().isEmpty()) {
                                    val modelComponent = commandBuffer.getComponent(ref, ModelComponent.getComponentType()) as? ModelComponent
                                    if (modelComponent != null) {
                                        val model: Model? = modelComponent.model
                                        if (model != null) {
                                            val animationSetMap = model.animationSetMap
                                            if (animationSetMap != null) {
                                                val possibleIdleNames = arrayOf("Idle", "idle", "IDLE", "IdleAnimation", "idle_animation")
                                                for (idleName in possibleIdleNames) {
                                                    if (animationSetMap.containsKey(idleName)) {
                                                        idleAnimationName = idleName
                                                        break
                                                    }
                                                }

                                                if (idleAnimationName == null) {
                                                    val iter = animationSetMap.keys.iterator()
                                                    while (iter.hasNext()) {
                                                        val animationName = iter.next() as String
                                                        val lowerName = animationName.lowercase()
                                                        if (lowerName.contains("idle") && !lowerName.contains("nonidle")) {
                                                            idleAnimationName = animationName
                                                            break
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (idleAnimationName != null && !idleAnimationName.trim().isEmpty()) {
                                    val modelComponent2 = commandBuffer.getComponent(ref, ModelComponent.getComponentType()) as? ModelComponent
                                    var animationExists = false
                                    if (modelComponent2 != null) {
                                        val model: Model? = modelComponent2.model
                                        if (model != null) {
                                            val animationSetMap = model.animationSetMap
                                            if (animationSetMap != null) {
                                                animationExists = animationSetMap.containsKey(idleAnimationName)
                                            }
                                        }
                                    }

                                    if (animationExists) {
                                        animationToPlay[0] = idleAnimationName
                                        @Suppress("UNCHECKED_CAST")
                                        animationRef[0] = ref as Ref<EntityStore>
                                        entityNPC.detectedIdleAnimation = idleAnimationName
                                    } else {
                                        entityNPC.detectedIdleAnimation = null
                                        plugin.logger.at(Level.FINE).log("Idle animation '%s' does not exist for entity model, skipping", idleAnimationName)
                                    }
                                }
                            } catch (e: Exception) {
                                (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                                    .log("Failed to set idle animation for entity: ${uuidComp.uuid}")
                            }
                        }

                        try {
                            val nameplateType = Nameplate.getComponentType()
                            val nt = entityNPC.nameplateText
                            val nm = entityNPC.name
                            val text = if (entityNPC.isShowNameplate) {
                                if (!nt.isNullOrEmpty()) {
                                    nt
                                } else if (!nm.isNullOrEmpty()) {
                                    nm
                                } else {
                                    "NPC"
                                }
                            } else {
                                ""
                            }
                            val nameplate = commandBuffer.getComponent(ref, nameplateType) as? Nameplate
                            if (nameplate != null) {
                                nameplate.setText(text)
                            } else {
                                val newNp = Nameplate()
                                newNp.setText(text)
                                commandBuffer.putComponent(ref, nameplateType, newNp)
                            }
                        } catch (e: Exception) {
                            (plugin.logger.at(Level.FINE).withCause(e) as HytaleLogger.Api)
                                .log("Nameplate component not available for entity: ${uuidComp.uuid}")
                        }
                    } else if (commandBuffer.getComponent(ref, Invulnerable.getComponentType()) == null) {
                        commandBuffer.putComponent(ref, Invulnerable.getComponentType(), Invulnerable.INSTANCE)
                    }
                }
            }
            } catch (e: IllegalStateException) {
                // The Store's ParallelTask is already running (another NPC setup is in flight).
                // Retry this entity after a short delay so it still gets its interaction configured.
                HytaleServer.get().getTaskScheduler().schedule({
                    addInteractionToEntity(validRef, world)
                }, 200L, TimeUnit.MILLISECONDS)
                return@execute
            }
            if (animationToPlay[0] != null && animationRef[0]?.isValid() == true) {
                try {
                    @Suppress("UNCHECKED_CAST")
                    AnimationUtils.playAnimation(animationRef[0] as Ref<EntityStore>, AnimationSlot.Status, animationToPlay[0], false, worldStore)
                } catch (e: Exception) {
                    (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                        .log("Failed to play idle animation for entity")
                }
            }
        }
    }

    fun removeInteractionFromEntity(entityUuid: UUID) {
        val universe = Universe.get()
        if (universe == null) {
            plugin.logger.at(Level.WARNING).log("Cannot remove NPC interactions: Universe not available")
            return
        }

        val worlds: MutableList<World> = ArrayList()
        val defaultWorld = universe.defaultWorld
        if (defaultWorld != null) {
            worlds.add(defaultWorld)
        }

        val namedDefault = universe.getWorld("default")
        if (namedDefault != null && !worlds.contains(namedDefault)) {
            worlds.add(namedDefault)
        }

        val allWorlds = universe.worlds
        if (allWorlds != null) {
            for (world in allWorlds.values) {
                if (!worlds.contains(world)) {
                    worlds.add(world)
                }
            }
        }

        for (world in worlds) {
            val finalWorld = world
            finalWorld.execute {
                val entityRef = finalWorld.entityStore.getRefFromUUID(entityUuid)
                if (entityRef != null && entityRef.isValid()) {
                    val store = finalWorld.entityStore.store
                    try {
                        store.forEachEntityParallel(UUIDComponent.getComponentType()) { index, archetypeChunk, commandBuffer ->
                        val ref = (archetypeChunk as ArchetypeChunk).getReferenceTo(index)
                        val uuidComp = (commandBuffer as CommandBuffer).getComponent(ref, UUIDComponent.getComponentType()) as? UUIDComponent
                        if (uuidComp != null && uuidComp.uuid == entityUuid) {
                            var interactions = commandBuffer.getComponent(ref, Interactions.getComponentType()) as? Interactions
                            var wasOurInteraction = false
                            if (interactions != null) {
                                val interactionId = interactions.getInteractionId(InteractionType.Use)
                                if ("NPCDialog" == interactionId) {
                                    wasOurInteraction = true
                                    @Suppress("NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")
                                    interactions.setInteractionId(InteractionType.Use, null as String)
                                    @Suppress("NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")
                                    interactions.setInteractionHint(null as String)
                                    var hasOtherInteractionTypes = false
                                    for (type in InteractionType.values()) {
                                        if (type != InteractionType.Use && interactions.getInteractionId(type) != null) {
                                            hasOtherInteractionTypes = true
                                            break
                                        }
                                    }
                                    if (!hasOtherInteractionTypes) {
                                        commandBuffer.removeComponent(ref, Interactions.getComponentType())
                                        interactions = null
                                    }
                                }
                            }

                            if (wasOurInteraction) {
                                val remainingInteractions = commandBuffer.getComponent(ref, Interactions.getComponentType()) as? Interactions
                                var shouldRemoveInteractable = false
                                if (remainingInteractions == null) {
                                    shouldRemoveInteractable = true
                                } else {
                                    val useInteractionId = remainingInteractions.getInteractionId(InteractionType.Use)
                                    if (useInteractionId == null || useInteractionId.trim().isEmpty()) {
                                        var hasAnyInteraction = false
                                        for (typex in InteractionType.values()) {
                                            if (remainingInteractions.getInteractionId(typex) != null) {
                                                hasAnyInteraction = true
                                                break
                                            }
                                        }
                                        if (!hasAnyInteraction) {
                                            shouldRemoveInteractable = true
                                        }
                                    }
                                }

                                if (shouldRemoveInteractable) {
                                    if (commandBuffer.getComponent(ref, Interactable.getComponentType()) != null) {
                                        commandBuffer.removeComponent(ref, Interactable.getComponentType())
                                    }
                                    if (commandBuffer.getComponent(ref, Invulnerable.getComponentType()) != null) {
                                        commandBuffer.removeComponent(ref, Invulnerable.getComponentType())
                                    }
                                }
                            }

                            plugin.logger.at(Level.INFO)
                                .log("Removed interactions from entity: $entityUuid in world: ${finalWorld.name}")
                        }
                    }
                    } catch (e: IllegalStateException) {
                        val retryUuid = entityUuid
                        HytaleServer.get().getTaskScheduler().schedule({
                            removeInteractionFromEntity(retryUuid)
                        }, 200L, TimeUnit.MILLISECONDS)
                    }
                }
            }
        }
    }

    fun restoreInteractionsForAllNPCs() {
        val universe = Universe.get()
        if (universe == null) {
            plugin.logger.at(Level.WARNING).log("Cannot restore NPC interactions: Universe not available")
            return
        }

        val worlds: MutableList<World> = ArrayList()
        val defaultWorld = universe.defaultWorld
        if (defaultWorld != null) {
            worlds.add(defaultWorld)
        }

        val namedDefault = universe.getWorld("default")
        if (namedDefault != null && !worlds.contains(namedDefault)) {
            worlds.add(namedDefault)
        }

        if (worlds.isEmpty()) {
            val allWorlds = universe.worlds
            if (allWorlds != null) {
                worlds.addAll(allWorlds.values)
            }
        }

        if (worlds.isEmpty()) {
            plugin.logger.at(Level.WARNING).log("Cannot restore NPC interactions: No worlds found")
            return
        }

        var restoredCount = 0
        var notFoundCount = 0

        for (npc in npcs.values) {
            val npcEntityId = npc.entityId ?: continue

            var found = false
            for (world in worlds) {
                val entityRef = world.entityStore.getRefFromUUID(npcEntityId)
                if (entityRef != null && entityRef.isValid()) {
                    addInteractionToEntity(entityRef, world)
                    restoredCount++
                    plugin.logger.at(Level.INFO)
                        .log("Restored interactions for NPC: ${npc.name} (Entity: ${npc.entityId}) in world: ${world.name}")
                    found = true
                    break
                }
            }

            if (!found) {
                notFoundCount++
                plugin.logger.at(Level.WARNING)
                    .log("Could not find entity for NPC: ${npc.name} (Entity UUID: ${npc.entityId}) in any world - entity may be in an unloaded chunk or may have been removed")
            }
        }

        plugin.logger.at(Level.INFO).log(
            "Restored interactions for $restoredCount NPC entities" +
                if (notFoundCount > 0) " ($notFoundCount entities not found - may be in unloaded chunks)" else ""
        )
    }

    private fun deserializeNPC(json: JsonObject): NPC {
        val npc = NPC()
        npc.npcId = UUID.fromString(json.get("npcId").asString)
        if (json.has("entityId") && !json.get("entityId").isJsonNull) {
            npc.entityId = UUID.fromString(json.get("entityId").asString)
        }

        npc.name = json.get("name").asString
        npc.displayTitle = if (json.has("displayTitle")) json.get("displayTitle").asString else ""
        npc.isPreventCloseUntilLastPage = json.has("preventCloseUntilLastPage") && json.get("preventCloseUntilLastPage").asBoolean
        npc.isFrozen = json.has("frozen") && json.get("frozen").asBoolean
        npc.isNonHostile = json.has("nonHostile") && json.get("nonHostile").asBoolean
        npc.isInvulnerable = if (json.has("invulnerable")) json.get("invulnerable").asBoolean else true

        npc.isEnableIdleAnimation = when {
            json.has("enableIdleAnimation") -> json.get("enableIdleAnimation").asBoolean
            json.has("idleAnimation") && !json.get("idleAnimation").isJsonNull -> true
            else -> false
        }

        if (json.has("detectedIdleAnimation") && !json.get("detectedIdleAnimation").isJsonNull) {
            npc.detectedIdleAnimation = json.get("detectedIdleAnimation").asString
        }

        if (json.has("selectedIdleAnimation") && !json.get("selectedIdleAnimation").isJsonNull) {
            npc.selectedIdleAnimation = json.get("selectedIdleAnimation").asString
        }

        if (json.has("interactionHint") && !json.get("interactionHint").isJsonNull) {
            npc.interactionHint = json.get("interactionHint").asString
        }

        npc.isShowNameplate = json.has("showNameplate") && json.get("showNameplate").asBoolean

        if (json.has("nameplateText") && !json.get("nameplateText").isJsonNull) {
            npc.nameplateText = json.get("nameplateText").asString
        }

        if (json.has("npcPrerequisiteFailureMessage") && !json.get("npcPrerequisiteFailureMessage").isJsonNull) {
            npc.npcPrerequisiteFailureMessage = json.get("npcPrerequisiteFailureMessage").asString
        }

        if (json.has("requirementsNotMetTitle") && !json.get("requirementsNotMetTitle").isJsonNull) {
            npc.requirementsNotMetTitle = json.get("requirementsNotMetTitle").asString
        }

        if (json.has("pages")) {
            val pagesArray = json.getAsJsonArray("pages")
            val requirementPageId = UUID(0L, 0L)
            for (pageElement in pagesArray) {
                val pageJson = pageElement.asJsonObject
                val pageId = UUID.fromString(pageJson.get("pageId").asString)
                if (pageId != requirementPageId) {
                    npc.addPage(deserializeDialogPage(pageJson))
                }
            }
        }

        if (json.has("requirementPage") && !json.get("requirementPage").isJsonNull) {
            npc.requirementPage = deserializeDialogPage(json.getAsJsonObject("requirementPage"))
        }

        if (json.has("finishedPage") && !json.get("finishedPage").isJsonNull) {
            npc.finishedPage = deserializeDialogPage(json.getAsJsonObject("finishedPage"))
        }

        if (json.has("firstPageId") && !json.get("firstPageId").isJsonNull) {
            npc.firstPageId = UUID.fromString(json.get("firstPageId").asString)
        }

        return npc
    }

    private fun deserializeDialogPage(json: JsonObject): DialogPage {
        val page = DialogPage()
        page.pageId = UUID.fromString(json.get("pageId").asString)
        page.title = if (json.has("title")) json.get("title").asString else ""
        page.content = if (json.has("content")) json.get("content").asString else ""
        page.nextButtonText = if (json.has("nextButtonText")) json.get("nextButtonText").asString else null
        page.nextButtonCommand = if (json.has("nextButtonCommand")) json.get("nextButtonCommand").asString else null
        page.previousButtonText = if (json.has("previousButtonText")) json.get("previousButtonText").asString else null
        page.closeButtonText = if (json.has("closeButtonText")) json.get("closeButtonText").asString else null
        page.closeButtonCommand = if (json.has("closeButtonCommand")) json.get("closeButtonCommand").asString else null
        page.isEnablePreviousButton = if (json.has("enablePreviousButton")) json.get("enablePreviousButton").asBoolean else true
        page.customButton1Text = if (json.has("customButton1Text")) json.get("customButton1Text").asString else null
        page.customButton1Command = if (json.has("customButton1Command")) json.get("customButton1Command").asString else null
        page.isEnableCustomButton1 = if (json.has("enableCustomButton1")) json.get("enableCustomButton1").asBoolean else false
        page.customButton2Text = if (json.has("customButton2Text")) json.get("customButton2Text").asString else null
        page.customButton2Command = if (json.has("customButton2Command")) json.get("customButton2Command").asString else null
        page.isEnableCustomButton2 = if (json.has("enableCustomButton2")) json.get("enableCustomButton2").asBoolean else false
        page.isNextButtonLast = if (json.has("isNextButtonLast")) json.get("isNextButtonLast").asBoolean else false
        page.isPreviousButtonLast = if (json.has("isPreviousButtonLast")) json.get("isPreviousButtonLast").asBoolean else false
        page.isCloseButtonLast = if (json.has("isCloseButtonLast")) json.get("isCloseButtonLast").asBoolean else false
        page.isCustomButton1Last = if (json.has("isCustomButton1Last")) json.get("isCustomButton1Last").asBoolean else false
        page.isCustomButton2Last = if (json.has("isCustomButton2Last")) json.get("isCustomButton2Last").asBoolean else false

        deserializeButtonRequirement(json, page, "next")
        deserializeButtonRequirement(json, page, "previous")
        deserializeButtonRequirement(json, page, "close")
        deserializeButtonRequirement(json, page, "customButton1")
        deserializeButtonRequirement(json, page, "customButton2")
        deserializeButtonReward(json, page, "next")
        deserializeButtonReward(json, page, "previous")
        deserializeButtonReward(json, page, "close")
        deserializeButtonReward(json, page, "customButton1")
        deserializeButtonReward(json, page, "customButton2")

        if (json.has("answers")) {
            val answersArray = json.getAsJsonArray("answers")
            for (answerElement in answersArray) {
                val answerJson = answerElement.asJsonObject
                val answer = DialogAnswer()
                answer.answerId = UUID.fromString(answerJson.get("answerId").asString)
                answer.text = answerJson.get("text").asString
                if (answerJson.has("nextPageId") && !answerJson.get("nextPageId").isJsonNull) {
                    answer.nextPageId = UUID.fromString(answerJson.get("nextPageId").asString)
                }
                if (answerJson.has("command") && !answerJson.get("command").isJsonNull) {
                    answer.command = answerJson.get("command").asString
                }
                page.addAnswer(answer)
            }
        }

        return page
    }

    private fun deserializeButtonRequirement(json: JsonObject, page: DialogPage, buttonName: String) {
        val key = "${buttonName}ButtonRequirement"
        if (!json.has(key)) return

        val requirementJson = json.getAsJsonObject(key)
        val requirement = QuestRequirement()

        if (requirementJson.has("itemRequirements")) {
            val npcPrereqsArray = requirementJson.getAsJsonArray("itemRequirements")
            for (npcPrereqElement in npcPrereqsArray) {
                if (npcPrereqElement.isJsonObject) {
                    val reqJson = npcPrereqElement.asJsonObject
                    val reqId = if (reqJson.has("itemId")) reqJson.get("itemId").asString else ""
                    val quantity = if (reqJson.has("quantity")) reqJson.get("quantity").asInt else 1
                    val consume = if (reqJson.has("consume")) reqJson.get("consume").asBoolean else true
                    if (reqId.isNotEmpty() && quantity > 0) {
                        requirement.addItemRequirement(QuestRequirement.ItemRequirement(reqId, quantity, consume))
                    }
                }
            }
        } else if (requirementJson.has("requiredItemId")) {
            val itemId = requirementJson.get("requiredItemId").asString
            val quantity = if (requirementJson.has("requiredItemQuantity")) requirementJson.get("requiredItemQuantity").asInt else 1
            val consume = if (requirementJson.has("consumeItems")) requirementJson.get("consumeItems").asBoolean else true
            if (itemId.isNotEmpty() && quantity > 0) {
                requirement.addItemRequirement(QuestRequirement.ItemRequirement(itemId, quantity, consume))
            }
        }

        if (requirementJson.has("customRequirements")) {
            val npcPrereqsArray = requirementJson.getAsJsonArray("customRequirements")
            for (npcPrereqElement in npcPrereqsArray) {
                if (npcPrereqElement.isJsonObject) {
                    val reqJson = npcPrereqElement.asJsonObject
                    val reqId = if (reqJson.has("requirementId")) reqJson.get("requirementId").asString else ""
                    val amount = if (reqJson.has("amount")) reqJson.get("amount").asDouble else 0.0
                    if (reqId.isNotEmpty()) {
                        requirement.addCustomRequirement(QuestRequirement.CustomRequirement(reqId, amount))
                    }
                }
            }
        } else if (requirementJson.has("customRequirementIds")) {
            val npcPrereqsArray = requirementJson.getAsJsonArray("customRequirementIds")
            for (npcPrereqElement in npcPrereqsArray) {
                if (npcPrereqElement.isJsonPrimitive) {
                    requirement.addCustomRequirementId(npcPrereqElement.asString)
                }
            }
        }

        if (requirementJson.has("requiredNPCPrerequisiteIds")) {
            val npcPrereqsArray = requirementJson.getAsJsonArray("requiredNPCPrerequisiteIds")
            for (npcPrereqElement in npcPrereqsArray) {
                if (npcPrereqElement.isJsonPrimitive) {
                    try {
                        val npcPrereqId = UUID.fromString(npcPrereqElement.asString)
                        requirement.addNPCPrerequisiteId(npcPrereqId)
                    } catch (e: IllegalArgumentException) {
                        // skip invalid UUID
                    }
                }
            }
        } else if (requirementJson.has("requiredNPCPrerequisiteId") && !requirementJson.get("requiredNPCPrerequisiteId").isJsonNull) {
            try {
                val npcPrereqId = UUID.fromString(requirementJson.get("requiredNPCPrerequisiteId").asString)
                requirement.addNPCPrerequisiteId(npcPrereqId)
            } catch (e: IllegalArgumentException) {
                // skip invalid UUID
            }
        }

        if (requirement.hasAnyRequirements()) {
            page.setButtonRequirement(buttonName, requirement)
        }
    }

    private fun deserializeButtonReward(json: JsonObject, page: DialogPage, buttonName: String) {
        val key = "${buttonName}ButtonReward"
        if (!json.has(key)) return

        val rewardJson = json.getAsJsonObject(key)
        val reward = QuestReward()

        if (rewardJson.has("itemRewards")) {
            val consoleCommandsArray = rewardJson.getAsJsonArray("itemRewards")
            for (commandElement in consoleCommandsArray) {
                if (commandElement.isJsonObject) {
                    val customRewardJson = commandElement.asJsonObject
                    val rewardId = if (customRewardJson.has("itemId")) customRewardJson.get("itemId").asString else ""
                    val quantity = if (customRewardJson.has("quantity")) customRewardJson.get("quantity").asInt else 1
                    if (rewardId.isNotEmpty() && quantity > 0) {
                        reward.addItemReward(QuestReward.ItemReward(rewardId, quantity))
                    }
                }
            }
        }

        if (rewardJson.has("customRewards")) {
            val consoleCommandsArray = rewardJson.getAsJsonArray("customRewards")
            for (commandElement in consoleCommandsArray) {
                if (commandElement.isJsonObject) {
                    val customRewardJson = commandElement.asJsonObject
                    val rewardId = if (customRewardJson.has("rewardId")) customRewardJson.get("rewardId").asString else ""
                    val amount = if (customRewardJson.has("amount")) customRewardJson.get("amount").asDouble else 0.0
                    if (rewardId.isNotEmpty() && amount > 0.0) {
                        reward.addCustomReward(QuestReward.CustomReward(rewardId, amount))
                    }
                }
            }
        }

        if (rewardJson.has("consoleCommands")) {
            val consoleCommandsArray = rewardJson.getAsJsonArray("consoleCommands")
            for (commandElement in consoleCommandsArray) {
                if (commandElement.isJsonPrimitive && commandElement.asJsonPrimitive.isString) {
                    val command = commandElement.asString
                    if (command != null && !command.trim().isEmpty()) {
                        reward.addConsoleCommand(command)
                    }
                }
            }
        }

        if (reward.hasAnyRewards()) {
            page.setButtonReward(buttonName, reward)
        }
    }

    private fun serializeNPC(npc: NPC): JsonObject {
        val json = JsonObject()
        json.addProperty("npcId", npc.npcId!!.toString()) // npcId is guaranteed non-null for stored NPCs
        val entityId = npc.entityId
        if (entityId != null) {
            json.addProperty("entityId", entityId.toString())
        }

        json.addProperty("name", npc.name)
        json.addProperty("displayTitle", npc.displayTitle)
        json.addProperty("preventCloseUntilLastPage", npc.isPreventCloseUntilLastPage)
        json.addProperty("frozen", npc.isFrozen)
        json.addProperty("nonHostile", npc.isNonHostile)
        json.addProperty("invulnerable", npc.isInvulnerable)
        json.addProperty("enableIdleAnimation", npc.isEnableIdleAnimation)

        val detectedIdleAnimation = npc.detectedIdleAnimation
        if (!detectedIdleAnimation.isNullOrBlank()) {
            json.addProperty("detectedIdleAnimation", detectedIdleAnimation)
        }

        val selectedIdleAnimation = npc.selectedIdleAnimation
        if (!selectedIdleAnimation.isNullOrBlank()) {
            json.addProperty("selectedIdleAnimation", selectedIdleAnimation)
        }

        val interactionHint = npc.interactionHint
        if (!interactionHint.isNullOrBlank()) {
            json.addProperty("interactionHint", interactionHint)
        }

        if (npc.isShowNameplate) {
            json.addProperty("showNameplate", true)
        }

        val nameplateText = npc.nameplateText
        if (!nameplateText.isNullOrBlank()) {
            json.addProperty("nameplateText", nameplateText)
        }

        val npcPrerequisiteFailureMessage = npc.npcPrerequisiteFailureMessage
        if (!npcPrerequisiteFailureMessage.isNullOrBlank()) {
            json.addProperty("npcPrerequisiteFailureMessage", npcPrerequisiteFailureMessage)
        }

        val requirementsNotMetTitle = npc.requirementsNotMetTitle
        if (!requirementsNotMetTitle.isNullOrBlank()) {
            json.addProperty("requirementsNotMetTitle", requirementsNotMetTitle)
        }

        val requirementPage = npc.requirementPage
        if (requirementPage != null) {
            json.add("requirementPage", serializeDialogPage(requirementPage))
        }

        val finishedPage = npc.finishedPage
        if (finishedPage != null) {
            json.add("finishedPage", serializeDialogPage(finishedPage))
        }

        val pagesArray = JsonArray()
        val requirementPageId = UUID(0L, 0L)
        for (page in npc.pages) {
            if (page.pageId != requirementPageId) {
                pagesArray.add(serializeDialogPage(page))
            }
        }
        json.add("pages", pagesArray)

        val firstPageId = npc.firstPageId
        if (firstPageId != null) {
            json.addProperty("firstPageId", firstPageId.toString())
        }

        return json
    }

    private fun serializeDialogPage(page: DialogPage): JsonObject {
        val json = JsonObject()
        json.addProperty("pageId", page.pageId!!.toString()) // pageId is guaranteed non-null for stored pages
        json.addProperty("title", page.title)
        json.addProperty("content", page.content)

        val nextButtonText = page.nextButtonText
        if (!nextButtonText.isNullOrBlank()) {
            json.addProperty("nextButtonText", nextButtonText)
        }

        val nextButtonCommand = page.nextButtonCommand
        if (!nextButtonCommand.isNullOrBlank()) {
            json.addProperty("nextButtonCommand", nextButtonCommand)
        }

        val previousButtonText = page.previousButtonText
        if (!previousButtonText.isNullOrBlank()) {
            json.addProperty("previousButtonText", previousButtonText)
        }

        val closeButtonText = page.closeButtonText
        if (!closeButtonText.isNullOrBlank()) {
            json.addProperty("closeButtonText", closeButtonText)
        }

        val closeButtonCommand = page.closeButtonCommand
        if (!closeButtonCommand.isNullOrBlank()) {
            json.addProperty("closeButtonCommand", closeButtonCommand)
        }

        json.addProperty("enablePreviousButton", page.isEnablePreviousButton)

        val customButton1Text = page.customButton1Text
        if (!customButton1Text.isNullOrBlank()) {
            json.addProperty("customButton1Text", customButton1Text)
        }

        val customButton1Command = page.customButton1Command
        if (!customButton1Command.isNullOrBlank()) {
            json.addProperty("customButton1Command", customButton1Command)
        }

        json.addProperty("enableCustomButton1", page.isEnableCustomButton1)

        val customButton2Text = page.customButton2Text
        if (!customButton2Text.isNullOrBlank()) {
            json.addProperty("customButton2Text", customButton2Text)
        }

        val customButton2Command = page.customButton2Command
        if (!customButton2Command.isNullOrBlank()) {
            json.addProperty("customButton2Command", customButton2Command)
        }

        json.addProperty("enableCustomButton2", page.isEnableCustomButton2)

        if (page.isNextButtonLast) {
            json.addProperty("isNextButtonLast", true)
        }

        if (page.isPreviousButtonLast) {
            json.addProperty("isPreviousButtonLast", true)
        }

        if (page.isCloseButtonLast) {
            json.addProperty("isCloseButtonLast", true)
        }

        if (page.isCustomButton1Last) {
            json.addProperty("isCustomButton1Last", true)
        }

        if (page.isCustomButton2Last) {
            json.addProperty("isCustomButton2Last", true)
        }

        serializeButtonRequirement(json, page, "next")
        serializeButtonRequirement(json, page, "previous")
        serializeButtonRequirement(json, page, "close")
        serializeButtonRequirement(json, page, "customButton1")
        serializeButtonRequirement(json, page, "customButton2")
        serializeButtonReward(json, page, "next")
        serializeButtonReward(json, page, "previous")
        serializeButtonReward(json, page, "close")
        serializeButtonReward(json, page, "customButton1")
        serializeButtonReward(json, page, "customButton2")

        val answersArray = JsonArray()
        for (answer in page.answers) {
            val answerJson = JsonObject()
            answerJson.addProperty("answerId", answer.answerId!!.toString()) // answerId is guaranteed non-null for stored answers
            answerJson.addProperty("text", answer.text)
            val nextPageId = answer.nextPageId
            if (nextPageId != null) {
                answerJson.addProperty("nextPageId", nextPageId.toString())
            }
            val answerCommand = answer.command
            if (!answerCommand.isNullOrBlank()) {
                answerJson.addProperty("command", answerCommand)
            }
            answersArray.add(answerJson)
        }
        json.add("answers", answersArray)

        return json
    }

    private fun serializeButtonRequirement(json: JsonObject, page: DialogPage, buttonName: String) {
        val requirement = page.getButtonRequirement(buttonName)
        if (requirement == null || !requirement.hasAnyRequirements()) return

        val key = "${buttonName}ButtonRequirement"
        val requirementJson = JsonObject()

        if (requirement.hasItemRequirements()) {
            val npcPrereqsArray = JsonArray()
            for (itemReq in requirement.itemRequirements) {
                if (itemReq.isValid()) {
                    val reqJson = JsonObject()
                    reqJson.addProperty("itemId", itemReq.itemId)
                    reqJson.addProperty("quantity", itemReq.quantity)
                    reqJson.addProperty("consume", itemReq.isConsume)
                    npcPrereqsArray.add(reqJson)
                }
            }
            if (npcPrereqsArray.size() > 0) {
                requirementJson.add("itemRequirements", npcPrereqsArray)
            }
        }

        if (requirement.hasCustomRequirements()) {
            val npcPrereqsArray = JsonArray()
            for (req in requirement.customRequirements) {
                if (req.isValid()) {
                    val reqJson = JsonObject()
                    reqJson.addProperty("requirementId", req.requirementId)
                    reqJson.addProperty("amount", req.amount)
                    npcPrereqsArray.add(reqJson)
                }
            }
            if (npcPrereqsArray.size() > 0) {
                requirementJson.add("customRequirements", npcPrereqsArray)
            }
        }

        if (requirement.hasNPCPrerequisite()) {
            val npcPrereqsArray = JsonArray()
            for (npcPrereqId in requirement.requiredNPCPrerequisiteIds) {
                if (npcPrereqId != null) {
                    npcPrereqsArray.add(npcPrereqId.toString())
                }
            }
            if (npcPrereqsArray.size() > 0) {
                requirementJson.add("requiredNPCPrerequisiteIds", npcPrereqsArray)
            }
        }

        json.add(key, requirementJson)
    }

    private fun serializeButtonReward(json: JsonObject, page: DialogPage, buttonName: String) {
        val reward = page.getButtonReward(buttonName)
        if (reward == null || !reward.hasAnyRewards()) return

        val key = "${buttonName}ButtonReward"
        val rewardJson = JsonObject()

        if (reward.hasItemRewards()) {
            val consoleCommandsArray = JsonArray()
            for (itemReward in reward.itemRewards) {
                if (itemReward.isValid()) {
                    val customRewardJson = JsonObject()
                    customRewardJson.addProperty("itemId", itemReward.itemId)
                    customRewardJson.addProperty("quantity", itemReward.quantity)
                    consoleCommandsArray.add(customRewardJson)
                }
            }
            if (consoleCommandsArray.size() > 0) {
                rewardJson.add("itemRewards", consoleCommandsArray)
            }
        }

        if (reward.hasCustomRewards()) {
            val consoleCommandsArray = JsonArray()
            for (customReward in reward.customRewards) {
                if (customReward.isValid()) {
                    val customRewardJson = JsonObject()
                    customRewardJson.addProperty("rewardId", customReward.rewardId)
                    customRewardJson.addProperty("amount", customReward.amount)
                    consoleCommandsArray.add(customRewardJson)
                }
            }
            if (consoleCommandsArray.size() > 0) {
                rewardJson.add("customRewards", consoleCommandsArray)
            }
        }

        if (reward.hasConsoleCommands()) {
            val consoleCommandsArray = JsonArray()
            for (command in reward.consoleCommands) {
                if (command != null && !command.trim().isEmpty()) {
                    consoleCommandsArray.add(command)
                }
            }
            if (consoleCommandsArray.size() > 0) {
                rewardJson.add("consoleCommands", consoleCommandsArray)
            }
        }

        if (rewardJson.size() > 0) {
            json.add(key, rewardJson)
        }
    }

    @Throws(IOException::class)
    private fun createDefaultNPCs(file: java.io.File) {
        val root = JsonObject()
        root.add("npcs", JsonArray())
        val gson = GsonBuilder().setPrettyPrinting().create()
        FileWriter(file).use { writer ->
            gson.toJson(root, writer)
        }
    }
}
