package com.hytale.npcdialog.systems;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.RefSystem;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.server.core.entity.Frozen;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate;
import com.hypixel.hytale.server.core.modules.entity.component.ActiveAnimationComponent;
import com.hypixel.hytale.server.core.modules.entity.component.Interactable;
import com.hypixel.hytale.server.core.modules.entity.component.Invulnerable;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.interaction.Interactions;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hytale.npcdialog.NPCDialogPlugin;
import com.hytale.npcdialog.manager.NPCManager;
import com.hytale.npcdialog.model.NPC;
import com.hytale.npcdialog.util.DialogTextFormatter;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import javax.annotation.Nonnull;

public class NPCInteractionRestoreSystem extends RefSystem {
   private final NPCDialogPlugin plugin;

   public NPCInteractionRestoreSystem(NPCDialogPlugin plugin) {
      this.plugin = plugin;
   }

   @Nonnull
   public Query getQuery() {
      return UUIDComponent.getComponentType();
   }

   public void onEntityAdded(@Nonnull Ref ref, @Nonnull AddReason reason, @Nonnull Store store, @Nonnull CommandBuffer commandBuffer) {
      UUIDComponent uuidComponent = (UUIDComponent)commandBuffer.getComponent(ref, UUIDComponent.getComponentType());
      if (uuidComponent != null) {
         UUID entityUuid = uuidComponent.getUuid();
         NPCManager npcManager = this.plugin.getNPCManager();
         if (npcManager != null) {
            NPC npc = npcManager.getNPCByEntityId(entityUuid);
            if (npc != null) {
               this.plugin.getLogger().at(Level.INFO).log("Found NPC for entity: %s (NPC: %s, enableIdleAnimation: %s, detectedIdleAnimation: %s)", entityUuid, npc.getName(), npc.isEnableIdleAnimation(), npc.getDetectedIdleAnimation());

               try {
                  if (commandBuffer.getComponent(ref, Interactable.getComponentType()) == null) {
                     commandBuffer.putComponent(ref, Interactable.getComponentType(), Interactable.INSTANCE);
                  }

                  Interactions interactions = (Interactions)commandBuffer.getComponent(ref, Interactions.getComponentType());
                  if (interactions == null) {
                     interactions = new Interactions();
                     commandBuffer.putComponent(ref, Interactions.getComponentType(), interactions);
                  }

                  InteractionType[] var10 = InteractionType.values();
                  int var11 = var10.length;

                  for(int var12 = 0; var12 < var11; ++var12) {
                     InteractionType interactionType = var10[var12];
                     if (interactions.getInteractionId(interactionType) != null && !interactions.getInteractionId(interactionType).equals("NPCDialog")) {
                        interactions.setInteractionId(interactionType, (String)null);
                     }
                  }

                  String rootInteractionId = "NPCDialog";
                  interactions.setInteractionId(InteractionType.Use, rootInteractionId);
                  String hintText = npc.getInteractionHint() != null && !npc.getInteractionHint().trim().isEmpty() ? DialogTextFormatter.stripFormatting(npc.getInteractionHint()) : "Press F to interact";
                  interactions.setInteractionHint(hintText);
                  if (npc.isInvulnerable()) {
                     if (commandBuffer.getComponent(ref, Invulnerable.getComponentType()) == null) {
                        commandBuffer.putComponent(ref, Invulnerable.getComponentType(), Invulnerable.INSTANCE);
                     }
                  } else if (commandBuffer.getComponent(ref, Invulnerable.getComponentType()) != null) {
                     commandBuffer.removeComponent(ref, Invulnerable.getComponentType());
                  }

                  ComponentType nameplateType;
                  try {
                     nameplateType = Frozen.getComponentType();
                     Frozen frozenComp = (Frozen)commandBuffer.getComponent(ref, nameplateType);
                     if (npc.isFrozen()) {
                        if (frozenComp == null) {
                           commandBuffer.putComponent(ref, nameplateType, Frozen.get());
                        }
                     } else if (frozenComp != null) {
                        commandBuffer.removeComponent(ref, nameplateType);
                     }
                  } catch (Exception var22) {
                     ((HytaleLogger.Api)this.plugin.getLogger().at(Level.FINE).withCause(var22)).log("Frozen component not available for entity: " + String.valueOf(entityUuid));
                  }

                  if (npc.isNonHostile()) {
                  }

                  if (npc.isEnableIdleAnimation()) {
                     this.plugin.getLogger().at(Level.INFO).log("Restoring idle animation for NPC: %s (Entity: %s), detectedIdleAnimation: %s", npc.getName(), entityUuid, npc.getDetectedIdleAnimation());

                     try {
                        String idleAnimationName = npc.getDetectedIdleAnimation();
                        ModelComponent modelComponent;
                        if (idleAnimationName == null || idleAnimationName.trim().isEmpty()) {
                           modelComponent = (ModelComponent)commandBuffer.getComponent(ref, ModelComponent.getComponentType());
                           if (modelComponent != null) {
                              Model model = modelComponent.getModel();
                              if (model != null) {
                                 Map animationSetMap = model.getAnimationSetMap();
                                 if (animationSetMap != null) {
                                    String[] possibleIdleNames = new String[]{"Idle", "idle", "IDLE", "IdleAnimation", "idle_animation"};
                                    String[] var17 = possibleIdleNames;
                                    int var18 = possibleIdleNames.length;

                                    for(int var19 = 0; var19 < var18; ++var19) {
                                       String idleName = var17[var19];
                                       if (animationSetMap.containsKey(idleName)) {
                                          idleAnimationName = idleName;
                                          break;
                                       }
                                    }

                                    if (idleAnimationName == null) {
                                       Iterator var42 = animationSetMap.keySet().iterator();

                                       while(var42.hasNext()) {
                                          String animationName = (String)var42.next();
                                          String lowerName = animationName.toLowerCase();
                                          if (lowerName.contains("idle") && !lowerName.contains("nonidle")) {
                                             idleAnimationName = animationName;
                                             break;
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }

                        if (idleAnimationName != null && !idleAnimationName.trim().isEmpty()) {
                           modelComponent = (ModelComponent)commandBuffer.getComponent(ref, ModelComponent.getComponentType());
                           boolean animationExists = false;
                           if (modelComponent != null) {
                              Model model = modelComponent.getModel();
                              if (model != null) {
                                 Map animationSetMap = model.getAnimationSetMap();
                                 if (animationSetMap != null) {
                                    animationExists = animationSetMap.containsKey(idleAnimationName);
                                 }
                              }
                           }

                           if (animationExists) {
                              String finalAnimationName = idleAnimationName;
                              Ref finalRef = ref;

                              try {
                                 EntityStore entityStore = (EntityStore)store.getExternalData();
                                 World world = entityStore.getWorld();
                                 if (world != null) {
                                    world.execute(() -> {
                                       try {
                                          Thread.sleep(500L);
                                       } catch (InterruptedException var9) {
                                          Thread.currentThread().interrupt();
                                       }

                                       if (!finalRef.isValid()) {
                                          this.plugin.getLogger().at(Level.WARNING).log("Entity ref invalid when trying to play idle animation for NPC: " + npc.getName());
                                       } else {
                                          try {
                                             Store worldStore = world.getEntityStore().getStore();
                                             worldStore.forEachEntityParallel(UUIDComponent.getComponentType(), (index, archetypeChunk, animCommandBuffer) -> {
                                                UUIDComponent uuidComp = (UUIDComponent)((ArchetypeChunk)archetypeChunk).getComponent(index, UUIDComponent.getComponentType());
                                                if (uuidComp != null && uuidComp.getUuid().equals(entityUuid)) {
                                                   ActiveAnimationComponent activeAnimComp = (ActiveAnimationComponent)((CommandBuffer)animCommandBuffer).getComponent(finalRef, ActiveAnimationComponent.getComponentType());
                                                   if (activeAnimComp == null) {
                                                      activeAnimComp = new ActiveAnimationComponent();
                                                      ((CommandBuffer)animCommandBuffer).putComponent(finalRef, ActiveAnimationComponent.getComponentType(), activeAnimComp);
                                                   }

                                                   activeAnimComp.setPlayingAnimation(AnimationSlot.Status, finalAnimationName);
                                                }

                                             });
                                             AnimationUtils.playAnimation(finalRef, AnimationSlot.Status, finalAnimationName, false, world.getEntityStore().getStore());
                                             if (npc.getDetectedIdleAnimation() == null || npc.getDetectedIdleAnimation().isEmpty()) {
                                                npc.setDetectedIdleAnimation(finalAnimationName);

                                                try {
                                                   this.plugin.getNPCManager().saveNPCs();
                                                } catch (Exception var8) {
                                                   Exception ex = var8;
                                                   ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(ex)).log("Failed to save NPCs after detecting idle animation");
                                                }
                                             }

                                             this.plugin.getLogger().at(Level.INFO).log("Played idle animation '%s' for NPC: %s (Entity: %s)", finalAnimationName, npc.getName(), entityUuid);
                                          } catch (Exception var10b) {
                                             Exception e = var10b;
                                             ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to play idle animation '%s' for NPC: %s", finalAnimationName, npc.getName());
                                          }

                                       }
                                    });
                                 }
                              } catch (Exception var21) {
                                 ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(var21)).log("Failed to get world for idle animation: " + npc.getName());
                              }
                           } else {
                              npc.setDetectedIdleAnimation((String)null);
                              this.plugin.getLogger().at(Level.WARNING).log("Idle animation '%s' does not exist for NPC '%s' model, skipping", idleAnimationName, npc.getName());
                           }
                        } else {
                           this.plugin.getLogger().at(Level.WARNING).log("No idle animation name found for NPC: %s (Entity: %s)", npc.getName(), entityUuid);
                        }
                     } catch (Exception var24) {
                        ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(var24)).log("Failed to set idle animation for NPC: " + npc.getName());
                     }
                  } else {
                     this.plugin.getLogger().at(Level.FINE).log("Idle animation disabled for NPC: %s (Entity: %s)", npc.getName(), entityUuid);
                  }

                  try {
                     nameplateType = Nameplate.getComponentType();
                     String text = npc.isShowNameplate() ? (npc.getNameplateText() != null && !npc.getNameplateText().isEmpty() ? npc.getNameplateText() : (npc.getName() != null && !npc.getName().isEmpty() ? npc.getName() : "NPC")) : "";
                     Nameplate nameplate = (Nameplate)commandBuffer.getComponent(ref, nameplateType);
                     if (nameplate != null) {
                        nameplate.setText(text);
                     } else {
                        Nameplate newNp = new Nameplate();
                        newNp.setText(text);
                        commandBuffer.putComponent(ref, nameplateType, newNp);
                     }
                  } catch (Exception var23) {
                     ((HytaleLogger.Api)this.plugin.getLogger().at(Level.FINE).withCause(var23)).log("Nameplate not available for entity: " + String.valueOf(entityUuid));
                  }

                  HytaleLogger.Api var10000 = this.plugin.getLogger().at(Level.INFO);
                  String var10001 = npc.getName();
                  var10000.log("Restored interactions for NPC: " + var10001 + " (Entity: " + String.valueOf(entityUuid) + ")");
               } catch (Exception var25) {
                  Exception e = var25;
                  ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to restore interactions for NPC entity: " + String.valueOf(entityUuid));
               }
            }

         }
      }
   }

   public void onEntityRemove(@Nonnull Ref ref, @Nonnull RemoveReason reason, @Nonnull Store store, @Nonnull CommandBuffer commandBuffer) {
   }
}
