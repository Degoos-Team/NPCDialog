package com.hytale.npcdialog.ui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.DropdownEntryInfo;
import com.hypixel.hytale.server.core.ui.LocalizableString;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hytale.npcdialog.NPCDialogPlugin;
import com.hytale.npcdialog.model.DialogPage;
import com.hytale.npcdialog.model.NPC;
import com.hytale.npcdialog.model.QuestRequirement;
import com.hytale.npcdialog.model.QuestReward;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import javax.annotation.Nonnull;

public class QuestAdminPage extends InteractiveCustomUIPage {
   private final NPCDialogPlugin plugin;
   private final UUID playerId;
   private String selectedNPCId;
   private String selectedPageId;
   private String selectedButton = "next";

   public QuestAdminPage(@Nonnull PlayerRef playerRef, @Nonnull NPCDialogPlugin plugin) {
      super(playerRef, CustomPageLifetime.CanDismiss, QuestAdminPage.QuestAdminData.CODEC);
      this.plugin = plugin;
      this.playerId = playerRef.getUuid();
   }

   public void build(@Nonnull Ref ref, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store store) {
      commandBuilder.append("Pages/NPCDialog_Quest.ui");
      Map npcs = this.plugin.getNPCManager().getAllNPCs();

      try {
         List npcEntries = new ArrayList();
         npcEntries.add(new DropdownEntryInfo(LocalizableString.fromString("(Select NPC)"), ""));
         List sortedNPCs = new ArrayList(npcs.values());
         sortedNPCs.sort((a, b) -> {
            String nameA = ((NPC)a).getName() != null ? ((NPC)a).getName() : "";
            String nameB = ((NPC)b).getName() != null ? ((NPC)b).getName() : "";
            return nameA.compareToIgnoreCase(nameB);
         });
         Iterator var8 = sortedNPCs.iterator();

         while(var8.hasNext()) {
            NPC npc = (NPC)var8.next();
            npcEntries.add(new DropdownEntryInfo(LocalizableString.fromString(npc.getName() != null ? npc.getName() : "Unnamed NPC"), npc.getNpcId().toString()));
         }

         if (!npcEntries.isEmpty()) {
            commandBuilder.set("#NPCSelect.Entries", npcEntries);
         }

         if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty()) {
            commandBuilder.set("#NPCSelect.Value", this.selectedNPCId);
         } else {
            commandBuilder.set("#NPCSelect.Value", "");
         }
      } catch (Exception var28) {
         Exception e = var28;
         ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to populate NPC dropdown in Quest Admin");
      }

      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty()) {
         try {
            UUID npcId = UUID.fromString(this.selectedNPCId);
            NPC npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc != null) {
               UUID requirementPageIdCheck = new UUID(0L, 0L);
               UUID currentPageIdCheck = this.selectedPageId != null && !this.selectedPageId.trim().isEmpty() ? UUID.fromString(this.selectedPageId) : requirementPageIdCheck;
               boolean showPrereqFields = currentPageIdCheck.equals(requirementPageIdCheck);
               if (showPrereqFields) {
                  String failureMessage = npc.getNpcPrerequisiteFailureMessage();
                  commandBuilder.set("#NPCPrerequisiteFailureMessage.Value", failureMessage != null ? failureMessage : "");
                  commandBuilder.set("#NPCPrerequisiteFailureMessage.Visible", true);
                  String notMetTitle = npc.getRequirementsNotMetTitle();
                  commandBuilder.set("#RequirementsNotMetTitle.Value", notMetTitle != null ? notMetTitle : "");
                  commandBuilder.set("#RequirementsNotMetTitle.Visible", true);
                  DialogPage reqPage = npc.getRequirementPage();
                  if (reqPage != null) {
                     String closeButtonText = reqPage.getCloseButtonText();
                     commandBuilder.set("#RequirementCloseButtonText.Value", closeButtonText != null ? closeButtonText : "");
                     commandBuilder.set("#RequirementCloseButtonText.Visible", true);
                  } else {
                     commandBuilder.set("#RequirementCloseButtonText.Value", "");
                     commandBuilder.set("#RequirementCloseButtonText.Visible", true);
                  }
               } else {
                  commandBuilder.set("#NPCPrerequisiteFailureMessage.Visible", false);
                  commandBuilder.set("#RequirementsNotMetTitle.Visible", false);
                  commandBuilder.set("#RequirementCloseButtonText.Visible", false);
               }

               List pageEntries = new ArrayList();
               UUID requirementPageId = new UUID(0L, 0L);
               pageEntries.add(new DropdownEntryInfo(LocalizableString.fromString("Requirement page"), requirementPageId.toString()));
               List pages = new ArrayList(npc.getPages());

               for(int i = 0; i < pages.size(); ++i) {
                  DialogPage page = (DialogPage)pages.get(i);
                  String pageLabel = "Page " + (i + 1);
                  if (page.getTitle() != null && !page.getTitle().trim().isEmpty()) {
                     pageLabel = pageLabel + ": " + page.getTitle();
                  }

                  pageEntries.add(new DropdownEntryInfo(LocalizableString.fromString(pageLabel), page.getPageId().toString()));
               }

               UUID pageId;
               boolean isRequirementPage;
               if (pageEntries.isEmpty()) {
                  commandBuilder.set("#PageSelect.Visible", false);
               } else {
                  commandBuilder.set("#PageSelect.Entries", pageEntries);
                  commandBuilder.set("#PageSelect.Visible", true);
                  if (this.selectedPageId != null && !this.selectedPageId.trim().isEmpty()) {
                     pageId = UUID.fromString(this.selectedPageId);
                     isRequirementPage = pageId.equals(requirementPageId);
                     boolean pageExists = isRequirementPage || npc.getPage(pageId) != null;
                     if (pageExists) {
                        commandBuilder.set("#PageSelect.Value", this.selectedPageId);
                     } else {
                        this.selectedPageId = requirementPageId.toString();
                        commandBuilder.set("#PageSelect.Value", this.selectedPageId);
                     }
                  } else {
                     this.selectedPageId = requirementPageId.toString();
                     commandBuilder.set("#PageSelect.Value", this.selectedPageId);
                  }
               }

               int i;
               DialogPage page;
               if (this.selectedPageId != null && !this.selectedPageId.trim().isEmpty()) {
                  try {
                     pageId = UUID.fromString(this.selectedPageId);
                     isRequirementPage = pageId.equals(requirementPageId);
                     if (isRequirementPage) {
                        List buttonEntries = new ArrayList();
                        buttonEntries.add(new DropdownEntryInfo(LocalizableString.fromString("Close Button"), "close"));
                        commandBuilder.set("#ButtonSelect.Entries", buttonEntries);
                        commandBuilder.set("#ButtonSelect.Visible", true);
                        if (this.selectedButton == null || this.selectedButton.trim().isEmpty()) {
                           this.selectedButton = "close";
                        }

                        if (!this.selectedButton.equals("close")) {
                           this.selectedButton = "close";
                        }

                        commandBuilder.set("#ButtonSelect.Value", this.selectedButton);
                        commandBuilder.clear("#ItemRequirementsList");
                        commandBuilder.clear("#CustomRequirementsList");
                        commandBuilder.clear("#NPCPrerequisitesList");
                        commandBuilder.clear("#ItemRewardsList");
                        commandBuilder.clear("#CustomRewardsList");
                        commandBuilder.clear("#ConsoleCommandsList");
                     } else {
                        page = this.getPageForEditing(npc, pageId);
                        if (page != null) {
                           List buttonEntries = new ArrayList();
                           List allPages = npc.getPages();
                           int currentPageIndex = -1;

                           for(i = 0; i < allPages.size(); ++i) {
                              if (((DialogPage)allPages.get(i)).getPageId().equals(page.getPageId())) {
                                 currentPageIndex = i;
                                 break;
                              }
                           }

                           boolean hasNext = currentPageIndex >= 0 && currentPageIndex < allPages.size() - 1;
                           boolean hasPrevious = currentPageIndex > 0;
                           boolean var10000;
                           if (npc.isPreventCloseUntilLastPage() && (currentPageIndex < 0 || currentPageIndex != allPages.size() - 1)) {
                              var10000 = false;
                           } else {
                              var10000 = true;
                           }

                           if (hasNext) {
                              buttonEntries.add(new DropdownEntryInfo(LocalizableString.fromString("Next Button"), "next"));
                           }

                           if (hasPrevious && page.isEnablePreviousButton()) {
                              buttonEntries.add(new DropdownEntryInfo(LocalizableString.fromString("Previous Button"), "previous"));
                           }

                           buttonEntries.add(new DropdownEntryInfo(LocalizableString.fromString("Close Button"), "close"));
                           if (buttonEntries.isEmpty()) {
                              commandBuilder.set("#ButtonSelect.Visible", false);
                              this.selectedButton = null;
                           } else {
                              commandBuilder.set("#ButtonSelect.Entries", buttonEntries);
                              commandBuilder.set("#ButtonSelect.Visible", true);
                              List buttonValues = new ArrayList();
                              if (hasNext) {
                                 buttonValues.add("next");
                              }

                              if (hasPrevious && page.isEnablePreviousButton()) {
                                 buttonValues.add("previous");
                              }

                              buttonValues.add("close");
                              if (this.selectedButton == null || this.selectedButton.trim().isEmpty()) {
                                 this.selectedButton = !buttonValues.isEmpty() ? (String)buttonValues.get(0) : "close";
                              }

                              boolean buttonExists = buttonValues.contains(this.selectedButton);
                              if (!buttonExists && !buttonValues.isEmpty()) {
                                 this.selectedButton = (String)buttonValues.get(0);
                              }

                              commandBuilder.set("#ButtonSelect.Value", this.selectedButton);
                           }
                        }
                     }
                  } catch (Exception var26) {
                  }
               } else {
                  commandBuilder.set("#ButtonSelect.Visible", false);
                  this.selectedButton = null;
               }

               if (this.selectedPageId != null && !this.selectedPageId.trim().isEmpty() && this.selectedButton != null && !this.selectedButton.trim().isEmpty()) {
                  try {
                     pageId = UUID.fromString(this.selectedPageId);
                     isRequirementPage = pageId.equals(requirementPageId);
                     if (isRequirementPage) {
                        page = npc.getOrCreateRequirementPage();
                        if (page != null && this.selectedButton != null) {
                           QuestRequirement requirement = page.getButtonRequirement(this.selectedButton);
                           QuestReward reward = page.getButtonReward(this.selectedButton);
                           commandBuilder.clear("#ItemRequirementsList");
                           commandBuilder.clear("#CustomRequirementsList");
                           commandBuilder.clear("#ItemRewardsList");
                           commandBuilder.clear("#CustomRewardsList");
                           String itemInfo;
                           String var40;
                           List itemRewards;
                           List customRewards;
                           List consoleCommands;
                           String command;
                           if (requirement != null) {
                              itemRewards = requirement.getItemRequirements();
                              if (itemRewards != null && !itemRewards.isEmpty()) {
                                 for(i = 0; i < itemRewards.size(); ++i) {
                                    QuestRequirement.ItemRequirement itemReq = (QuestRequirement.ItemRequirement)itemRewards.get(i);
                                    if (itemReq.isValid()) {
                                       commandBuilder.append("#ItemRequirementsList", "Pages/NPCDialog_Quest_ItemEntry.ui");
                                       var40 = itemReq.getItemId();
                                       itemInfo = var40 + ": " + itemReq.getQuantity();
                                       commandBuilder.set("#ItemRequirementsList[" + i + "] #ItemInfo.Text", itemInfo);
                                       command = itemReq.isConsume() ? "Consume: Yes" : "Consume: No";
                                       commandBuilder.set("#ItemRequirementsList[" + i + "] #ConsumeInfo.Text", command);
                                       eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#ItemRequirementsList[" + i + "] #RemoveButton", EventData.of("Action", "removeItemRequirement").append("ItemRequirementIndex", String.valueOf(i)), false);
                                    }
                                 }
                              }

                              customRewards = requirement.getCustomRequirements();
                              if (customRewards != null && !customRewards.isEmpty()) {
                                 for(i = 0; i < customRewards.size(); ++i) {
                                    QuestRequirement.CustomRequirement customReq = (QuestRequirement.CustomRequirement)customRewards.get(i);
                                    if (customReq.isValid()) {
                                       commandBuilder.append("#CustomRequirementsList", "Pages/NPCDialog_Quest_CustomEntry.ui");
                                       command = customReq.getRequirementId();
                                       commandBuilder.set("#CustomRequirementsList[" + i + "] #RequirementId.Text", command);
                                       if (customReq.getAmount() > 0.0) {
                                          commandBuilder.set("#CustomRequirementsList[" + i + "] #AmountInfo.Text", "Amount: " + customReq.getAmount());
                                       } else {
                                          commandBuilder.set("#CustomRequirementsList[" + i + "] #AmountInfo.Text", "");
                                       }

                                       eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CustomRequirementsList[" + i + "] #RemoveButton", EventData.of("Action", "removeCustomRequirement").append("CustomRequirementIndex", String.valueOf(i)), false);
                                    }
                                 }
                              }

                              consoleCommands = requirement.getRequiredNPCPrerequisiteIds();
                              if (consoleCommands != null && !consoleCommands.isEmpty()) {
                                 for(i = 0; i < consoleCommands.size(); ++i) {
                                    UUID npcPrereqId = (UUID)consoleCommands.get(i);
                                    if (npcPrereqId != null) {
                                       commandBuilder.append("#NPCPrerequisitesList", "Pages/NPCDialog_Quest_NPCPrerequisiteEntry.ui");
                                       commandBuilder.set("#NPCPrerequisitesList[" + i + "] #NPCId.Text", npcPrereqId.toString());
                                       eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#NPCPrerequisitesList[" + i + "] #RemoveButton", EventData.of("Action", "removeNPCPrerequisite").append("NPCPrerequisiteIndex", String.valueOf(i)), false);
                                    }
                                 }
                              }
                           }

                           if (reward != null) {
                              itemRewards = reward.getItemRewards();
                              if (itemRewards != null && !itemRewards.isEmpty()) {
                                 for(i = 0; i < itemRewards.size(); ++i) {
                                    QuestReward.ItemReward itemReward = (QuestReward.ItemReward)itemRewards.get(i);
                                    if (itemReward.isValid()) {
                                       commandBuilder.append("#ItemRewardsList", "Pages/NPCDialog_Quest_ItemRewardEntry.ui");
                                       var40 = itemReward.getItemId();
                                       itemInfo = var40 + ": " + itemReward.getQuantity();
                                       commandBuilder.set("#ItemRewardsList[" + i + "] #ItemInfo.Text", itemInfo);
                                       eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#ItemRewardsList[" + i + "] #RemoveButton", EventData.of("Action", "removeItemReward").append("ItemRewardIndex", String.valueOf(i)), false);
                                    }
                                 }
                              }

                              customRewards = reward.getCustomRewards();
                              if (customRewards != null && !customRewards.isEmpty()) {
                                 for(i = 0; i < customRewards.size(); ++i) {
                                    QuestReward.CustomReward customReward = (QuestReward.CustomReward)customRewards.get(i);
                                    if (customReward.isValid()) {
                                       commandBuilder.append("#CustomRewardsList", "Pages/NPCDialog_Quest_CustomRewardEntry.ui");
                                       var40 = customReward.getRewardId();
                                       command = var40 + ": " + customReward.getAmount();
                                       commandBuilder.set("#CustomRewardsList[" + i + "] #RewardInfo.Text", command);
                                       eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CustomRewardsList[" + i + "] #RemoveButton", EventData.of("Action", "removeCustomReward").append("CustomRewardIndex", String.valueOf(i)), false);
                                    }
                                 }
                              }

                              consoleCommands = reward.getConsoleCommands();
                              if (consoleCommands != null && !consoleCommands.isEmpty()) {
                                 for(i = 0; i < consoleCommands.size(); ++i) {
                                    command = (String)consoleCommands.get(i);
                                    if (command != null && !command.trim().isEmpty()) {
                                       commandBuilder.append("#ConsoleCommandsList", "Pages/NPCDialog_Quest_ConsoleCommandEntry.ui");
                                       commandBuilder.set("#ConsoleCommandsList[" + i + "] #CommandInfo.Text", command);
                                       eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#ConsoleCommandsList[" + i + "] #RemoveButton", EventData.of("Action", "removeConsoleCommand").append("ConsoleCommandIndex", String.valueOf(i)), false);
                                    }
                                 }
                              }
                           }
                        }
                     }
                  } catch (Exception var25) {
                  }
               } else {
                  commandBuilder.clear("#ItemRequirementsList");
                  commandBuilder.clear("#CustomRequirementsList");
                  commandBuilder.clear("#ItemRewardsList");
                  commandBuilder.clear("#CustomRewardsList");
                  commandBuilder.clear("#NPCPrerequisitesList");
               }
            }
         } catch (Exception var27) {
         }
      } else {
         commandBuilder.set("#PageSelect.Visible", false);
         commandBuilder.set("#ButtonSelect.Visible", false);
         this.selectedPageId = null;
         this.selectedButton = null;
         commandBuilder.clear("#ItemRequirementsList");
         commandBuilder.clear("#CustomRequirementsList");
         commandBuilder.clear("#NPCPrerequisitesList");
         commandBuilder.clear("#ItemRewardsList");
         commandBuilder.clear("#CustomRewardsList");
         commandBuilder.clear("#ConsoleCommandsList");
      }

      commandBuilder.set("#NewItemId.Value", "");
      commandBuilder.set("#NewItemQuantity.Value", 1);
      commandBuilder.set("#NewItemConsume.Value", true);
      commandBuilder.set("#NewCustomRequirementId.Value", "");
      commandBuilder.set("#NewCustomRequirementAmount.Value", 0);
      commandBuilder.set("#NewItemRewardId.Value", "");
      commandBuilder.set("#NewItemRewardQuantity.Value", 1);
      commandBuilder.set("#NewCustomRewardId.Value", "");
      commandBuilder.set("#NewCustomRewardAmount.Value", 1);
      commandBuilder.set("#NewConsoleCommand.Value", "");
      commandBuilder.set("#NewNPCPrerequisiteId.Value", "");
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#NPCSelect", EventData.of("@SelectedNPCId", "#NPCSelect.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#PageSelect", EventData.of("@SelectedPageId", "#PageSelect.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, "#ButtonSelect", EventData.of("@SelectedButton", "#ButtonSelect.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#SaveRequirementsButton", EventData.of("Action", "save").append("@SelectedNPCId", "#NPCSelect.Value").append("@SelectedPageId", "#PageSelect.Value").append("@SelectedButton", "#ButtonSelect.Value").append("@NPCPrerequisiteFailureMessage", "#NPCPrerequisiteFailureMessage.Value").append("@RequirementsNotMetTitle", "#RequirementsNotMetTitle.Value").append("@RequirementCloseButtonText", "#RequirementCloseButtonText.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#AddItemRequirementButton", EventData.of("Action", "addItemRequirement").append("@NewItemId", "#NewItemId.Value").append("@NewItemQuantity", "#NewItemQuantity.Value").append("@NewItemConsume", "#NewItemConsume.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#AddCustomRequirementButton", EventData.of("Action", "addCustomRequirement").append("@NewCustomRequirementId", "#NewCustomRequirementId.Value").append("@NewCustomRequirementAmount", "#NewCustomRequirementAmount.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#AddItemRewardButton", EventData.of("Action", "addItemReward").append("@NewItemRewardId", "#NewItemRewardId.Value").append("@NewItemRewardQuantity", "#NewItemRewardQuantity.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#AddCustomRewardButton", EventData.of("Action", "addCustomReward").append("@NewCustomRewardId", "#NewCustomRewardId.Value").append("@NewCustomRewardAmount", "#NewCustomRewardAmount.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#AddConsoleCommandButton", EventData.of("Action", "addConsoleCommand").append("@NewConsoleCommand", "#NewConsoleCommand.Value"), false);
      eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#AddNPCPrerequisiteButton", EventData.of("Action", "addNPCPrerequisite").append("@NewNPCPrerequisiteId", "#NewNPCPrerequisiteId.Value"), false);
   }

   public void handleDataEvent(@Nonnull Ref ref, @Nonnull Store store, @Nonnull QuestAdminData data) {
      super.handleDataEvent(ref, store, data);
      String newPageSelection;
      if (data.SelectedButton != null && !data.SelectedButton.trim().isEmpty()) {
         newPageSelection = data.SelectedButton.trim().toLowerCase();
         if (!newPageSelection.equals(this.selectedButton)) {
            this.selectedButton = newPageSelection;
            this.rebuild();
            return;
         }
      }

      if (data.NPCId != null && !data.NPCId.trim().isEmpty()) {
         newPageSelection = data.NPCId.trim();
         if (!newPageSelection.equals(this.selectedNPCId)) {
            this.selectedNPCId = newPageSelection;
            this.selectedPageId = null;
            this.selectedButton = null;
            this.rebuild();
         }
      } else if (data.SelectedNPCId != null && !data.SelectedNPCId.trim().isEmpty()) {
         newPageSelection = data.SelectedNPCId.trim();
         if (!newPageSelection.equals(this.selectedNPCId)) {
            this.selectedNPCId = newPageSelection;
            this.selectedPageId = null;
            this.selectedButton = null;
            this.rebuild();
         }
      } else if (data.NPCId != null && data.NPCId.trim().isEmpty() || data.SelectedNPCId != null && data.SelectedNPCId.trim().isEmpty()) {
         this.selectedNPCId = null;
         this.selectedPageId = null;
         this.selectedButton = null;
         this.rebuild();
      }

      if (data.PageId != null && !data.PageId.trim().isEmpty()) {
         newPageSelection = data.PageId.trim();
         if (!newPageSelection.equals(this.selectedPageId)) {
            this.selectedPageId = newPageSelection;
            this.rebuild();
         }
      } else if (data.SelectedPageId != null && !data.SelectedPageId.trim().isEmpty()) {
         newPageSelection = data.SelectedPageId.trim();
         if (!newPageSelection.equals(this.selectedPageId)) {
            this.selectedPageId = newPageSelection;
            this.rebuild();
         }
      }

      if (data.Action != null) {
         int index;
         switch (data.Action) {
            case "save":
               this.handleSaveRequirement(ref, store, data);
               break;
            case "addItemRequirement":
               this.handleAddItemRequirement(ref, store, data);
               break;
            case "removeItemRequirement":
               if (data.ItemRequirementIndex != null) {
                  try {
                     index = Integer.parseInt(data.ItemRequirementIndex);
                     this.handleRemoveItemRequirement(ref, store, index);
                  } catch (NumberFormatException var12) {
                  }
               }
               break;
            case "addCustomRequirement":
               this.handleAddCustomRequirement(ref, store, data);
               break;
            case "removeCustomRequirement":
               if (data.CustomRequirementIndex != null) {
                  try {
                     index = Integer.parseInt(data.CustomRequirementIndex);
                     this.handleRemoveCustomRequirement(ref, store, index);
                  } catch (NumberFormatException var11) {
                  }
               }
               break;
            case "addItemReward":
               this.handleAddItemReward(ref, store, data);
               break;
            case "removeItemReward":
               if (data.ItemRewardIndex != null) {
                  try {
                     index = Integer.parseInt(data.ItemRewardIndex);
                     this.handleRemoveItemReward(ref, store, index);
                  } catch (NumberFormatException var10) {
                  }
               }
               break;
            case "addCustomReward":
               this.handleAddCustomReward(ref, store, data);
               break;
            case "removeCustomReward":
               if (data.CustomRewardIndex != null) {
                  try {
                     index = Integer.parseInt(data.CustomRewardIndex);
                     this.handleRemoveCustomReward(ref, store, index);
                  } catch (NumberFormatException var9) {
                  }
               }
               break;
            case "addConsoleCommand":
               this.handleAddConsoleCommand(ref, store, data);
               break;
            case "removeConsoleCommand":
               if (data.ConsoleCommandIndex != null) {
                  try {
                     index = Integer.parseInt(data.ConsoleCommandIndex);
                     this.handleRemoveConsoleCommand(ref, store, index);
                  } catch (NumberFormatException var8) {
                  }
               }
               break;
            case "addNPCPrerequisite":
               this.handleAddNPCPrerequisite(ref, store, data);
               break;
            case "removeNPCPrerequisite":
               if (data.NPCPrerequisiteIndex != null) {
                  try {
                     index = Integer.parseInt(data.NPCPrerequisiteIndex);
                     this.handleRemoveNPCPrerequisite(ref, store, index);
                  } catch (NumberFormatException var7) {
                  }
               }
         }
      }

   }

   private void handleSaveRequirement(@Nonnull Ref ref, @Nonnull Store store, QuestAdminData data) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty() && this.selectedButton != null && !this.selectedButton.trim().isEmpty()) {
         try {
            UUID npcId = UUID.fromString(this.selectedNPCId);
            UUID pageId = UUID.fromString(this.selectedPageId);
            NPC npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc == null) {
               return;
            }

            UUID requirementPageId = new UUID(0L, 0L);
            boolean isRequirementPage = pageId.equals(requirementPageId);
            DialogPage reqPage;
            QuestRequirement requirement;
            String closeButtonText;
            if (isRequirementPage) {
               reqPage = npc.getOrCreateRequirementPage();
               requirement = reqPage.getButtonRequirement(this.selectedButton);
               if (requirement == null) {
                  requirement = new QuestRequirement();
                  reqPage.setButtonRequirement(this.selectedButton, requirement);
               }

               if (data.NPCPrerequisiteFailureMessage != null) {
                  closeButtonText = data.NPCPrerequisiteFailureMessage.trim();
                  npc.setNpcPrerequisiteFailureMessage(closeButtonText.isEmpty() ? null : closeButtonText);
               }

               if (data.RequirementsNotMetTitle != null) {
                  closeButtonText = data.RequirementsNotMetTitle.trim();
                  npc.setRequirementsNotMetTitle(closeButtonText.isEmpty() ? null : closeButtonText);
               }

               if (data.RequirementCloseButtonText != null) {
                  closeButtonText = data.RequirementCloseButtonText.trim();
                  reqPage.setCloseButtonText(closeButtonText.isEmpty() ? null : closeButtonText);
               }

               this.plugin.getNPCManager().saveNPCs();
            } else {
               reqPage = this.getPageForEditing(npc, pageId);
               if (reqPage == null) {
                  return;
               }

               requirement = reqPage.getButtonRequirement(this.selectedButton);
               if (requirement == null) {
                  requirement = new QuestRequirement();
                  reqPage.setButtonRequirement(this.selectedButton, requirement);
               }

               if (data.NPCPrerequisiteFailureMessage != null) {
                  closeButtonText = data.NPCPrerequisiteFailureMessage.trim();
                  npc.setNpcPrerequisiteFailureMessage(closeButtonText.isEmpty() ? null : closeButtonText);
               }

               if (data.RequirementsNotMetTitle != null) {
                  closeButtonText = data.RequirementsNotMetTitle.trim();
                  npc.setRequirementsNotMetTitle(closeButtonText.isEmpty() ? null : closeButtonText);
               }

               this.plugin.getNPCManager().saveNPCs();
            }

            Player player = (Player)store.getComponent(ref, Player.getComponentType());
            if (player != null) {
               this.playerRef.sendMessage(Message.raw("Â§aQuest requirements saved successfully!"));
            }

            this.rebuild();
         } catch (Exception var12) {
            Exception e = var12;
            ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to save quest requirement");
            Player player = (Player)store.getComponent(ref, Player.getComponentType());
            if (player != null) {
               this.playerRef.sendMessage(Message.raw("Failed to save quest requirements: " + e.getMessage()));
            }
         }

      } else {
         Player player = (Player)store.getComponent(ref, Player.getComponentType());
         if (player != null) {
            this.playerRef.sendMessage(Message.raw("Please select an NPC, Page, and Button first."));
         }

      }
   }

   private DialogPage getPageForEditing(NPC npc, UUID pageId) {
      UUID requirementPageId = new UUID(0L, 0L);
      return pageId.equals(requirementPageId) ? npc.getOrCreateRequirementPage() : npc.getPage(pageId);
   }

   private void handleAddItemRequirement(@Nonnull Ref ref, @Nonnull Store store, QuestAdminData data) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty()) {
         String itemId = data.NewItemId != null ? data.NewItemId.trim() : "";
         String quantityStr = data.NewItemQuantity != null ? data.NewItemQuantity.trim() : "1";
         boolean consume = data.NewItemConsume != null ? data.NewItemConsume : true;
         if (itemId.isEmpty()) {
            Player player = (Player)store.getComponent(ref, Player.getComponentType());
            if (player != null) {
               this.playerRef.sendMessage(Message.raw("Please enter an Item ID."));
            }

         } else {
            try {
               UUID npcId = UUID.fromString(this.selectedNPCId);
               UUID pageId = UUID.fromString(this.selectedPageId);
               NPC npc = this.plugin.getNPCManager().getNPC(npcId);
               if (npc == null) {
                  return;
               }

               DialogPage page = this.getPageForEditing(npc, pageId);
               if (page == null) {
                  return;
               }

               if (this.selectedButton == null || this.selectedButton.trim().isEmpty()) {
                  return;
               }

               QuestRequirement requirement = page.getButtonRequirement(this.selectedButton);
               if (requirement == null) {
                  requirement = new QuestRequirement();
                  page.setButtonRequirement(this.selectedButton, requirement);
               }

               int quantity = Integer.parseInt(quantityStr);
               if (quantity <= 0) {
                  Player player = (Player)store.getComponent(ref, Player.getComponentType());
                  if (player != null) {
                     this.playerRef.sendMessage(Message.raw("Quantity must be greater than 0."));
                  }

                  return;
               }

               requirement.addItemRequirement(new QuestRequirement.ItemRequirement(itemId, quantity, consume));
               this.plugin.getNPCManager().saveNPCs();
               this.rebuild();
            } catch (Exception var14) {
               Exception e = var14;
               ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to add item requirement");
               Player player = (Player)store.getComponent(ref, Player.getComponentType());
               if (player != null) {
                  this.playerRef.sendMessage(Message.raw("Failed to add item requirement: " + e.getMessage()));
               }
            }

         }
      } else {
         Player player = (Player)store.getComponent(ref, Player.getComponentType());
         if (player != null) {
            this.playerRef.sendMessage(Message.raw("Please select an NPC and Page first."));
         }

      }
   }

   private void handleRemoveItemRequirement(@Nonnull Ref ref, @Nonnull Store store, int index) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty()) {
         try {
            UUID npcId = UUID.fromString(this.selectedNPCId);
            UUID pageId = UUID.fromString(this.selectedPageId);
            NPC npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc == null) {
               return;
            }

            DialogPage page = this.getPageForEditing(npc, pageId);
            if (page == null) {
               return;
            }

            if (this.selectedButton == null || this.selectedButton.trim().isEmpty()) {
               return;
            }

            QuestRequirement requirement = page.getButtonRequirement(this.selectedButton);
            if (requirement != null) {
               requirement.removeItemRequirement(index);
               this.plugin.getNPCManager().saveNPCs();
               this.rebuild();
            }
         } catch (Exception var9) {
            Exception e = var9;
            ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to remove item requirement");
         }

      }
   }

   private void handleAddCustomRequirement(@Nonnull Ref ref, @Nonnull Store store, QuestAdminData data) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty()) {
         String requirementId = data.NewCustomRequirementId != null ? data.NewCustomRequirementId.trim() : "";
         String amountStr = data.NewCustomRequirementAmount != null ? data.NewCustomRequirementAmount.trim() : "0";
         if (requirementId.isEmpty()) {
            Player player = (Player)store.getComponent(ref, Player.getComponentType());
            if (player != null) {
               this.playerRef.sendMessage(Message.raw("Please enter a Requirement ID."));
            }

         } else {
            try {
               UUID npcId = UUID.fromString(this.selectedNPCId);
               UUID pageId = UUID.fromString(this.selectedPageId);
               NPC npc = this.plugin.getNPCManager().getNPC(npcId);
               if (npc == null) {
                  return;
               }

               DialogPage page = this.getPageForEditing(npc, pageId);
               if (page == null) {
                  return;
               }

               if (this.selectedButton == null || this.selectedButton.trim().isEmpty()) {
                  return;
               }

               QuestRequirement requirement = page.getButtonRequirement(this.selectedButton);
               if (requirement == null) {
                  requirement = new QuestRequirement();
                  page.setButtonRequirement(this.selectedButton, requirement);
               }

               double amount = 0.0;

               try {
                  amount = Double.parseDouble(amountStr);
               } catch (NumberFormatException var14) {
               }

               requirement.addCustomRequirement(new QuestRequirement.CustomRequirement(requirementId, amount));
               this.plugin.getNPCManager().saveNPCs();
               this.rebuild();
            } catch (Exception var15) {
               Exception e = var15;
               ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to add custom requirement");
               Player player = (Player)store.getComponent(ref, Player.getComponentType());
               if (player != null) {
                  this.playerRef.sendMessage(Message.raw("Failed to add custom requirement: " + e.getMessage()));
               }
            }

         }
      } else {
         Player player = (Player)store.getComponent(ref, Player.getComponentType());
         if (player != null) {
            this.playerRef.sendMessage(Message.raw("Please select an NPC and Page first."));
         }

      }
   }

   private void handleRemoveCustomRequirement(@Nonnull Ref ref, @Nonnull Store store, int index) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty()) {
         try {
            UUID npcId = UUID.fromString(this.selectedNPCId);
            UUID pageId = UUID.fromString(this.selectedPageId);
            NPC npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc == null) {
               return;
            }

            DialogPage page = this.getPageForEditing(npc, pageId);
            if (page == null) {
               return;
            }

            if (this.selectedButton == null || this.selectedButton.trim().isEmpty()) {
               return;
            }

            QuestRequirement requirement = page.getButtonRequirement(this.selectedButton);
            if (requirement != null && requirement.hasCustomRequirements()) {
               requirement.removeCustomRequirement(index);
               this.plugin.getNPCManager().saveNPCs();
               this.rebuild();
            }
         } catch (Exception var9) {
            Exception e = var9;
            ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to remove custom requirement");
         }

      }
   }

   private void handleAddItemReward(@Nonnull Ref ref, @Nonnull Store store, QuestAdminData data) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty() && this.selectedButton != null && !this.selectedButton.trim().isEmpty()) {
         String itemId = data.NewItemRewardId != null ? data.NewItemRewardId.trim() : "";
         String quantityStr = data.NewItemRewardQuantity != null ? data.NewItemRewardQuantity.trim() : "1";
         if (itemId.isEmpty()) {
            Player player = (Player)store.getComponent(ref, Player.getComponentType());
            if (player != null) {
               this.playerRef.sendMessage(Message.raw("Please enter an Item ID."));
            }

         } else {
            try {
               UUID npcId = UUID.fromString(this.selectedNPCId);
               UUID pageId = UUID.fromString(this.selectedPageId);
               NPC npc = this.plugin.getNPCManager().getNPC(npcId);
               if (npc == null) {
                  return;
               }

               DialogPage page = this.getPageForEditing(npc, pageId);
               if (page == null) {
                  return;
               }

               QuestReward reward = page.getButtonReward(this.selectedButton);
               if (reward == null) {
                  reward = new QuestReward();
                  page.setButtonReward(this.selectedButton, reward);
               }

               int quantity = Integer.parseInt(quantityStr);
               if (quantity <= 0) {
                  Player player = (Player)store.getComponent(ref, Player.getComponentType());
                  if (player != null) {
                     this.playerRef.sendMessage(Message.raw("Quantity must be greater than 0."));
                  }

                  return;
               }

               reward.addItemReward(new QuestReward.ItemReward(itemId, quantity));
               this.plugin.getNPCManager().saveNPCs();
               this.rebuild();
            } catch (Exception var13) {
               Exception e = var13;
               ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to add item reward");
               Player player = (Player)store.getComponent(ref, Player.getComponentType());
               if (player != null) {
                  this.playerRef.sendMessage(Message.raw("Failed to add item reward: " + e.getMessage()));
               }
            }

         }
      } else {
         Player player = (Player)store.getComponent(ref, Player.getComponentType());
         if (player != null) {
            this.playerRef.sendMessage(Message.raw("Please select an NPC, Page, and Button first."));
         }

      }
   }

   private void handleRemoveItemReward(@Nonnull Ref ref, @Nonnull Store store, int index) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty() && this.selectedButton != null && !this.selectedButton.trim().isEmpty()) {
         try {
            UUID npcId = UUID.fromString(this.selectedNPCId);
            UUID pageId = UUID.fromString(this.selectedPageId);
            NPC npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc == null) {
               return;
            }

            DialogPage page = this.getPageForEditing(npc, pageId);
            if (page == null) {
               return;
            }

            QuestReward reward = page.getButtonReward(this.selectedButton);
            if (reward != null && reward.hasItemRewards()) {
               reward.removeItemReward(index);
               this.plugin.getNPCManager().saveNPCs();
               this.rebuild();
            }
         } catch (Exception var9) {
            Exception e = var9;
            ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to remove item reward");
         }

      }
   }

   private void handleAddCustomReward(@Nonnull Ref ref, @Nonnull Store store, QuestAdminData data) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty() && this.selectedButton != null && !this.selectedButton.trim().isEmpty()) {
         String rewardId = data.NewCustomRewardId != null ? data.NewCustomRewardId.trim() : "";
         String amountStr = data.NewCustomRewardAmount != null ? data.NewCustomRewardAmount.trim() : "1";
         if (rewardId.isEmpty()) {
            Player player = (Player)store.getComponent(ref, Player.getComponentType());
            if (player != null) {
               this.playerRef.sendMessage(Message.raw("Please enter a Reward ID."));
            }

         } else {
            try {
               UUID npcId = UUID.fromString(this.selectedNPCId);
               UUID pageId = UUID.fromString(this.selectedPageId);
               NPC npc = this.plugin.getNPCManager().getNPC(npcId);
               if (npc == null) {
                  return;
               }

               DialogPage page = this.getPageForEditing(npc, pageId);
               if (page == null) {
                  return;
               }

               QuestReward reward = page.getButtonReward(this.selectedButton);
               if (reward == null) {
                  reward = new QuestReward();
                  page.setButtonReward(this.selectedButton, reward);
               }

               double amount = Double.parseDouble(amountStr);
               if (amount <= 0.0) {
                  Player player = (Player)store.getComponent(ref, Player.getComponentType());
                  if (player != null) {
                     this.playerRef.sendMessage(Message.raw("Amount must be greater than 0."));
                  }

                  return;
               }

               reward.addCustomReward(new QuestReward.CustomReward(rewardId, amount));
               this.plugin.getNPCManager().saveNPCs();
               this.rebuild();
            } catch (Exception var14) {
               Exception e = var14;
               ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to add custom reward");
               Player player = (Player)store.getComponent(ref, Player.getComponentType());
               if (player != null) {
                  this.playerRef.sendMessage(Message.raw("Failed to add custom reward: " + e.getMessage()));
               }
            }

         }
      } else {
         Player player = (Player)store.getComponent(ref, Player.getComponentType());
         if (player != null) {
            this.playerRef.sendMessage(Message.raw("Please select an NPC, Page, and Button first."));
         }

      }
   }

   private void handleRemoveCustomReward(@Nonnull Ref ref, @Nonnull Store store, int index) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty() && this.selectedButton != null && !this.selectedButton.trim().isEmpty()) {
         try {
            UUID npcId = UUID.fromString(this.selectedNPCId);
            UUID pageId = UUID.fromString(this.selectedPageId);
            NPC npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc == null) {
               return;
            }

            DialogPage page = this.getPageForEditing(npc, pageId);
            if (page == null) {
               return;
            }

            QuestReward reward = page.getButtonReward(this.selectedButton);
            if (reward != null && reward.hasCustomRewards()) {
               reward.removeCustomReward(index);
               this.plugin.getNPCManager().saveNPCs();
               this.rebuild();
            }
         } catch (Exception var9) {
            Exception e = var9;
            ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to remove custom reward");
         }

      }
   }

   private void handleAddConsoleCommand(@Nonnull Ref ref, @Nonnull Store store, QuestAdminData data) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty() && this.selectedButton != null && !this.selectedButton.trim().isEmpty()) {
         String command = data.NewConsoleCommand != null ? data.NewConsoleCommand.trim() : "";
         if (command.isEmpty()) {
            Player player = (Player)store.getComponent(ref, Player.getComponentType());
            if (player != null) {
               this.playerRef.sendMessage(Message.raw("Please enter a command."));
            }

         } else {
            try {
               UUID npcId = UUID.fromString(this.selectedNPCId);
               UUID pageId = UUID.fromString(this.selectedPageId);
               NPC npc = this.plugin.getNPCManager().getNPC(npcId);
               if (npc == null) {
                  return;
               }

               DialogPage page = this.getPageForEditing(npc, pageId);
               if (page == null) {
                  return;
               }

               QuestReward reward = page.getButtonReward(this.selectedButton);
               if (reward == null) {
                  reward = new QuestReward();
                  page.setButtonReward(this.selectedButton, reward);
               }

               reward.addConsoleCommand(command);
               this.plugin.getNPCManager().saveNPCs();
               this.rebuild();
            } catch (Exception var10) {
               Exception e = var10;
               ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to add console command");
               Player player = (Player)store.getComponent(ref, Player.getComponentType());
               if (player != null) {
                  this.playerRef.sendMessage(Message.raw("Failed to add console command: " + e.getMessage()));
               }
            }

         }
      } else {
         Player player = (Player)store.getComponent(ref, Player.getComponentType());
         if (player != null) {
            this.playerRef.sendMessage(Message.raw("Please select an NPC, Page, and Button first."));
         }

      }
   }

   private void handleRemoveConsoleCommand(@Nonnull Ref ref, @Nonnull Store store, int index) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty() && this.selectedButton != null && !this.selectedButton.trim().isEmpty()) {
         try {
            UUID npcId = UUID.fromString(this.selectedNPCId);
            UUID pageId = UUID.fromString(this.selectedPageId);
            NPC npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc == null) {
               return;
            }

            DialogPage page = this.getPageForEditing(npc, pageId);
            if (page == null) {
               return;
            }

            QuestReward reward = page.getButtonReward(this.selectedButton);
            if (reward != null && reward.hasConsoleCommands()) {
               reward.removeConsoleCommand(index);
               this.plugin.getNPCManager().saveNPCs();
               this.rebuild();
            }
         } catch (Exception var9) {
            Exception e = var9;
            ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to remove console command");
         }

      }
   }

   private void handleAddNPCPrerequisite(@Nonnull Ref ref, @Nonnull Store store, QuestAdminData data) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty() && this.selectedButton != null && !this.selectedButton.trim().isEmpty()) {
         String npcPrereqIdStr = data.NewNPCPrerequisiteId != null ? data.NewNPCPrerequisiteId.trim() : "";
         if (npcPrereqIdStr.isEmpty()) {
            Player player = (Player)store.getComponent(ref, Player.getComponentType());
            if (player != null) {
               this.playerRef.sendMessage(Message.raw("Please enter an NPC ID."));
            }

         } else {
            Player player;
            try {
               UUID npcId = UUID.fromString(this.selectedNPCId);
               UUID pageId = UUID.fromString(this.selectedPageId);
               NPC npc = this.plugin.getNPCManager().getNPC(npcId);
               if (npc == null) {
                  return;
               }

               DialogPage page = this.getPageForEditing(npc, pageId);
               if (page == null) {
                  return;
               }

               QuestRequirement requirement = page.getButtonRequirement(this.selectedButton);
               if (requirement == null) {
                  requirement = new QuestRequirement();
                  page.setButtonRequirement(this.selectedButton, requirement);
               }

               UUID npcPrereqId = UUID.fromString(npcPrereqIdStr);
               requirement.addNPCPrerequisiteId(npcPrereqId);
               this.plugin.getNPCManager().saveNPCs();
               this.rebuild();
            } catch (IllegalArgumentException var11) {
               player = (Player)store.getComponent(ref, Player.getComponentType());
               if (player != null) {
                  this.playerRef.sendMessage(Message.raw("Invalid NPC ID format. Please use a valid UUID."));
               }
            } catch (Exception var12) {
               Exception e = var12;
               ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to add NPC prerequisite");
               player = (Player)store.getComponent(ref, Player.getComponentType());
               if (player != null) {
                  this.playerRef.sendMessage(Message.raw("Failed to add NPC prerequisite: " + e.getMessage()));
               }
            }

         }
      } else {
         Player player = (Player)store.getComponent(ref, Player.getComponentType());
         if (player != null) {
            this.playerRef.sendMessage(Message.raw("Please select an NPC, Page, and Button first."));
         }

      }
   }

   private void handleRemoveNPCPrerequisite(@Nonnull Ref ref, @Nonnull Store store, int index) {
      if (this.selectedNPCId != null && !this.selectedNPCId.trim().isEmpty() && this.selectedPageId != null && !this.selectedPageId.trim().isEmpty() && this.selectedButton != null && !this.selectedButton.trim().isEmpty()) {
         try {
            UUID npcId = UUID.fromString(this.selectedNPCId);
            UUID pageId = UUID.fromString(this.selectedPageId);
            NPC npc = this.plugin.getNPCManager().getNPC(npcId);
            if (npc == null) {
               return;
            }

            DialogPage page = this.getPageForEditing(npc, pageId);
            if (page == null) {
               return;
            }

            QuestRequirement requirement = page.getButtonRequirement(this.selectedButton);
            if (requirement != null && requirement.hasNPCPrerequisite()) {
               requirement.removeNPCPrerequisiteId(index);
               this.plugin.getNPCManager().saveNPCs();
               this.rebuild();
            }
         } catch (Exception var9) {
            Exception e = var9;
            ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to remove NPC prerequisite");
         }

      }
   }

   public static class QuestAdminData {
      private static final BuilderCodec.Builder BUILDER = BuilderCodec.builder(QuestAdminData.class, QuestAdminData::new);
      public static final BuilderCodec CODEC;
      public String Action;
      public String NPCId;
      public String PageId;
      public String SelectedNPCId;
      public String SelectedPageId;
      public String RequiredItemId;
      public String RequiredItemQuantity;
      public Boolean ConsumeItems;
      public String CustomRequirementIds;
      public String ItemRequirementIndex;
      public String CustomRequirementIndex;
      public String NewCustomRequirementId;
      public String NewItemId;
      public String NewItemQuantity;
      public Boolean NewItemConsume;
      public String RequiredNPCPrerequisiteId;
      public String SelectedButton;
      public String NewItemRewardId;
      public String NewItemRewardQuantity;
      public String NewCustomRewardId;
      public String NewCustomRewardAmount;
      public String ItemRewardIndex;
      public String CustomRewardIndex;
      public String NewCustomRequirementAmount;
      public String NewConsoleCommand;
      public String ConsoleCommandIndex;
      public String NewNPCPrerequisiteId;
      public String NPCPrerequisiteIndex;
      public String NPCPrerequisiteFailureMessage;
      public String RequirementsNotMetTitle;
      public String RequirementCloseButtonText;

      static {
         CODEC = ((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)((BuilderCodec.Builder)BUILDER.addField(new KeyedCodec("Action", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).Action = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).Action;
         })).addField(new KeyedCodec("NPCId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).NPCId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).NPCId;
         })).addField(new KeyedCodec("PageId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).PageId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).PageId;
         })).addField(new KeyedCodec("@SelectedNPCId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).SelectedNPCId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).SelectedNPCId;
         })).addField(new KeyedCodec("@SelectedPageId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).SelectedPageId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).SelectedPageId;
         })).addField(new KeyedCodec("ItemRequirementIndex", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).ItemRequirementIndex = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).ItemRequirementIndex;
         })).addField(new KeyedCodec("CustomRequirementIndex", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).CustomRequirementIndex = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).CustomRequirementIndex;
         })).addField(new KeyedCodec("NewCustomRequirementId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).NewCustomRequirementId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).NewCustomRequirementId;
         })).addField(new KeyedCodec("@NewItemId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).NewItemId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).NewItemId;
         })).addField(new KeyedCodec("@NewItemQuantity", Codec.INTEGER), (d, v) -> {
            if (v instanceof Number) {
               ((QuestAdminData)d).NewItemQuantity = String.valueOf(((Number)v).intValue());
            } else if (v instanceof String) {
               ((QuestAdminData)d).NewItemQuantity = (String)v;
            }

         }, (d) -> {
            try {
               return Integer.parseInt(((QuestAdminData)d).NewItemQuantity);
            } catch (NumberFormatException var2) {
               return 1;
            }
         })).addField(new KeyedCodec("@NewItemConsume", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((QuestAdminData)d).NewItemConsume = (Boolean)v;
            } else if (v instanceof String) {
               ((QuestAdminData)d).NewItemConsume = Boolean.parseBoolean((String)v);
            }

         }, (d) -> {
            return ((QuestAdminData)d).NewItemConsume;
         })).addField(new KeyedCodec("@NewCustomRequirementId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).NewCustomRequirementId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).NewCustomRequirementId;
         })).addField(new KeyedCodec("@NewCustomRequirementAmount", Codec.DOUBLE), (d, v) -> {
            if (v instanceof Number) {
               ((QuestAdminData)d).NewCustomRequirementAmount = String.valueOf(((Number)v).doubleValue());
            } else if (v instanceof String) {
               ((QuestAdminData)d).NewCustomRequirementAmount = (String)v;
            }

         }, (d) -> {
            try {
               return Double.parseDouble(((QuestAdminData)d).NewCustomRequirementAmount);
            } catch (NumberFormatException var2) {
               return 0.0;
            }
         })).addField(new KeyedCodec("NewItemId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).NewItemId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).NewItemId;
         })).addField(new KeyedCodec("NewItemQuantity", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).NewItemQuantity = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).NewItemQuantity;
         })).addField(new KeyedCodec("NewItemConsume", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((QuestAdminData)d).NewItemConsume = (Boolean)v;
            } else if (v instanceof String) {
               ((QuestAdminData)d).NewItemConsume = Boolean.parseBoolean((String)v);
            } else {
               ((QuestAdminData)d).NewItemConsume = true;
            }

         }, (d) -> {
            return ((QuestAdminData)d).NewItemConsume != null ? ((QuestAdminData)d).NewItemConsume : true;
         })).addField(new KeyedCodec("@RequiredItemId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).RequiredItemId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).RequiredItemId;
         })).addField(new KeyedCodec("@RequiredItemQuantity", Codec.INTEGER), (d, v) -> {
            if (v instanceof Number) {
               ((QuestAdminData)d).RequiredItemQuantity = String.valueOf(((Number)v).intValue());
            } else if (v instanceof String) {
               ((QuestAdminData)d).RequiredItemQuantity = (String)v;
            }

         }, (d) -> {
            try {
               return Integer.parseInt(((QuestAdminData)d).RequiredItemQuantity);
            } catch (NumberFormatException var2) {
               return 1;
            }
         })).addField(new KeyedCodec("@ConsumeItems", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((QuestAdminData)d).ConsumeItems = (Boolean)v;
            } else if (v instanceof String) {
               ((QuestAdminData)d).ConsumeItems = Boolean.parseBoolean((String)v);
            }

         }, (d) -> {
            return ((QuestAdminData)d).ConsumeItems;
         })).addField(new KeyedCodec("@CustomRequirementIds", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).CustomRequirementIds = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).CustomRequirementIds;
         })).addField(new KeyedCodec("RequiredItemId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).RequiredItemId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).RequiredItemId;
         })).addField(new KeyedCodec("RequiredItemQuantity", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).RequiredItemQuantity = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).RequiredItemQuantity;
         })).addField(new KeyedCodec("CustomRequirementIds", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).CustomRequirementIds = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).CustomRequirementIds;
         })).addField(new KeyedCodec("ConsumeItems", Codec.BOOLEAN), (d, v) -> {
            if (v instanceof Boolean) {
               ((QuestAdminData)d).ConsumeItems = (Boolean)v;
            } else if (v instanceof String) {
               ((QuestAdminData)d).ConsumeItems = Boolean.parseBoolean((String)v);
            } else {
               ((QuestAdminData)d).ConsumeItems = true;
            }

         }, (d) -> {
            return ((QuestAdminData)d).ConsumeItems != null ? ((QuestAdminData)d).ConsumeItems : true;
         })).addField(new KeyedCodec("RequiredNPCPrerequisiteId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).RequiredNPCPrerequisiteId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).RequiredNPCPrerequisiteId;
         })).addField(new KeyedCodec("@RequiredNPCPrerequisiteId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).RequiredNPCPrerequisiteId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).RequiredNPCPrerequisiteId;
         })).addField(new KeyedCodec("@SelectedButton", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).SelectedButton = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).SelectedButton;
         })).addField(new KeyedCodec("@NewItemRewardId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).NewItemRewardId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).NewItemRewardId;
         })).addField(new KeyedCodec("@NewItemRewardQuantity", Codec.INTEGER), (d, v) -> {
            if (v instanceof Number) {
               ((QuestAdminData)d).NewItemRewardQuantity = String.valueOf(((Number)v).intValue());
            } else if (v instanceof String) {
               ((QuestAdminData)d).NewItemRewardQuantity = (String)v;
            }

         }, (d) -> {
            try {
               return Integer.parseInt(((QuestAdminData)d).NewItemRewardQuantity);
            } catch (NumberFormatException var2) {
               return 1;
            }
         })).addField(new KeyedCodec("@NewCustomRewardId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).NewCustomRewardId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).NewCustomRewardId;
         })).addField(new KeyedCodec("@NewCustomRewardAmount", Codec.DOUBLE), (d, v) -> {
            if (v instanceof Number) {
               ((QuestAdminData)d).NewCustomRewardAmount = String.valueOf(((Number)v).doubleValue());
            } else if (v instanceof String) {
               ((QuestAdminData)d).NewCustomRewardAmount = (String)v;
            }

         }, (d) -> {
            try {
               return Double.parseDouble(((QuestAdminData)d).NewCustomRewardAmount);
            } catch (NumberFormatException var2) {
               return 1.0;
            }
         })).addField(new KeyedCodec("ItemRewardIndex", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).ItemRewardIndex = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).ItemRewardIndex;
         })).addField(new KeyedCodec("CustomRewardIndex", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).CustomRewardIndex = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).CustomRewardIndex;
         })).addField(new KeyedCodec("@NewConsoleCommand", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).NewConsoleCommand = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).NewConsoleCommand;
         })).addField(new KeyedCodec("ConsoleCommandIndex", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).ConsoleCommandIndex = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).ConsoleCommandIndex;
         })).addField(new KeyedCodec("@NewNPCPrerequisiteId", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).NewNPCPrerequisiteId = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).NewNPCPrerequisiteId;
         })).addField(new KeyedCodec("NPCPrerequisiteIndex", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).NPCPrerequisiteIndex = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).NPCPrerequisiteIndex;
         })).addField(new KeyedCodec("@NPCPrerequisiteFailureMessage", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).NPCPrerequisiteFailureMessage = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).NPCPrerequisiteFailureMessage;
         })).addField(new KeyedCodec("@RequirementsNotMetTitle", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).RequirementsNotMetTitle = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).RequirementsNotMetTitle;
         })).addField(new KeyedCodec("@RequirementCloseButtonText", Codec.STRING), (d, v) -> {
            ((QuestAdminData)d).RequirementCloseButtonText = (String)v;
         }, (d) -> {
            return ((QuestAdminData)d).RequirementCloseButtonText;
         }).build();
      }
   }
}
