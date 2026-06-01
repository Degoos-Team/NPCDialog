package com.hytale.npcdialog.util;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import java.lang.reflect.Method;
import java.util.UUID;

public final class PlayerCompat {
   private PlayerCompat() {
   }

   public static String resolveDisplayName(Player player) {
      if (player == null) {
         return "";
      }

      for (String methodName : new String[]{"getDisplayName", "getName", "getUsername"}) {
         Object value = invokeNoArg(player, methodName);
         if (value instanceof String str && !str.trim().isEmpty()) {
            return str;
         }
      }

      UUID uuid = player.getUuid();
      return uuid != null ? uuid.toString() : "";
   }

   public static void sendMessage(Player player, String message) {
      if (player == null) {
         return;
      }

      Object messagePayload = Message.raw(message);
      if (invokeSingleArg(player, messagePayload, "sendMessage", "send", "message", "sendSystemMessage", "chat")) {
         return;
      }

      invokeSingleArg(player, message, "sendMessage", "send", "message", "sendSystemMessage", "chat");
   }

   private static Object invokeNoArg(Object target, String methodName) {
      try {
         Method method = target.getClass().getMethod(methodName);
         method.setAccessible(true);
         return method.invoke(target);
      } catch (ReflectiveOperationException ignored) {
         return null;
      }
   }

   private static boolean invokeSingleArg(Object target, Object argument, String... methodNames) {
      for (String methodName : methodNames) {
         Method method = findCompatibleMethod(target.getClass(), methodName, argument);
         if (method != null) {
            try {
               method.setAccessible(true);
               method.invoke(target, argument);
               return true;
            } catch (ReflectiveOperationException ignored) {
               // Try the next candidate.
            }
         }
      }

      return false;
   }

   private static Method findCompatibleMethod(Class<?> targetType, String methodName, Object argument) {
      for (Method method : targetType.getMethods()) {
         if (!method.getName().equals(methodName) || method.getParameterCount() != 1) {
            continue;
         }

         Class<?> parameterType = method.getParameterTypes()[0];
         if (argument == null || parameterType.isAssignableFrom(argument.getClass())) {
            return method;
         }
      }

      return null;
   }
}

