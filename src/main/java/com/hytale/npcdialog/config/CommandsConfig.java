package com.hytale.npcdialog.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class CommandsConfig {
   private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().create();
   private Map playerPermissionCommands = new HashMap() {
      {
         this.put("warps", "warp.list");
         this.put("spawn", "spawn.use");
      }
   };

   public static CommandsConfig load(File configFile) throws IOException {
      if (!configFile.exists()) {
         CommandsConfig config = new CommandsConfig();
         config.save(configFile);
         return config;
      } else {
         FileReader reader = new FileReader(configFile);

         CommandsConfig var10;
         try {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            CommandsConfig config = new CommandsConfig();
            if (json.has("playerPermissionCommands") && json.get("playerPermissionCommands").isJsonObject()) {
               JsonObject permissionsObj = json.getAsJsonObject("playerPermissionCommands");
               config.playerPermissionCommands = new HashMap();
               Iterator var5 = permissionsObj.entrySet().iterator();

               while(var5.hasNext()) {
                  Map.Entry entry = (Map.Entry)var5.next();
                  if (((JsonElement)entry.getValue()).isJsonPrimitive() && ((JsonElement)entry.getValue()).getAsJsonPrimitive().isString()) {
                     config.playerPermissionCommands.put((String)entry.getKey(), ((JsonElement)entry.getValue()).getAsString());
                  }
               }
            }

            config.save(configFile);
            var10 = config;
         } catch (Throwable var8) {
            try {
               reader.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }

            throw var8;
         }

         reader.close();
         return var10;
      }
   }

   public void save(File configFile) throws IOException {
      File parentDir = configFile.getParentFile();
      if (parentDir != null && !parentDir.exists()) {
         parentDir.mkdirs();
      }

      FileWriter writer = new FileWriter(configFile);

      try {
         GSON.toJson(this, writer);
      } catch (Throwable var7) {
         try {
            writer.close();
         } catch (Throwable var6) {
            var7.addSuppressed(var6);
         }

         throw var7;
      }

      writer.close();
   }

   public Map getPlayerPermissionCommands() {
      return this.playerPermissionCommands;
   }

   public void setPlayerPermissionCommands(Map playerPermissionCommands) {
      this.playerPermissionCommands = playerPermissionCommands;
   }

   public String getPermissionForCommand(String command) {
      if (command != null && !command.trim().isEmpty()) {
         String commandLower = command.trim().toLowerCase();
         if (this.playerPermissionCommands.containsKey(commandLower)) {
            String permission = (String)this.playerPermissionCommands.get(commandLower);
            return permission.replace("{command}", commandLower);
         } else {
            Iterator var3 = this.playerPermissionCommands.entrySet().iterator();

            Map.Entry entry;
            do {
               if (!var3.hasNext()) {
                  return null;
               }

               entry = (Map.Entry)var3.next();
            } while(!commandLower.startsWith((String)entry.getKey() + " "));

            String permission = (String)entry.getValue();
            return permission.replace("{command}", (CharSequence)entry.getKey());
         }
      } else {
         return null;
      }
   }

   public boolean requiresPlayerPermission(String command) {
      return this.getPermissionForCommand(command) != null;
   }
}
