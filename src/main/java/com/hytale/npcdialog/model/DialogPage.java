package com.hytale.npcdialog.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class DialogPage {
   private UUID pageId;
   private String title;
   private String content;
   private List answers;
   private String nextButtonText;
   private String nextButtonCommand;
   private String previousButtonText;
   private String closeButtonText;
   private String closeButtonCommand;
   private boolean enablePreviousButton = true;
   private String customButton1Text;
   private String customButton1Command;
   private boolean enableCustomButton1 = false;
   private String customButton2Text;
   private String customButton2Command;
   private boolean enableCustomButton2 = false;
   private QuestRequirement nextButtonRequirement;
   private QuestReward nextButtonReward;
   private QuestRequirement previousButtonRequirement;
   private QuestReward previousButtonReward;
   private QuestRequirement closeButtonRequirement;
   private QuestReward closeButtonReward;
   private QuestRequirement customButton1Requirement;
   private QuestReward customButton1Reward;
   private QuestRequirement customButton2Requirement;
   private QuestReward customButton2Reward;
   private boolean isNextButtonLast = false;
   private boolean isPreviousButtonLast = false;
   private boolean isCloseButtonLast = false;
   private boolean isCustomButton1Last = false;
   private boolean isCustomButton2Last = false;

   public DialogPage() {
      this.answers = new ArrayList();
   }

   public DialogPage(UUID pageId, String title, String content) {
      this.pageId = pageId;
      this.title = title;
      this.content = content;
      this.answers = new ArrayList();
   }

   public UUID getPageId() {
      return this.pageId;
   }

   public void setPageId(UUID pageId) {
      this.pageId = pageId;
   }

   public String getTitle() {
      return this.title;
   }

   public void setTitle(String title) {
      this.title = title;
   }

   public String getContent() {
      return this.content;
   }

   public void setContent(String content) {
      this.content = content;
   }

   public List getAnswers() {
      return this.answers;
   }

   public void setAnswers(List answers) {
      this.answers = answers;
   }

   public void addAnswer(DialogAnswer answer) {
      this.answers.add(answer);
   }

   public void removeAnswer(UUID answerId) {
      this.answers.removeIf((a) -> {
         return ((DialogAnswer)a).getAnswerId().equals(answerId);
      });
   }

   public String getNextButtonText() {
      return this.nextButtonText;
   }

   public void setNextButtonText(String nextButtonText) {
      this.nextButtonText = nextButtonText;
   }

   public String getNextButtonCommand() {
      return this.nextButtonCommand;
   }

   public void setNextButtonCommand(String nextButtonCommand) {
      this.nextButtonCommand = nextButtonCommand;
   }

   public String getPreviousButtonText() {
      return this.previousButtonText;
   }

   public void setPreviousButtonText(String previousButtonText) {
      this.previousButtonText = previousButtonText;
   }

   public String getCloseButtonText() {
      return this.closeButtonText;
   }

   public void setCloseButtonText(String closeButtonText) {
      this.closeButtonText = closeButtonText;
   }

   public String getCloseButtonCommand() {
      return this.closeButtonCommand;
   }

   public void setCloseButtonCommand(String closeButtonCommand) {
      this.closeButtonCommand = closeButtonCommand;
   }

   public boolean isEnablePreviousButton() {
      return this.enablePreviousButton;
   }

   public void setEnablePreviousButton(boolean enablePreviousButton) {
      this.enablePreviousButton = enablePreviousButton;
   }

   public String getCustomButton1Text() {
      return this.customButton1Text;
   }

   public void setCustomButton1Text(String customButton1Text) {
      this.customButton1Text = customButton1Text;
   }

   public String getCustomButton1Command() {
      return this.customButton1Command;
   }

   public void setCustomButton1Command(String customButton1Command) {
      this.customButton1Command = customButton1Command;
   }

   public boolean isEnableCustomButton1() {
      return this.enableCustomButton1;
   }

   public void setEnableCustomButton1(boolean enableCustomButton1) {
      this.enableCustomButton1 = enableCustomButton1;
   }

   public String getCustomButton2Text() {
      return this.customButton2Text;
   }

   public void setCustomButton2Text(String customButton2Text) {
      this.customButton2Text = customButton2Text;
   }

   public String getCustomButton2Command() {
      return this.customButton2Command;
   }

   public void setCustomButton2Command(String customButton2Command) {
      this.customButton2Command = customButton2Command;
   }

   public boolean isEnableCustomButton2() {
      return this.enableCustomButton2;
   }

   public void setEnableCustomButton2(boolean enableCustomButton2) {
      this.enableCustomButton2 = enableCustomButton2;
   }

   public QuestRequirement getNextButtonRequirement() {
      return this.nextButtonRequirement;
   }

   public void setNextButtonRequirement(QuestRequirement nextButtonRequirement) {
      this.nextButtonRequirement = nextButtonRequirement;
   }

   public boolean hasNextButtonRequirement() {
      return this.nextButtonRequirement != null && this.nextButtonRequirement.hasAnyRequirements();
   }

   public QuestReward getNextButtonReward() {
      return this.nextButtonReward;
   }

   public void setNextButtonReward(QuestReward nextButtonReward) {
      this.nextButtonReward = nextButtonReward;
   }

   public boolean hasNextButtonReward() {
      return this.nextButtonReward != null && this.nextButtonReward.hasAnyRewards();
   }

   public QuestRequirement getPreviousButtonRequirement() {
      return this.previousButtonRequirement;
   }

   public void setPreviousButtonRequirement(QuestRequirement previousButtonRequirement) {
      this.previousButtonRequirement = previousButtonRequirement;
   }

   public boolean hasPreviousButtonRequirement() {
      return this.previousButtonRequirement != null && this.previousButtonRequirement.hasAnyRequirements();
   }

   public QuestReward getPreviousButtonReward() {
      return this.previousButtonReward;
   }

   public void setPreviousButtonReward(QuestReward previousButtonReward) {
      this.previousButtonReward = previousButtonReward;
   }

   public boolean hasPreviousButtonReward() {
      return this.previousButtonReward != null && this.previousButtonReward.hasAnyRewards();
   }

   public QuestRequirement getCloseButtonRequirement() {
      return this.closeButtonRequirement;
   }

   public void setCloseButtonRequirement(QuestRequirement closeButtonRequirement) {
      this.closeButtonRequirement = closeButtonRequirement;
   }

   public boolean hasCloseButtonRequirement() {
      return this.closeButtonRequirement != null && this.closeButtonRequirement.hasAnyRequirements();
   }

   public QuestReward getCloseButtonReward() {
      return this.closeButtonReward;
   }

   public void setCloseButtonReward(QuestReward closeButtonReward) {
      this.closeButtonReward = closeButtonReward;
   }

   public boolean hasCloseButtonReward() {
      return this.closeButtonReward != null && this.closeButtonReward.hasAnyRewards();
   }

   public QuestRequirement getButtonRequirement(String buttonName) {
      if (buttonName == null) {
         return null;
      } else {
         switch (buttonName.toLowerCase()) {
            case "next": return this.nextButtonRequirement;
            case "previous": return this.previousButtonRequirement;
            case "close": return this.closeButtonRequirement;
            case "custombutton1": return this.customButton1Requirement;
            case "custombutton2": return this.customButton2Requirement;
            default: return null;
         }
      }
   }

   public QuestReward getButtonReward(String buttonName) {
      if (buttonName == null) {
         return null;
      } else {
         switch (buttonName.toLowerCase()) {
            case "next": return this.nextButtonReward;
            case "previous": return this.previousButtonReward;
            case "close": return this.closeButtonReward;
            case "custombutton1": return this.customButton1Reward;
            case "custombutton2": return this.customButton2Reward;
            default: return null;
         }
      }
   }

   public void setButtonRequirement(String buttonName, QuestRequirement requirement) {
      if (buttonName != null) {
         switch (buttonName.toLowerCase()) {
            case "next" -> this.nextButtonRequirement = requirement;
            case "previous" -> this.previousButtonRequirement = requirement;
            case "close" -> this.closeButtonRequirement = requirement;
            case "custombutton1" -> this.customButton1Requirement = requirement;
            case "custombutton2" -> this.customButton2Requirement = requirement;
         }

      }
   }

   public void setButtonReward(String buttonName, QuestReward reward) {
      if (buttonName != null) {
         switch (buttonName.toLowerCase()) {
            case "next" -> this.nextButtonReward = reward;
            case "previous" -> this.previousButtonReward = reward;
            case "close" -> this.closeButtonReward = reward;
            case "custombutton1" -> this.customButton1Reward = reward;
            case "custombutton2" -> this.customButton2Reward = reward;
         }

      }
   }

   public boolean isButtonLast(String buttonName) {
      if (buttonName == null) {
         return false;
      } else {
         switch (buttonName.toLowerCase()) {
            case "next": return this.isNextButtonLast;
            case "previous": return this.isPreviousButtonLast;
            case "close": return this.isCloseButtonLast;
            case "custombutton1": return this.isCustomButton1Last;
            case "custombutton2": return this.isCustomButton2Last;
            default: return false;
         }
      }
   }

   public void setButtonLast(String buttonName, boolean isLast) {
      if (buttonName != null) {
         switch (buttonName.toLowerCase()) {
            case "next" -> this.isNextButtonLast = isLast;
            case "previous" -> this.isPreviousButtonLast = isLast;
            case "close" -> this.isCloseButtonLast = isLast;
            case "custombutton1" -> this.isCustomButton1Last = isLast;
            case "custombutton2" -> this.isCustomButton2Last = isLast;
         }

      }
   }

   public boolean isNextButtonLast() {
      return this.isNextButtonLast;
   }

   public void setNextButtonLast(boolean isNextButtonLast) {
      this.isNextButtonLast = isNextButtonLast;
   }

   public boolean isPreviousButtonLast() {
      return this.isPreviousButtonLast;
   }

   public void setPreviousButtonLast(boolean isPreviousButtonLast) {
      this.isPreviousButtonLast = isPreviousButtonLast;
   }

   public boolean isCloseButtonLast() {
      return this.isCloseButtonLast;
   }

   public void setCloseButtonLast(boolean isCloseButtonLast) {
      this.isCloseButtonLast = isCloseButtonLast;
   }

   public boolean isCustomButton1Last() {
      return this.isCustomButton1Last;
   }

   public void setCustomButton1Last(boolean isCustomButton1Last) {
      this.isCustomButton1Last = isCustomButton1Last;
   }

   public boolean isCustomButton2Last() {
      return this.isCustomButton2Last;
   }

   public void setCustomButton2Last(boolean isCustomButton2Last) {
      this.isCustomButton2Last = isCustomButton2Last;
   }
}
