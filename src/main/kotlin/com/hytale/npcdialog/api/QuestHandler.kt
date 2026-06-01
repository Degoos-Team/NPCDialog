package com.hytale.npcdialog.api

import com.hypixel.hytale.server.core.entity.entities.Player
import com.hytale.npcdialog.model.DialogPage
import java.util.UUID

interface QuestHandler {
    fun checkButtonRequirements(player: Player, page: DialogPage, buttonName: String): Boolean
    fun giveButtonRewards(player: Player, page: DialogPage, buttonName: String)
    fun checkNPCPrerequisites(player: Player, npcId: UUID): Boolean
    fun recordNPCInteraction(playerId: UUID, npcId: UUID)
    fun hasTalkedToNPC(playerId: UUID, npcId: UUID): Boolean
    fun isQuestSystemAvailable(): Boolean
    fun getInteractionTracker(): Any?
    fun markInteractionAsFinished(playerId: UUID, npcId: UUID)
    fun isInteractionFinished(playerId: UUID, npcId: UUID): Boolean
}
