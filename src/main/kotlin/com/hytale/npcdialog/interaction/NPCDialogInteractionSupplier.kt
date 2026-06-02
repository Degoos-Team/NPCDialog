package com.hytale.npcdialog.interaction

import com.hypixel.hytale.component.CommandBuffer
import com.hypixel.hytale.component.ComponentAccessor
import com.hypixel.hytale.component.Ref
import com.hypixel.hytale.protocol.InteractionSyncData
import com.hypixel.hytale.server.core.entity.InteractionContext
import com.hypixel.hytale.server.core.entity.UUIDComponent
import com.hypixel.hytale.server.core.entity.entities.player.pages.CustomUIPage
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.OpenCustomUIInteraction
import com.hypixel.hytale.server.core.universe.PlayerRef
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore
import com.hytale.npcdialog.NPCDialogPlugin
import com.hytale.npcdialog.ui.NPCDialogViewPage
import java.util.UUID

class NPCDialogInteractionSupplier(private val plugin: NPCDialogPlugin) : OpenCustomUIInteraction.CustomPageSupplier {

    override fun tryCreate(
        ref: Ref<*>,
        componentAccessor: ComponentAccessor,
        playerRef: PlayerRef,
        context: InteractionContext
    ): CustomUIPage? {
        var targetRef: Ref<*>? = context.targetEntity
        if (targetRef == null || !targetRef.isValid()) {
            val chainData: InteractionSyncData? = context.clientState
            if (chainData != null && chainData.entityId >= 0) {
                val commandBuffer = context.commandBuffer ?: return null
                val entityStore = commandBuffer.store.externalData as? EntityStore ?: return null
                targetRef = entityStore.getRefFromNetworkId(chainData.entityId)
            }
        }

        if (targetRef == null || !targetRef.isValid()) return null

        val commandBuffer: CommandBuffer<*> = context.commandBuffer ?: return null
        val uuidComponent = commandBuffer.getComponent(targetRef, UUIDComponent.getComponentType()) as? UUIDComponent
            ?: return null
        val entityUuid: UUID = uuidComponent.uuid
        val npcManager = plugin.getNPCManager() ?: return null
        val npc = npcManager.getNPCByEntityId(entityUuid) ?: return null
        val npcId = npc.npcId ?: return null
        return NPCDialogViewPage(playerRef, plugin, npcId)
    }
}
