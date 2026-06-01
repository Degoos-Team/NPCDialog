package com.hytale.npcdialog.ui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import org.joml.Vector3d;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.ui.DropdownEntryInfo;
import com.hypixel.hytale.server.core.ui.LocalizableString;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.TargetUtil;
import com.hytale.npcdialog.NPCDialogPlugin;
import com.hytale.npcdialog.model.DialogPage;
import com.hytale.npcdialog.model.NPC;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;
import javax.annotation.Nonnull;

public class NPCAdminPage extends InteractiveCustomUIPage {
   private final NPCDialogPlugin plugin;
   private final UUID playerId;
   private String selectedNPCId;
   private String selectedPageId;
   private String storedNPCName = "";
   private String storedNPCTitle = "";
   private String storedInteractionHint = "";
   private String storedDialogContent = "";
   private String storedNextButtonText = "";
   private String storedNextButtonCommand = "";
   private String storedPreviousButtonText = "";
   private String storedCloseButtonText = "";
   private String storedCloseButtonCommand = "";
   private boolean storedPreventCloseUntilLastPage = false;
   private boolean storedEnablePreviousButton = true;
   private boolean storedFrozen = false;
   private boolean storedNonHostile = false;
   private boolean storedInvulnerable = true;
   private boolean storedEnableIdleAnimation = false;
   private String storedSelectedIdleAnimation = null;
   private String storedCustomButton1Text = "";
   private String storedCustomButton1Command = "";
   private boolean storedEnableCustomButton1 = false;
   private String storedCustomButton2Text = "";
   private String storedCustomButton2Command = "";
   private boolean storedEnableCustomButton2 = false;
   private boolean storedShowNameplate = false;
   private String storedNameplateText = "";

   public NPCAdminPage(@Nonnull PlayerRef playerRef, @Nonnull NPCDialogPlugin plugin) {
      super(playerRef, CustomPageLifetime.CanDismiss, NPCAdminPage.NPCAdminData.CODEC);
      this.plugin = plugin;
      this.playerId = playerRef.getUuid();
   }

   public void build(@Nonnull Ref ref, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store store) {
      commandBuilder.append("Pages/NPCDialog_Admin.ui");
      Map npcs = this.plugin.getNPCManager().getAllNPCs();

      Exception e;
      try {
         List npcEntries = new ArrayList();
         npcEntries.add(new DropdownEntryInfo(LocalizableString.fromString("(New NPC)"), ""));
         List sortedNPCs = new ArrayList(npcs.values());
         sortedNPCs.sort((a, b) -> {
            String nameA = ((NPC)a).getName() != null ? ((NPC)a).getName() : "";
            String nameB = ((NPC)b).getName() != null ? ((NPC)b).getName() : "";
            return nameA.compareToIgnoreCase(nameB);
         });
         Iterator var8 = sortedNPCs.iterator();

         while(var8.hasNext()) {
            NPC npc = (NPC)var8.next();

            try {
               LocalizableString label = LocalizableString.fromString(npc.getName() != null ? npc.getName() : "Unnamed NPC");
               npcEntries.add(new DropdownEntryInfo(label, npc.getNpcId().toString()));
            } catch (Exception ex) {
               ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(ex)).log("Failed to create dropdown entry for NPC: " + String.valueOf(npc.getNpcId()));
            }
         }

         if (!npcEntries.isEmpty()) {
            commandBuilder.set("#NPCSelect.Entries", npcEntries);
         }

         if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty()) {
            commandBuilder.set("#NPCSelect.Value", this.selectedNPCId);
         } else {
            commandBuilder.set("#NPCSelect.Value", "");
         }
      } catch (Exception var41) {
         e = var41;
         ((HytaleLogger.Api)this.plugin.getLogger().at(Level.SEVERE).withCause(e)).log("Failed to populate NPC dropdown");
      }

      commandBuilder.set("#NPCCount.Text", npcs.size() + " NPCs configured");
      DialogPage selectedPage;
      String content;
      UUID npcId;
      NPC npc;
      int index;
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty()) {
         try {
            npcId = UUID.fromString(this.selectedNPCId);
            npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc != null) {
               List pageEntries = new ArrayList();
               List pages = new ArrayList(npc.getPages());

               for(index = 0; index < pages.size(); ++index) {
                  selectedPage = (DialogPage)pages.get(index);
                  content = "Page " + (index + 1);
                  if (selectedPage.getTitle() != null && !selectedPage.getTitle().trim().isEmpty()) {
                     content = content + ": " + selectedPage.getTitle();
                  }

                  pageEntries.add(new DropdownEntryInfo(LocalizableString.fromString(content), selectedPage.getPageId().toString()));
               }

               if (!pageEntries.isEmpty()) {
                  commandBuilder.set("#PageSelect.Entries", pageEntries);
                  commandBuilder.set("#PageSelect.Visible", true);
                  if (this.selectedPageId != null && !this.selectedPageId.trim().isEmpty()) {
                     boolean pageExists = npc.getPage(UUID.fromString(this.selectedPageId)) != null;
                     if (pageExists) {
                        commandBuilder.set("#PageSelect.Value", this.selectedPageId);
                     } else {
                        this.selectedPageId = ((DialogPage)pages.get(0)).getPageId().toString();
                        commandBuilder.set("#PageSelect.Value", this.selectedPageId);
                     }
                  } else {
                     this.selectedPageId = ((DialogPage)pages.get(0)).getPageId().toString();
                     commandBuilder.set("#PageSelect.Value", this.selectedPageId);
                  }
               } else {
                  commandBuilder.set("#PageSelect.Visible", false);
                  this.selectedPageId = null;
               }
            }
         } catch (Exception var40) {
            commandBuilder.set("#PageSelect.Visible", false);
            this.selectedPageId = null;
         }
      } else {
         commandBuilder.set("#PageSelect.Visible", false);
         this.selectedPageId = null;
      }

      String entityName;
      String entityType;
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty()) {
         try {
            npcId = UUID.fromString(this.selectedNPCId);
            npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc != null) {
               String name = npc.getName() != null ? npc.getName() : "";
               commandBuilder.set("#NPCName.Value", name);
               this.storedNPCName = name;
               String title = npc.getDisplayTitle() != null ? npc.getDisplayTitle() : "";
               commandBuilder.set("#NPCTitle.Value", title);
               this.storedNPCTitle = title;
               String interactionHint = npc.getInteractionHint() != null ? npc.getInteractionHint() : "";
               commandBuilder.set("#InteractionHint.Value", interactionHint);
               this.storedInteractionHint = interactionHint;
               selectedPage = null;
               if (this.selectedPageId != null && !this.selectedPageId.trim().isEmpty()) {
                  try {
                     UUID pageId = UUID.fromString(this.selectedPageId);
                     selectedPage = npc.getPage(pageId);
                  } catch (IllegalArgumentException var34) {
                  }
               }

               if (selectedPage == null) {
                  selectedPage = npc.getFirstPage();
               }

               content = "";
               String customButton1Text;
               String selectedAnimation;
               if (selectedPage != null) {
                  if (selectedPage.getContent() != null) {
                     content = selectedPage.getContent();
                  }

                  if (selectedPage.getTitle() != null && !selectedPage.getTitle().trim().isEmpty()) {
                     commandBuilder.set("#NPCTitle.Value", selectedPage.getTitle());
                     this.storedNPCTitle = selectedPage.getTitle();
                  }

                  customButton1Text = selectedPage.getNextButtonText();
                  commandBuilder.set("#NextButtonText.Value", customButton1Text != null ? customButton1Text : "");
                  this.storedNextButtonText = customButton1Text != null ? customButton1Text : "";
                  selectedAnimation = selectedPage.getPreviousButtonText();
                  commandBuilder.set("#PreviousButtonText.Value", selectedAnimation != null ? selectedAnimation : "");
                  this.storedPreviousButtonText = selectedAnimation != null ? selectedAnimation : "";
                  entityName = selectedPage.getCloseButtonText();
                  commandBuilder.set("#CloseButtonText.Value", entityName != null ? entityName : "");
                  this.storedCloseButtonText = entityName != null ? entityName : "";
               }

               commandBuilder.set("#DialogContent.Value", content);
               this.storedDialogContent = content;
               commandBuilder.set("#PreventCloseUntilLastPage.Value", npc.isPreventCloseUntilLastPage());
               this.storedPreventCloseUntilLastPage = npc.isPreventCloseUntilLastPage();
               if (selectedPage != null) {
                  if (selectedPage.getNextButtonCommand() != null) {
                     commandBuilder.set("#NextButtonCommand.Value", selectedPage.getNextButtonCommand());
                     this.storedNextButtonCommand = selectedPage.getNextButtonCommand();
                  } else {
                     commandBuilder.set("#NextButtonCommand.Value", "");
                     this.storedNextButtonCommand = "";
                  }

                  if (selectedPage.getCloseButtonCommand() != null) {
                     commandBuilder.set("#CloseButtonCommand.Value", selectedPage.getCloseButtonCommand());
                     this.storedCloseButtonCommand = selectedPage.getCloseButtonCommand();
                  } else {
                     commandBuilder.set("#CloseButtonCommand.Value", "");
                     this.storedCloseButtonCommand = "";
                  }

                  commandBuilder.set("#EnablePreviousButton.Value", selectedPage.isEnablePreviousButton());
                  this.storedEnablePreviousButton = selectedPage.isEnablePreviousButton();
                  customButton1Text = selectedPage.getCustomButton1Text();
                  commandBuilder.set("#CustomButton1Text.Value", customButton1Text != null ? customButton1Text : "");
                  this.storedCustomButton1Text = customButton1Text != null ? customButton1Text : "";
                  selectedAnimation = selectedPage.getCustomButton1Command();
                  commandBuilder.set("#CustomButton1Command.Value", selectedAnimation != null ? selectedAnimation : "");
                  this.storedCustomButton1Command = selectedAnimation != null ? selectedAnimation : "";
                  commandBuilder.set("#EnableCustomButton1.Value", selectedPage.isEnableCustomButton1());
                  this.storedEnableCustomButton1 = selectedPage.isEnableCustomButton1();
                  entityName = selectedPage.getCustomButton2Text();
                  commandBuilder.set("#CustomButton2Text.Value", entityName != null ? entityName : "");
                  this.storedCustomButton2Text = entityName != null ? entityName : "";
                  entityType = selectedPage.getCustomButton2Command();
                  commandBuilder.set("#CustomButton2Command.Value", entityType != null ? entityType : "");
                  this.storedCustomButton2Command = entityType != null ? entityType : "";
                  commandBuilder.set("#EnableCustomButton2.Value", selectedPage.isEnableCustomButton2());
                  this.storedEnableCustomButton2 = selectedPage.isEnableCustomButton2();
               } else {
                  commandBuilder.set("#NextButtonCommand.Value", "");
                  this.storedNextButtonCommand = "";
                  commandBuilder.set("#CloseButtonCommand.Value", "");
                  this.storedCloseButtonCommand = "";
                  commandBuilder.set("#EnablePreviousButton.Value", true);
                  this.storedEnablePreviousButton = true;
                  commandBuilder.set("#CustomButton1Text.Value", "");
                  this.storedCustomButton1Text = "";
                  commandBuilder.set("#CustomButton1Command.Value", "");
                  this.storedCustomButton1Command = "";
                  commandBuilder.set("#EnableCustomButton1.Value", false);
                  this.storedEnableCustomButton1 = false;
                  commandBuilder.set("#CustomButton2Text.Value", "");
                  this.storedCustomButton2Text = "";
                  commandBuilder.set("#CustomButton2Command.Value", "");
                  this.storedCustomButton2Command = "";
                  commandBuilder.set("#EnableCustomButton2.Value", false);
                  this.storedEnableCustomButton2 = false;
               }

               commandBuilder.set("#Frozen.Value", npc.isFrozen());
               this.storedFrozen = npc.isFrozen();
               commandBuilder.set("#NonHostile.Value", npc.isNonHostile());
               this.storedNonHostile = npc.isNonHostile();
               commandBuilder.set("#Invulnerable.Value", npc.isInvulnerable());
               this.storedInvulnerable = npc.isInvulnerable();
               commandBuilder.set("#ShowNameplate.Value", npc.isShowNameplate());
               this.storedShowNameplate = npc.isShowNameplate();
               commandBuilder.set("#NameplateText.Value", npc.getNameplateText() != null ? npc.getNameplateText() : "");
               this.storedNameplateText = npc.getNameplateText() != null ? npc.getNameplateText() : "";
               boolean enableIdleAnimation = npc.isEnableIdleAnimation();
               commandBuilder.set("#IdleAnimation.Value", enableIdleAnimation);
               this.storedEnableIdleAnimation = enableIdleAnimation;
               selectedAnimation = npc.getSelectedIdleAnimation();
               this.storedSelectedIdleAnimation = selectedAnimation;
               UUID entityUuid = npc.getEntityId();
               if (entityUuid != null) {
                  try {
                     if (true) {
                        EntityStore entityStore = (EntityStore)store.getExternalData();
                        World world = entityStore.getWorld();
                        {
                           Ref entityRef = world.getEntityStore().getRefFromUUID(entityUuid);
                           if (entityRef != null && entityRef.isValid()) {
                              Store entityWorldStore = entityRef.getStore();
                              ModelComponent modelComponent = null;
                              if (entityWorldStore != null) {
                                 modelComponent = (ModelComponent)entityWorldStore.getComponent(entityRef, ModelComponent.getComponentType());
                              }

                              if (modelComponent != null && modelComponent.getModel() != null) {
                                 Model model = modelComponent.getModel();
                                 Map animationSetMap = model.getAnimationSetMap();
                                 commandBuilder.clear("#AnimationList");
                                 if (animationSetMap != null && !animationSetMap.isEmpty()) {
                                    List sortedAnimations = new ArrayList(animationSetMap.keySet());
                                    sortedAnimations.sort((a, b) -> ((String)a).compareToIgnoreCase((String)b));
                                    int animIndex = 0;

                                    for(Iterator var28 = sortedAnimations.iterator(); var28.hasNext(); ++animIndex) {
                                       String animationName = (String)var28.next();
                                       String escapedName = animationName.replace("\\", "\\\\").replace("\"", "\\\"");
                                       String buttonText = animationName.equals(selectedAnimation) ? "* " + escapedName : escapedName;
                                       String bgColor = animationName.equals(selectedAnimation) ? "#4a90e2(1)" : "#2a2a2a(1)";
                                       String groupId = "AnimationGroup" + animIndex;
                                       commandBuilder.appendInline("#AnimationList", "Group #" + groupId + " { LayoutMode: Left; Anchor: (Height: 30); Padding: (Bottom: 2); TextButton #AnimationButton" + animIndex + " { Text: \"" + buttonText + "\"; Anchor: (Height: 28, Width: 200); Style: (Default: (Background: (Color: " + bgColor + "), LabelStyle: (TextColor: #ffffff(1))), Hovered: (Background: (Color: #3a3a3a(1)), LabelStyle: (TextColor: #ffffff(1)))); } }");
                                       eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#" + groupId + " #AnimationButton" + animIndex, EventData.of("Action", "selectAnimation").append("AnimationName", animationName), false);
                                    }
                                 }
                              }
                           }
                        }
                     }
                  } catch (Exception var38) {
                     ((HytaleLogger.Api)this.plugin.getLogger().at(Level.FINE).withCause(var38)).log("Failed to load animations for entity");
                  }
               }
            }
         } catch (IllegalArgumentException var39) {
         }
      } else {
         commandBuilder.set("#NPCName.Value", "");
         commandBuilder.set("#NPCTitle.Value", "");
         commandBuilder.set("#InteractionHint.Value", "");
         commandBuilder.set("#DialogContent.Value", "");
         commandBuilder.set("#NextButtonText.Value", "");
         commandBuilder.set("#NextButtonCommand.Value", "");
         commandBuilder.set("#PreviousButtonText.Value", "");
         commandBuilder.set("#CloseButtonText.Value", "");
         commandBuilder.set("#CloseButtonCommand.Value", "");
         commandBuilder.set("#PreventCloseUntilLastPage.Value", false);
         commandBuilder.set("#EnablePreviousButton.Value", true);
         commandBuilder.set("#Frozen.Value", false);
         commandBuilder.set("#NonHostile.Value", false);
         commandBuilder.set("#Invulnerable.Value", true);
         commandBuilder.set("#ShowNameplate.Value", false);
         commandBuilder.set("#NameplateText.Value", "");
         commandBuilder.set("#IdleAnimation.Value", false);
         this.storedNPCName = "";
         this.storedNPCTitle = "";
         this.storedInteractionHint = "";
         this.storedDialogContent = "";
         this.storedNextButtonText = "";
         this.storedNextButtonCommand = "";
         this.storedPreviousButtonText = "";
         this.storedCloseButtonText = "";
         this.storedCloseButtonCommand = "";
         this.storedPreventCloseUntilLastPage = false;
         this.storedEnablePreviousButton = true;
         this.storedFrozen = false;
         this.storedNonHostile = false;
         this.storedInvulnerable = true;
         this.storedShowNameplate = false;
         this.storedNameplateText = "";
         this.storedEnableIdleAnimation = false;
         this.storedCustomButton1Text = "";
         this.storedCustomButton1Command = "";
         this.storedEnableCustomButton1 = false;
         this.storedCustomButton2Text = "";
         this.storedCustomButton2Command = "";
         this.storedEnableCustomButton2 = false;
      }

      try {
         Player player = (Player)store.getComponent(ref, Player.getComponentType());
         if (player != null) {
            TransformComponent transform = (TransformComponent)store.getComponent(ref, TransformComponent.getComponentType());
            if (transform != null) {
               Vector3d playerPos = transform.getPosition();
               List nearbyEntities = TargetUtil.getAllEntitiesInSphere(playerPos, 5.0, store);
               commandBuilder.clear("#EntityList");
               index = 0;
               Iterator var58 = nearbyEntities.iterator();

               while(var58.hasNext()) {
                  Ref entityRef = (Ref)var58.next();
                  if (entityRef != null && entityRef.isValid() && !Objects.equals(entityRef, ref)) {
                     try {
                        UUIDComponent uuidComponent = (UUIDComponent)store.getComponent(entityRef, UUIDComponent.getComponentType());
                        if (uuidComponent != null) {
                           UUID entityUuid = uuidComponent.getUuid();
                           entityName = "Entity";
                           entityType = "Unknown";
                           PlayerRef playerRef = (PlayerRef)store.getComponent(entityRef, PlayerRef.getComponentType());
                           String var10000;
                           if (playerRef != null) {
                              var10000 = entityUuid.toString();
                              entityName = "Player " + var10000.substring(0, 8);

                              entityType = "Player";
                           } else {
                              ModelComponent model = (ModelComponent)store.getComponent(entityRef, ModelComponent.getComponentType());
                              if (model != null && model.getModel() != null) {
                                 entityType = model.getModel().getModelAssetId();
                                 entityName = entityType.substring(entityType.lastIndexOf(47) + 1);
                              }
                           }

                           NPC linkedNPC = this.plugin.getNPCManager().getNPCByEntityId(entityUuid);
                           String linkStatus = "";
                           String buttonText = "Link";
                           if (linkedNPC != null) {
                              var10000 = linkedNPC.getName() != null ? linkedNPC.getName() : "Unnamed NPC";
                              linkStatus = "Linked to: " + var10000;
                              buttonText = "Re-link";
                           } else {
                              linkStatus = "Not linked";
                           }

                           commandBuilder.append("#EntityList", "Pages/NPCDialog_EntityEntry.ui");
                           commandBuilder.set("#EntityList[" + index + "] #EntityName.Text", entityName);
                           commandBuilder.set("#EntityList[" + index + "] #EntityType.Text", entityType);
                           commandBuilder.set("#EntityList[" + index + "] #NPCLinkStatus.Text", linkStatus);
                           if (linkedNPC != null) {
                              commandBuilder.set("#EntityList[" + index + "] #SelectButton.Text", "Re-link");
                           } else {
                              commandBuilder.set("#EntityList[" + index + "] #SelectButton.Text", "Link");
                           }

                           eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#EntityList[" + index + "] #SelectButton", EventData.of("Action", "selectEntity").append("EntityId", entityUuid.toString()).append("@SelectedNPCId", "#NPCSelect.Value"), false);
                           ++index;
                           if (index >= 50) {
                              break;
                           }
                        }
                     } catch (Exception var36) {
                        ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(var36)).log("Failed to add entity to list");
                     }
                  }
               }

               if (index == 0) {
                  commandBuilder.appendInline("#EntityList", "Label { Text: \"No entities nearby\"; Style: (TextColor: #96a9be, FontSize: 14, HorizontalAlignment: Center); Anchor: (Top: 20); }");
               }
            }
         }
      } catch (Exception var37) {
         e = var37;
         ((HytaleLogger.Api)this.plugin.getLogger().at(Level.SEVERE).withCause(e)).log("Failed to populate entity list");
      }

      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NPCName", EventData.of("@NPCName", "#NPCName.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NPCTitle", EventData.of("@NPCTitle", "#NPCTitle.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#InteractionHint", EventData.of("@InteractionHint", "#InteractionHint.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#DialogContent", EventData.of("@DialogContent", "#DialogContent.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NextButtonText", EventData.of("@NextButtonText", "#NextButtonText.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NextButtonCommand", EventData.of("@NextButtonCommand", "#NextButtonCommand.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#PreviousButtonText", EventData.of("@PreviousButtonText", "#PreviousButtonText.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CloseButtonText", EventData.of("@CloseButtonText", "#CloseButtonText.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CloseButtonCommand", EventData.of("@CloseButtonCommand", "#CloseButtonCommand.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#PreventCloseUntilLastPage", EventData.of("@PreventCloseUntilLastPage", "#PreventCloseUntilLastPage.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#EnablePreviousButton", EventData.of("@EnablePreviousButton", "#EnablePreviousButton.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#Frozen", EventData.of("@Frozen", "#Frozen.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NonHostile", EventData.of("@NonHostile", "#NonHostile.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#Invulnerable", EventData.of("@Invulnerable", "#Invulnerable.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#ShowNameplate", EventData.of("@ShowNameplate", "#ShowNameplate.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NameplateText", EventData.of("@NameplateText", "#NameplateText.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#IdleAnimation", EventData.of("@EnableIdleAnimation", "#IdleAnimation.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CustomButton1Text", EventData.of("@CustomButton1Text", "#CustomButton1Text.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CustomButton1Command", EventData.of("@CustomButton1Command", "#CustomButton1Command.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#EnableCustomButton1", EventData.of("@EnableCustomButton1", "#EnableCustomButton1.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CustomButton2Text", EventData.of("@CustomButton2Text", "#CustomButton2Text.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CustomButton2Command", EventData.of("@CustomButton2Command", "#CustomButton2Command.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#EnableCustomButton2", EventData.of("@EnableCustomButton2", "#EnableCustomButton2.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CreateNPCButton", EventData.of("Action", "create"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#SaveNPCButton", EventData.of("Action", "save").append("@SelectedNPCId", "#NPCSelect.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#AddPageButton", EventData.of("Action", "addPage").append("@SelectedNPCId", "#NPCSelect.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#DeleteNPCButton", EventData.of("Action", "delete").append("@SelectedNPCId", "#NPCSelect.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NPCSelect", EventData.of("@SelectedNPCId", "#NPCSelect.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#PageSelect", EventData.of("@SelectedPageId", "#PageSelect.Value"), false);
   }

   public void handleDataEvent(@Nonnull Ref ref, @Nonnull Store store, @Nonnull NPCAdminData data) {
      super.handleDataEvent(ref, store, data);
      Player player = (Player)store.getComponent(ref, Player.getComponentType());
      if (player != null) {
         if (data.NPCName != null) {
            this.storedNPCName = data.NPCName;
         }

         if (data.NPCTitle != null) {
            this.storedNPCTitle = data.NPCTitle;
         }

         if (data.InteractionHint != null) {
            this.storedInteractionHint = data.InteractionHint;
         }

         if (data.DialogContent != null) {
            this.storedDialogContent = data.DialogContent;
         }

         if (data.NextButtonText != null) {
            this.storedNextButtonText = data.NextButtonText;
         }

         if (data.PreventCloseUntilLastPage != null) {
            this.storedPreventCloseUntilLastPage = data.PreventCloseUntilLastPage;
         }

         if (data.CloseButtonCommand != null) {
            this.storedCloseButtonCommand = data.CloseButtonCommand;
         }

         if (data.EnablePreviousButton != null) {
            this.storedEnablePreviousButton = data.EnablePreviousButton;
         }

         if (data.NextButtonCommand != null) {
            this.storedNextButtonCommand = data.NextButtonCommand;
         }

         if (data.PreviousButtonText != null) {
            this.storedPreviousButtonText = data.PreviousButtonText;
         }

         if (data.CloseButtonText != null) {
            this.storedCloseButtonText = data.CloseButtonText;
         }

         if (data.Frozen != null) {
            this.storedFrozen = data.Frozen;
         }

         if (data.NonHostile != null) {
            this.storedNonHostile = data.NonHostile;
         }

         if (data.Invulnerable != null) {
            this.storedInvulnerable = data.Invulnerable;
         }

         if (data.ShowNameplate != null) {
            this.storedShowNameplate = data.ShowNameplate;
         }

         if (data.NameplateText != null) {
            this.storedNameplateText = data.NameplateText;
         }

         if (data.EnableIdleAnimation != null) {
            this.storedEnableIdleAnimation = data.EnableIdleAnimation;
         }

         if (data.CustomButton1Text != null) {
            this.storedCustomButton1Text = data.CustomButton1Text;
         }

         if (data.CustomButton1Command != null) {
            this.storedCustomButton1Command = data.CustomButton1Command;
         }

         if (data.EnableCustomButton1 != null) {
            this.storedEnableCustomButton1 = data.EnableCustomButton1;
         }

         if (data.CustomButton2Text != null) {
            this.storedCustomButton2Text = data.CustomButton2Text;
         }

         if (data.CustomButton2Command != null) {
            this.storedCustomButton2Command = data.CustomButton2Command;
         }

         if (data.EnableCustomButton2 != null) {
            this.storedEnableCustomButton2 = data.EnableCustomButton2;
         }

         String newSelection;
         if (data.SelectedPageId != null && !data.SelectedPageId.trim().isEmpty()) {
            newSelection = data.SelectedPageId.trim();
            if (!newSelection.equals(this.selectedPageId)) {
               this.selectedPageId = newSelection;
               this.rebuild();
            }
         }

         if (data.SelectedNPCId != null && !data.SelectedNPCId.trim().isEmpty()) {
            newSelection = data.SelectedNPCId.trim();
            if (data.Action == null) {
               if (!newSelection.equals(this.selectedNPCId)) {
                  this.selectedNPCId = newSelection;
                  this.selectedPageId = null;
                  this.handleSelectNPC(player, data);
               } else {
                  this.selectedNPCId = newSelection;
               }
            } else if (!newSelection.equals(this.selectedNPCId)) {
               this.selectedNPCId = newSelection;
               this.selectedPageId = null;
            }
         } else if (data.SelectedNPCId != null && data.SelectedNPCId.trim().isEmpty() && this.selectedNPCId != null && data.Action == null) {
            this.selectedNPCId = null;
            this.selectedPageId = null;
            this.handleSelectNPC(player, data);
         }

         if (data.Action != null) {
            switch (data.Action) {
               case "create" -> this.handleCreateNPC(player, data);
               case "save" -> this.handleSaveNPC(player, data, ref, store);
               case "addPage" -> this.handleAddPage(player, data);
               case "delete" -> this.handleDeleteNPC(player, data);
               case "selectEntity" -> this.handleSelectEntity(player, data, ref, store);
               case "selectAnimation" -> this.handleSelectAnimation(player, data);
            }
         }

      }
   }

   private void handleSelectEntity(Player player, NPCAdminData data, @Nonnull Ref ref, @Nonnull Store store) {
      if (data.EntityId != null && !data.EntityId.trim().isEmpty()) {
         try {
            UUID entityUuid = UUID.fromString(data.EntityId);
            String npcIdStr = this.selectedNPCId != null ? this.selectedNPCId : data.SelectedNPCId;
            if (npcIdStr != null && !npcIdStr.trim().isEmpty()) {
               UUID npcId = UUID.fromString(npcIdStr);
               NPC npc = this.plugin.getNPCManager().getNPC(npcId);
               if (npc != null) {
                  npc.setEntityId(entityUuid);
                  npc.setFrozen(this.storedFrozen);
                  npc.setNonHostile(this.storedNonHostile);
                  npc.setInvulnerable(this.storedInvulnerable);
                  npc.setShowNameplate(this.storedShowNameplate);
                  npc.setNameplateText(this.storedNameplateText != null && !this.storedNameplateText.trim().isEmpty() ? this.storedNameplateText : null);
                  npc.setEnableIdleAnimation(this.storedEnableIdleAnimation);
                  if (this.storedSelectedIdleAnimation != null) {
                     npc.setSelectedIdleAnimation(this.storedSelectedIdleAnimation);
                  }

                  EntityStore entityStore = (EntityStore)store.getExternalData();
                  World world = entityStore.getWorld();
                  Ref entityRef = world.getEntityStore().getRefFromUUID(entityUuid);
                  if (entityRef != null && entityRef.isValid()) {
                     this.plugin.getNPCManager().addNPC(npc);
                     this.plugin.getNPCManager().addInteractionToEntity(entityRef, world);
                  }

                  this.playerRef.sendMessage(Message.raw("§aEntity linked to NPC: " + npc.getName()));
                  this.rebuild();
               } else {
                  this.playerRef.sendMessage(Message.raw("NPC not found! Please select a valid NPC first."));
               }
            } else {
               this.playerRef.sendMessage(Message.raw("Please select an NPC from the dropdown first!"));
            }
         } catch (IllegalArgumentException var12) {
            this.playerRef.sendMessage(Message.raw("Invalid entity ID!"));
         }
      }

   }

   private void handleSelectAnimation(Player player, NPCAdminData data) {
      if (data.AnimationName != null && !data.AnimationName.trim().isEmpty()) {
         this.storedSelectedIdleAnimation = data.AnimationName;
         String npcIdStr = this.selectedNPCId;
         if (npcIdStr != null && !npcIdStr.trim().isEmpty()) {
            try {
               UUID npcId = UUID.fromString(npcIdStr);
               NPC npc = this.plugin.getNPCManager().getNPC(npcId);
               if (npc != null) {
                  npc.setSelectedIdleAnimation(this.storedSelectedIdleAnimation);
               }
            } catch (IllegalArgumentException var6) {
            }
         }

         this.rebuild();
      }

   }

   private void handleSelectNPC(Player player, NPCAdminData data) {
      this.rebuild();
   }

   private void handleCreateNPC(Player player, NPCAdminData data) {
      UUID npcId = UUID.randomUUID();
      NPC npc = new NPC(npcId, (UUID)null, this.storedNPCName != null && !this.storedNPCName.trim().isEmpty() ? this.storedNPCName : "New NPC", this.storedNPCTitle != null ? this.storedNPCTitle : "");
      if (this.storedInteractionHint != null && !this.storedInteractionHint.trim().isEmpty()) {
         npc.setInteractionHint(this.storedInteractionHint);
      }

      if (this.storedDialogContent != null && !this.storedDialogContent.trim().isEmpty()) {
         UUID pageId = UUID.randomUUID();
         DialogPage firstPage = new DialogPage(pageId, this.storedNPCTitle != null ? this.storedNPCTitle : "", this.storedDialogContent);
         if (this.storedNextButtonText != null && !this.storedNextButtonText.trim().isEmpty()) {
            firstPage.setNextButtonText(this.storedNextButtonText);
         }

         if (this.storedNextButtonCommand != null && !this.storedNextButtonCommand.trim().isEmpty()) {
            firstPage.setNextButtonCommand(this.storedNextButtonCommand);
         }

         if (this.storedPreviousButtonText != null && !this.storedPreviousButtonText.trim().isEmpty()) {
            firstPage.setPreviousButtonText(this.storedPreviousButtonText);
         }

         if (this.storedCloseButtonText != null && !this.storedCloseButtonText.trim().isEmpty()) {
            firstPage.setCloseButtonText(this.storedCloseButtonText);
         }

         if (this.storedCloseButtonCommand != null && !this.storedCloseButtonCommand.trim().isEmpty()) {
            firstPage.setCloseButtonCommand(this.storedCloseButtonCommand);
         }

         firstPage.setEnablePreviousButton(this.storedEnablePreviousButton);
         if (this.storedCustomButton1Text != null && !this.storedCustomButton1Text.trim().isEmpty()) {
            firstPage.setCustomButton1Text(this.storedCustomButton1Text);
         }

         if (this.storedCustomButton1Command != null && !this.storedCustomButton1Command.trim().isEmpty()) {
            firstPage.setCustomButton1Command(this.storedCustomButton1Command);
         }

         firstPage.setEnableCustomButton1(this.storedEnableCustomButton1);
         if (this.storedCustomButton2Text != null && !this.storedCustomButton2Text.trim().isEmpty()) {
            firstPage.setCustomButton2Text(this.storedCustomButton2Text);
         }

         if (this.storedCustomButton2Command != null && !this.storedCustomButton2Command.trim().isEmpty()) {
            firstPage.setCustomButton2Command(this.storedCustomButton2Command);
         }

         firstPage.setEnableCustomButton2(this.storedEnableCustomButton2);
         npc.addPage(firstPage);
      }

      npc.setPreventCloseUntilLastPage(this.storedPreventCloseUntilLastPage);
      npc.setFrozen(this.storedFrozen);
      npc.setNonHostile(this.storedNonHostile);
      npc.setInvulnerable(this.storedInvulnerable);
      npc.setShowNameplate(this.storedShowNameplate);
      npc.setNameplateText(this.storedNameplateText != null && !this.storedNameplateText.trim().isEmpty() ? this.storedNameplateText : null);
      npc.setEnableIdleAnimation(this.storedEnableIdleAnimation);
      if (this.storedSelectedIdleAnimation != null) {
         npc.setSelectedIdleAnimation(this.storedSelectedIdleAnimation);
      }

      this.plugin.getNPCManager().addNPC(npc);
      this.playerRef.sendMessage(Message.raw("§aNPC created successfully!"));
      this.selectedNPCId = npcId.toString();
      this.rebuild();
   }

   private void handleSaveNPC(Player player, NPCAdminData data, @Nonnull Ref ref, @Nonnull Store store) {
      String npcIdStr = this.selectedNPCId != null ? this.selectedNPCId : data.SelectedNPCId;
      if (npcIdStr != null && !npcIdStr.trim().isEmpty()) {
         try {
            UUID npcId = UUID.fromString(npcIdStr);
            NPC npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc != null) {
               if (this.storedNPCName != null && !this.storedNPCName.trim().isEmpty()) {
                  npc.setName(this.storedNPCName);
               }

               if (this.storedNPCTitle != null) {
                  npc.setDisplayTitle(this.storedNPCTitle);
               }

               if (this.storedInteractionHint != null) {
                  npc.setInteractionHint(this.storedInteractionHint.trim().isEmpty() ? null : this.storedInteractionHint);
               }

               npc.setPreventCloseUntilLastPage(this.storedPreventCloseUntilLastPage);
               npc.setFrozen(this.storedFrozen);
               npc.setNonHostile(this.storedNonHostile);
               npc.setInvulnerable(this.storedInvulnerable);
               npc.setShowNameplate(this.storedShowNameplate);
               npc.setNameplateText(this.storedNameplateText != null && !this.storedNameplateText.trim().isEmpty() ? this.storedNameplateText : null);
               npc.setEnableIdleAnimation(this.storedEnableIdleAnimation);
               if (this.storedSelectedIdleAnimation != null) {
                  npc.setSelectedIdleAnimation(this.storedSelectedIdleAnimation);
               }

               DialogPage targetPage = null;
               UUID pageId;
               if (this.selectedPageId != null && !this.selectedPageId.trim().isEmpty()) {
                  try {
                     pageId = UUID.fromString(this.selectedPageId);
                     targetPage = npc.getPage(pageId);
                  } catch (IllegalArgumentException var11) {
                  }
               }

               if (targetPage == null) {
                  targetPage = npc.getFirstPage();
               }

               if (targetPage != null) {
                  if (this.storedNPCTitle != null) {
                     targetPage.setTitle(this.storedNPCTitle);
                  }

                  if (this.storedDialogContent != null) {
                     targetPage.setContent(this.storedDialogContent);
                  }

                  if (this.storedNextButtonText != null) {
                     targetPage.setNextButtonText(this.storedNextButtonText.trim().isEmpty() ? null : this.storedNextButtonText);
                  }

                  if (this.storedNextButtonCommand != null) {
                     targetPage.setNextButtonCommand(this.storedNextButtonCommand.trim().isEmpty() ? null : this.storedNextButtonCommand);
                  }

                  if (this.storedPreviousButtonText != null) {
                     targetPage.setPreviousButtonText(this.storedPreviousButtonText.trim().isEmpty() ? null : this.storedPreviousButtonText);
                  }

                  if (this.storedCloseButtonText != null) {
                     targetPage.setCloseButtonText(this.storedCloseButtonText.trim().isEmpty() ? null : this.storedCloseButtonText);
                  }

                  if (this.storedCloseButtonCommand != null) {
                     targetPage.setCloseButtonCommand(this.storedCloseButtonCommand.trim().isEmpty() ? null : this.storedCloseButtonCommand);
                  }

                  targetPage.setEnablePreviousButton(this.storedEnablePreviousButton);
                  if (this.storedCustomButton1Text != null) {
                     targetPage.setCustomButton1Text(this.storedCustomButton1Text.trim().isEmpty() ? null : this.storedCustomButton1Text);
                  }

                  if (this.storedCustomButton1Command != null) {
                     targetPage.setCustomButton1Command(this.storedCustomButton1Command.trim().isEmpty() ? null : this.storedCustomButton1Command);
                  }

                  targetPage.setEnableCustomButton1(this.storedEnableCustomButton1);
                  if (this.storedCustomButton2Text != null) {
                     targetPage.setCustomButton2Text(this.storedCustomButton2Text.trim().isEmpty() ? null : this.storedCustomButton2Text);
                  }

                  if (this.storedCustomButton2Command != null) {
                     targetPage.setCustomButton2Command(this.storedCustomButton2Command.trim().isEmpty() ? null : this.storedCustomButton2Command);
                  }

                  targetPage.setEnableCustomButton2(this.storedEnableCustomButton2);
               } else {
                  pageId = UUID.randomUUID();
                  targetPage = new DialogPage(pageId, this.storedNPCTitle != null ? this.storedNPCTitle : "", this.storedDialogContent != null ? this.storedDialogContent : "");
                  if (this.storedNextButtonText != null && !this.storedNextButtonText.trim().isEmpty()) {
                     targetPage.setNextButtonText(this.storedNextButtonText);
                  }

                  if (this.storedNextButtonCommand != null && !this.storedNextButtonCommand.trim().isEmpty()) {
                     targetPage.setNextButtonCommand(this.storedNextButtonCommand);
                  }

                  if (this.storedPreviousButtonText != null && !this.storedPreviousButtonText.trim().isEmpty()) {
                     targetPage.setPreviousButtonText(this.storedPreviousButtonText);
                  }

                  if (this.storedCloseButtonText != null && !this.storedCloseButtonText.trim().isEmpty()) {
                     targetPage.setCloseButtonText(this.storedCloseButtonText);
                  }

                  if (this.storedCloseButtonCommand != null && !this.storedCloseButtonCommand.trim().isEmpty()) {
                     targetPage.setCloseButtonCommand(this.storedCloseButtonCommand);
                  }

                  targetPage.setEnablePreviousButton(this.storedEnablePreviousButton);
                  if (this.storedCustomButton1Text != null && !this.storedCustomButton1Text.trim().isEmpty()) {
                     targetPage.setCustomButton1Text(this.storedCustomButton1Text);
                  }

                  if (this.storedCustomButton1Command != null && !this.storedCustomButton1Command.trim().isEmpty()) {
                     targetPage.setCustomButton1Command(this.storedCustomButton1Command);
                  }

                  targetPage.setEnableCustomButton1(this.storedEnableCustomButton1);
                  if (this.storedCustomButton2Text != null && !this.storedCustomButton2Text.trim().isEmpty()) {
                     targetPage.setCustomButton2Text(this.storedCustomButton2Text);
                  }

                  if (this.storedCustomButton2Command != null && !this.storedCustomButton2Command.trim().isEmpty()) {
                     targetPage.setCustomButton2Command(this.storedCustomButton2Command);
                  }

                  targetPage.setEnableCustomButton2(this.storedEnableCustomButton2);
                  npc.addPage(targetPage);
                  if (npc.getFirstPageId() == null) {
                     npc.setFirstPageId(pageId);
                  }

                  this.selectedPageId = pageId.toString();
               }

               this.plugin.getNPCManager().addNPC(npc);
               if (npc.getEntityId() != null) {
                  EntityStore entityStore = (EntityStore)store.getExternalData();
                  World world = entityStore.getWorld();
                  if (world != null) {
                     this.plugin.getNPCManager().addInteractionToEntity(world.getEntityStore().getRefFromUUID(npc.getEntityId()), world);
                  }
               }

               this.playerRef.sendMessage(Message.raw("§aNPC saved successfully!"));
               this.rebuild();
            } else {
               this.playerRef.sendMessage(Message.raw("NPC not found!"));
            }
         } catch (IllegalArgumentException var12) {
            this.playerRef.sendMessage(Message.raw("Invalid NPC ID!"));
         }
      } else {
         this.playerRef.sendMessage(Message.raw("Please select an NPC first!"));
      }

   }

   private void handleAddPage(Player player, NPCAdminData data) {
      String npcIdStr = this.selectedNPCId;
      if (npcIdStr == null || npcIdStr.trim().isEmpty()) {
         npcIdStr = data.SelectedNPCId;
      }

      if (npcIdStr != null && !npcIdStr.trim().isEmpty() && !npcIdStr.equals("(New NPC)")) {
         try {
            UUID npcId = UUID.fromString(npcIdStr);
            NPC npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc != null) {
               UUID pageId = UUID.randomUUID();
               DialogPage newPage = new DialogPage(pageId, this.storedNPCTitle != null && !this.storedNPCTitle.trim().isEmpty() ? this.storedNPCTitle : "New Page", this.storedDialogContent != null ? this.storedDialogContent : "");
               if (this.storedNextButtonText != null && !this.storedNextButtonText.trim().isEmpty()) {
                  newPage.setNextButtonText(this.storedNextButtonText);
               }

               if (this.storedNextButtonCommand != null && !this.storedNextButtonCommand.trim().isEmpty()) {
                  newPage.setNextButtonCommand(this.storedNextButtonCommand);
               }

               if (this.storedPreviousButtonText != null && !this.storedPreviousButtonText.trim().isEmpty()) {
                  newPage.setPreviousButtonText(this.storedPreviousButtonText);
               }

               if (this.storedCloseButtonText != null && !this.storedCloseButtonText.trim().isEmpty()) {
                  newPage.setCloseButtonText(this.storedCloseButtonText);
               }

               if (this.storedCloseButtonCommand != null && !this.storedCloseButtonCommand.trim().isEmpty()) {
                  newPage.setCloseButtonCommand(this.storedCloseButtonCommand);
               }

               newPage.setEnablePreviousButton(this.storedEnablePreviousButton);
               if (this.storedCustomButton1Text != null && !this.storedCustomButton1Text.trim().isEmpty()) {
                  newPage.setCustomButton1Text(this.storedCustomButton1Text);
               }

               if (this.storedCustomButton1Command != null && !this.storedCustomButton1Command.trim().isEmpty()) {
                  newPage.setCustomButton1Command(this.storedCustomButton1Command);
               }

               newPage.setEnableCustomButton1(this.storedEnableCustomButton1);
               if (this.storedCustomButton2Text != null && !this.storedCustomButton2Text.trim().isEmpty()) {
                  newPage.setCustomButton2Text(this.storedCustomButton2Text);
               }

               if (this.storedCustomButton2Command != null && !this.storedCustomButton2Command.trim().isEmpty()) {
                  newPage.setCustomButton2Command(this.storedCustomButton2Command);
               }

               newPage.setEnableCustomButton2(this.storedEnableCustomButton2);
               npc.addPage(newPage);
               if (npc.getFirstPageId() == null) {
                  npc.setFirstPageId(pageId);
               }

               this.plugin.getNPCManager().addNPC(npc);
               this.selectedPageId = pageId.toString();
               this.playerRef.sendMessage(Message.raw("§aDialog page added!"));
               this.rebuild();
            } else {
               this.playerRef.sendMessage(Message.raw("NPC not found! Selected NPC ID: " + npcIdStr));
            }
         } catch (IllegalArgumentException var8) {
            IllegalArgumentException e = var8;
            this.playerRef.sendMessage(Message.raw("Invalid NPC ID: " + npcIdStr + " Error: " + e.getMessage()));
         }
      } else {
         String var10001 = this.selectedNPCId != null ? this.selectedNPCId : "null";
         this.playerRef.sendMessage(Message.raw("Please select an NPC first! (Current selection: " + var10001 + ", Data selection: " + (data.SelectedNPCId != null ? data.SelectedNPCId : "null") + ")"));
      }

   }

   private void handleDeleteNPC(Player player, NPCAdminData data) {
      String npcIdStr = this.selectedNPCId;
      if (npcIdStr != null && !npcIdStr.trim().isEmpty()) {
         try {
            UUID npcId = UUID.fromString(npcIdStr);
            NPC npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc != null) {
               String npcName = npc.getName() != null ? npc.getName() : "Unnamed NPC";
               this.plugin.getNPCManager().removeNPC(npcId);
               this.selectedNPCId = null;
               this.storedNPCName = "";
               this.storedNPCTitle = "";
               this.storedInteractionHint = "";
               this.storedDialogContent = "";
               this.playerRef.sendMessage(Message.raw("§aNPC deleted: " + npcName));
               this.rebuild();
            } else {
               this.playerRef.sendMessage(Message.raw("NPC not found!"));
            }
         } catch (IllegalArgumentException var7) {
            this.playerRef.sendMessage(Message.raw("Invalid NPC ID!"));
         }
      } else {
         this.playerRef.sendMessage(Message.raw("Please select an NPC to delete first!"));
      }

   }

   public static class NPCAdminData {
      private static final BuilderCodec.Builder BUILDER = BuilderCodec.builder(NPCAdminData.class, NPCAdminData::new);
      public static final BuilderCodec CODEC;
      public String Action;
      public String SelectedNPCId;
      public String SelectedPageId;
      public String NPCName;
      public String NPCTitle;
      public String InteractionHint;
      public String DialogContent;
      public String EntityId;
      public String NextButtonText;
      public String NextButtonCommand;
      public String PreviousButtonText;
      public String CloseButtonText;
      public Boolean PreventCloseUntilLastPage;
      public String CloseButtonCommand;
      public Boolean EnablePreviousButton;
      public Boolean Frozen;
      public Boolean NonHostile;
      public Boolean Invulnerable;
      public Boolean ShowNameplate;
      public String NameplateText;
      public Boolean EnableIdleAnimation;
      public String AnimationName;
      public String CustomButton1Text;
      public String CustomButton1Command;
      public Boolean EnableCustomButton1;
      public String CustomButton2Text;
      public String CustomButton2Command;
      public Boolean EnableCustomButton2;

      static {
         CODEC = ((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)BUILDER.addField(new KeyedCodec("Action", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).Action = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).Action;
         })).addField(new KeyedCodec("@SelectedNPCId", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).SelectedNPCId = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).SelectedNPCId;
         })).addField(new KeyedCodec("@NPCName", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).NPCName = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).NPCName;
         })).addField(new KeyedCodec("@NPCTitle", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).NPCTitle = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).NPCTitle;
         })).addField(new KeyedCodec("@InteractionHint", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).InteractionHint = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).InteractionHint;
         })).addField(new KeyedCodec("@DialogContent", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).DialogContent = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).DialogContent;
         })).addField(new KeyedCodec("@SelectedPageId", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).SelectedPageId = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).SelectedPageId;
         })).addField(new KeyedCodec("EntityId", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).EntityId = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).EntityId;
         })).addField(new KeyedCodec("@NextButtonText", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).NextButtonText = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).NextButtonText;
         })).addField(new KeyedCodec("@NextButtonCommand", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).NextButtonCommand = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).NextButtonCommand;
         })).addField(new KeyedCodec("@PreviousButtonText", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).PreviousButtonText = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).PreviousButtonText;
         })).addField(new KeyedCodec("@CloseButtonText", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).CloseButtonText = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).CloseButtonText;
         })).addField(new KeyedCodec("@PreventCloseUntilLastPage", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((NPCAdminData)d).PreventCloseUntilLastPage = (Boolean)v;
            } else if (v instanceof String) {
               ((NPCAdminData)d).PreventCloseUntilLastPage = Boolean.parseBoolean((String)v);
            } else {
               ((NPCAdminData)d).PreventCloseUntilLastPage = false;
            }

         }, (d) -> {
            return ((NPCAdminData)d).PreventCloseUntilLastPage;
         })).addField(new KeyedCodec("@CloseButtonCommand", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).CloseButtonCommand = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).CloseButtonCommand;
         })).addField(new KeyedCodec("@EnablePreviousButton", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((NPCAdminData)d).EnablePreviousButton = (Boolean)v;
            } else if (v instanceof String) {
               ((NPCAdminData)d).EnablePreviousButton = Boolean.parseBoolean((String)v);
            } else {
               ((NPCAdminData)d).EnablePreviousButton = true;
            }

         }, (d) -> {
            return ((NPCAdminData)d).EnablePreviousButton;
         })).addField(new KeyedCodec("@Frozen", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((NPCAdminData)d).Frozen = (Boolean)v;
            } else if (v instanceof String) {
               ((NPCAdminData)d).Frozen = Boolean.parseBoolean((String)v);
            } else {
               ((NPCAdminData)d).Frozen = false;
            }

         }, (d) -> {
            return ((NPCAdminData)d).Frozen;
         })).addField(new KeyedCodec("@NonHostile", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((NPCAdminData)d).NonHostile = (Boolean)v;
            } else if (v instanceof String) {
               ((NPCAdminData)d).NonHostile = Boolean.parseBoolean((String)v);
            } else {
               ((NPCAdminData)d).NonHostile = false;
            }

         }, (d) -> {
            return ((NPCAdminData)d).NonHostile;
         })).addField(new KeyedCodec("@Invulnerable", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((NPCAdminData)d).Invulnerable = (Boolean)v;
            } else if (v instanceof String) {
               ((NPCAdminData)d).Invulnerable = Boolean.parseBoolean((String)v);
            } else {
               ((NPCAdminData)d).Invulnerable = true;
            }

         }, (d) -> {
            return ((NPCAdminData)d).Invulnerable;
         })).addField(new KeyedCodec("@ShowNameplate", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((NPCAdminData)d).ShowNameplate = (Boolean)v;
            } else if (v instanceof String) {
               ((NPCAdminData)d).ShowNameplate = Boolean.parseBoolean((String)v);
            } else {
               ((NPCAdminData)d).ShowNameplate = false;
            }

         }, (d) -> {
            return ((NPCAdminData)d).ShowNameplate;
         })).addField(new KeyedCodec("@NameplateText", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).NameplateText = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).NameplateText;
         })).addField(new KeyedCodec("@EnableIdleAnimation", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((NPCAdminData)d).EnableIdleAnimation = (Boolean)v;
            } else if (v instanceof String) {
               ((NPCAdminData)d).EnableIdleAnimation = Boolean.parseBoolean((String)v);
            } else {
               ((NPCAdminData)d).EnableIdleAnimation = false;
            }

         }, (d) -> {
            return ((NPCAdminData)d).EnableIdleAnimation;
         })).addField(new KeyedCodec("AnimationName", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).AnimationName = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).AnimationName;
         })).addField(new KeyedCodec("@CustomButton1Text", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).CustomButton1Text = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).CustomButton1Text;
         })).addField(new KeyedCodec("@CustomButton1Command", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).CustomButton1Command = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).CustomButton1Command;
         })).addField(new KeyedCodec("@EnableCustomButton1", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((NPCAdminData)d).EnableCustomButton1 = (Boolean)v;
            } else if (v instanceof String) {
               ((NPCAdminData)d).EnableCustomButton1 = Boolean.parseBoolean((String)v);
            } else {
               ((NPCAdminData)d).EnableCustomButton1 = false;
            }

         }, (d) -> {
            return ((NPCAdminData)d).EnableCustomButton1;
         })).addField(new KeyedCodec("@CustomButton2Text", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).CustomButton2Text = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).CustomButton2Text;
         })).addField(new KeyedCodec("@CustomButton2Command", Codec.STRING), (d, v) -> {
            ((NPCAdminData)d).CustomButton2Command = (String)v;
         }, (d) -> {
            return ((NPCAdminData)d).CustomButton2Command;
         })).addField(new KeyedCodec("@EnableCustomButton2", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((NPCAdminData)d).EnableCustomButton2 = (Boolean)v;
            } else if (v instanceof String) {
               ((NPCAdminData)d).EnableCustomButton2 = Boolean.parseBoolean((String)v);
            } else {
               ((NPCAdminData)d).EnableCustomButton2 = false;
            }

         }, (d) -> {
            return ((NPCAdminData)d).EnableCustomButton2;
         })).build();
      }
   }
}
