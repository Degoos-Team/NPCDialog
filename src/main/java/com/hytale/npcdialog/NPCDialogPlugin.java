package com.hytale.npcdialog;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.OpenCustomUIInteraction;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hytale.npcdialog.api.QuestHandler;
import com.hytale.npcdialog.api.RequirementChecker;
import com.hytale.npcdialog.api.RewardProvider;
import com.hytale.npcdialog.commands.NPCDialogCommand;
import com.hytale.npcdialog.config.CommandsConfig;
import com.hytale.npcdialog.config.ConsoleCommandsConfig;
import com.hytale.npcdialog.config.NPCDialogConfig;
import com.hytale.npcdialog.interaction.NPCDialogInteractionSupplier;
import com.hytale.npcdialog.manager.NPCManager;
import com.hytale.npcdialog.systems.NPCEntityProtectionSystem;
import com.hytale.npcdialog.systems.NPCInteractionRestoreSystem;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class NPCDialogPlugin extends JavaPlugin {
   private static NPCDialogPlugin instance;
   private NPCDialogConfig config;
   private CommandsConfig commandsConfig;
   private ConsoleCommandsConfig consoleCommandsConfig;
   private NPCManager npcManager;
   private QuestHandler questHandler;
   private Map requirementCheckers = new ConcurrentHashMap();
   private Map rewardProviders = new ConcurrentHashMap();

   public NPCDialogPlugin(JavaPluginInit init) {
      super(init);
      instance = this;
   }

   protected void setup() {
      super.setup();

      try {
         this.loadConfig();
         this.npcManager = new NPCManager(this);
         this.npcManager.loadNPCs();
         this.getEntityStoreRegistry().registerSystem(new NPCInteractionRestoreSystem(this));
         this.getEntityStoreRegistry().registerSystem(new NPCEntityProtectionSystem(this));
         Universe universe = Universe.get();
         if (universe != null) {
            CompletableFuture<Void> universeReady = universe.getUniverseReady();
            if (universeReady != null) {
               universeReady.thenRun(() -> {
                  try {
                     Thread.sleep(3000L);
                  } catch (InterruptedException var2) {
                     Thread.currentThread().interrupt();
                  }

                  this.npcManager.restoreInteractionsForAllNPCs();
               }).exceptionally((throwable) -> {
                  ((HytaleLogger.Api)this.getLogger().at(Level.WARNING).withCause((Throwable)throwable)).log("Failed to wait for universe ready, attempting restore anyway");
                  this.npcManager.restoreInteractionsForAllNPCs();
                  return null;
               });
            } else {
               this.getLogger().at(Level.INFO).log("Universe not ready yet, will attempt to restore interactions later");
               this.scheduleRestoreLater(this.npcManager);
            }
         } else {
            this.getLogger().at(Level.WARNING).log("Universe not available during setup, will attempt to restore interactions later");
            this.scheduleRestoreLater(this.npcManager);
         }

         this.getCommandRegistry().registerCommand(new NPCDialogCommand(this));
         OpenCustomUIInteraction.registerCustomPageSupplier(this, NPCDialogInteractionSupplier.class, "NPCDialog", new NPCDialogInteractionSupplier(this));
         this.registerNPCDialogInteraction();
         this.getLogger().at(Level.INFO).log("NPC Dialog plugin initialized successfully!");
      } catch (Exception var3) {
         Exception e = var3;
         ((HytaleLogger.Api)this.getLogger().at(Level.SEVERE).withCause(e)).log("Failed to initialize NPC Dialog plugin!");
         e.printStackTrace();
      }

   }

   protected void shutdown() {
      super.shutdown();
      if (this.npcManager != null) {
         try {
            this.npcManager.saveNPCs();
         } catch (Exception var2) {
            Exception e = var2;
            ((HytaleLogger.Api)this.getLogger().at(Level.WARNING).withCause(e)).log("Failed to save NPCs on shutdown");
         }
      }

      this.getLogger().at(Level.INFO).log("NPC Dialog plugin disabled!");
      instance = null;
   }

   private void scheduleRestoreLater(NPCManager npcManager) {
      (new Thread(() -> {
         int attempts = 0;
         int maxAttempts = 30;

         while(attempts < maxAttempts) {
            try {
               Thread.sleep(1000L);
               ++attempts;
               Universe universe = Universe.get();
               if (universe != null) {
                  CompletableFuture<Void> universeReady = universe.getUniverseReady();
                  if (universeReady != null && universeReady.isDone()) {
                     Thread.sleep(2000L);
                     npcManager.restoreInteractionsForAllNPCs();
                     return;
                  }
               }
            } catch (InterruptedException var6) {
               Thread.currentThread().interrupt();
               this.getLogger().at(Level.WARNING).log("Interrupted while waiting for universe to be ready");
               break;
            } catch (Exception var7) {
               Exception e = var7;
               ((HytaleLogger.Api)this.getLogger().at(Level.WARNING).withCause(e)).log("Error while waiting for universe to be ready");
            }
         }

         this.getLogger().at(Level.INFO).log("Attempting to restore interactions after waiting period");
         npcManager.restoreInteractionsForAllNPCs();
      }, "NPCDialog-RestoreInteractions")).start();
   }

   private void loadConfig() throws IOException {
      this.migrateDataFromOldFolder();
      Path configPath = this.getDataDirectory().resolve("config.json");
      File configFile = configPath.toFile();
      if (!Files.exists(configPath, new LinkOption[0])) {
         configFile.getParentFile().mkdirs();
         InputStream defaultConfig = this.getClass().getClassLoader().getResourceAsStream("config.json");

         try {
            if (defaultConfig != null) {
               Files.copy(defaultConfig, configPath, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (Throwable var16) {
            if (defaultConfig != null) {
               try {
                  defaultConfig.close();
               } catch (Throwable var9) {
                  var16.addSuppressed(var9);
               }
            }

            throw var16;
         }

         if (defaultConfig != null) {
            defaultConfig.close();
         }
      }

      this.config = NPCDialogConfig.load(configFile);
      Path playerPermissionCommandsPath = this.getDataDirectory().resolve("playerPermissionCommands.json");
      File playerPermissionCommandsFile = playerPermissionCommandsPath.toFile();
      if (!Files.exists(playerPermissionCommandsPath.getParent(), new LinkOption[0])) {
         Files.createDirectories(playerPermissionCommandsPath.getParent());
      }

      Exception e;
      if (!playerPermissionCommandsFile.exists()) {
         this.getLogger().at(Level.INFO).log("Player permission commands config file does not exist, creating: " + playerPermissionCommandsFile.getAbsolutePath());
         this.commandsConfig = new CommandsConfig();

         try {
            this.commandsConfig.save(playerPermissionCommandsFile);
            this.getLogger().at(Level.INFO).log("Created player permission commands config file: " + playerPermissionCommandsFile.getAbsolutePath());
         } catch (Exception var15) {
            e = var15;
            ((HytaleLogger.Api)this.getLogger().at(Level.SEVERE).withCause(e)).log("Failed to create player permission commands config file");
         }
      } else {
         try {
            this.commandsConfig = CommandsConfig.load(playerPermissionCommandsFile);
            this.getLogger().at(Level.INFO).log("Loaded player permission commands config from: " + playerPermissionCommandsFile.getAbsolutePath());
         } catch (Exception var14) {
            e = var14;
            ((HytaleLogger.Api)this.getLogger().at(Level.WARNING).withCause(e)).log("Failed to load player permission commands config, using defaults");
            this.commandsConfig = new CommandsConfig();

            try {
               this.commandsConfig.save(playerPermissionCommandsFile);
               this.getLogger().at(Level.INFO).log("Recreated player permission commands config with defaults at: " + playerPermissionCommandsFile.getAbsolutePath());
            } catch (Exception var13) {
               Exception saveException = var13;
               ((HytaleLogger.Api)this.getLogger().at(Level.SEVERE).withCause(saveException)).log("Failed to save default player permission commands config");
            }
         }
      }

      if (this.commandsConfig == null) {
         this.getLogger().at(Level.WARNING).log("Player permission commands config is null, creating default instance");
         this.commandsConfig = new CommandsConfig();
      }

      Path consoleCommandsPath = this.getDataDirectory().resolve("consoleCommands.json");
      File consoleCommandsFile = consoleCommandsPath.toFile();
      if (!Files.exists(consoleCommandsPath.getParent(), new LinkOption[0])) {
         Files.createDirectories(consoleCommandsPath.getParent());
      }

      if (!consoleCommandsFile.exists()) {
         this.getLogger().at(Level.INFO).log("Console commands config file does not exist, creating: " + consoleCommandsFile.getAbsolutePath());
         this.consoleCommandsConfig = new ConsoleCommandsConfig();

         try {
            this.consoleCommandsConfig.save(consoleCommandsFile);
            this.getLogger().at(Level.INFO).log("Created console commands config file: " + consoleCommandsFile.getAbsolutePath());
         } catch (Exception var12) {
            e = var12;
            ((HytaleLogger.Api)this.getLogger().at(Level.SEVERE).withCause(e)).log("Failed to create console commands config file");
         }
      } else {
         try {
            this.consoleCommandsConfig = ConsoleCommandsConfig.load(consoleCommandsFile);
            this.getLogger().at(Level.INFO).log("Loaded console commands config from: " + consoleCommandsFile.getAbsolutePath());
         } catch (Exception var11) {
            e = var11;
            ((HytaleLogger.Api)this.getLogger().at(Level.WARNING).withCause(e)).log("Failed to load console commands config, using defaults");
            this.consoleCommandsConfig = new ConsoleCommandsConfig();

            try {
               this.consoleCommandsConfig.save(consoleCommandsFile);
               this.getLogger().at(Level.INFO).log("Recreated console commands config with defaults at: " + consoleCommandsFile.getAbsolutePath());
            } catch (Exception var10) {
               Exception saveException = var10;
               ((HytaleLogger.Api)this.getLogger().at(Level.SEVERE).withCause(saveException)).log("Failed to save default console commands config");
            }
         }
      }

      if (this.consoleCommandsConfig == null) {
         this.getLogger().at(Level.WARNING).log("Console commands config is null, creating default instance");
         this.consoleCommandsConfig = new ConsoleCommandsConfig();
      }

   }

   private void migrateDataFromOldFolder() {
      try {
         Path newDataDir = this.getDataDirectory();
         Path oldDataDir = newDataDir.getParent().resolve("_NPC Dialog");
         if (oldDataDir != null && Files.exists(oldDataDir, new LinkOption[0]) && Files.isDirectory(oldDataDir, new LinkOption[0])) {
            boolean newFolderHasData = false;
            if (Files.exists(newDataDir, new LinkOption[0]) && (Files.exists(newDataDir.resolve("config.json"), new LinkOption[0]) || Files.exists(newDataDir.resolve("npcs"), new LinkOption[0]))) {
               newFolderHasData = true;
            }

            if (!newFolderHasData) {
               HytaleLogger.Api var10000 = this.getLogger().at(Level.INFO);
               String var10001 = String.valueOf(oldDataDir);
               var10000.log("Migrating data from old folder: " + var10001 + " to new folder: " + String.valueOf(newDataDir));
               if (!Files.exists(newDataDir, new LinkOption[0])) {
                  Files.createDirectories(newDataDir);
               }

               Files.walk(oldDataDir).forEach((source) -> {
                  try {
                     Path target = newDataDir.resolve(oldDataDir.relativize(source));
                     if (Files.isDirectory(source, new LinkOption[0])) {
                        if (!Files.exists(target, new LinkOption[0])) {
                           Files.createDirectories(target);
                        }
                     } else if (!Files.exists(target, new LinkOption[0])) {
                        Files.copy(source, target, StandardCopyOption.COPY_ATTRIBUTES);
                        HytaleLogger.Api migLogger = this.getLogger().at(Level.INFO);
                        Path migRelPath = oldDataDir.relativize(source);
                        migLogger.log("Migrated file: " + String.valueOf(migRelPath));
                     }
                  } catch (IOException var5) {
                     IOException e = var5;
                     ((HytaleLogger.Api)this.getLogger().at(Level.WARNING).withCause(e)).log("Failed to migrate file: " + String.valueOf(source));
                  }

               });
               this.getLogger().at(Level.INFO).log("Data migration completed successfully!");
            } else {
               this.getLogger().at(Level.INFO).log("New folder already has data, skipping migration from old folder: " + String.valueOf(oldDataDir));
            }
         }
      } catch (Exception var4) {
         Exception e = var4;
         ((HytaleLogger.Api)this.getLogger().at(Level.WARNING).withCause(e)).log("Failed to migrate data from old folder");
      }

   }

   public NPCDialogConfig getConfig() {
      return this.config;
   }

   public CommandsConfig getCommandsConfig() {
      return this.commandsConfig;
   }

   public ConsoleCommandsConfig getConsoleCommandsConfig() {
      return this.consoleCommandsConfig;
   }

   public NPCManager getNPCManager() {
      return this.npcManager;
   }

   public void registerQuestHandler(QuestHandler handler) {
      if (handler != null) {
         this.questHandler = handler;
         this.getLogger().at(Level.INFO).log("Quest handler registered by addon plugin");
         this.scheduleRestoreLater(this.npcManager);
      }

   }

   public void unregisterQuestHandler() {
      if (this.questHandler != null) {
         this.questHandler = null;
         this.getLogger().at(Level.INFO).log("Quest handler unregistered");
      }

   }

   public QuestHandler getQuestHandler() {
      return this.questHandler;
   }

   public boolean isQuestSystemAvailable() {
      return this.questHandler != null && this.questHandler.isQuestSystemAvailable();
   }

   public Object getInteractionTracker() {
      return this.questHandler == null ? null : this.questHandler.getInteractionTracker();
   }

   public static NPCDialogPlugin getInstance() {
      return instance;
   }

   public void registerRequirementChecker(String requirementId, RequirementChecker checker) {
      if (requirementId != null && !requirementId.trim().isEmpty() && checker != null) {
         this.requirementCheckers.put(requirementId, checker);
         this.getLogger().at(Level.INFO).log("Registered custom requirement checker: " + requirementId);
      }

   }

   public void unregisterRequirementChecker(String requirementId) {
      RequirementChecker removed = (RequirementChecker)this.requirementCheckers.remove(requirementId);
      if (removed != null) {
         this.getLogger().at(Level.INFO).log("Unregistered custom requirement checker: " + requirementId);
      }

   }

   public RequirementChecker getRequirementChecker(String requirementId) {
      return (RequirementChecker)this.requirementCheckers.get(requirementId);
   }

   public Set getRegisteredRequirementIds() {
      return new HashSet(this.requirementCheckers.keySet());
   }

   public void registerRewardProvider(String rewardId, RewardProvider provider) {
      if (rewardId != null && !rewardId.trim().isEmpty() && provider != null) {
         this.rewardProviders.put(rewardId, provider);
         this.getLogger().at(Level.INFO).log("Registered custom reward provider: " + rewardId);
      }

   }

   public void unregisterRewardProvider(String rewardId) {
      RewardProvider removed = (RewardProvider)this.rewardProviders.remove(rewardId);
      if (removed != null) {
         this.getLogger().at(Level.INFO).log("Unregistered custom reward provider: " + rewardId);
      }

   }

   public RewardProvider getRewardProvider(String rewardId) {
      return (RewardProvider)this.rewardProviders.get(rewardId);
   }

   public Set getRegisteredRewardIds() {
      return new HashSet(this.rewardProviders.keySet());
   }

   private void registerNPCDialogInteraction() {
      try {
         OpenCustomUIInteraction interaction = new OpenCustomUIInteraction();

         try {
            Field idField = Interaction.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(interaction, "NPCDialog_OpenUI");
            Field dataField = Interaction.class.getDeclaredField("data");
            dataField.setAccessible(true);
            dataField.set(interaction, new AssetExtraInfo.Data(Interaction.class, "NPCDialog_OpenUI", (String)null));
         } catch (Exception var4) {
            ((HytaleLogger.Api)this.getLogger().at(Level.WARNING).withCause(var4)).log("Failed to set interaction ID via reflection");
         }

         Interaction.getAssetStore().loadAssets("NPCDialog", Collections.singletonList(interaction));
         this.getLogger().at(Level.INFO).log("Registered NPC Dialog Interaction: NPCDialog_OpenUI");
         RootInteraction rootInteraction = new RootInteraction("NPCDialog", new String[]{"NPCDialog_OpenUI"});
         rootInteraction.build();
         RootInteraction.getAssetStore().loadAssets("NPCDialog", Collections.singletonList(rootInteraction));
         this.getLogger().at(Level.INFO).log("Registered NPC Dialog RootInteraction");
      } catch (Exception var6) {
         Exception e = var6;
         ((HytaleLogger.Api)this.getLogger().at(Level.WARNING).withCause(e)).log("Failed to register NPC Dialog RootInteraction - interactions may not work");
         e.printStackTrace();
      }

   }
}
