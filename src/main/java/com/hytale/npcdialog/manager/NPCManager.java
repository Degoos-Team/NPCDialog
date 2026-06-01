package com.hytale.npcdialog.manager;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.server.core.entity.Frozen;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate;
import com.hypixel.hytale.server.core.modules.entity.component.Interactable;
import com.hypixel.hytale.server.core.modules.entity.component.Invulnerable;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.interaction.Interactions;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hytale.npcdialog.NPCDialogPlugin;
import com.hytale.npcdialog.model.DialogAnswer;
import com.hytale.npcdialog.model.DialogPage;
import com.hytale.npcdialog.model.NPC;
import com.hytale.npcdialog.model.QuestRequirement;
import com.hytale.npcdialog.model.QuestReward;
import com.hytale.npcdialog.util.DialogTextFormatter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class NPCManager {
   private final NPCDialogPlugin plugin;
   private final Map npcs;
   private final Map npcsByEntityId;

   public NPCManager(NPCDialogPlugin plugin) {
      this.plugin = plugin;
      this.npcs = new HashMap();
      this.npcsByEntityId = new HashMap();
   }

   public void loadNPCs() throws IOException {
      Path npcsDir = this.plugin.getDataDirectory().resolve("npcs");
      if (!Files.exists(npcsDir, new LinkOption[0])) {
         Files.createDirectories(npcsDir);
      }

      Path npcsFile = npcsDir.resolve("npcs.json");
      if (!Files.exists(npcsFile, new LinkOption[0])) {
         this.createDefaultNPCs(npcsFile.toFile());
      }

      Gson gson = (new GsonBuilder()).setPrettyPrinting().create();
      FileReader reader = new FileReader(npcsFile.toFile());

      try {
         JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
         JsonArray npcsArray = json.getAsJsonArray("npcs");
         this.npcs.clear();
         this.npcsByEntityId.clear();
         Iterator var7 = npcsArray.iterator();

         while(var7.hasNext()) {
            JsonElement element = (JsonElement)var7.next();
            JsonObject npcJson = element.getAsJsonObject();
            NPC npc = this.deserializeNPC(npcJson);
            this.npcs.put(npc.getNpcId(), npc);
            if (npc.getEntityId() != null) {
               this.npcsByEntityId.put(npc.getEntityId(), npc);
            }
         }

         this.plugin.getLogger().at(Level.INFO).log("Loaded " + this.npcs.size() + " NPCs");
      } catch (Throwable var12) {
         try {
            reader.close();
         } catch (Throwable var11) {
            var12.addSuppressed(var11);
         }

         throw var12;
      }

      reader.close();
   }

   public void saveNPCs() throws IOException {
      Path npcsFile = this.plugin.getDataDirectory().resolve("npcs").resolve("npcs.json");
      Gson gson = (new GsonBuilder()).setPrettyPrinting().create();
      JsonObject root = new JsonObject();
      JsonArray npcsArray = new JsonArray();
      Iterator var5 = this.npcs.values().iterator();

      while(var5.hasNext()) {
         NPC npc = (NPC)var5.next();
         npcsArray.add(this.serializeNPC(npc));
      }

      root.add("npcs", npcsArray);
      FileWriter writer = new FileWriter(npcsFile.toFile());

      try {
         gson.toJson(root, writer);
      } catch (Throwable var9) {
         try {
            writer.close();
         } catch (Throwable var8) {
            var9.addSuppressed(var8);
         }

         throw var9;
      }

      writer.close();
   }

   private NPC deserializeNPC(JsonObject json) {
      NPC npc = new NPC();
      npc.setNpcId(UUID.fromString(json.get("npcId").getAsString()));
      if (json.has("entityId") && !json.get("entityId").isJsonNull()) {
         npc.setEntityId(UUID.fromString(json.get("entityId").getAsString()));
      }

      npc.setName(json.get("name").getAsString());
      npc.setDisplayTitle(json.has("displayTitle") ? json.get("displayTitle").getAsString() : "");
      npc.setPreventCloseUntilLastPage(json.has("preventCloseUntilLastPage") && json.get("preventCloseUntilLastPage").getAsBoolean());
      npc.setFrozen(json.has("frozen") && json.get("frozen").getAsBoolean());
      npc.setNonHostile(json.has("nonHostile") && json.get("nonHostile").getAsBoolean());
      npc.setInvulnerable(json.has("invulnerable") ? json.get("invulnerable").getAsBoolean() : true);
      if (json.has("enableIdleAnimation")) {
         npc.setEnableIdleAnimation(json.get("enableIdleAnimation").getAsBoolean());
      } else if (json.has("idleAnimation") && !json.get("idleAnimation").isJsonNull()) {
         npc.setEnableIdleAnimation(true);
      } else {
         npc.setEnableIdleAnimation(false);
      }

      if (json.has("detectedIdleAnimation") && !json.get("detectedIdleAnimation").isJsonNull()) {
         npc.setDetectedIdleAnimation(json.get("detectedIdleAnimation").getAsString());
      }

      if (json.has("selectedIdleAnimation") && !json.get("selectedIdleAnimation").isJsonNull()) {
         npc.setSelectedIdleAnimation(json.get("selectedIdleAnimation").getAsString());
      }

      if (json.has("interactionHint") && !json.get("interactionHint").isJsonNull()) {
         npc.setInteractionHint(json.get("interactionHint").getAsString());
      }

      npc.setShowNameplate(json.has("showNameplate") && json.get("showNameplate").getAsBoolean());
      if (json.has("nameplateText") && !json.get("nameplateText").isJsonNull()) {
         npc.setNameplateText(json.get("nameplateText").getAsString());
      }

      if (json.has("npcPrerequisiteFailureMessage") && !json.get("npcPrerequisiteFailureMessage").isJsonNull()) {
         npc.setNpcPrerequisiteFailureMessage(json.get("npcPrerequisiteFailureMessage").getAsString());
      }

      if (json.has("requirementsNotMetTitle") && !json.get("requirementsNotMetTitle").isJsonNull()) {
         npc.setRequirementsNotMetTitle(json.get("requirementsNotMetTitle").getAsString());
      }

      if (json.has("pages")) {
         JsonArray pagesArray = json.getAsJsonArray("pages");
         UUID requirementPageId = new UUID(0L, 0L);
         Iterator var5 = pagesArray.iterator();

         while(var5.hasNext()) {
            JsonElement pageElement = (JsonElement)var5.next();
            JsonObject pageJson = pageElement.getAsJsonObject();
            UUID pageId = UUID.fromString(pageJson.get("pageId").getAsString());
            if (!pageId.equals(requirementPageId)) {
               DialogPage page = this.deserializeDialogPage(pageJson);
               npc.addPage(page);
            }
         }
      }

      JsonObject finishedPageJson;
      DialogPage finishedPage;
      if (json.has("requirementPage") && !json.get("requirementPage").isJsonNull()) {
         finishedPageJson = json.getAsJsonObject("requirementPage");
         finishedPage = this.deserializeDialogPage(finishedPageJson);
         npc.setRequirementPage(finishedPage);
      }

      if (json.has("finishedPage") && !json.get("finishedPage").isJsonNull()) {
         finishedPageJson = json.getAsJsonObject("finishedPage");
         finishedPage = this.deserializeDialogPage(finishedPageJson);
         npc.setFinishedPage(finishedPage);
      }

      if (json.has("firstPageId") && !json.get("firstPageId").isJsonNull()) {
         npc.setFirstPageId(UUID.fromString(json.get("firstPageId").getAsString()));
      }

      return npc;
   }

   private DialogPage deserializeDialogPage(JsonObject json) {
      DialogPage page = new DialogPage();
      page.setPageId(UUID.fromString(json.get("pageId").getAsString()));
      page.setTitle(json.has("title") ? json.get("title").getAsString() : "");
      page.setContent(json.has("content") ? json.get("content").getAsString() : "");
      page.setNextButtonText(json.has("nextButtonText") ? json.get("nextButtonText").getAsString() : null);
      page.setNextButtonCommand(json.has("nextButtonCommand") ? json.get("nextButtonCommand").getAsString() : null);
      page.setPreviousButtonText(json.has("previousButtonText") ? json.get("previousButtonText").getAsString() : null);
      page.setCloseButtonText(json.has("closeButtonText") ? json.get("closeButtonText").getAsString() : null);
      page.setCloseButtonCommand(json.has("closeButtonCommand") ? json.get("closeButtonCommand").getAsString() : null);
      page.setEnablePreviousButton(json.has("enablePreviousButton") ? json.get("enablePreviousButton").getAsBoolean() : true);
      page.setCustomButton1Text(json.has("customButton1Text") ? json.get("customButton1Text").getAsString() : null);
      page.setCustomButton1Command(json.has("customButton1Command") ? json.get("customButton1Command").getAsString() : null);
      page.setEnableCustomButton1(json.has("enableCustomButton1") ? json.get("enableCustomButton1").getAsBoolean() : false);
      page.setCustomButton2Text(json.has("customButton2Text") ? json.get("customButton2Text").getAsString() : null);
      page.setCustomButton2Command(json.has("customButton2Command") ? json.get("customButton2Command").getAsString() : null);
      page.setEnableCustomButton2(json.has("enableCustomButton2") ? json.get("enableCustomButton2").getAsBoolean() : false);
      page.setNextButtonLast(json.has("isNextButtonLast") ? json.get("isNextButtonLast").getAsBoolean() : false);
      page.setPreviousButtonLast(json.has("isPreviousButtonLast") ? json.get("isPreviousButtonLast").getAsBoolean() : false);
      page.setCloseButtonLast(json.has("isCloseButtonLast") ? json.get("isCloseButtonLast").getAsBoolean() : false);
      page.setCustomButton1Last(json.has("isCustomButton1Last") ? json.get("isCustomButton1Last").getAsBoolean() : false);
      page.setCustomButton2Last(json.has("isCustomButton2Last") ? json.get("isCustomButton2Last").getAsBoolean() : false);
      this.deserializeButtonRequirement(json, page, "next");
      this.deserializeButtonRequirement(json, page, "previous");
      this.deserializeButtonRequirement(json, page, "close");
      this.deserializeButtonRequirement(json, page, "customButton1");
      this.deserializeButtonRequirement(json, page, "customButton2");
      this.deserializeButtonReward(json, page, "next");
      this.deserializeButtonReward(json, page, "previous");
      this.deserializeButtonReward(json, page, "close");
      this.deserializeButtonReward(json, page, "customButton1");
      this.deserializeButtonReward(json, page, "customButton2");
      if (json.has("answers")) {
         JsonArray answersArray = json.getAsJsonArray("answers");

         DialogAnswer answer;
         for(Iterator var4 = answersArray.iterator(); var4.hasNext(); page.addAnswer(answer)) {
            JsonElement answerElement = (JsonElement)var4.next();
            JsonObject answerJson = answerElement.getAsJsonObject();
            answer = new DialogAnswer();
            answer.setAnswerId(UUID.fromString(answerJson.get("answerId").getAsString()));
            answer.setText(answerJson.get("text").getAsString());
            if (answerJson.has("nextPageId") && !answerJson.get("nextPageId").isJsonNull()) {
               answer.setNextPageId(UUID.fromString(answerJson.get("nextPageId").getAsString()));
            }

            if (answerJson.has("command") && !answerJson.get("command").isJsonNull()) {
               answer.setCommand(answerJson.get("command").getAsString());
            }
         }
      }

      return page;
   }

   private JsonObject serializeNPC(NPC npc) {
      JsonObject json = new JsonObject();
      json.addProperty("npcId", npc.getNpcId().toString());
      if (npc.getEntityId() != null) {
         json.addProperty("entityId", npc.getEntityId().toString());
      }

      json.addProperty("name", npc.getName());
      json.addProperty("displayTitle", npc.getDisplayTitle());
      json.addProperty("preventCloseUntilLastPage", npc.isPreventCloseUntilLastPage());
      json.addProperty("frozen", npc.isFrozen());
      json.addProperty("nonHostile", npc.isNonHostile());
      json.addProperty("invulnerable", npc.isInvulnerable());
      json.addProperty("enableIdleAnimation", npc.isEnableIdleAnimation());
      if (npc.getDetectedIdleAnimation() != null && !npc.getDetectedIdleAnimation().trim().isEmpty()) {
         json.addProperty("detectedIdleAnimation", npc.getDetectedIdleAnimation());
      }

      if (npc.getSelectedIdleAnimation() != null && !npc.getSelectedIdleAnimation().trim().isEmpty()) {
         json.addProperty("selectedIdleAnimation", npc.getSelectedIdleAnimation());
      }

      if (npc.getInteractionHint() != null && !npc.getInteractionHint().trim().isEmpty()) {
         json.addProperty("interactionHint", npc.getInteractionHint());
      }

      if (npc.isShowNameplate()) {
         json.addProperty("showNameplate", true);
      }

      if (npc.getNameplateText() != null && !npc.getNameplateText().trim().isEmpty()) {
         json.addProperty("nameplateText", npc.getNameplateText());
      }

      if (npc.getNpcPrerequisiteFailureMessage() != null && !npc.getNpcPrerequisiteFailureMessage().trim().isEmpty()) {
         json.addProperty("npcPrerequisiteFailureMessage", npc.getNpcPrerequisiteFailureMessage());
      }

      if (npc.getRequirementsNotMetTitle() != null && !npc.getRequirementsNotMetTitle().trim().isEmpty()) {
         json.addProperty("requirementsNotMetTitle", npc.getRequirementsNotMetTitle());
      }

      if (npc.getRequirementPage() != null) {
         json.add("requirementPage", this.serializeDialogPage(npc.getRequirementPage()));
      }

      if (npc.getFinishedPage() != null) {
         json.add("finishedPage", this.serializeDialogPage(npc.getFinishedPage()));
      }

      JsonArray pagesArray = new JsonArray();
      Iterator var4 = npc.getPages().iterator();

      while(var4.hasNext()) {
         DialogPage page = (DialogPage)var4.next();
         UUID requirementPageId = new UUID(0L, 0L);
         if (!page.getPageId().equals(requirementPageId)) {
            pagesArray.add(this.serializeDialogPage(page));
         }
      }

      json.add("pages", pagesArray);
      if (npc.getFirstPageId() != null) {
         json.addProperty("firstPageId", npc.getFirstPageId().toString());
      }

      return json;
   }

   private JsonObject serializeDialogPage(DialogPage page) {
      JsonObject json = new JsonObject();
      json.addProperty("pageId", page.getPageId().toString());
      json.addProperty("title", page.getTitle());
      json.addProperty("content", page.getContent());
      if (page.getNextButtonText() != null && !page.getNextButtonText().trim().isEmpty()) {
         json.addProperty("nextButtonText", page.getNextButtonText());
      }

      if (page.getNextButtonCommand() != null && !page.getNextButtonCommand().trim().isEmpty()) {
         json.addProperty("nextButtonCommand", page.getNextButtonCommand());
      }

      if (page.getPreviousButtonText() != null && !page.getPreviousButtonText().trim().isEmpty()) {
         json.addProperty("previousButtonText", page.getPreviousButtonText());
      }

      if (page.getCloseButtonText() != null && !page.getCloseButtonText().trim().isEmpty()) {
         json.addProperty("closeButtonText", page.getCloseButtonText());
      }

      if (page.getCloseButtonCommand() != null && !page.getCloseButtonCommand().trim().isEmpty()) {
         json.addProperty("closeButtonCommand", page.getCloseButtonCommand());
      }

      json.addProperty("enablePreviousButton", page.isEnablePreviousButton());
      if (page.getCustomButton1Text() != null && !page.getCustomButton1Text().trim().isEmpty()) {
         json.addProperty("customButton1Text", page.getCustomButton1Text());
      }

      if (page.getCustomButton1Command() != null && !page.getCustomButton1Command().trim().isEmpty()) {
         json.addProperty("customButton1Command", page.getCustomButton1Command());
      }

      json.addProperty("enableCustomButton1", page.isEnableCustomButton1());
      if (page.getCustomButton2Text() != null && !page.getCustomButton2Text().trim().isEmpty()) {
         json.addProperty("customButton2Text", page.getCustomButton2Text());
      }

      if (page.getCustomButton2Command() != null && !page.getCustomButton2Command().trim().isEmpty()) {
         json.addProperty("customButton2Command", page.getCustomButton2Command());
      }

      json.addProperty("enableCustomButton2", page.isEnableCustomButton2());
      if (page.isNextButtonLast()) {
         json.addProperty("isNextButtonLast", true);
      }

      if (page.isPreviousButtonLast()) {
         json.addProperty("isPreviousButtonLast", true);
      }

      if (page.isCloseButtonLast()) {
         json.addProperty("isCloseButtonLast", true);
      }

      if (page.isCustomButton1Last()) {
         json.addProperty("isCustomButton1Last", true);
      }

      if (page.isCustomButton2Last()) {
         json.addProperty("isCustomButton2Last", true);
      }

      this.serializeButtonRequirement(json, page, "next");
      this.serializeButtonRequirement(json, page, "previous");
      this.serializeButtonRequirement(json, page, "close");
      this.serializeButtonRequirement(json, page, "customButton1");
      this.serializeButtonRequirement(json, page, "customButton2");
      this.serializeButtonReward(json, page, "next");
      this.serializeButtonReward(json, page, "previous");
      this.serializeButtonReward(json, page, "close");
      this.serializeButtonReward(json, page, "customButton1");
      this.serializeButtonReward(json, page, "customButton2");
      JsonArray answersArray = new JsonArray();

      JsonObject answerJson;
      for(Iterator var4 = page.getAnswers().iterator(); var4.hasNext(); answersArray.add(answerJson)) {
         DialogAnswer answer = (DialogAnswer)var4.next();
         answerJson = new JsonObject();
         answerJson.addProperty("answerId", answer.getAnswerId().toString());
         answerJson.addProperty("text", answer.getText());
         if (answer.getNextPageId() != null) {
            answerJson.addProperty("nextPageId", answer.getNextPageId().toString());
         }

         if (answer.getCommand() != null && !answer.getCommand().trim().isEmpty()) {
            answerJson.addProperty("command", answer.getCommand());
         }
      }

      json.add("answers", answersArray);
      return json;
   }

   private void deserializeButtonRequirement(JsonObject json, DialogPage page, String buttonName) {
      String key = buttonName + "ButtonRequirement";
      if (json.has(key)) {
         JsonObject requirementJson = json.getAsJsonObject(key);
         QuestRequirement requirement = new QuestRequirement();
         JsonObject reqJson;
         String reqId;
         JsonArray npcPrereqsArray;
         Iterator var17;
         JsonElement npcPrereqElement;
         if (requirementJson.has("itemRequirements")) {
            npcPrereqsArray = requirementJson.getAsJsonArray("itemRequirements");
            var17 = npcPrereqsArray.iterator();

            while(var17.hasNext()) {
               npcPrereqElement = (JsonElement)var17.next();
               if (npcPrereqElement.isJsonObject()) {
                  reqJson = npcPrereqElement.getAsJsonObject();
                  reqId = reqJson.has("itemId") ? reqJson.get("itemId").getAsString() : "";
                  int quantity = reqJson.has("quantity") ? reqJson.get("quantity").getAsInt() : 1;
                  boolean consume = reqJson.has("consume") ? reqJson.get("consume").getAsBoolean() : true;
                  if (!reqId.isEmpty() && quantity > 0) {
                     requirement.addItemRequirement(new QuestRequirement.ItemRequirement(reqId, quantity, consume));
                  }
               }
            }
         } else if (requirementJson.has("requiredItemId")) {
            String itemId = requirementJson.get("requiredItemId").getAsString();
            int quantity = requirementJson.has("requiredItemQuantity") ? requirementJson.get("requiredItemQuantity").getAsInt() : 1;
            boolean consume = requirementJson.has("consumeItems") ? requirementJson.get("consumeItems").getAsBoolean() : true;
            if (!itemId.isEmpty() && quantity > 0) {
               requirement.addItemRequirement(new QuestRequirement.ItemRequirement(itemId, quantity, consume));
            }
         }

         if (requirementJson.has("customRequirements")) {
            npcPrereqsArray = requirementJson.getAsJsonArray("customRequirements");
            var17 = npcPrereqsArray.iterator();

            while(var17.hasNext()) {
               npcPrereqElement = (JsonElement)var17.next();
               if (npcPrereqElement.isJsonObject()) {
                  reqJson = npcPrereqElement.getAsJsonObject();
                  reqId = reqJson.has("requirementId") ? reqJson.get("requirementId").getAsString() : "";
                  double amount = reqJson.has("amount") ? reqJson.get("amount").getAsDouble() : 0.0;
                  if (!reqId.isEmpty()) {
                     requirement.addCustomRequirement(new QuestRequirement.CustomRequirement(reqId, amount));
                  }
               }
            }
         } else if (requirementJson.has("customRequirementIds")) {
            npcPrereqsArray = requirementJson.getAsJsonArray("customRequirementIds");
            var17 = npcPrereqsArray.iterator();

            while(var17.hasNext()) {
               npcPrereqElement = (JsonElement)var17.next();
               if (npcPrereqElement.isJsonPrimitive()) {
                  requirement.addCustomRequirementId(npcPrereqElement.getAsString());
               }
            }
         }

         if (requirementJson.has("requiredNPCPrerequisiteIds")) {
            npcPrereqsArray = requirementJson.getAsJsonArray("requiredNPCPrerequisiteIds");
            var17 = npcPrereqsArray.iterator();

            while(var17.hasNext()) {
               npcPrereqElement = (JsonElement)var17.next();
               if (npcPrereqElement.isJsonPrimitive()) {
                  try {
                     UUID npcPrereqId = UUID.fromString(npcPrereqElement.getAsString());
                     requirement.addNPCPrerequisiteId(npcPrereqId);
                  } catch (IllegalArgumentException var15) {
                  }
               }
            }
         } else if (requirementJson.has("requiredNPCPrerequisiteId") && !requirementJson.get("requiredNPCPrerequisiteId").isJsonNull()) {
            try {
               UUID npcPrereqId = UUID.fromString(requirementJson.get("requiredNPCPrerequisiteId").getAsString());
               requirement.addNPCPrerequisiteId(npcPrereqId);
            } catch (IllegalArgumentException var14) {
            }
         }

         if (requirement.hasAnyRequirements()) {
            page.setButtonRequirement(buttonName, requirement);
         }
      }

   }

   private void deserializeButtonReward(JsonObject json, DialogPage page, String buttonName) {
      String key = buttonName + "ButtonReward";
      if (json.has(key)) {
         JsonObject rewardJson = json.getAsJsonObject(key);
         QuestReward reward = new QuestReward();
         JsonArray consoleCommandsArray;
         Iterator var8;
         JsonElement commandElement;
         JsonObject customRewardJson;
         String rewardId;
         if (rewardJson.has("itemRewards")) {
            consoleCommandsArray = rewardJson.getAsJsonArray("itemRewards");
            var8 = consoleCommandsArray.iterator();

            while(var8.hasNext()) {
               commandElement = (JsonElement)var8.next();
               if (commandElement.isJsonObject()) {
                  customRewardJson = commandElement.getAsJsonObject();
                  rewardId = customRewardJson.has("itemId") ? customRewardJson.get("itemId").getAsString() : "";
                  int quantity = customRewardJson.has("quantity") ? customRewardJson.get("quantity").getAsInt() : 1;
                  if (!rewardId.isEmpty() && quantity > 0) {
                     reward.addItemReward(new QuestReward.ItemReward(rewardId, quantity));
                  }
               }
            }
         }

         if (rewardJson.has("customRewards")) {
            consoleCommandsArray = rewardJson.getAsJsonArray("customRewards");
            var8 = consoleCommandsArray.iterator();

            while(var8.hasNext()) {
               commandElement = (JsonElement)var8.next();
               if (commandElement.isJsonObject()) {
                  customRewardJson = commandElement.getAsJsonObject();
                  rewardId = customRewardJson.has("rewardId") ? customRewardJson.get("rewardId").getAsString() : "";
                  double amount = customRewardJson.has("amount") ? customRewardJson.get("amount").getAsDouble() : 0.0;
                  if (!rewardId.isEmpty() && amount > 0.0) {
                     reward.addCustomReward(new QuestReward.CustomReward(rewardId, amount));
                  }
               }
            }
         }

         if (rewardJson.has("consoleCommands")) {
            consoleCommandsArray = rewardJson.getAsJsonArray("consoleCommands");
            var8 = consoleCommandsArray.iterator();

            while(var8.hasNext()) {
               commandElement = (JsonElement)var8.next();
               if (commandElement.isJsonPrimitive() && commandElement.getAsJsonPrimitive().isString()) {
                  String command = commandElement.getAsString();
                  if (command != null && !command.trim().isEmpty()) {
                     reward.addConsoleCommand(command);
                  }
               }
            }
         }

         if (reward.hasAnyRewards()) {
            page.setButtonReward(buttonName, reward);
         }
      }

   }

   private void serializeButtonRequirement(JsonObject json, DialogPage page, String buttonName) {
      QuestRequirement requirement = page.getButtonRequirement(buttonName);
      if (requirement != null && requirement.hasAnyRequirements()) {
         String key = buttonName + "ButtonRequirement";
         JsonObject requirementJson = new JsonObject();
         JsonArray npcPrereqsArray;
         Iterator var8;
         JsonObject reqJson;
         if (requirement.hasItemRequirements()) {
            npcPrereqsArray = new JsonArray();
            var8 = requirement.getItemRequirements().iterator();

            while(var8.hasNext()) {
               QuestRequirement.ItemRequirement itemReq = (QuestRequirement.ItemRequirement)var8.next();
               if (itemReq.isValid()) {
                  reqJson = new JsonObject();
                  reqJson.addProperty("itemId", itemReq.getItemId());
                  reqJson.addProperty("quantity", itemReq.getQuantity());
                  reqJson.addProperty("consume", itemReq.isConsume());
                  npcPrereqsArray.add(reqJson);
               }
            }

            if (npcPrereqsArray.size() > 0) {
               requirementJson.add("itemRequirements", npcPrereqsArray);
            }
         }

         if (requirement.hasCustomRequirements()) {
            npcPrereqsArray = new JsonArray();
            var8 = requirement.getCustomRequirements().iterator();

            while(var8.hasNext()) {
               QuestRequirement.CustomRequirement req = (QuestRequirement.CustomRequirement)var8.next();
               if (req.isValid()) {
                  reqJson = new JsonObject();
                  reqJson.addProperty("requirementId", req.getRequirementId());
                  reqJson.addProperty("amount", req.getAmount());
                  npcPrereqsArray.add(reqJson);
               }
            }

            if (npcPrereqsArray.size() > 0) {
               requirementJson.add("customRequirements", npcPrereqsArray);
            }
         }

         if (requirement.hasNPCPrerequisite()) {
            npcPrereqsArray = new JsonArray();
            var8 = requirement.getRequiredNPCPrerequisiteIds().iterator();

            while(var8.hasNext()) {
               UUID npcPrereqId = (UUID)var8.next();
               if (npcPrereqId != null) {
                  npcPrereqsArray.add(npcPrereqId.toString());
               }
            }

            if (npcPrereqsArray.size() > 0) {
               requirementJson.add("requiredNPCPrerequisiteIds", npcPrereqsArray);
            }
         }

         json.add(key, requirementJson);
      }

   }

   private void serializeButtonReward(JsonObject json, DialogPage page, String buttonName) {
      QuestReward reward = page.getButtonReward(buttonName);
      if (reward != null && reward.hasAnyRewards()) {
         String key = buttonName + "ButtonReward";
         JsonObject rewardJson = new JsonObject();
         JsonArray consoleCommandsArray;
         Iterator var8;
         JsonObject customRewardJson;
         if (reward.hasItemRewards()) {
            consoleCommandsArray = new JsonArray();
            var8 = reward.getItemRewards().iterator();

            while(var8.hasNext()) {
               QuestReward.ItemReward itemReward = (QuestReward.ItemReward)var8.next();
               if (itemReward.isValid()) {
                  customRewardJson = new JsonObject();
                  customRewardJson.addProperty("itemId", itemReward.getItemId());
                  customRewardJson.addProperty("quantity", itemReward.getQuantity());
                  consoleCommandsArray.add(customRewardJson);
               }
            }

            if (consoleCommandsArray.size() > 0) {
               rewardJson.add("itemRewards", consoleCommandsArray);
            }
         }

         if (reward.hasCustomRewards()) {
            consoleCommandsArray = new JsonArray();
            var8 = reward.getCustomRewards().iterator();

            while(var8.hasNext()) {
               QuestReward.CustomReward customReward = (QuestReward.CustomReward)var8.next();
               if (customReward.isValid()) {
                  customRewardJson = new JsonObject();
                  customRewardJson.addProperty("rewardId", customReward.getRewardId());
                  customRewardJson.addProperty("amount", customReward.getAmount());
                  consoleCommandsArray.add(customRewardJson);
               }
            }

            if (consoleCommandsArray.size() > 0) {
               rewardJson.add("customRewards", consoleCommandsArray);
            }
         }

         if (reward.hasConsoleCommands()) {
            consoleCommandsArray = new JsonArray();
            var8 = reward.getConsoleCommands().iterator();

            while(var8.hasNext()) {
               String command = (String)var8.next();
               if (command != null && !command.trim().isEmpty()) {
                  consoleCommandsArray.add(command);
               }
            }

            if (consoleCommandsArray.size() > 0) {
               rewardJson.add("consoleCommands", consoleCommandsArray);
            }
         }

         if (rewardJson.size() > 0) {
            json.add(key, rewardJson);
         }
      }

   }

   private void createDefaultNPCs(File file) throws IOException {
      JsonObject root = new JsonObject();
      root.add("npcs", new JsonArray());
      Gson gson = (new GsonBuilder()).setPrettyPrinting().create();
      FileWriter writer = new FileWriter(file);

      try {
         gson.toJson(root, writer);
      } catch (Throwable var8) {
         try {
            writer.close();
         } catch (Throwable var7) {
            var8.addSuppressed(var7);
         }

         throw var8;
      }

      writer.close();
   }

   public NPC getNPC(UUID npcId) {
      return (NPC)this.npcs.get(npcId);
   }

   public NPC getNPCByEntityId(UUID entityId) {
      return (NPC)this.npcsByEntityId.get(entityId);
   }

   public void addNPC(NPC npc) {
      this.npcs.put(npc.getNpcId(), npc);
      if (npc.getEntityId() != null) {
         this.npcsByEntityId.put(npc.getEntityId(), npc);
      }

      try {
         this.saveNPCs();
      } catch (IOException var3) {
         IOException e = var3;
         ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to save NPCs after adding NPC");
      }

   }

   public void addInteractionToEntity(Ref entityRef, World world) {
      if (entityRef != null && entityRef.isValid()) {
         world.execute(() -> {
            Store worldStore = world.getEntityStore().getStore();
            String[] animationToPlay = new String[1];
            Ref[] animationRef = new Ref[1];
            worldStore.forEachEntityParallel(UUIDComponent.getComponentType(), (index, archetypeChunk, commandBuffer) -> {
               Ref ref = ((ArchetypeChunk)archetypeChunk).getReferenceTo(index);
               UUIDComponent uuidComp = (UUIDComponent)((CommandBuffer)commandBuffer).getComponent(ref, UUIDComponent.getComponentType());
               if (uuidComp != null && ref.equals(entityRef)) {
                  NPC entityNPC = this.getNPCByEntityId(uuidComp.getUuid());
                  if (((CommandBuffer)commandBuffer).getComponent(ref, Interactable.getComponentType()) == null) {
                     ((CommandBuffer)commandBuffer).putComponent(ref, Interactable.getComponentType(), Interactable.INSTANCE);
                  }

                  Interactions interactions = (Interactions)((CommandBuffer)commandBuffer).getComponent(ref, Interactions.getComponentType());
                  if (interactions == null) {
                     interactions = new Interactions();
                     ((CommandBuffer)commandBuffer).putComponent(ref, Interactions.getComponentType(), interactions);
                  }

                  InteractionType[] arr$ = InteractionType.values();
                  int len$ = arr$.length;

                  for(int i$ = 0; i$ < len$; ++i$) {
                     InteractionType interactionType = arr$[i$];
                     if (interactions.getInteractionId(interactionType) != null && !interactions.getInteractionId(interactionType).equals("NPCDialog")) {
                        interactions.setInteractionId(interactionType, (String)null);
                     }
                  }

                  String rootInteractionId = "NPCDialog";
                  interactions.setInteractionId(InteractionType.Use, rootInteractionId);
                  String hintText = entityNPC != null && entityNPC.getInteractionHint() != null && !entityNPC.getInteractionHint().trim().isEmpty() ? DialogTextFormatter.stripFormatting(entityNPC.getInteractionHint()) : "Press F to interact";
                  interactions.setInteractionHint(hintText);
                  if (entityNPC != null) {
                     if (entityNPC.isInvulnerable()) {
                        if (((CommandBuffer)commandBuffer).getComponent(ref, Invulnerable.getComponentType()) == null) {
                           ((CommandBuffer)commandBuffer).putComponent(ref, Invulnerable.getComponentType(), Invulnerable.INSTANCE);
                        }
                     } else if (((CommandBuffer)commandBuffer).getComponent(ref, Invulnerable.getComponentType()) != null) {
                        ((CommandBuffer)commandBuffer).removeComponent(ref, Invulnerable.getComponentType());
                     }

                     ComponentType nameplateType;
                     try {
                        nameplateType = Frozen.getComponentType();
                        Frozen frozenComp = (Frozen)((CommandBuffer)commandBuffer).getComponent(ref, nameplateType);
                        if (entityNPC.isFrozen()) {
                           if (frozenComp == null) {
                              ((CommandBuffer)commandBuffer).putComponent(ref, nameplateType, Frozen.get());
                           }
                        } else if (frozenComp != null) {
                           ((CommandBuffer)commandBuffer).removeComponent(ref, nameplateType);
                        }
                     } catch (Exception var22) {
                        ((HytaleLogger.Api)this.plugin.getLogger().at(Level.FINE).withCause(var22)).log("Frozen component not available for entity: " + String.valueOf(uuidComp.getUuid()));
                     }

                     if (entityNPC.isNonHostile()) {
                     }

                     if (entityNPC.isEnableIdleAnimation()) {
                        try {
                           String idleAnimationName = entityNPC.getSelectedIdleAnimation();
                           if (idleAnimationName == null || idleAnimationName.trim().isEmpty()) {
                              idleAnimationName = entityNPC.getDetectedIdleAnimation();
                           }

                           ModelComponent modelComponent;
                           if (idleAnimationName == null || idleAnimationName.trim().isEmpty()) {
                              modelComponent = (ModelComponent)((CommandBuffer)commandBuffer).getComponent(ref, ModelComponent.getComponentType());
                              if (modelComponent != null) {
                                 Model modelx = modelComponent.getModel();
                                 if (modelx != null) {
                                    Map animationSetMapx = modelx.getAnimationSetMap();
                                    if (animationSetMapx != null) {
                                       String[] possibleIdleNames = new String[]{"Idle", "idle", "IDLE", "IdleAnimation", "idle_animation"};
                                       String[] arr$x = possibleIdleNames;
                                       int len$x = arr$x.length;

                                       for(int i$xx = 0; i$xx < len$x; ++i$xx) {
                                          String idleName = arr$x[i$xx];
                                          if (animationSetMapx.containsKey(idleName)) {
                                             idleAnimationName = idleName;
                                             break;
                                          }
                                       }

                                       if (idleAnimationName == null) {
                                          Iterator i$x = animationSetMapx.keySet().iterator();

                                          while(i$x.hasNext()) {
                                             String animationName = (String)i$x.next();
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
                              modelComponent = (ModelComponent)((CommandBuffer)commandBuffer).getComponent(ref, ModelComponent.getComponentType());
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
                                 animationToPlay[0] = idleAnimationName;
                                 animationRef[0] = ref;
                                 entityNPC.setDetectedIdleAnimation(idleAnimationName);
                              } else {
                                 entityNPC.setDetectedIdleAnimation((String)null);
                                 this.plugin.getLogger().at(Level.FINE).log("Idle animation '%s' does not exist for entity model, skipping", idleAnimationName);
                              }
                           }
                        } catch (Exception var24) {
                           ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(var24)).log("Failed to set idle animation for entity: " + String.valueOf(uuidComp.getUuid()));
                        }
                     }

                     try {
                        nameplateType = Nameplate.getComponentType();
                        String text = entityNPC.isShowNameplate() ? (entityNPC.getNameplateText() != null && !entityNPC.getNameplateText().isEmpty() ? entityNPC.getNameplateText() : (entityNPC.getName() != null && !entityNPC.getName().isEmpty() ? entityNPC.getName() : "NPC")) : "";
                        Nameplate nameplate = (Nameplate)((CommandBuffer)commandBuffer).getComponent(ref, nameplateType);
                        if (nameplate != null) {
                           nameplate.setText(text);
                        } else {
                           Nameplate newNp = new Nameplate();
                           newNp.setText(text);
                           ((CommandBuffer)commandBuffer).putComponent(ref, nameplateType, newNp);
                        }
                     } catch (Exception var23) {
                        ((HytaleLogger.Api)this.plugin.getLogger().at(Level.FINE).withCause(var23)).log("Nameplate component not available for entity: " + String.valueOf(uuidComp.getUuid()));
                     }
                  } else if (((CommandBuffer)commandBuffer).getComponent(ref, Invulnerable.getComponentType()) == null) {
                     ((CommandBuffer)commandBuffer).putComponent(ref, Invulnerable.getComponentType(), Invulnerable.INSTANCE);
                  }

               }
            });
            if (animationToPlay[0] != null && animationRef[0] != null && animationRef[0].isValid()) {
               try {
                  AnimationUtils.playAnimation(animationRef[0], AnimationSlot.Status, animationToPlay[0], false, worldStore);
               } catch (Exception var7) {
                  Exception e = var7;
                  ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to play idle animation for entity");
               }
            }

         });
      }
   }

   public void removeNPC(UUID npcId) {
      NPC npc = (NPC)this.npcs.remove(npcId);
      if (npc != null && npc.getEntityId() != null) {
         this.npcsByEntityId.remove(npc.getEntityId());
         this.removeInteractionFromEntity(npc.getEntityId());
      }

      try {
         this.saveNPCs();
      } catch (IOException var4) {
         IOException e = var4;
         ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to save NPCs after removing NPC");
      }

   }

   public void removeInteractionFromEntity(UUID entityUuid) {
      Universe universe = Universe.get();
      if (universe == null) {
         this.plugin.getLogger().at(Level.WARNING).log("Cannot remove NPC interactions: Universe not available");
      } else {
         List worlds = new ArrayList();
         World defaultWorld = universe.getDefaultWorld();
         if (defaultWorld != null) {
            worlds.add(defaultWorld);
         }

         World namedDefault = universe.getWorld("default");
         if (namedDefault != null && !worlds.contains(namedDefault)) {
            worlds.add(namedDefault);
         }

         Map allWorlds = universe.getWorlds();
         Iterator var7;
         World world;
         if (allWorlds != null) {
            var7 = allWorlds.values().iterator();

            while(var7.hasNext()) {
               world = (World)var7.next();
               if (!worlds.contains(world)) {
                  worlds.add(world);
               }
            }
         }

         var7 = worlds.iterator();

         while(var7.hasNext()) {
            world = (World)var7.next();
            World finalWorld = world;
            finalWorld.execute(() -> {
               Ref entityRef = finalWorld.getEntityStore().getRefFromUUID(entityUuid);
               if (entityRef != null && entityRef.isValid()) {
                  Store store = finalWorld.getEntityStore().getStore();
                  store.forEachEntityParallel(UUIDComponent.getComponentType(), (index, archetypeChunk, commandBuffer) -> {
                     Ref ref = ((ArchetypeChunk)archetypeChunk).getReferenceTo(index);
                     UUIDComponent uuidComp = (UUIDComponent)((CommandBuffer)commandBuffer).getComponent(ref, UUIDComponent.getComponentType());
                     if (uuidComp != null && uuidComp.getUuid().equals(entityUuid)) {
                        Interactions interactions = (Interactions)((CommandBuffer)commandBuffer).getComponent(ref, Interactions.getComponentType());
                        boolean wasOurInteraction = false;
                        boolean shouldRemoveInteractable;
                        int len$x;
                        if (interactions != null) {
                           String interactionId = interactions.getInteractionId(InteractionType.Use);
                           if ("NPCDialog".equals(interactionId)) {
                              wasOurInteraction = true;
                              interactions.setInteractionId(InteractionType.Use, (String)null);
                              interactions.setInteractionHint((String)null);
                              shouldRemoveInteractable = false;
                              boolean hasOtherInteractionTypes = false;
                              InteractionType[] arr$ = InteractionType.values();
                              int len$ = arr$.length;

                              for(len$x = 0; len$x < len$; ++len$x) {
                                 InteractionType type = arr$[len$x];
                                 if (type != InteractionType.Use && interactions.getInteractionId(type) != null) {
                                    hasOtherInteractionTypes = true;
                                    break;
                                 }
                              }

                              if (!hasOtherInteractionTypes) {
                                 ((CommandBuffer)commandBuffer).removeComponent(ref, Interactions.getComponentType());
                                 interactions = null;
                              }
                           }
                        }

                        if (wasOurInteraction) {
                           Interactions remainingInteractions = (Interactions)((CommandBuffer)commandBuffer).getComponent(ref, Interactions.getComponentType());
                           shouldRemoveInteractable = false;
                           if (remainingInteractions == null) {
                              shouldRemoveInteractable = true;
                           } else {
                              String useInteractionId = remainingInteractions.getInteractionId(InteractionType.Use);
                              if (useInteractionId == null || useInteractionId.trim().isEmpty()) {
                                 boolean hasAnyInteraction = false;
                                 InteractionType[] arr$x = InteractionType.values();
                                 len$x = arr$x.length;

                                 for(int i$ = 0; i$ < len$x; ++i$) {
                                    InteractionType typex = arr$x[i$];
                                    if (remainingInteractions.getInteractionId(typex) != null) {
                                       hasAnyInteraction = true;
                                       break;
                                    }
                                 }

                                 if (!hasAnyInteraction) {
                                    shouldRemoveInteractable = true;
                                 }
                              }
                           }

                           if (shouldRemoveInteractable) {
                              if (((CommandBuffer)commandBuffer).getComponent(ref, Interactable.getComponentType()) != null) {
                                 ((CommandBuffer)commandBuffer).removeComponent(ref, Interactable.getComponentType());
                              }

                              if (((CommandBuffer)commandBuffer).getComponent(ref, Invulnerable.getComponentType()) != null) {
                                 ((CommandBuffer)commandBuffer).removeComponent(ref, Invulnerable.getComponentType());
                              }
                           }
                        }

                        HytaleLogger.Api var10000 = this.plugin.getLogger().at(Level.INFO);
                        String var10001 = String.valueOf(entityUuid);
                        var10000.log("Removed interactions from entity: " + var10001 + " in world: " + finalWorld.getName());
                     }
                  });
               }
            });
         }

      }
   }

   public Map getAllNPCs() {
      return new HashMap(this.npcs);
   }

   public void restoreInteractionsForAllNPCs() {
      Universe universe = Universe.get();
      if (universe == null) {
         this.plugin.getLogger().at(Level.WARNING).log("Cannot restore NPC interactions: Universe not available");
      } else {
         List worlds = new ArrayList();
         World defaultWorld = universe.getDefaultWorld();
         if (defaultWorld != null) {
            worlds.add(defaultWorld);
         }

         World namedDefault = universe.getWorld("default");
         if (namedDefault != null && !worlds.contains(namedDefault)) {
            worlds.add(namedDefault);
         }

         if (worlds.isEmpty()) {
            Map allWorlds = universe.getWorlds();
            if (allWorlds != null) {
               worlds.addAll(allWorlds.values());
            }
         }

         if (worlds.isEmpty()) {
            this.plugin.getLogger().at(Level.WARNING).log("Cannot restore NPC interactions: No worlds found");
         } else {
            int restoredCount = 0;
            int notFoundCount = 0;
            Iterator var7 = this.npcs.values().iterator();

            while(true) {
               NPC npc;
               do {
                  if (!var7.hasNext()) {
                     this.plugin.getLogger().at(Level.INFO).log("Restored interactions for " + restoredCount + " NPC entities" + (notFoundCount > 0 ? " (" + notFoundCount + " entities not found - may be in unloaded chunks)" : ""));
                     return;
                  }

                  npc = (NPC)var7.next();
               } while(npc.getEntityId() == null);

               boolean found = false;
               Iterator var10 = worlds.iterator();

               HytaleLogger.Api var10000;
               String var10001;
               while(var10.hasNext()) {
                  World world = (World)var10.next();
                  Ref entityRef = world.getEntityStore().getRefFromUUID(npc.getEntityId());
                  if (entityRef != null && entityRef.isValid()) {
                     this.addInteractionToEntity(entityRef, world);
                     ++restoredCount;
                     var10000 = this.plugin.getLogger().at(Level.INFO);
                     var10001 = npc.getName();
                     var10000.log("Restored interactions for NPC: " + var10001 + " (Entity: " + String.valueOf(npc.getEntityId()) + ") in world: " + world.getName());
                     found = true;
                     break;
                  }
               }

               if (!found) {
                  ++notFoundCount;
                  var10000 = this.plugin.getLogger().at(Level.WARNING);
                  var10001 = npc.getName();
                  var10000.log("Could not find entity for NPC: " + var10001 + " (Entity UUID: " + String.valueOf(npc.getEntityId()) + ") in any world - entity may be in an unloaded chunk or may have been removed");
               }
            }
         }
      }
   }
}
