package com.hytale.npcdialog.model;

import java.util.UUID;

public class DialogAnswer {
   private UUID answerId;
   private String text;
   private UUID nextPageId;
   private String command;

   public DialogAnswer() {
   }

   public DialogAnswer(UUID answerId, String text, UUID nextPageId) {
      this.answerId = answerId;
      this.text = text;
      this.nextPageId = nextPageId;
   }

   public UUID getAnswerId() {
      return this.answerId;
   }

   public void setAnswerId(UUID answerId) {
      this.answerId = answerId;
   }

   public String getText() {
      return this.text;
   }

   public void setText(String text) {
      this.text = text;
   }

   public UUID getNextPageId() {
      return this.nextPageId;
   }

   public void setNextPageId(UUID nextPageId) {
      this.nextPageId = nextPageId;
   }

   public String getCommand() {
      return this.command;
   }

   public void setCommand(String command) {
      this.command = command;
   }
}
