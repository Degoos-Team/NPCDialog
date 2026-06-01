package com.hytale.npcdialog.api;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hytale.npcdialog.model.DialogPage;
import java.util.UUID;

public interface QuestHandler {
   boolean checkButtonRequirements(Player var1, DialogPage var2, String var3);

   void giveButtonRewards(Player var1, DialogPage var2, String var3);

   boolean checkNPCPrerequisites(Player var1, UUID var2);

   void recordNPCInteraction(UUID var1, UUID var2);

   boolean hasTalkedToNPC(UUID var1, UUID var2);

   boolean isQuestSystemAvailable();

   Object getInteractionTracker();

   void markInteractionAsFinished(UUID var1, UUID var2);

   boolean isInteractionFinished(UUID var1, UUID var2);
}
