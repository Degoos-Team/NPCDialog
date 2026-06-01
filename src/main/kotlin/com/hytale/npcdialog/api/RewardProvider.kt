package com.hytale.npcdialog.api

import com.hypixel.hytale.server.core.entity.entities.Player

interface RewardProvider {
    fun giveReward(player: Player, rewardId: String, amount: Double): Boolean
    fun getRewardMessage(rewardId: String, amount: Double): String
}
