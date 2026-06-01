package com.hytale.npcdialog.systems;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.Invulnerable;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hytale.npcdialog.NPCDialogPlugin;
import com.hytale.npcdialog.manager.NPCManager;
import com.hytale.npcdialog.model.NPC;
import java.util.UUID;
import java.util.logging.Level;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class NPCEntityProtectionSystem extends EntityTickingSystem {
   private final NPCDialogPlugin plugin;
   private final Query query;

   public NPCEntityProtectionSystem(NPCDialogPlugin plugin) {
      this.plugin = plugin;
      this.query = Query.and(new Query[]{UUIDComponent.getComponentType(), DeathComponent.getComponentType()});
   }

   @Override
   public void tick(float dt, int index, @Nonnull ArchetypeChunk archetypeChunk, @Nonnull Store store, @Nonnull CommandBuffer commandBuffer) {
      Ref entityRef = archetypeChunk.getReferenceTo(index);
      if (entityRef != null && entityRef.isValid()) {
         UUIDComponent uuidComponent = (UUIDComponent)commandBuffer.getComponent(entityRef, UUIDComponent.getComponentType());
         if (uuidComponent != null) {
            UUID entityUuid = uuidComponent.getUuid();
            NPCManager npcManager = this.plugin.getNPCManager();
            if (npcManager != null) {
               NPC npc = npcManager.getNPCByEntityId(entityUuid);
               if (npc != null) {
                  DeathComponent deathComponent = (DeathComponent)commandBuffer.getComponent(entityRef, DeathComponent.getComponentType());
                  if (deathComponent != null) {
                     commandBuffer.removeComponent(entityRef, DeathComponent.getComponentType());
                     this.plugin.getLogger().at(Level.FINE).log("Protected NPC Dialog entity from death: %s (NPC: %s)", entityUuid, npc.getName());
                     if (npc.isInvulnerable() && commandBuffer.getComponent(entityRef, Invulnerable.getComponentType()) == null) {
                        commandBuffer.putComponent(entityRef, Invulnerable.getComponentType(), Invulnerable.INSTANCE);
                        this.plugin.getLogger().at(Level.FINE).log("Re-applied invulnerability to NPC Dialog entity: %s (NPC: %s)", entityUuid, npc.getName());
                     }
                  }
               }

            }
         }
      }
   }

   @Nullable
   public SystemGroup getGroup() {
      return null;
   }

   @Nonnull
   public Query getQuery() {
      return this.query;
   }
}
