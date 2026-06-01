package com.hytale.npcdialog.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

public class ConsoleCommandsConfig {
   private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().create();
   private List consoleCommands = new ArrayList(Arrays.asList("give", "tp", "teleport", "kill", "gamemode", "weather", "time"));

   public static ConsoleCommandsConfig load(File configFile) throws IOException {
      if (!configFile.exists()) {
         ConsoleCommandsConfig config = new ConsoleCommandsConfig();
         config.save(configFile);
         return config;
      } else {
         FileReader reader = new FileReader(configFile);

         ConsoleCommandsConfig var10;
         try {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            ConsoleCommandsConfig config = new ConsoleCommandsConfig();
            if (json.has("consoleCommands") && json.get("consoleCommands").isJsonArray()) {
               JsonArray commandsArray = json.getAsJsonArray("consoleCommands");
               config.consoleCommands = new ArrayList();
               Iterator var5 = commandsArray.iterator();

               while(var5.hasNext()) {
                  JsonElement element = (JsonElement)var5.next();
                  if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                     config.consoleCommands.add(element.getAsString());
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

   public List getConsoleCommands() {
      return this.consoleCommands;
   }

   public void setConsoleCommands(List consoleCommands) {
      this.consoleCommands = consoleCommands;
   }

   public boolean shouldExecuteAsConsole(String command) {
      if (command != null && !command.trim().isEmpty()) {
         String commandLower = command.trim().toLowerCase();
         Iterator var3 = this.consoleCommands.iterator();

         while(var3.hasNext()) {
            String consoleCommand = (String)var3.next();
            if (consoleCommand != null && !consoleCommand.trim().isEmpty()) {
               if (commandLower.startsWith(consoleCommand.trim().toLowerCase() + " ")) {
                  return true;
               }

               if (commandLower.equals(consoleCommand.trim().toLowerCase())) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }
}
