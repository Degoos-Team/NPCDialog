package com.hytale.npcdialog.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hytale.npcdialog.NPCDialogPlugin;
import com.hytale.npcdialog.ui.NPCAdminPage;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import javax.annotation.Nonnull;

public class NPCDialogCommand extends AbstractCommand {
   private final NPCDialogPlugin plugin;

   public NPCDialogCommand(NPCDialogPlugin plugin) {
      super("npcdialog", "Open NPC Dialog admin GUI");
      this.plugin = plugin;
      this.setAllowsExtraArguments(true);
      this.requirePermission("npcdialog.admin");
   }

   @Nonnull
   protected CompletableFuture execute(@Nonnull CommandContext context) {
      if (!context.isPlayer()) {
         context.sendMessage(Message.translation("server.commands.error.onlyPlayers"));
         return CompletableFuture.completedFuture((Object)null);
      }
      try {
            UUID playerUUID = context.sender().getUuid();
            String inputString = context.getInputString();
            String[] args = inputString != null ? inputString.trim().split("\\s+") : new String[0];
            boolean isQuestCommand = args.length > 1 && (args[1].equalsIgnoreCase("quest") || args[1].equalsIgnoreCase("npcquest"));
            Universe universe = Universe.get();
            if (universe == null) {
               context.sender().sendMessage(Message.raw("Universe not available. Please try again."));
               return CompletableFuture.completedFuture((Object)null);
            } else {
               Map worldsMap = universe.getWorlds();
               if (worldsMap != null && !worldsMap.isEmpty()) {
                  Iterator var11 = worldsMap.values().iterator();

                  while(var11.hasNext()) {
                     World world = (World)var11.next();
                     World tryWorld = world;

                     try {
                        Ref entityRef = tryWorld.getEntityRef(playerUUID);
                        if (entityRef != null && entityRef.isValid()) {
                           tryWorld.execute(() -> {
                              try {
                                 Ref ref = tryWorld.getEntityRef(playerUUID);
                                 if (ref == null || !ref.isValid()) {
                                    return;
                                 }

                                 Store store = ref.getStore();
                                 if (store == null) {
                                    return;
                                 }

                                 PlayerRef playerRef = (PlayerRef)store.getComponent(ref, PlayerRef.getComponentType());
                                 if (playerRef == null) {
                                    return;
                                 }

                                 if (isQuestCommand) {
                                    context.sender().sendMessage(Message.raw("Use the command /npcquest instead of /npcdialog quest."));
                                    return;
                                 }

                                 Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
                                 if (playerEntity == null) {
                                    return;
                                 }

                                 NPCAdminPage adminPage = new NPCAdminPage(playerRef, this.plugin);
                                 playerEntity.getPageManager().openCustomPage(ref, store, adminPage);
                              } catch (Exception var10) {
                                 Exception e = var10;
                                 ((HytaleLogger.Api)this.plugin.getLogger().at(Level.SEVERE).withCause(e)).log("Failed to open NPC Dialog admin GUI on world " + tryWorld.getName());
                              }

                           });
                           break;
                        }
                     } catch (Exception var17) {
                        Exception e = var17;
                        ((HytaleLogger.Api)this.plugin.getLogger().at(Level.FINE).withCause(e)).log("Error checking world " + tryWorld.getName() + " for player");
                     }
                  }

                  return CompletableFuture.completedFuture((Object)null);
               } else {
                  context.sender().sendMessage(Message.raw("No worlds available. Please try again."));
                  return CompletableFuture.completedFuture((Object)null);
               }
            }
         } catch (Exception var18) {
            Exception e = var18;
            context.sender().sendMessage(Message.raw("Failed to open NPC Dialog admin: " + e.getMessage()));
            ((HytaleLogger.Api)this.plugin.getLogger().at(Level.SEVERE).withCause(e)).log("Failed to execute NPCDialog command");
            return CompletableFuture.completedFuture((Object)null);
         }
   }
}
