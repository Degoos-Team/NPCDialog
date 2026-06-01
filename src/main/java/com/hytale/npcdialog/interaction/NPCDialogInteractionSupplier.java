package com.hytale.npcdialog.interaction;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.InteractionSyncData;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.player.pages.CustomUIPage;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.OpenCustomUIInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hytale.npcdialog.NPCDialogPlugin;
import com.hytale.npcdialog.manager.NPCManager;
import com.hytale.npcdialog.model.NPC;
import com.hytale.npcdialog.ui.NPCDialogViewPage;
import java.util.UUID;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class NPCDialogInteractionSupplier implements OpenCustomUIInteraction.CustomPageSupplier {
   private final NPCDialogPlugin plugin;

   public NPCDialogInteractionSupplier(NPCDialogPlugin plugin) {
      this.plugin = plugin;
   }

   @Nullable
   public CustomUIPage tryCreate(@Nonnull Ref ref, @Nonnull ComponentAccessor componentAccessor, @Nonnull PlayerRef playerRef, @Nonnull InteractionContext context) {
      Ref targetRef = context.getTargetEntity();
      if (targetRef == null || !targetRef.isValid()) {
         InteractionSyncData chainData = context.getClientState();
         if (chainData != null && chainData.entityId >= 0) {
            CommandBuffer commandBuffer = context.getCommandBuffer();
            if (commandBuffer != null) {
               targetRef = ((EntityStore)commandBuffer.getStore().getExternalData()).getRefFromNetworkId(chainData.entityId);
            }
         }
      }

      if (targetRef != null && targetRef.isValid()) {
         CommandBuffer commandBuffer = context.getCommandBuffer();
         if (commandBuffer == null) {
            return null;
         } else {
            UUIDComponent uuidComponent = (UUIDComponent)commandBuffer.getComponent(targetRef, UUIDComponent.getComponentType());
            if (uuidComponent == null) {
               return null;
            } else {
               UUID entityUuid = uuidComponent.getUuid();
               NPCManager npcManager = this.plugin.getNPCManager();
               if (npcManager == null) {
                  return null;
               } else {
                  NPC npc = npcManager.getNPCByEntityId(entityUuid);
                  return npc == null ? null : new NPCDialogViewPage(playerRef, this.plugin, npc.getNpcId());
               }
            }
         }
      } else {
         return null;
      }
   }
}
