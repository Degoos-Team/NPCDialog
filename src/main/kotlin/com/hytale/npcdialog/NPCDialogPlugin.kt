package com.hytale.npcdialog

import com.hypixel.hytale.assetstore.AssetExtraInfo
import com.hypixel.hytale.logger.HytaleLogger
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.OpenCustomUIInteraction
import com.hypixel.hytale.server.core.plugin.JavaPlugin
import com.hypixel.hytale.server.core.plugin.JavaPluginInit
import com.hypixel.hytale.server.core.universe.Universe
import com.hytale.npcdialog.api.QuestHandler
import com.hytale.npcdialog.api.RequirementChecker
import com.hytale.npcdialog.api.RewardProvider
import com.hytale.npcdialog.commands.NPCDialogCommand
import com.hytale.npcdialog.config.CommandsConfig
import com.hytale.npcdialog.config.ConsoleCommandsConfig
import com.hytale.npcdialog.config.NPCDialogConfig
import com.hytale.npcdialog.interaction.NPCDialogInteractionSupplier
import com.hytale.npcdialog.manager.NPCManager
import com.hytale.npcdialog.systems.NPCEntityProtectionSystem
import com.hytale.npcdialog.systems.NPCInteractionRestoreSystem
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.lang.reflect.Field
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardCopyOption
import java.util.HashSet
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import java.util.logging.Level

class NPCDialogPlugin(init: JavaPluginInit) : JavaPlugin(init) {

    companion object {
        @JvmStatic
        private var _instance: NPCDialogPlugin? = null

        @JvmStatic
        fun getInstance(): NPCDialogPlugin? = _instance
    }

    private var config: NPCDialogConfig? = null
    private var commandsConfig: CommandsConfig? = null
    private var consoleCommandsConfig: ConsoleCommandsConfig? = null
    private var npcManager: NPCManager? = null
    private lateinit var scheduledExecutor: ScheduledExecutorService
    private var questHandler: QuestHandler? = null
    private val requirementCheckers: MutableMap<String, RequirementChecker> = ConcurrentHashMap()
    private val rewardProviders: MutableMap<String, RewardProvider> = ConcurrentHashMap()

    init {
        _instance = this
    }

    override fun setup() {
        super.setup()

        try {
            scheduledExecutor = Executors.newSingleThreadScheduledExecutor { r ->
                Thread(r, "NPCDialog-AnimScheduler").also { it.isDaemon = true }
            }
            loadConfig()
            npcManager = NPCManager(this)
            requireNotNull(npcManager) { "npcManager not initialized" }.loadNPCs()
            @Suppress("UNCHECKED_CAST")
            getEntityStoreRegistry().registerSystem(NPCInteractionRestoreSystem(this) as com.hypixel.hytale.component.system.ISystem<com.hypixel.hytale.server.core.universe.world.storage.EntityStore>)
            @Suppress("UNCHECKED_CAST")
            getEntityStoreRegistry().registerSystem(NPCEntityProtectionSystem(this) as com.hypixel.hytale.component.system.ISystem<com.hypixel.hytale.server.core.universe.world.storage.EntityStore>)
            val universe = Universe.get()
            if (universe != null) {
                val universeReady: CompletableFuture<Void>? = universe.getUniverseReady()
                if (universeReady != null) {
                    universeReady.thenRun {
                        try {
                            Thread.sleep(3000L)
                        } catch (var2: InterruptedException) {
                            Thread.currentThread().interrupt()
                        }
                        requireNotNull(npcManager) { "npcManager not initialized" }.restoreInteractionsForAllNPCs()
                    }.exceptionally { throwable ->
                        (getLogger().at(Level.WARNING).withCause(throwable) as HytaleLogger.Api)
                            .log("Failed to wait for universe ready, attempting restore anyway")
                        requireNotNull(npcManager) { "npcManager not initialized" }.restoreInteractionsForAllNPCs()
                        null
                    }
                } else {
                    getLogger().at(Level.INFO).log("Universe not ready yet, will attempt to restore interactions later")
                    scheduleRestoreWhenReady(requireNotNull(npcManager))
                }
            } else {
                getLogger().at(Level.WARNING).log("Universe not available during setup, will attempt to restore interactions later")
                scheduleRestoreWhenReady(requireNotNull(npcManager))
            }

            getCommandRegistry().registerCommand(NPCDialogCommand(this))
            val supplier = NPCDialogInteractionSupplier(this)
            OpenCustomUIInteraction.registerCustomPageSupplier(this, NPCDialogInteractionSupplier::class.java, "NPCDialog_OpenUI", supplier)
            registerNPCDialogInteraction(supplier)
            getLogger().at(Level.INFO).log("NPC Dialog plugin initialized successfully!")
        } catch (e: Exception) {
            (getLogger().at(Level.SEVERE).withCause(e) as HytaleLogger.Api).log("Failed to initialize NPC Dialog plugin!")
            e.printStackTrace()
        }
    }

    override fun shutdown() {
        super.shutdown()
        scheduledExecutor.shutdown()
        npcManager?.let { manager ->
            try {
                manager.saveNPCs()
            } catch (e: Exception) {
                (getLogger().at(Level.WARNING).withCause(e) as HytaleLogger.Api).log("Failed to save NPCs on shutdown")
            }
        }
        getLogger().at(Level.INFO).log("NPC Dialog plugin disabled!")
        _instance = null
    }

    private fun scheduleRestoreWhenReady(npcManager: NPCManager) {
        val futureRef = AtomicReference<ScheduledFuture<*>?>()
        val future = scheduledExecutor.scheduleWithFixedDelay(
            {
                try {
                    val universe = Universe.get() ?: return@scheduleWithFixedDelay
                    val universeReady: CompletableFuture<Void> = universe.getUniverseReady()
                        ?: return@scheduleWithFixedDelay
                    universeReady.thenRun {
                        npcManager.restoreInteractionsForAllNPCs()
                    }.exceptionally { throwable ->
                        (getLogger().at(Level.WARNING).withCause(throwable) as HytaleLogger.Api)
                            .log("Failed to wait for universe ready, attempting restore anyway")
                        npcManager.restoreInteractionsForAllNPCs()
                        null
                    }
                    futureRef.get()?.cancel(false)
                } catch (e: Exception) {
                    (getLogger().at(Level.WARNING).withCause(e) as HytaleLogger.Api)
                        .log("Error while polling for universe ready — will retry")
                }
            },
            1L, 1L, TimeUnit.SECONDS
        )
        futureRef.set(future)
    }

    @Throws(IOException::class)
    private fun loadConfig() {
        migrateDataFromOldFolder()
        val configPath = getDataDirectory().resolve("config.json")
        val configFile: File = configPath.toFile()
        if (!Files.exists(configPath, *arrayOfNulls<LinkOption>(0))) {
            configFile.parentFile.mkdirs()
            val defaultConfig: InputStream? = javaClass.classLoader.getResourceAsStream("config.json")
            try {
                if (defaultConfig != null) {
                    Files.copy(defaultConfig, configPath, StandardCopyOption.REPLACE_EXISTING)
                }
            } catch (var16: Throwable) {
                if (defaultConfig != null) {
                    try {
                        defaultConfig.close()
                    } catch (var9: Throwable) {
                        var16.addSuppressed(var9)
                    }
                }
                throw var16
            }
            defaultConfig?.close()
        }

        config = NPCDialogConfig.load(configFile)

        val playerPermissionCommandsPath = getDataDirectory().resolve("playerPermissionCommands.json")
        val playerPermissionCommandsFile: File = playerPermissionCommandsPath.toFile()
        if (!Files.exists(playerPermissionCommandsPath.parent, *arrayOfNulls<LinkOption>(0))) {
            Files.createDirectories(playerPermissionCommandsPath.parent)
        }

        if (!playerPermissionCommandsFile.exists()) {
            getLogger().at(Level.INFO).log("Player permission commands config file does not exist, creating: " + playerPermissionCommandsFile.absolutePath)
            commandsConfig = CommandsConfig()
            try {
                requireNotNull(commandsConfig).save(playerPermissionCommandsFile)
                getLogger().at(Level.INFO).log("Created player permission commands config file: " + playerPermissionCommandsFile.absolutePath)
            } catch (e: Exception) {
                (getLogger().at(Level.SEVERE).withCause(e) as HytaleLogger.Api).log("Failed to create player permission commands config file")
            }
        } else {
            try {
                commandsConfig = CommandsConfig.load(playerPermissionCommandsFile)
                getLogger().at(Level.INFO).log("Loaded player permission commands config from: " + playerPermissionCommandsFile.absolutePath)
            } catch (e: Exception) {
                (getLogger().at(Level.WARNING).withCause(e) as HytaleLogger.Api).log("Failed to load player permission commands config, using defaults")
                commandsConfig = CommandsConfig()
                try {
                    requireNotNull(commandsConfig).save(playerPermissionCommandsFile)
                    getLogger().at(Level.INFO).log("Recreated player permission commands config with defaults at: " + playerPermissionCommandsFile.absolutePath)
                } catch (saveException: Exception) {
                    (getLogger().at(Level.SEVERE).withCause(saveException) as HytaleLogger.Api).log("Failed to save default player permission commands config")
                }
            }
        }

        if (commandsConfig == null) {
            getLogger().at(Level.WARNING).log("Player permission commands config is null, creating default instance")
            commandsConfig = CommandsConfig()
        }

        val consoleCommandsPath = getDataDirectory().resolve("consoleCommands.json")
        val consoleCommandsFile: File = consoleCommandsPath.toFile()
        if (!Files.exists(consoleCommandsPath.parent, *arrayOfNulls<LinkOption>(0))) {
            Files.createDirectories(consoleCommandsPath.parent)
        }

        if (!consoleCommandsFile.exists()) {
            getLogger().at(Level.INFO).log("Console commands config file does not exist, creating: " + consoleCommandsFile.absolutePath)
            consoleCommandsConfig = ConsoleCommandsConfig()
            try {
                requireNotNull(consoleCommandsConfig).save(consoleCommandsFile)
                getLogger().at(Level.INFO).log("Created console commands config file: " + consoleCommandsFile.absolutePath)
            } catch (e: Exception) {
                (getLogger().at(Level.SEVERE).withCause(e) as HytaleLogger.Api).log("Failed to create console commands config file")
            }
        } else {
            try {
                consoleCommandsConfig = ConsoleCommandsConfig.load(consoleCommandsFile)
                getLogger().at(Level.INFO).log("Loaded console commands config from: " + consoleCommandsFile.absolutePath)
            } catch (e: Exception) {
                (getLogger().at(Level.WARNING).withCause(e) as HytaleLogger.Api).log("Failed to load console commands config, using defaults")
                consoleCommandsConfig = ConsoleCommandsConfig()
                try {
                    requireNotNull(consoleCommandsConfig).save(consoleCommandsFile)
                    getLogger().at(Level.INFO).log("Recreated console commands config with defaults at: " + consoleCommandsFile.absolutePath)
                } catch (saveException: Exception) {
                    (getLogger().at(Level.SEVERE).withCause(saveException) as HytaleLogger.Api).log("Failed to save default console commands config")
                }
            }
        }

        if (consoleCommandsConfig == null) {
            getLogger().at(Level.WARNING).log("Console commands config is null, creating default instance")
            consoleCommandsConfig = ConsoleCommandsConfig()
        }
    }

    private fun migrateDataFromOldFolder() {
        try {
            val newDataDir = getDataDirectory()
            val oldDataDir = newDataDir.parent.resolve("_NPC Dialog")
            if (oldDataDir != null && Files.exists(oldDataDir, *arrayOfNulls<LinkOption>(0)) && Files.isDirectory(oldDataDir, *arrayOfNulls<LinkOption>(0))) {
                var newFolderHasData = false
                if (Files.exists(newDataDir, *arrayOfNulls<LinkOption>(0)) &&
                    (Files.exists(newDataDir.resolve("config.json"), *arrayOfNulls<LinkOption>(0)) ||
                     Files.exists(newDataDir.resolve("npcs"), *arrayOfNulls<LinkOption>(0)))) {
                    newFolderHasData = true
                }

                if (!newFolderHasData) {
                    getLogger().at(Level.INFO).log("Migrating data from old folder: $oldDataDir to new folder: $newDataDir")
                    if (!Files.exists(newDataDir, *arrayOfNulls<LinkOption>(0))) {
                        Files.createDirectories(newDataDir)
                    }

                    Files.walk(oldDataDir).forEach { source ->
                        try {
                            val target = newDataDir.resolve(oldDataDir.relativize(source))
                            if (Files.isDirectory(source, *arrayOfNulls<LinkOption>(0))) {
                                if (!Files.exists(target, *arrayOfNulls<LinkOption>(0))) {
                                    Files.createDirectories(target)
                                }
                            } else if (!Files.exists(target, *arrayOfNulls<LinkOption>(0))) {
                                Files.copy(source, target, StandardCopyOption.COPY_ATTRIBUTES)
                                getLogger().at(Level.INFO).log("Migrated file: ${oldDataDir.relativize(source)}")
                            }
                        } catch (e: IOException) {
                            (getLogger().at(Level.WARNING).withCause(e) as HytaleLogger.Api).log("Failed to migrate file: $source")
                        }
                    }
                    getLogger().at(Level.INFO).log("Data migration completed successfully!")
                } else {
                    getLogger().at(Level.INFO).log("New folder already has data, skipping migration from old folder: $oldDataDir")
                }
            }
        } catch (e: Exception) {
            (getLogger().at(Level.WARNING).withCause(e) as HytaleLogger.Api).log("Failed to migrate data from old folder")
        }
    }

    fun getConfig(): NPCDialogConfig? = config

    fun getCommandsConfig(): CommandsConfig? = commandsConfig

    fun getConsoleCommandsConfig(): ConsoleCommandsConfig? = consoleCommandsConfig

    fun getNPCManager(): NPCManager? = npcManager

    fun getScheduledExecutor(): ScheduledExecutorService = scheduledExecutor

    fun registerQuestHandler(handler: QuestHandler?) {
        if (handler != null) {
            questHandler = handler
            getLogger().at(Level.INFO).log("Quest handler registered by addon plugin")
            val universe = Universe.get()
            val universeReady: CompletableFuture<Void>? = universe?.getUniverseReady()
            if (universe != null && universeReady != null) {
                universeReady.thenRun {
                    requireNotNull(npcManager).restoreInteractionsForAllNPCs()
                }.exceptionally { throwable ->
                    (getLogger().at(Level.WARNING).withCause(throwable) as HytaleLogger.Api)
                        .log("Failed to wait for universe ready, attempting restore anyway")
                    requireNotNull(npcManager).restoreInteractionsForAllNPCs()
                    null
                }
            } else {
                scheduleRestoreWhenReady(requireNotNull(npcManager))
            }
        }
    }

    fun unregisterQuestHandler() {
        if (questHandler != null) {
            questHandler = null
            getLogger().at(Level.INFO).log("Quest handler unregistered")
        }
    }

    fun getQuestHandler(): QuestHandler? = questHandler

    fun isQuestSystemAvailable(): Boolean = questHandler?.isQuestSystemAvailable() == true

    fun getInteractionTracker(): Any? = questHandler?.getInteractionTracker()

    fun registerRequirementChecker(requirementId: String?, checker: RequirementChecker?) {
        if (requirementId != null && requirementId.trim().isNotEmpty() && checker != null) {
            requirementCheckers[requirementId] = checker
            getLogger().at(Level.INFO).log("Registered custom requirement checker: $requirementId")
        }
    }

    fun unregisterRequirementChecker(requirementId: String?) {
        val removed = requirementCheckers.remove(requirementId)
        if (removed != null) {
            getLogger().at(Level.INFO).log("Unregistered custom requirement checker: $requirementId")
        }
    }

    fun getRequirementChecker(requirementId: String?): RequirementChecker? = requirementCheckers[requirementId]

    fun getRegisteredRequirementIds(): Set<String> = HashSet(requirementCheckers.keys)

    fun registerRewardProvider(rewardId: String?, provider: RewardProvider?) {
        if (rewardId != null && rewardId.trim().isNotEmpty() && provider != null) {
            rewardProviders[rewardId] = provider
            getLogger().at(Level.INFO).log("Registered custom reward provider: $rewardId")
        }
    }

    fun unregisterRewardProvider(rewardId: String?) {
        val removed = rewardProviders.remove(rewardId)
        if (removed != null) {
            getLogger().at(Level.INFO).log("Unregistered custom reward provider: $rewardId")
        }
    }

    fun getRewardProvider(rewardId: String?): RewardProvider? = rewardProviders[rewardId]

    fun getRegisteredRewardIds(): Set<String> = HashSet(rewardProviders.keys)

    private fun registerNPCDialogInteraction(supplier: NPCDialogInteractionSupplier) {
        try {
            val interaction = OpenCustomUIInteraction()

            try {
                val idField: Field = Interaction::class.java.getDeclaredField("id")
                idField.isAccessible = true
                idField.set(interaction, "NPCDialog_OpenUI")
                val dataField: Field = Interaction::class.java.getDeclaredField("data")
                dataField.isAccessible = true
                dataField.set(interaction, AssetExtraInfo.Data(Interaction::class.java, "NPCDialog_OpenUI", null as String?))
                val supplierField: Field = OpenCustomUIInteraction::class.java.getDeclaredField("customPageSupplier")
                supplierField.isAccessible = true
                supplierField.set(interaction, supplier)
            } catch (var4: Exception) {
                (getLogger().at(Level.WARNING).withCause(var4) as HytaleLogger.Api).log("Failed to set interaction ID via reflection")
            }

            Interaction.getAssetStore().loadAssets("NPCDialog", listOf(interaction))
            getLogger().at(Level.INFO).log("Registered NPC Dialog Interaction: NPCDialog_OpenUI")
            val rootInteraction = RootInteraction("NPCDialog", *arrayOf("NPCDialog_OpenUI"))
            RootInteraction.getAssetStore().loadAssets("NPCDialog", listOf(rootInteraction))
            getLogger().at(Level.INFO).log("Registered NPC Dialog RootInteraction")
        } catch (e: Exception) {
            (getLogger().at(Level.WARNING).withCause(e) as HytaleLogger.Api).log("Failed to register NPC Dialog RootInteraction - interactions may not work")
            e.printStackTrace()
        }
    }
}
