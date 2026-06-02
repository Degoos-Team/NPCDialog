package com.hytale.npcdialog.util

import com.hypixel.hytale.server.core.Message
import com.hypixel.hytale.server.core.entity.entities.Player
import java.lang.reflect.Method
import java.util.UUID

object PlayerCompat {

    fun resolveDisplayName(player: Player?): String {
        if (player == null) return ""
        for (methodName in arrayOf("getDisplayName", "getName", "getUsername")) {
            val value = invokeNoArg(player, methodName)
            if (value is String && value.trim().isNotEmpty()) return value
        }
        // Use player.uuid (Kotlin property accessor) — avoids deprecated getUuid()
        // Fallback: @Suppress("DEPRECATION") player.getUuid() — see SUMMARY for which form compiled
        val uuid: UUID? = try { player.uuid } catch (_: Exception) { null }
        return uuid?.toString() ?: ""
    }

    fun sendMessage(player: Player?, message: String) {
        if (player == null) return
        val payload = Message.raw(message)
        if (invokeSingleArg(player, payload, "sendMessage", "send", "message", "sendSystemMessage", "chat")) return
        invokeSingleArg(player, message, "sendMessage", "send", "message", "sendSystemMessage", "chat")
    }

    private fun invokeNoArg(target: Any, methodName: String): Any? = try {
        val method = target.javaClass.getMethod(methodName)
        method.isAccessible = true
        method.invoke(target)
    } catch (_: ReflectiveOperationException) { null }

    private fun invokeSingleArg(target: Any, argument: Any?, vararg methodNames: String): Boolean {
        for (methodName in methodNames) {
            val method = findCompatibleMethod(target.javaClass, methodName, argument) ?: continue
            try {
                method.isAccessible = true
                method.invoke(target, argument)
                return true
            } catch (_: ReflectiveOperationException) { /* try next */ }
        }
        return false
    }

    private fun findCompatibleMethod(targetType: Class<*>, methodName: String, argument: Any?): Method? {
        for (method in targetType.methods) {
            if (method.name != methodName || method.parameterCount != 1) continue
            val paramType = method.parameterTypes[0]
            if (argument == null || paramType.isAssignableFrom(argument.javaClass)) return method
        }
        return null
    }
}
