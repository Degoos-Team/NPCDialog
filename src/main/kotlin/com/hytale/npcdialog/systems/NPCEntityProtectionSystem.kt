package com.hytale.npcdialog.systems

import com.hypixel.hytale.component.ArchetypeChunk
import com.hypixel.hytale.component.CommandBuffer
import com.hypixel.hytale.component.Ref
import com.hypixel.hytale.component.Store
import com.hypixel.hytale.component.SystemGroup
import com.hypixel.hytale.component.query.Query
import com.hypixel.hytale.component.system.tick.EntityTickingSystem
import com.hypixel.hytale.server.core.entity.UUIDComponent
import com.hypixel.hytale.server.core.modules.entity.component.Invulnerable
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore
import com.hytale.npcdialog.NPCDialogPlugin
import java.util.logging.Level

class NPCEntityProtectionSystem(private val plugin: NPCDialogPlugin) : EntityTickingSystem<EntityStore>() {

    private val query: Query<EntityStore> = Query.and(UUIDComponent.getComponentType(), DeathComponent.getComponentType())

    override fun tick(dt: Float, index: Int, archetypeChunk: ArchetypeChunk<EntityStore>, store: Store<EntityStore>, commandBuffer: CommandBuffer<EntityStore>) {
        // Java source lines 32-33: entityRef null + isValid() guard
        val entityRef = archetypeChunk.getReferenceTo(index) ?: return
        if (!entityRef.isValid()) return

        // Java source lines 34-35: UUIDComponent cast + null guard (D-09/D-10)
        val uuidComponent = commandBuffer.getComponent(entityRef, UUIDComponent.getComponentType()) as? UUIDComponent ?: return
        val entityUuid = uuidComponent.uuid

        // Java source lines 37-39: manager null guard + NPC lookup
        val npcManager = plugin.getNPCManager() ?: return
        val npc = npcManager.getNPCByEntityId(entityUuid) ?: return

        // Java source lines 41-48: remove DeathComponent, re-apply Invulnerable
        commandBuffer.getComponent(entityRef, DeathComponent.getComponentType()) as? DeathComponent ?: return
        commandBuffer.removeComponent(entityRef, DeathComponent.getComponentType())
        plugin.logger.at(Level.FINE).log("Protected NPC Dialog entity from death: $entityUuid (NPC: ${npc.name})")
        if (npc.isInvulnerable && commandBuffer.getComponent(entityRef, Invulnerable.getComponentType()) == null) {
            commandBuffer.putComponent(entityRef, Invulnerable.getComponentType(), Invulnerable.INSTANCE)
            plugin.logger.at(Level.FINE).log("Re-applied invulnerability to NPC Dialog entity: $entityUuid (NPC: ${npc.name})")
        }
    }

    override fun getGroup(): SystemGroup<EntityStore>? = null

    override fun getQuery(): Query<EntityStore> = query
}
