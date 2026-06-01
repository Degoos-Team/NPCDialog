package com.hytale.npcdialog.model;

import java.util.ArrayList;
import java.util.List;

public class QuestReward {
   private List itemRewards = new ArrayList();
   private List customRewards = new ArrayList();
   private List consoleCommands = new ArrayList();

   public List getItemRewards() {
      return this.itemRewards;
   }

   public void setItemRewards(List itemRewards) {
      this.itemRewards = (List)(itemRewards != null ? itemRewards : new ArrayList());
   }

   public void addItemReward(ItemReward reward) {
      if (reward != null && reward.isValid()) {
         this.itemRewards.add(reward);
      }

   }

   public void removeItemReward(int index) {
      if (index >= 0 && index < this.itemRewards.size()) {
         this.itemRewards.remove(index);
      }

   }

   public List getCustomRewards() {
      return this.customRewards;
   }

   public void setCustomRewards(List customRewards) {
      this.customRewards = (List)(customRewards != null ? customRewards : new ArrayList());
   }

   public void addCustomReward(CustomReward reward) {
      if (reward != null && reward.isValid()) {
         this.customRewards.add(reward);
      }

   }

   public void removeCustomReward(int index) {
      if (index >= 0 && index < this.customRewards.size()) {
         this.customRewards.remove(index);
      }

   }

   public boolean hasItemRewards() {
      return this.itemRewards != null && !this.itemRewards.isEmpty() && this.itemRewards.stream().anyMatch(ir -> ((ItemReward)ir).isValid());
   }

   public boolean hasCustomRewards() {
      return this.customRewards != null && !this.customRewards.isEmpty() && this.customRewards.stream().anyMatch(cr -> ((CustomReward)cr).isValid());
   }

   public List getConsoleCommands() {
      return this.consoleCommands;
   }

   public void setConsoleCommands(List consoleCommands) {
      this.consoleCommands = (List)(consoleCommands != null ? consoleCommands : new ArrayList());
   }

   public void addConsoleCommand(String command) {
      if (command != null && !command.trim().isEmpty() && !this.consoleCommands.contains(command)) {
         this.consoleCommands.add(command.trim());
      }

   }

   public void removeConsoleCommand(int index) {
      if (index >= 0 && index < this.consoleCommands.size()) {
         this.consoleCommands.remove(index);
      }

   }

   public boolean hasConsoleCommands() {
      return this.consoleCommands != null && !this.consoleCommands.isEmpty();
   }

   public boolean hasAnyRewards() {
      return this.hasItemRewards() || this.hasCustomRewards() || this.hasConsoleCommands();
   }

   public static class ItemReward {
      private String itemId;
      private int quantity;

      public ItemReward() {
      }

      public ItemReward(String itemId, int quantity) {
         this.itemId = itemId;
         this.quantity = quantity;
      }

      public String getItemId() {
         return this.itemId;
      }

      public void setItemId(String itemId) {
         this.itemId = itemId;
      }

      public int getQuantity() {
         return this.quantity;
      }

      public void setQuantity(int quantity) {
         this.quantity = quantity;
      }

      public boolean isValid() {
         return this.itemId != null && !this.itemId.trim().isEmpty() && this.quantity > 0;
      }
   }

   public static class CustomReward {
      private String rewardId;
      private double amount;

      public CustomReward() {
      }

      public CustomReward(String rewardId, double amount) {
         this.rewardId = rewardId;
         this.amount = amount;
      }

      public String getRewardId() {
         return this.rewardId;
      }

      public void setRewardId(String rewardId) {
         this.rewardId = rewardId;
      }

      public double getAmount() {
         return this.amount;
      }

      public void setAmount(double amount) {
         this.amount = amount;
      }

      public boolean isValid() {
         return this.rewardId != null && !this.rewardId.trim().isEmpty() && this.amount > 0.0;
      }
   }
}
