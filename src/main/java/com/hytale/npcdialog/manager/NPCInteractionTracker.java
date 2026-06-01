package com.hytale.npcdialog.manager;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hytale.npcdialog.NPCDialogPlugin;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class NPCInteractionTracker {
   private final NPCDialogPlugin plugin;
   private final File dataFile;
   private final Gson gson;
   private final ConcurrentHashMap playerInteractions;

   public NPCInteractionTracker(NPCDialogPlugin plugin) {
      this.plugin = plugin;
      this.gson = (new GsonBuilder()).setPrettyPrinting().create();
      Path pluginFolder = plugin.getDataDirectory();
      IOException e;
      if (pluginFolder != null && !Files.exists(pluginFolder, new LinkOption[0])) {
         try {
            Files.createDirectories(pluginFolder);
         } catch (IOException var5) {
            e = var5;
            ((HytaleLogger.Api)plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to create plugin data directory");
         }
      }

      this.dataFile = pluginFolder != null ? pluginFolder.resolve("interactionHistory.json").toFile() : new File("interactionHistory.json");
      this.playerInteractions = new ConcurrentHashMap();

      try {
         this.loadInteractionHistory();
      } catch (IOException var4) {
         e = var4;
         ((HytaleLogger.Api)plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to load NPC interaction history, starting with empty history");
      }

   }

   public void recordInteraction(UUID playerId, UUID npcId) {
      if (playerId != null && npcId != null) {
         ((Set)this.playerInteractions.computeIfAbsent(playerId, (k) -> {
            return new HashSet();
         })).add(npcId);
         this.saveInteractionHistoryAsync();
      }
   }

   public boolean hasTalkedToNPC(UUID playerId, UUID npcId) {
      if (playerId != null && npcId != null) {
         Set interactions = (Set)this.playerInteractions.get(playerId);
         return interactions != null && interactions.contains(npcId);
      } else {
         return false;
      }
   }

   public Set getPlayerInteractions(UUID playerId) {
      if (playerId == null) {
         return new HashSet();
      } else {
         Set interactions = (Set)this.playerInteractions.get(playerId);
         return interactions != null ? new HashSet(interactions) : new HashSet();
      }
   }

   public void clearPlayerInteractions(UUID playerId) {
      if (playerId != null) {
         this.playerInteractions.remove(playerId);
         this.saveInteractionHistoryAsync();
      }
   }

   public void clearAllInteractions() {
      this.playerInteractions.clear();
      this.saveInteractionHistoryAsync();
   }

   private void loadInteractionHistory() throws IOException {
      if (!this.dataFile.exists()) {
         this.saveInteractionHistory();
      } else if (this.dataFile.length() == 0L) {
         this.saveInteractionHistory();
      } else {
         try {
            FileReader reader = new FileReader(this.dataFile);

            label88: {
               try {
                  JsonElement parsed = JsonParser.parseReader(reader);
                  if (parsed != null && parsed.isJsonObject()) {
                     JsonObject root = parsed.getAsJsonObject();
                     if (!root.has("interactions") || !root.get("interactions").isJsonObject()) {
                        break label88;
                     }

                     JsonObject interactionsObj = root.getAsJsonObject("interactions");
                     Iterator var5 = interactionsObj.keySet().iterator();

                     while(true) {
                        if (!var5.hasNext()) {
                           break label88;
                        }

                        String playerIdStr = (String)var5.next();

                        try {
                           UUID playerId = UUID.fromString(playerIdStr);
                           JsonElement playerElement = interactionsObj.get(playerIdStr);
                           if (playerElement != null && playerElement.isJsonArray()) {
                              JsonArray npcIdsArray = playerElement.getAsJsonArray();
                              Set npcIds = new HashSet();
                              Iterator var11 = npcIdsArray.iterator();

                              while(var11.hasNext()) {
                                 JsonElement npcIdElement = (JsonElement)var11.next();

                                 try {
                                    if (npcIdElement != null && npcIdElement.isJsonPrimitive()) {
                                       UUID npcId = UUID.fromString(npcIdElement.getAsString());
                                       npcIds.add(npcId);
                                    }
                                 } catch (IllegalArgumentException var15) {
                                 }
                              }

                              if (!npcIds.isEmpty()) {
                                 this.playerInteractions.put(playerId, npcIds);
                              }
                           }
                        } catch (IllegalArgumentException var16) {
                        }
                     }
                  }

                  this.plugin.getLogger().at(Level.WARNING).log("Invalid interaction history file format, recreating file: " + this.dataFile.getAbsolutePath());
                  this.saveInteractionHistory();
               } catch (Throwable var17) {
                  try {
                     reader.close();
                  } catch (Throwable var14) {
                     var17.addSuppressed(var14);
                  }

                  throw var17;
               }

               reader.close();
               return;
            }

            reader.close();
         } catch (JsonSyntaxException var18) {
            JsonSyntaxException e = var18;
            ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to parse interaction history file, recreating file: " + this.dataFile.getAbsolutePath());
            this.saveInteractionHistory();
         }

      }
   }

   private void saveInteractionHistory() throws IOException {
      File parentDir = this.dataFile.getParentFile();
      if (parentDir != null && !parentDir.exists()) {
         parentDir.mkdirs();
      }

      JsonObject root = new JsonObject();
      JsonObject interactionsObj = new JsonObject();
      Iterator var4 = this.playerInteractions.keySet().iterator();

      while(true) {
         UUID playerId;
         Set npcIds;
         do {
            do {
               if (!var4.hasNext()) {
                  root.add("interactions", interactionsObj);
                  FileWriter writer = new FileWriter(this.dataFile);

                  try {
                     this.gson.toJson(root, writer);
                  } catch (Throwable var11) {
                     try {
                        writer.close();
                     } catch (Throwable var10) {
                        var11.addSuppressed(var10);
                     }

                     throw var11;
                  }

                  writer.close();
                  return;
               }

               playerId = (UUID)var4.next();
               npcIds = (Set)this.playerInteractions.get(playerId);
            } while(npcIds == null);
         } while(npcIds.isEmpty());

         JsonArray npcIdsArray = new JsonArray();
         Iterator var8 = npcIds.iterator();

         while(var8.hasNext()) {
            UUID npcId = (UUID)var8.next();
            npcIdsArray.add(npcId.toString());
         }

         interactionsObj.add(playerId.toString(), npcIdsArray);
      }
   }

   private void saveInteractionHistoryAsync() {
      CompletableFuture.runAsync(() -> {
         try {
            this.saveInteractionHistory();
         } catch (IOException var2) {
            IOException e = var2;
            ((HytaleLogger.Api)this.plugin.getLogger().at(Level.WARNING).withCause(e)).log("Failed to save NPC interaction history");
         }

      });
   }
}
