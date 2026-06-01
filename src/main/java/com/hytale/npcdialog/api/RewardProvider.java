package com.hytale.npcdialog.api;

import com.hypixel.hytale.server.core.entity.entities.Player;
import javax.annotation.Nonnull;

public interface RewardProvider {
   boolean giveReward(@Nonnull Player var1, @Nonnull String var2, double var3);

   @Nonnull
   String getRewardMessage(@Nonnull String var1, double var2);
}
