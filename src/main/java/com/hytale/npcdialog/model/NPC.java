package com.hytale.npcdialog.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class NPC {
   private UUID npcId;
   private UUID entityId;
   private String name;
   private String displayTitle;
   private UUID firstPageId;
   private List pages;
   private boolean preventCloseUntilLastPage;
   private boolean frozen = false;
   private boolean nonHostile = false;
   private boolean invulnerable = true;
   private boolean enableIdleAnimation = false;
   private String detectedIdleAnimation = null;
   private String selectedIdleAnimation = null;
   private String interactionHint = null;
   private boolean showNameplate = false;
   private String nameplateText = null;
   private String npcPrerequisiteFailureMessage = null;
   private String requirementsNotMetTitle = null;
   private DialogPage requirementPage = null;
   private DialogPage finishedPage = null;

   public NPC() {
      this.pages = new ArrayList();
   }

   public NPC(UUID npcId, UUID entityId, String name, String displayTitle) {
      this.npcId = npcId;
      this.entityId = entityId;
      this.name = name;
      this.displayTitle = displayTitle;
      this.pages = new ArrayList();
   }

   public DialogPage getFirstPage() {
      return this.firstPageId == null && !this.pages.isEmpty() ? (DialogPage)this.pages.get(0) : (DialogPage)this.pages.stream().filter((p) -> {
         return ((DialogPage)p).getPageId().equals(this.firstPageId);
      }).findFirst().orElse((Object)null);
   }

   public DialogPage getPage(UUID pageId) {
      return (DialogPage)this.pages.stream().filter((p) -> {
         return ((DialogPage)p).getPageId().equals(pageId);
      }).findFirst().orElse((Object)null);
   }

   public UUID getNpcId() {
      return this.npcId;
   }

   public void setNpcId(UUID npcId) {
      this.npcId = npcId;
   }

   public UUID getEntityId() {
      return this.entityId;
   }

   public void setEntityId(UUID entityId) {
      this.entityId = entityId;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public String getDisplayTitle() {
      return this.displayTitle;
   }

   public void setDisplayTitle(String displayTitle) {
      this.displayTitle = displayTitle;
   }

   public UUID getFirstPageId() {
      return this.firstPageId;
   }

   public void setFirstPageId(UUID firstPageId) {
      this.firstPageId = firstPageId;
   }

   public List getPages() {
      return this.pages;
   }

   public void setPages(List pages) {
      this.pages = pages;
   }

   public void addPage(DialogPage page) {
      this.pages.add(page);
      if (this.firstPageId == null) {
         this.firstPageId = page.getPageId();
      }

   }

   public void removePage(UUID pageId) {
      this.pages.removeIf((p) -> {
         return ((DialogPage)p).getPageId().equals(pageId);
      });
      if (this.firstPageId != null && this.firstPageId.equals(pageId) && !this.pages.isEmpty()) {
         this.firstPageId = ((DialogPage)this.pages.get(0)).getPageId();
      } else if (this.pages.isEmpty()) {
         this.firstPageId = null;
      }

   }

   public boolean isPreventCloseUntilLastPage() {
      return this.preventCloseUntilLastPage;
   }

   public void setPreventCloseUntilLastPage(boolean preventCloseUntilLastPage) {
      this.preventCloseUntilLastPage = preventCloseUntilLastPage;
   }

   public boolean isFrozen() {
      return this.frozen;
   }

   public void setFrozen(boolean frozen) {
      this.frozen = frozen;
   }

   public boolean isNonHostile() {
      return this.nonHostile;
   }

   public void setNonHostile(boolean nonHostile) {
      this.nonHostile = nonHostile;
   }

   public boolean isInvulnerable() {
      return this.invulnerable;
   }

   public void setInvulnerable(boolean invulnerable) {
      this.invulnerable = invulnerable;
   }

   public boolean isEnableIdleAnimation() {
      return this.enableIdleAnimation;
   }

   public void setEnableIdleAnimation(boolean enableIdleAnimation) {
      this.enableIdleAnimation = enableIdleAnimation;
   }

   public String getDetectedIdleAnimation() {
      return this.detectedIdleAnimation;
   }

   public void setDetectedIdleAnimation(String detectedIdleAnimation) {
      this.detectedIdleAnimation = detectedIdleAnimation;
   }

   public String getSelectedIdleAnimation() {
      return this.selectedIdleAnimation;
   }

   public void setSelectedIdleAnimation(String selectedIdleAnimation) {
      this.selectedIdleAnimation = selectedIdleAnimation;
   }

   public String getInteractionHint() {
      return this.interactionHint;
   }

   public void setInteractionHint(String interactionHint) {
      this.interactionHint = interactionHint;
   }

   public boolean isShowNameplate() {
      return this.showNameplate;
   }

   public void setShowNameplate(boolean showNameplate) {
      this.showNameplate = showNameplate;
   }

   public String getNameplateText() {
      return this.nameplateText;
   }

   public void setNameplateText(String nameplateText) {
      this.nameplateText = nameplateText;
   }

   public String getNpcPrerequisiteFailureMessage() {
      return this.npcPrerequisiteFailureMessage;
   }

   public void setNpcPrerequisiteFailureMessage(String npcPrerequisiteFailureMessage) {
      this.npcPrerequisiteFailureMessage = npcPrerequisiteFailureMessage;
   }

   public String getRequirementsNotMetTitle() {
      return this.requirementsNotMetTitle;
   }

   public void setRequirementsNotMetTitle(String requirementsNotMetTitle) {
      this.requirementsNotMetTitle = requirementsNotMetTitle;
   }

   public DialogPage getRequirementPage() {
      return this.requirementPage;
   }

   public void setRequirementPage(DialogPage requirementPage) {
      this.requirementPage = requirementPage;
   }

   public DialogPage getOrCreateRequirementPage() {
      if (this.requirementPage == null) {
         this.requirementPage = new DialogPage(new UUID(0L, 0L), "Requirements Not Met", "");
      }

      return this.requirementPage;
   }

   public DialogPage getFinishedPage() {
      return this.finishedPage;
   }

   public void setFinishedPage(DialogPage finishedPage) {
      this.finishedPage = finishedPage;
   }

   public DialogPage getOrCreateFinishedPage() {
      if (this.finishedPage == null) {
         String title = this.requirementsNotMetTitle;
         if (title == null || title.trim().isEmpty()) {
            title = this.requirementPage != null && this.requirementPage.getTitle() != null && !this.requirementPage.getTitle().trim().isEmpty() ? this.requirementPage.getTitle() : "Interaction Finished";
         }

         String content = this.npcPrerequisiteFailureMessage;
         if (content == null || content.trim().isEmpty()) {
            content = this.requirementPage != null && this.requirementPage.getContent() != null && !this.requirementPage.getContent().trim().isEmpty() ? this.requirementPage.getContent() : "You have already completed this interaction.";
         }

         String closeButtonText = null;
         if (this.requirementPage != null) {
            closeButtonText = this.requirementPage.getCloseButtonText();
         }

         this.finishedPage = new DialogPage(new UUID(0L, 1L), title, content);
         if (closeButtonText != null && !closeButtonText.trim().isEmpty()) {
            this.finishedPage.setCloseButtonText(closeButtonText);
         }
      }

      return this.finishedPage;
   }
}
