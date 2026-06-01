package com.hytale.npcdialog.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class NPCDialogConfig {
   private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().create();
   private boolean enableEntityInteraction = true;
   private int maxDialogPages = 20;
   private int maxAnswersPerPage = 6;
   private int maxDialogTextLength = 500;

   public static NPCDialogConfig load(File configFile) throws IOException {
      if (!configFile.exists()) {
         NPCDialogConfig config = new NPCDialogConfig();
         config.save(configFile);
         return config;
      } else {
         FileReader reader = new FileReader(configFile);

         NPCDialogConfig var4;
         try {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            NPCDialogConfig config = new NPCDialogConfig();
            if (json.has("enableEntityInteraction")) {
               config.enableEntityInteraction = json.get("enableEntityInteraction").getAsBoolean();
            }

            if (json.has("maxDialogPages")) {
               config.maxDialogPages = json.get("maxDialogPages").getAsInt();
            }

            if (json.has("maxAnswersPerPage")) {
               config.maxAnswersPerPage = json.get("maxAnswersPerPage").getAsInt();
            }

            if (json.has("maxDialogTextLength")) {
               config.maxDialogTextLength = json.get("maxDialogTextLength").getAsInt();
            }

            config.save(configFile);
            var4 = config;
         } catch (Throwable var6) {
            try {
               reader.close();
            } catch (Throwable var5) {
               var6.addSuppressed(var5);
            }

            throw var6;
         }

         reader.close();
         return var4;
      }
   }

   public void save(File configFile) throws IOException {
      FileWriter writer = new FileWriter(configFile);

      try {
         GSON.toJson(this, writer);
      } catch (Throwable var6) {
         try {
            writer.close();
         } catch (Throwable var5) {
            var6.addSuppressed(var5);
         }

         throw var6;
      }

      writer.close();
   }

   public boolean isEnableEntityInteraction() {
      return this.enableEntityInteraction;
   }

   public void setEnableEntityInteraction(boolean enableEntityInteraction) {
      this.enableEntityInteraction = enableEntityInteraction;
   }

   public int getMaxDialogPages() {
      return this.maxDialogPages;
   }

   public void setMaxDialogPages(int maxDialogPages) {
      this.maxDialogPages = maxDialogPages;
   }

   public int getMaxAnswersPerPage() {
      return this.maxAnswersPerPage;
   }

   public void setMaxAnswersPerPage(int maxAnswersPerPage) {
      this.maxAnswersPerPage = maxAnswersPerPage;
   }

   public int getMaxDialogTextLength() {
      return this.maxDialogTextLength;
   }

   public void setMaxDialogTextLength(int maxDialogTextLength) {
      this.maxDialogTextLength = maxDialogTextLength;
   }
}
