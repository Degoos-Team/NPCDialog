package com.hytale.npcdialog.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public class QuestRequirement {
   private List itemRequirements;
   private List customRequirements;
   private List requiredNPCPrerequisiteIds;

   public QuestRequirement() {
      this.itemRequirements = new ArrayList();
      this.customRequirements = new ArrayList();
      this.requiredNPCPrerequisiteIds = new ArrayList();
   }

   public QuestRequirement(String requiredItemId, int requiredItemQuantity) {
      this();
      if (requiredItemId != null && !requiredItemId.trim().isEmpty() && requiredItemQuantity > 0) {
         this.itemRequirements.add(new ItemRequirement(requiredItemId, requiredItemQuantity, true));
      }

   }

   public List getItemRequirements() {
      return this.itemRequirements;
   }

   public void setItemRequirements(List itemRequirements) {
      this.itemRequirements = (List)(itemRequirements != null ? itemRequirements : new ArrayList());
   }

   public void addItemRequirement(ItemRequirement requirement) {
      if (requirement != null && requirement.isValid()) {
         this.itemRequirements.add(requirement);
      }

   }

   public void removeItemRequirement(int index) {
      if (index >= 0 && index < this.itemRequirements.size()) {
         this.itemRequirements.remove(index);
      }

   }

   /** @deprecated */
   @Deprecated
   public String getRequiredItemId() {
      return !this.itemRequirements.isEmpty() ? ((ItemRequirement)this.itemRequirements.get(0)).getItemId() : null;
   }

   /** @deprecated */
   @Deprecated
   public void setRequiredItemId(String requiredItemId) {
      if (this.itemRequirements.isEmpty() && requiredItemId != null && !requiredItemId.trim().isEmpty()) {
         this.itemRequirements.add(new ItemRequirement(requiredItemId, 1, true));
      } else if (!this.itemRequirements.isEmpty()) {
         ((ItemRequirement)this.itemRequirements.get(0)).setItemId(requiredItemId);
      }

   }

   /** @deprecated */
   @Deprecated
   public int getRequiredItemQuantity() {
      return !this.itemRequirements.isEmpty() ? ((ItemRequirement)this.itemRequirements.get(0)).getQuantity() : 0;
   }

   /** @deprecated */
   @Deprecated
   public void setRequiredItemQuantity(int requiredItemQuantity) {
      if (this.itemRequirements.isEmpty() && requiredItemQuantity > 0) {
         this.itemRequirements.add(new ItemRequirement("", requiredItemQuantity, true));
      } else if (!this.itemRequirements.isEmpty()) {
         ((ItemRequirement)this.itemRequirements.get(0)).setQuantity(requiredItemQuantity);
      }

   }

   /** @deprecated */
   @Deprecated
   public boolean isConsumeItems() {
      return !this.itemRequirements.isEmpty() ? ((ItemRequirement)this.itemRequirements.get(0)).isConsume() : true;
   }

   /** @deprecated */
   @Deprecated
   public void setConsumeItems(boolean consumeItems) {
      if (this.itemRequirements.isEmpty() && consumeItems) {
         this.itemRequirements.add(new ItemRequirement("", 1, true));
      } else if (!this.itemRequirements.isEmpty()) {
         ((ItemRequirement)this.itemRequirements.get(0)).setConsume(consumeItems);
      }

   }

   public List getCustomRequirements() {
      return this.customRequirements;
   }

   public void setCustomRequirements(List customRequirements) {
      this.customRequirements = (List)(customRequirements != null ? customRequirements : new ArrayList());
   }

   public void addCustomRequirement(CustomRequirement requirement) {
      if (requirement != null && requirement.isValid()) {
         this.customRequirements.add(requirement);
      }

   }

   public void removeCustomRequirement(int index) {
      if (index >= 0 && index < this.customRequirements.size()) {
         this.customRequirements.remove(index);
      }

   }

   /** @deprecated */
   @Deprecated
   public List getCustomRequirementIds() {
      List ids = new ArrayList();
      Iterator var2 = this.customRequirements.iterator();

      while(var2.hasNext()) {
         CustomRequirement req = (CustomRequirement)var2.next();
         if (req.isValid()) {
            ids.add(req.getRequirementId());
         }
      }

      return ids;
   }

   /** @deprecated */
   @Deprecated
   public void addCustomRequirementId(String requirementId) {
      if (requirementId != null && !requirementId.trim().isEmpty()) {
         this.addCustomRequirement(new CustomRequirement(requirementId, 0.0));
      }

   }

   /** @deprecated */
   @Deprecated
   public void removeCustomRequirementId(String requirementId) {
      this.customRequirements.removeIf((req) -> {
         return ((CustomRequirement)req).getRequirementId().equals(requirementId);
      });
   }

   public List getRequiredNPCPrerequisiteIds() {
      return this.requiredNPCPrerequisiteIds;
   }

   public void setRequiredNPCPrerequisiteIds(List requiredNPCPrerequisiteIds) {
      this.requiredNPCPrerequisiteIds = (List)(requiredNPCPrerequisiteIds != null ? requiredNPCPrerequisiteIds : new ArrayList());
   }

   public void addNPCPrerequisiteId(UUID npcId) {
      if (npcId != null && !this.requiredNPCPrerequisiteIds.contains(npcId)) {
         this.requiredNPCPrerequisiteIds.add(npcId);
      }

   }

   public void removeNPCPrerequisiteId(int index) {
      if (index >= 0 && index < this.requiredNPCPrerequisiteIds.size()) {
         this.requiredNPCPrerequisiteIds.remove(index);
      }

   }

   /** @deprecated */
   @Deprecated
   public UUID getRequiredNPCPrerequisiteId() {
      return this.requiredNPCPrerequisiteIds != null && !this.requiredNPCPrerequisiteIds.isEmpty() ? (UUID)this.requiredNPCPrerequisiteIds.get(0) : null;
   }

   /** @deprecated */
   @Deprecated
   public void setRequiredNPCPrerequisiteId(UUID requiredNPCPrerequisiteId) {
      if (this.requiredNPCPrerequisiteIds == null) {
         this.requiredNPCPrerequisiteIds = new ArrayList();
      }

      this.requiredNPCPrerequisiteIds.clear();
      if (requiredNPCPrerequisiteId != null) {
         this.requiredNPCPrerequisiteIds.add(requiredNPCPrerequisiteId);
      }

   }

   public boolean hasItemRequirements() {
      return this.itemRequirements != null && !this.itemRequirements.isEmpty() && this.itemRequirements.stream().anyMatch(ir -> ((ItemRequirement)ir).isValid());
   }

   public boolean hasCustomRequirements() {
      return this.customRequirements != null && !this.customRequirements.isEmpty() && this.customRequirements.stream().anyMatch(cr -> ((CustomRequirement)cr).isValid());
   }

   public boolean hasNPCPrerequisite() {
      return this.requiredNPCPrerequisiteIds != null && !this.requiredNPCPrerequisiteIds.isEmpty();
   }

   public boolean hasAnyRequirements() {
      return this.hasItemRequirements() || this.hasCustomRequirements() || this.hasNPCPrerequisite();
   }

   /** @deprecated */
   @Deprecated
   public boolean hasItemRequirement() {
      return this.hasItemRequirements();
   }

   public static class ItemRequirement {
      private String itemId;
      private int quantity;
      private boolean consume;

      public ItemRequirement() {
         this.consume = true;
      }

      public ItemRequirement(String itemId, int quantity, boolean consume) {
         this.itemId = itemId;
         this.quantity = quantity;
         this.consume = consume;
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

      public boolean isConsume() {
         return this.consume;
      }

      public void setConsume(boolean consume) {
         this.consume = consume;
      }

      public boolean isValid() {
         return this.itemId != null && !this.itemId.trim().isEmpty() && this.quantity > 0;
      }
   }

   public static class CustomRequirement {
      private String requirementId;
      private double amount;

      public CustomRequirement() {
         this.amount = 0.0;
      }

      public CustomRequirement(String requirementId, double amount) {
         this.requirementId = requirementId;
         this.amount = amount;
      }

      public String getRequirementId() {
         return this.requirementId;
      }

      public void setRequirementId(String requirementId) {
         this.requirementId = requirementId;
      }

      public double getAmount() {
         return this.amount;
      }

      public void setAmount(double amount) {
         this.amount = amount;
      }

      public boolean isValid() {
         return this.requirementId != null && !this.requirementId.trim().isEmpty();
      }
   }
}
