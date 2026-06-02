package com.hytale.npcdialog.systems

import com.hypixel.hytale.component.AddReason
import com.hypixel.hytale.component.ArchetypeChunk
import com.hypixel.hytale.component.CommandBuffer
import com.hypixel.hytale.component.Ref
import com.hypixel.hytale.component.RemoveReason
import com.hypixel.hytale.component.Store
import com.hypixel.hytale.component.query.Query
import com.hypixel.hytale.component.system.RefSystem
import com.hypixel.hytale.logger.HytaleLogger
import com.hypixel.hytale.protocol.AnimationSlot
import com.hypixel.hytale.protocol.InteractionType
import com.hypixel.hytale.server.core.entity.AnimationUtils
import com.hypixel.hytale.server.core.entity.Frozen
import com.hypixel.hytale.server.core.entity.UUIDComponent
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate
import com.hypixel.hytale.server.core.modules.entity.component.ActiveAnimationComponent
import com.hypixel.hytale.server.core.modules.entity.component.Interactable
import com.hypixel.hytale.server.core.modules.entity.component.Invulnerable
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent
import com.hypixel.hytale.server.core.modules.interaction.Interactions
import com.hypixel.hytale.server.core.universe.world.World
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore
import com.hytale.npcdialog.NPCDialogPlugin
import com.hytale.npcdialog.model.NPC
import com.hytale.npcdialog.util.DialogTextFormatter
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.logging.Level

class NPCInteractionRestoreSystem(private val plugin: NPCDialogPlugin) : RefSystem<EntityStore>() {

    override fun getQuery(): Query<EntityStore> = UUIDComponent.getComponentType()

    override fun onEntityAdded(ref: Ref<EntityStore>, reason: AddReason, store: Store<EntityStore>, commandBuffer: CommandBuffer<EntityStore>) {
        val uuidComponent = commandBuffer.getComponent(ref, UUIDComponent.getComponentType()) as? UUIDComponent ?: return
        val entityUuid: UUID = uuidComponent.uuid
        val npcManager = plugin.getNPCManager() ?: return
        val npc = npcManager.getNPCByEntityId(entityUuid) ?: return

        plugin.logger.at(Level.INFO).log(
            "Found NPC for entity: %s (NPC: %s, enableIdleAnimation: %s, detectedIdleAnimation: %s)",
            entityUuid, npc.name, npc.isEnableIdleAnimation, npc.detectedIdleAnimation
        )

        try {
            // Bind Interactable component
            if (commandBuffer.getComponent(ref, Interactable.getComponentType()) == null) {
                commandBuffer.putComponent(ref, Interactable.getComponentType(), Interactable.INSTANCE)
            }

            // Bind Interactions component and set interaction IDs
            var interactions = commandBuffer.getComponent(ref, Interactions.getComponentType()) as? Interactions
            if (interactions == null) {
                interactions = Interactions()
                commandBuffer.putComponent(ref, Interactions.getComponentType(), interactions)
            }

            for (interactionType in InteractionType.values()) {
                val existingId = interactions.getInteractionId(interactionType)
                if (existingId != null && existingId != "NPCDialog") {
                    // Clear the interaction ID — Java API accepts null for clearing;
                    // use interop-safe cast to pass null through the platform type boundary
                    val emptyInteractionId: String? = null
                    interactions.setInteractionId(interactionType, emptyInteractionId as String)
                }
            }

            val rootInteractionId = "NPCDialog"
            interactions.setInteractionId(InteractionType.Use, rootInteractionId)

            val hint = npc.interactionHint
            val hintText = if (hint != null && hint.trim().isNotEmpty()) {
                DialogTextFormatter.stripFormatting(hint)
            } else {
                "Press F to interact"
            }
            interactions.setInteractionHint(hintText)

            // Bind Invulnerable component
            if (npc.isInvulnerable) {
                if (commandBuffer.getComponent(ref, Invulnerable.getComponentType()) == null) {
                    commandBuffer.putComponent(ref, Invulnerable.getComponentType(), Invulnerable.INSTANCE)
                }
            } else if (commandBuffer.getComponent(ref, Invulnerable.getComponentType()) != null) {
                commandBuffer.removeComponent(ref, Invulnerable.getComponentType())
            }

            // Bind Frozen component (optional — may not exist in all API versions)
            try {
                val frozenType = Frozen.getComponentType()
                val frozenComp = commandBuffer.getComponent(ref, frozenType) as? Frozen
                if (npc.isFrozen) {
                    if (frozenComp == null) {
                        commandBuffer.putComponent(ref, frozenType, Frozen.get())
                    }
                } else if (frozenComp != null) {
                    commandBuffer.removeComponent(ref, frozenType)
                }
            } catch (e: Exception) {
                (plugin.logger.at(Level.FINE).withCause(e) as HytaleLogger.Api)
                    .log("Frozen component not available for entity: $entityUuid")
            }

            // isNonHostile — reserved for future use (no-op in Java source)

            // Schedule idle animation if enabled
            if (npc.isEnableIdleAnimation) {
                plugin.logger.at(Level.INFO).log(
                    "Restoring idle animation for NPC: %s (Entity: %s), detectedIdleAnimation: %s",
                    npc.name, entityUuid, npc.detectedIdleAnimation
                )

                try {
                    var idleAnimationName: String? = npc.detectedIdleAnimation

                    // Attempt to detect idle animation name from model if not already known
                    if (idleAnimationName == null || idleAnimationName.trim().isEmpty()) {
                        val modelComponent = commandBuffer.getComponent(ref, ModelComponent.getComponentType()) as? ModelComponent
                        if (modelComponent != null) {
                            val model = modelComponent.model
                            if (model != null) {
                                @Suppress("UNCHECKED_CAST")
                                val animationSetMap = model.animationSetMap as? Map<String, Any>
                                if (animationSetMap != null) {
                                    val possibleIdleNames = arrayOf("Idle", "idle", "IDLE", "IdleAnimation", "idle_animation")
                                    for (idleName in possibleIdleNames) {
                                        if (animationSetMap.containsKey(idleName)) {
                                            idleAnimationName = idleName
                                            break
                                        }
                                    }
                                    if (idleAnimationName == null) {
                                        for (animationName in animationSetMap.keys) {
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

                    if (idleAnimationName != null && idleAnimationName.trim().isNotEmpty()) {
                        // Verify animation exists in model
                        val modelComponent = commandBuffer.getComponent(ref, ModelComponent.getComponentType()) as? ModelComponent
                        var animationExists = false
                        if (modelComponent != null) {
                            val model = modelComponent.model
                            if (model != null) {
                                @Suppress("UNCHECKED_CAST")
                                val animationSetMap = model.animationSetMap as? Map<String, Any>
                                if (animationSetMap != null) {
                                    animationExists = animationSetMap.containsKey(idleAnimationName)
                                }
                            }
                        }

                        if (animationExists) {
                            val finalAnimationName: String = idleAnimationName

                            try {
                                val entityStore = store.getExternalData()
                                val world: World? = entityStore?.world
                                if (world != null) {
                                    // STB-03 fix: capture all variables as vals before the schedule() call
                                    // (Pitfall 2 — Kotlin cannot smart-cast captured variables inside nested lambdas)
                                    val capturedWorld: World = world
                                    val capturedRef: Ref<EntityStore> = ref
                                    val capturedAnimName: String = finalAnimationName
                                    val capturedNpc: NPC = npc
                                    val capturedEntityUuid: UUID = entityUuid

                                    plugin.getScheduledExecutor().schedule({
                                        capturedWorld.execute {
                                            if (!capturedRef.isValid()) {
                                                plugin.logger.at(Level.WARNING)
                                                    .log("Entity ref invalid when trying to play idle animation for NPC: ${capturedNpc.name}")
                                                return@execute
                                            }
                                            try {
                                                val worldStore: Store<EntityStore> = capturedWorld.entityStore.store
                                                worldStore.forEachEntityParallel(UUIDComponent.getComponentType()) { index, archetypeChunk, animCommandBuffer ->
                                                    val uuidComp = (archetypeChunk as ArchetypeChunk<EntityStore>).getComponent(index, UUIDComponent.getComponentType()) as? UUIDComponent
                                                    if (uuidComp != null && uuidComp.uuid == capturedEntityUuid) {
                                                        var activeAnimComp = (animCommandBuffer as CommandBuffer<EntityStore>).getComponent(capturedRef, ActiveAnimationComponent.getComponentType()) as? ActiveAnimationComponent
                                                        if (activeAnimComp == null) {
                                                            activeAnimComp = ActiveAnimationComponent()
                                                            animCommandBuffer.putComponent(capturedRef, ActiveAnimationComponent.getComponentType(), activeAnimComp)
                                                        }
                                                        activeAnimComp.setPlayingAnimation(AnimationSlot.Status, capturedAnimName)
                                                    }
                                                }
                                                AnimationUtils.playAnimation(capturedRef, AnimationSlot.Status, capturedAnimName, false, capturedWorld.entityStore.store)
                                                if (capturedNpc.detectedIdleAnimation.isNullOrEmpty()) {
                                                    capturedNpc.detectedIdleAnimation = capturedAnimName
                                                    try {
                                                        plugin.getNPCManager()?.saveNPCs()
                                                    } catch (ex: Exception) {
                                                        (plugin.logger.at(Level.WARNING).withCause(ex) as HytaleLogger.Api)
                                                            .log("Failed to save NPCs after detecting idle animation")
                                                    }
                                                }
                                                plugin.logger.at(Level.INFO).log(
                                                    "Played idle animation '%s' for NPC: %s (Entity: %s)",
                                                    capturedAnimName, capturedNpc.name, capturedEntityUuid
                                                )
                                            } catch (e: Exception) {
                                                (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                                                    .log("Failed to play idle animation '${capturedAnimName}' for NPC: ${capturedNpc.name}")
                                            }
                                        }
                                    }, 500L, TimeUnit.MILLISECONDS)
                                }
                            } catch (e: Exception) {
                                (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                                    .log("Failed to get world for idle animation: ${npc.name}")
                            }
                        } else {
                            npc.detectedIdleAnimation = null
                            plugin.logger.at(Level.WARNING).log(
                                "Idle animation '%s' does not exist for NPC '%s' model, skipping",
                                idleAnimationName, npc.name
                            )
                        }
                    } else {
                        plugin.logger.at(Level.WARNING).log(
                            "No idle animation name found for NPC: %s (Entity: %s)",
                            npc.name, entityUuid
                        )
                    }
                } catch (e: Exception) {
                    (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                        .log("Failed to set idle animation for NPC: ${npc.name}")
                }
            } else {
                plugin.logger.at(Level.FINE).log(
                    "Idle animation disabled for NPC: %s (Entity: %s)",
                    npc.name, entityUuid
                )
            }

            // Bind Nameplate component (optional — may not exist in all API versions)
            try {
                val nameplateType = Nameplate.getComponentType()
                val text = if (npc.isShowNameplate) {
                    when {
                        !npc.nameplateText.isNullOrEmpty() -> npc.nameplateText ?: "NPC"
                        !npc.name.isNullOrEmpty() -> npc.name ?: "NPC"
                        else -> "NPC"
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
                    .log("Nameplate not available for entity: $entityUuid")
            }

            plugin.logger.at(Level.INFO)
                .log("Restored interactions for NPC: ${npc.name} (Entity: $entityUuid)")

        } catch (e: Exception) {
            (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                .log("Failed to restore interactions for NPC entity: $entityUuid")
        }
    }

    override fun onEntityRemove(ref: Ref<EntityStore>, reason: RemoveReason, store: Store<EntityStore>, commandBuffer: CommandBuffer<EntityStore>) {
        // No cleanup needed on entity removal
    }
}
