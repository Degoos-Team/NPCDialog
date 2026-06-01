package com.hytale.npcdialog.api;

import com.hypixel.hytale.server.core.entity.entities.Player;

public interface RequirementChecker {
   boolean checkRequirement(Player var1, String var2);

   default String getErrorMessage(String requirementId) {
      return null;
   }
}
