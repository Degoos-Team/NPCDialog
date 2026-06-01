package com.hytale.npcdialog.ui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.console.ConsoleSender;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hytale.npcdialog.NPCDialogPlugin;
import com.hytale.npcdialog.api.QuestHandler;
import com.hytale.npcdialog.config.CommandsConfig;
import com.hytale.npcdialog.config.ConsoleCommandsConfig;
import com.hytale.npcdialog.model.DialogAnswer;
import com.hytale.npcdialog.model.DialogPage;
import com.hytale.npcdialog.model.NPC;
import com.hytale.npcdialog.model.QuestRequirement;
import com.hytale.npcdialog.util.DialogTextFormatter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.regex.Matcher;
import javax.annotation.Nonnull;

public class NPCDialogViewPage extends InteractiveCustomUIPage {
   private final NPCDialogPlugin plugin;
   private final UUID npcId;
   private UUID currentPageId;
   private static final UUID REQUIREMENT_PAGE_ID = new UUID(0L, 0L);
   private static final UUID FINISHED_PAGE_ID = new UUID(0L, 1L);

   public NPCDialogViewPage(@Nonnull PlayerRef playerRef, @Nonnull NPCDialogPlugin plugin, @Nonnull UUID npcId) {
      super(playerRef, CustomPageLifetime.CanDismiss, NPCDialogViewPage.DialogPageData.CODEC);
      this.plugin = plugin;
      this.npcId = npcId;
   }

   public void build(@Nonnull Ref ref, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store store) {
      commandBuilder.append("Pages/NPCDialog_Dialog.ui");
      NPC npc = this.plugin.getNPCManager().getNPC(this.npcId);
      if (npc == null) {
         commandBuilder.set("#NPCName.TextSpans", DialogTextFormatter.format("Unknown"));
         commandBuilder.set("#DialogTitle.TextSpans", DialogTextFormatter.format("NPC not found"));
         commandBuilder.set("#DialogContent.TextSpans", DialogTextFormatter.format("This NPC could not be loaded."));
      } else {
         Player player = (Player)store.getComponent(ref, Player.getComponentType());
         if (this.currentPageId == null) {
            this.currentPageId = npc.getFirstPageId();
            QuestHandler questHandler = this.plugin.getQuestHandler();
            UUID playerId;
            if (questHandler != null && questHandler.isQuestSystemAvailable()) {
               playerId = this.playerRef.getUuid();
               if (questHandler.isInteractionFinished(playerId, this.npcId)) {
                  this.currentPageId = FINISHED_PAGE_ID;
               }
            }

            if (questHandler != null && questHandler.isQuestSystemAvailable()) {
               if (player != null && !questHandler.checkNPCPrerequisites(player, this.npcId)) {
                  this.currentPageId = REQUIREMENT_PAGE_ID;
               } else {
                  playerId = this.playerRef.getUuid();
                  questHandler.recordNPCInteraction(playerId, this.npcId);
               }
            }
         }

         int i;
         int answerIndex;
         Iterator var12;
         String reqCloseButtonText;
         String nextButtonText;
         String customButton2Text;
         DialogPage currentPage;
         String closeButtonText;
         String reqPageContent;
         String buttonId;
         if (REQUIREMENT_PAGE_ID.equals(this.currentPageId)) {
            currentPage = npc.getRequirementPage();
            List requiredNPCIds = new ArrayList();
            if (currentPage != null) {
               String[] var26 = new String[]{"next", "previous", "close"};
               i = var26.length;

               for(answerIndex = 0; answerIndex < i; ++answerIndex) {
                  reqPageContent = var26[answerIndex];
                  QuestRequirement requirement = currentPage.getButtonRequirement(reqPageContent);
                  if (requirement != null && requirement.hasNPCPrerequisite()) {
                     List buttonPrereqs = requirement.getRequiredNPCPrerequisiteIds();
                     if (buttonPrereqs != null && !buttonPrereqs.isEmpty()) {
                        requiredNPCIds.addAll(buttonPrereqs);
                     }
                  }
               }
            }

            UUID playerId = this.playerRef.getUuid();
            QuestHandler questHandler = this.plugin.getQuestHandler();
            closeButtonText = "Unknown NPC";
            if (questHandler != null && questHandler.isQuestSystemAvailable() && !requiredNPCIds.isEmpty()) {
               var12 = requiredNPCIds.iterator();

               while(var12.hasNext()) {
                  UUID requiredNPCId = (UUID)var12.next();
                  if (requiredNPCId != null && !questHandler.hasTalkedToNPC(playerId, requiredNPCId)) {
                     NPC prereqNPC = this.plugin.getNPCManager().getNPC(requiredNPCId);
                     closeButtonText = prereqNPC != null && prereqNPC.getName() != null ? prereqNPC.getName() : "Unknown NPC";
                     break;
                  }
               }
            }

            reqPageContent = npc.getName() != null ? npc.getName() : "Unknown NPC";
            buttonId = npc.getRequirementsNotMetTitle();
            if (buttonId == null || buttonId.trim().isEmpty()) {
               if (currentPage != null) {
                  reqCloseButtonText = currentPage.getTitle();
                  if (reqCloseButtonText != null && !reqCloseButtonText.trim().isEmpty()) {
                     buttonId = reqCloseButtonText;
                  }
               }

               if (buttonId == null || buttonId.trim().isEmpty()) {
                  buttonId = "Requirements Not Met";
               }
            }

            reqCloseButtonText = null;
            nextButtonText = npc.getNpcPrerequisiteFailureMessage();
            if (nextButtonText != null && !nextButtonText.trim().isEmpty()) {
               reqCloseButtonText = nextButtonText;
            } else if (currentPage != null) {
               closeButtonText = currentPage.getContent();
               if (closeButtonText != null && !closeButtonText.trim().isEmpty()) {
                  reqCloseButtonText = closeButtonText;
               }
            }

            if (reqCloseButtonText == null || reqCloseButtonText.trim().isEmpty()) {
               reqCloseButtonText = "You must talk to {prereqNPC} first before speaking with {npc}!";
            }

            reqCloseButtonText = reqCloseButtonText.replace("{prereqNPC}", closeButtonText).replace("{npc}", reqPageContent);
            commandBuilder.set("#NPCName.TextSpans", DialogTextFormatter.format(reqPageContent));
            commandBuilder.set("#DialogTitle.TextSpans", DialogTextFormatter.format(buttonId));
            commandBuilder.set("#DialogContent.TextSpans", DialogTextFormatter.format(reqCloseButtonText != null ? reqCloseButtonText : ""));
            commandBuilder.set("#PreviousButton.Visible", false);
            commandBuilder.set("#NextButton.Visible", false);
            commandBuilder.set("#CloseButton.Visible", true);
            closeButtonText = "Close";
            if (currentPage != null) {
               customButton2Text = currentPage.getCloseButtonText();
               if (customButton2Text != null && !customButton2Text.trim().isEmpty()) {
                  closeButtonText = customButton2Text;
               }
            }

            commandBuilder.set("#CloseButton.Text", DialogTextFormatter.stripFormatting(closeButtonText));
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Action", "close"), false);

            for(i = 1; i <= 6; ++i) {
               commandBuilder.set("#AnswerButton" + i + ".Visible", false);
            }

         } else {
            String dialogContent;
            if (FINISHED_PAGE_ID.equals(this.currentPageId)) {
               currentPage = npc.getOrCreateFinishedPage();
               String currentNPCName = npc.getName() != null ? npc.getName() : "Unknown NPC";
               String finishedTitle = currentPage.getTitle();
               if (finishedTitle == null || finishedTitle.trim().isEmpty()) {
                  finishedTitle = npc.getRequirementsNotMetTitle();
                  if (finishedTitle == null || finishedTitle.trim().isEmpty()) {
                     DialogPage reqPage = npc.getRequirementPage();
                     if (reqPage != null) {
                        closeButtonText = reqPage.getTitle();
                        if (closeButtonText != null && !closeButtonText.trim().isEmpty()) {
                           finishedTitle = closeButtonText;
                        }
                     }
                  }

                  if (finishedTitle == null || finishedTitle.trim().isEmpty()) {
                     finishedTitle = "Interaction Finished";
                  }
               }

               dialogContent = currentPage.getContent();
               if (dialogContent == null || dialogContent.trim().isEmpty()) {
                  dialogContent = npc.getNpcPrerequisiteFailureMessage();
                  if (dialogContent == null || dialogContent.trim().isEmpty()) {
                     DialogPage reqPage = npc.getRequirementPage();
                     if (reqPage != null) {
                        reqPageContent = reqPage.getContent();
                        if (reqPageContent != null && !reqPageContent.trim().isEmpty()) {
                           dialogContent = reqPageContent;
                        }
                     }
                  }

                  if (dialogContent == null || dialogContent.trim().isEmpty()) {
                     dialogContent = "You have already completed this interaction.";
                  }
               }

               commandBuilder.set("#NPCName.TextSpans", DialogTextFormatter.format(currentNPCName));
               commandBuilder.set("#DialogTitle.TextSpans", DialogTextFormatter.format(finishedTitle));
               commandBuilder.set("#DialogContent.TextSpans", DialogTextFormatter.format(dialogContent != null ? dialogContent : ""));
               commandBuilder.set("#PreviousButton.Visible", false);
               commandBuilder.set("#NextButton.Visible", false);
               commandBuilder.set("#CloseButton.Visible", true);
               commandBuilder.set("#CustomButton1.Visible", false);
               commandBuilder.set("#CustomButton2.Visible", false);
               closeButtonText = "Close";
               if (currentPage != null) {
                  reqPageContent = currentPage.getCloseButtonText();
                  if (reqPageContent != null && !reqPageContent.trim().isEmpty()) {
                     closeButtonText = reqPageContent;
                  } else {
                     DialogPage reqPage = npc.getRequirementPage();
                     if (reqPage != null) {
                        reqCloseButtonText = reqPage.getCloseButtonText();
                        if (reqCloseButtonText != null && !reqCloseButtonText.trim().isEmpty()) {
                           closeButtonText = reqCloseButtonText;
                        }
                     }
                  }
               }

               commandBuilder.set("#CloseButton.Text", DialogTextFormatter.stripFormatting(closeButtonText));
               eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Action", "close"), false);

               for(i = 1; i <= 6; ++i) {
                  commandBuilder.set("#AnswerButton" + i + ".Visible", false);
               }

            } else {
               currentPage = REQUIREMENT_PAGE_ID.equals(this.currentPageId) ? null : (this.currentPageId != null ? npc.getPage(this.currentPageId) : npc.getFirstPage());
               if (currentPage == null) {
                  commandBuilder.set("#NPCName.TextSpans", DialogTextFormatter.format(npc.getName()));
                  commandBuilder.set("#DialogTitle.TextSpans", DialogTextFormatter.format(npc.getName()));
                  commandBuilder.set("#DialogContent.TextSpans", DialogTextFormatter.format("No dialog content available."));
               } else {
                  List allPages = npc.getPages();
                  int currentPageIndex = -1;

                  for(i = 0; i < allPages.size(); ++i) {
                     if (((DialogPage)allPages.get(i)).getPageId().equals(currentPage.getPageId())) {
                        currentPageIndex = i;
                        break;
                     }
                  }

                  commandBuilder.set("#NPCName.TextSpans", DialogTextFormatter.format(npc.getName()));
                  commandBuilder.set("#DialogTitle.TextSpans", DialogTextFormatter.format(currentPage.getTitle() != null ? currentPage.getTitle() : npc.getDisplayTitle()));
                  dialogContent = currentPage.getContent() != null ? currentPage.getContent() : "";
                  commandBuilder.set("#DialogContent.TextSpans", DialogTextFormatter.format(dialogContent));
                  answerIndex = 0;
                  var12 = currentPage.getAnswers().iterator();

                  while(var12.hasNext()) {
                     DialogAnswer answer = (DialogAnswer)var12.next();
                     if (answerIndex < 6) {
                        reqCloseButtonText = "#AnswerButton" + (answerIndex + 1);
                        commandBuilder.set(reqCloseButtonText + ".Text", DialogTextFormatter.stripFormatting(answer.getText() != null ? answer.getText() : ""));
                        commandBuilder.set(reqCloseButtonText + ".Visible", true);
                        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, reqCloseButtonText, EventData.of("Action", "answer").append("AnswerId", answer.getAnswerId().toString()), false);
                        ++answerIndex;
                     }
                  }

                  for(i = answerIndex; i < 6; ++i) {
                     buttonId = "#AnswerButton" + (i + 1);
                     commandBuilder.set(buttonId + ".Visible", false);
                  }

                  boolean hasPrevious = currentPageIndex > 0;
                  boolean hasNext = currentPageIndex >= 0 && currentPageIndex < allPages.size() - 1;
                  boolean enablePrevious = currentPage.isEnablePreviousButton();
                  if (hasPrevious && enablePrevious) {
                     commandBuilder.set("#PreviousButton.Visible", true);
                     nextButtonText = currentPage.getPreviousButtonText();
                     commandBuilder.set("#PreviousButton.Text", DialogTextFormatter.stripFormatting(nextButtonText != null && !nextButtonText.trim().isEmpty() ? nextButtonText : "Previous"));
                     eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#PreviousButton", EventData.of("Action", "previous"), false);
                  } else {
                     commandBuilder.set("#PreviousButton.Visible", false);
                  }

                  if (hasNext) {
                     commandBuilder.set("#NextButton.Visible", true);
                     nextButtonText = currentPage.getNextButtonText();
                     commandBuilder.set("#NextButton.Text", DialogTextFormatter.stripFormatting(nextButtonText != null && !nextButtonText.trim().isEmpty() ? nextButtonText : "Next"));
                     eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#NextButton", EventData.of("Action", "next"), false);
                  } else {
                     commandBuilder.set("#NextButton.Visible", false);
                  }

                  boolean isLastPage = currentPageIndex >= 0 && currentPageIndex == allPages.size() - 1;
                  boolean canClose = !npc.isPreventCloseUntilLastPage() || isLastPage;
                  commandBuilder.set("#CloseButton.Visible", canClose);
                  if (canClose) {
                     customButton2Text = currentPage.getCloseButtonText();
                     commandBuilder.set("#CloseButton.Text", DialogTextFormatter.stripFormatting(customButton2Text != null && !customButton2Text.trim().isEmpty() ? customButton2Text : "Close"));
                     eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Action", "close"), false);
                  }

                  if (currentPage.isEnableCustomButton1()) {
                     commandBuilder.set("#CustomButton1.Visible", true);
                     customButton2Text = currentPage.getCustomButton1Text();
                     commandBuilder.set("#CustomButton1.Text", DialogTextFormatter.stripFormatting(customButton2Text != null && !customButton2Text.trim().isEmpty() ? customButton2Text : "Custom Button 1"));
                     eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CustomButton1", EventData.of("Action", "custom1"), false);
                  } else {
                     commandBuilder.set("#CustomButton1.Visible", false);
                  }

                  if (currentPage.isEnableCustomButton2()) {
                     commandBuilder.set("#CustomButton2.Visible", true);
                     customButton2Text = currentPage.getCustomButton2Text();
                     commandBuilder.set("#CustomButton2.Text", DialogTextFormatter.stripFormatting(customButton2Text != null && !customButton2Text.trim().isEmpty() ? customButton2Text : "Custom Button 2"));
                     eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CustomButton2", EventData.of("Action", "custom2"), false);
                  } else {
                     commandBuilder.set("#CustomButton2.Visible", false);
                  }

               }
            }
         }
      }
   }

   private void closeDialog() {
      this.close();
   }

   public void handleDataEvent(@Nonnull Ref ref, @Nonnull Store store, @Nonnull DialogPageData data) {
      super.handleDataEvent(ref, store, data);
      Player player = (Player)store.getComponent(ref, Player.getComponentType());
      if (player != null) {
         if (data.Action != null) {
            switch (data.Action) {
               case "answer":
                  this.handleAnswer(player, data, store);
                  break;
               case "next":
                  this.handleNext(player, store);
                  break;
               case "previous":
                  this.handlePrevious(player);
                  break;
               case "close":
                  if (FINISHED_PAGE_ID.equals(this.currentPageId)) {
                     this.closeDialog();
                  } else {
                     NPC npc;
                     if (REQUIREMENT_PAGE_ID.equals(this.currentPageId)) {
                        npc = this.plugin.getNPCManager().getNPC(this.npcId);
                        String closeCmd = null;
                        if (npc != null) {
                           DialogPage requirementPage = npc.getRequirementPage();
                           if (requirementPage != null) {
                              this.checkButtonRequirementsAndRewards(player, requirementPage, "close");
                              if (requirementPage.getCloseButtonCommand() != null && !requirementPage.getCloseButtonCommand().trim().isEmpty()) {
                                 closeCmd = requirementPage.getCloseButtonCommand();
                              }
                           }
                        }

                        this.closeDialog();
                        if (closeCmd != null) {
                           this.executeCommandDeferred(player, closeCmd, store);
                        }
                     } else {
                        npc = this.plugin.getNPCManager().getNPC(this.npcId);
                        if (npc != null) {
                           List allPages = npc.getPages();
                           int currentPageIndex = -1;

                           for(int i = 0; i < allPages.size(); ++i) {
                              if (((DialogPage)allPages.get(i)).getPageId().equals(this.currentPageId)) {
                                 currentPageIndex = i;
                                 break;
                              }
                           }

                           boolean isLastPage = currentPageIndex >= 0 && currentPageIndex == allPages.size() - 1;
                           boolean canClose = !npc.isPreventCloseUntilLastPage() || isLastPage;
                           if (canClose) {
                              DialogPage currentPage = npc.getPage(this.currentPageId);
                              String closeCmd = null;
                              if (currentPage != null) {
                                 if (!this.checkButtonRequirementsAndRewards(player, currentPage, "close")) {
                                    return;
                                 }

                                 if (currentPage.isCloseButtonLast()) {
                                    QuestHandler questHandler = this.plugin.getQuestHandler();
                                    if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                                       questHandler.markInteractionAsFinished(this.playerRef.getUuid(), this.npcId);
                                    }
                                 }

                                 if (currentPage.getCloseButtonCommand() != null && !currentPage.getCloseButtonCommand().trim().isEmpty()) {
                                    closeCmd = currentPage.getCloseButtonCommand();
                                 }
                              }

                              this.closeDialog();
                              if (closeCmd != null) {
                                 this.executeCommandDeferred(player, closeCmd, store);
                              }
                           }
                        } else {
                           this.closeDialog();
                        }
                     }
                  }
                  break;
               case "custom1":
                  this.handleCustomButton1(player, store);
                  break;
               case "custom2":
                  this.handleCustomButton2(player, store);
            }
         }

      }
   }

   private void handleAnswer(Player player, DialogPageData data, @Nonnull Store store) {
      if (data.AnswerId != null && !data.AnswerId.trim().isEmpty()) {
         NPC npc = this.plugin.getNPCManager().getNPC(this.npcId);
         if (npc != null) {
            DialogPage currentPage = this.currentPageId != null ? npc.getPage(this.currentPageId) : npc.getFirstPage();
            if (currentPage != null) {
               try {
                  UUID answerId = UUID.fromString(data.AnswerId);
                  DialogAnswer answer = (DialogAnswer)currentPage.getAnswers().stream().filter((a) -> {
                     return ((DialogAnswer)a).getAnswerId().equals(answerId);
                  }).findFirst().orElse((Object)null);
                  if (answer != null) {
                     String answerCmd = answer.getCommand() != null && !answer.getCommand().trim().isEmpty() ? answer.getCommand() : null;
                     if (answer.getNextPageId() != null) {
                        if (answerCmd != null) {
                           this.executeCommand(player, answerCmd);
                        }

                        this.currentPageId = answer.getNextPageId();
                        this.rebuild();
                     } else {
                        this.closeDialog();
                        if (answerCmd != null) {
                           this.executeCommandDeferred(player, answerCmd, store);
                        }
                     }
                  }
               } catch (IllegalArgumentException var9) {
                  IllegalArgumentException e = var9;
                  ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Invalid answer ID");
               }

            }
         }
      }
   }

   private void executeCommand(Player player, String command) {
      if (command != null && !command.trim().isEmpty()) {
         try {
            CommandManager commandManager = CommandManager.get();
            if (commandManager == null) {
               return;
            }

            String playerName = this.playerRef.getUuid().toString();

            playerName = playerName.trim();
            if (playerName.isEmpty()) {
               this.plugin.getLogger().at(Level.WARNING).log("Player name is empty, cannot replace selectors");
               return;
            }

            String processedCommand = command.replace("{player}", playerName);
            String baseCommand = processedCommand.trim().split("\\s+")[0].toLowerCase();
            ConsoleCommandsConfig consoleCommandsConfig = this.plugin.getConsoleCommandsConfig();
            boolean shouldExecuteAsConsole = consoleCommandsConfig != null && (consoleCommandsConfig.shouldExecuteAsConsole(processedCommand) || consoleCommandsConfig.shouldExecuteAsConsole(baseCommand));
            processedCommand = processedCommand.replaceAll("@p(\\[.*?\\])?(?=\\s|$)", Matcher.quoteReplacement(playerName));
            processedCommand = processedCommand.replaceAll("@s(\\[.*?\\])?(?=\\s|$)", Matcher.quoteReplacement(playerName));
            processedCommand = processedCommand.replace("@p", playerName);
            processedCommand = processedCommand.replace("@s", playerName);
            String finalProcessedCommand = processedCommand;
            CommandManager finalCommandManager = commandManager;
            if (shouldExecuteAsConsole) {
               ConsoleSender consoleSender = ConsoleSender.INSTANCE;
               finalCommandManager.handleCommand(consoleSender, finalProcessedCommand);
            } else {
               CommandsConfig commandsConfig = this.plugin.getCommandsConfig();
               boolean needsPermission = commandsConfig != null && commandsConfig.requiresPlayerPermission(finalProcessedCommand);
               if (needsPermission) {
                  String permission = commandsConfig.getPermissionForCommand(finalProcessedCommand);
                  this.grantPermissionTemporarilyViaCommand(player, permission, () -> {
                     finalCommandManager.handleCommand(this.playerRef, finalProcessedCommand);
                  });
               } else {
                  finalCommandManager.handleCommand(this.playerRef, finalProcessedCommand);
               }
            }
         } catch (Exception var15) {
            Exception e = var15;
            ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to execute command: " + command);
         }

      }
   }

   private void executeCommandDeferred(Player player, String command, @Nonnull Store store) {
      if (command != null && !command.trim().isEmpty()) {
         World world = null;

         try {
            Object ext = store.getExternalData();
            if (ext instanceof EntityStore) {
               world = ((EntityStore)ext).getWorld();
            }
         } catch (Exception var6) {
         }

         World w = world;
         HytaleServer.SCHEDULED_EXECUTOR.schedule(() -> {
            if (w != null) {
               w.execute(() -> {
                  this.executeCommand(player, command);
               });
            } else {
               this.executeCommand(player, command);
            }

         }, 200L, TimeUnit.MILLISECONDS);
      }
   }

   private void grantPermissionTemporarilyViaCommand(Player player, String permission, Runnable callback) {
      if (permission != null && !permission.trim().isEmpty()) {
         UUID playerUuid = this.playerRef.getUuid();
         CommandManager commandManager = CommandManager.get();
         if (commandManager == null) {
            callback.run();
         } else if (this.playerRef.hasPermission(permission)) {
            callback.run();
         } else {
            ConsoleSender console = ConsoleSender.INSTANCE;
            CommandManager finalCommandManager = commandManager;

            try {
               String grantCommand = String.format("lp user %s permission set %s true", playerUuid, permission);
               commandManager.handleCommand(console, grantCommand);

               try {
                  Thread.sleep(100L);
               } catch (InterruptedException var10) {
                  Thread.currentThread().interrupt();
               }

               callback.run();
               CompletableFuture.runAsync(() -> {
                  try {
                     Thread.sleep(500L);
                     String revokeCommand = String.format("lp user %s permission unset %s", playerUuid, permission);
                     finalCommandManager.handleCommand(console, revokeCommand);
                  } catch (InterruptedException var6) {
                     Thread.currentThread().interrupt();
                  } catch (Exception var7) {
                     Exception e = var7;
                     ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to revoke temporary permission: " + permission);
                  }

               });
            } catch (Exception var11) {
               Exception e = var11;
               ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to grant temporary permission via LuckPerms /lp command: " + permission);
               callback.run();
            }

         }
      } else {
         callback.run();
      }
   }

   private void handleNext(Player player, @Nonnull Store store) {
      NPC npc = this.plugin.getNPCManager().getNPC(this.npcId);
      if (npc != null) {
         DialogPage currentPage;
         QuestHandler questHandler;
         UUID playerId;
         if (REQUIREMENT_PAGE_ID.equals(this.currentPageId)) {
            currentPage = npc.getRequirementPage();
            DialogPage firstPage;
            if (currentPage != null) {
               if (!this.checkButtonRequirementsAndRewards(player, currentPage, "next")) {
                  return;
               }

               questHandler = this.plugin.getQuestHandler();
               if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                  playerId = this.playerRef.getUuid();
                  questHandler.recordNPCInteraction(playerId, this.npcId);
               }

               firstPage = npc.getFirstPage();
               if (firstPage != null) {
                  this.currentPageId = firstPage.getPageId();
                  this.rebuild();
               } else {
                  this.closeDialog();
               }
            } else {
               questHandler = this.plugin.getQuestHandler();
               if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                  playerId = this.playerRef.getUuid();
                  questHandler.recordNPCInteraction(playerId, this.npcId);
               }

               firstPage = npc.getFirstPage();
               if (firstPage != null) {
                  this.currentPageId = firstPage.getPageId();
                  this.rebuild();
               } else {
                  this.closeDialog();
               }
            }

         } else {
            currentPage = npc.getPage(this.currentPageId);
            if (currentPage != null) {
               if (this.checkButtonRequirementsAndRewards(player, currentPage, "next")) {
                  if (currentPage.isNextButtonLast()) {
                     questHandler = this.plugin.getQuestHandler();
                     if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                        playerId = this.playerRef.getUuid();
                        questHandler.markInteractionAsFinished(playerId, this.npcId);
                     }

                     String nextCmd = currentPage.getNextButtonCommand() != null && !currentPage.getNextButtonCommand().trim().isEmpty() ? currentPage.getNextButtonCommand() : null;
                     this.closeDialog();
                     if (nextCmd != null) {
                        this.executeCommandDeferred(player, nextCmd, store);
                     }

                  } else {
                     boolean hasNextCommand = currentPage.getNextButtonCommand() != null && !currentPage.getNextButtonCommand().trim().isEmpty();
                     List allPages = npc.getPages();
                     if (!allPages.isEmpty()) {
                        int currentPageIndex = -1;

                        for(int i = 0; i < allPages.size(); ++i) {
                           if (((DialogPage)allPages.get(i)).getPageId().equals(this.currentPageId)) {
                              currentPageIndex = i;
                              break;
                           }
                        }

                        boolean hasNextPage = currentPageIndex >= 0 && currentPageIndex < allPages.size() - 1;
                        String nextCmd;
                        if (hasNextCommand && !hasNextPage) {
                           nextCmd = currentPage.getNextButtonCommand();
                           this.closeDialog();
                           this.executeCommandDeferred(player, nextCmd, store);
                        } else {
                           if (hasNextPage) {
                              this.currentPageId = ((DialogPage)allPages.get(currentPageIndex + 1)).getPageId();
                              if (hasNextCommand) {
                                 nextCmd = currentPage.getNextButtonCommand();
                                 this.closeDialog();
                                 this.executeCommandDeferred(player, nextCmd, store);
                              } else {
                                 this.rebuild();
                              }
                           }

                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean checkButtonRequirementsAndRewards(Player player, DialogPage page, String buttonName) {
      QuestHandler questHandler = this.plugin.getQuestHandler();
      if (questHandler != null && questHandler.isQuestSystemAvailable()) {
         if (!questHandler.checkButtonRequirements(player, page, buttonName)) {
            return false;
         } else {
            questHandler.giveButtonRewards(player, page, buttonName);
            return true;
         }
      } else {
         return true;
      }
   }

   private void handleCustomButton1(Player player, @Nonnull Store store) {
      NPC npc = this.plugin.getNPCManager().getNPC(this.npcId);
      if (npc != null) {
         DialogPage currentPage = npc.getPage(this.currentPageId);
         if (currentPage != null) {
            if (this.checkButtonRequirementsAndRewards(player, currentPage, "customButton1")) {
               if (currentPage.isCustomButton1Last()) {
                  QuestHandler questHandler = this.plugin.getQuestHandler();
                  if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                     UUID playerId = this.playerRef.getUuid();
                     questHandler.markInteractionAsFinished(playerId, this.npcId);
                  }

                  String cmd1 = currentPage.getCustomButton1Command() != null && !currentPage.getCustomButton1Command().trim().isEmpty() ? currentPage.getCustomButton1Command() : null;
                  this.closeDialog();
                  if (cmd1 != null) {
                     this.executeCommandDeferred(player, cmd1, store);
                  }

               } else {
                  String cmd1 = currentPage.getCustomButton1Command() != null && !currentPage.getCustomButton1Command().trim().isEmpty() ? currentPage.getCustomButton1Command() : null;
                  this.closeDialog();
                  if (cmd1 != null) {
                     this.executeCommandDeferred(player, cmd1, store);
                  }

               }
            }
         }
      }
   }

   private void handleCustomButton2(Player player, @Nonnull Store store) {
      NPC npc = this.plugin.getNPCManager().getNPC(this.npcId);
      if (npc != null) {
         DialogPage currentPage = npc.getPage(this.currentPageId);
         if (currentPage != null) {
            if (this.checkButtonRequirementsAndRewards(player, currentPage, "customButton2")) {
               if (currentPage.isCustomButton2Last()) {
                  QuestHandler questHandler = this.plugin.getQuestHandler();
                  if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                     UUID playerId = this.playerRef.getUuid();
                     questHandler.markInteractionAsFinished(playerId, this.npcId);
                  }

                  String cmd2 = currentPage.getCustomButton2Command() != null && !currentPage.getCustomButton2Command().trim().isEmpty() ? currentPage.getCustomButton2Command() : null;
                  this.closeDialog();
                  if (cmd2 != null) {
                     this.executeCommandDeferred(player, cmd2, store);
                  }

               } else {
                  String cmd2 = currentPage.getCustomButton2Command() != null && !currentPage.getCustomButton2Command().trim().isEmpty() ? currentPage.getCustomButton2Command() : null;
                  this.closeDialog();
                  if (cmd2 != null) {
                     this.executeCommandDeferred(player, cmd2, store);
                  }

               }
            }
         }
      }
   }

   private void handlePrevious(Player player) {
      NPC npc = this.plugin.getNPCManager().getNPC(this.npcId);
      if (npc != null) {
         DialogPage currentPage = npc.getPage(this.currentPageId);
         if (currentPage != null) {
            if (this.checkButtonRequirementsAndRewards(player, currentPage, "previous")) {
               if (currentPage.isPreviousButtonLast()) {
                  QuestHandler questHandler = this.plugin.getQuestHandler();
                  if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                     UUID playerId = this.playerRef.getUuid();
                     questHandler.markInteractionAsFinished(playerId, this.npcId);
                  }

                  this.closeDialog();
               } else {
                  List allPages = npc.getPages();
                  if (!allPages.isEmpty()) {
                     int currentPageIndex = -1;

                     for(int i = 0; i < allPages.size(); ++i) {
                        if (((DialogPage)allPages.get(i)).getPageId().equals(this.currentPageId)) {
                           currentPageIndex = i;
                           break;
                        }
                     }

                     if (currentPageIndex > 0) {
                        this.currentPageId = ((DialogPage)allPages.get(currentPageIndex - 1)).getPageId();
                        this.rebuild();
                     }

                  }
               }
            }
         }
      }
   }

   public static class DialogPageData {
      private static final BuilderCodec.Builder BUILDER = BuilderCodec.builder(DialogPageData.class, DialogPageData::new);
      public static final BuilderCodec CODEC;
      public String Action;
      public String AnswerId;

      static {
         CODEC = ((BuilderCodec.Builder)((BuilderCodec.Builder)BUILDER.addField(new KeyedCodec("Action", Codec.STRING), (d, v) -> {
            ((DialogPageData)d).Action = (String)v;
         }, (d) -> {
            return ((DialogPageData)d).Action;
         })).addField(new KeyedCodec("AnswerId", Codec.STRING), (d, v) -> {
            ((DialogPageData)d).AnswerId = (String)v;
         }, (d) -> {
            return ((DialogPageData)d).AnswerId;
         })).build();
      }
   }
}
