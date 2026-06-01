package com.hytale.npcdialog.api

import com.hypixel.hytale.server.core.entity.entities.Player

interface RequirementChecker {
    fun checkRequirement(player: Player, requirementId: String): Boolean
    fun getErrorMessage(requirementId: String): String? = null
}
