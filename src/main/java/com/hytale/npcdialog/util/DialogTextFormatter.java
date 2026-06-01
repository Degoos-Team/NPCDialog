package com.hytale.npcdialog.util;

import com.hypixel.hytale.server.core.Message;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public final class DialogTextFormatter {
   private static final Pattern TAG_PATTERN = Pattern.compile("\\{(/|b|i|m|#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{3}))\\}");
   private static final int STACK_BOLD = 1;
   private static final int STACK_ITALIC = 2;
   private static final int STACK_MONO = 3;
   private static final int STACK_COLOR = 4;

   private DialogTextFormatter() {
   }

   @Nonnull
   public static Message format(@Nullable String input) {
      if (input != null && !input.isEmpty()) {
         List parts = new ArrayList();
         StringBuilder run = new StringBuilder();
         List stack = new ArrayList();
         Matcher m = TAG_PATTERN.matcher(input);

         int lastEnd;
         for(lastEnd = 0; m.find(); lastEnd = m.end()) {
            run.append(input, lastEnd, m.start());
            String tag = m.group(1);
            if (tag.equals("/")) {
               flush(run, stack, parts);
               if (!stack.isEmpty()) {
                  stack.remove(stack.size() - 1);
               }
            } else if (tag.equals("b")) {
               flush(run, stack, parts);
               stack.add(1);
            } else if (tag.equals("i")) {
               flush(run, stack, parts);
               stack.add(2);
            } else if (tag.equals("m")) {
               flush(run, stack, parts);
               stack.add(3);
            } else if (tag.startsWith("#")) {
               String hex = m.group(2);
               if (hex != null && !hex.isEmpty()) {
                  String full = hex.length() == 3 ? ("" + hex.charAt(0) + hex.charAt(0) + hex.charAt(1) + hex.charAt(1) + hex.charAt(2) + hex.charAt(2)) : hex;
                  flush(run, stack, parts);
                  stack.add("#" + full);
               } else {
                  run.append(m.group(0));
               }
            } else {
               run.append(m.group(0));
            }
         }

         run.append(input.substring(lastEnd));
         flush(run, stack, parts);
         if (parts.isEmpty()) {
            return Message.raw("");
         } else if (parts.size() == 1) {
            return (Message)parts.get(0);
         } else {
            return Message.join((Message[])parts.toArray(new Message[0]));
         }
      } else {
         return Message.raw("");
      }
   }

   private static void flush(StringBuilder run, List stack, List parts) {
      String s = run.toString();
      run.setLength(0);
      if (!s.isEmpty()) {
         Message msg = Message.raw(s);
         String color = null;
         Iterator var6 = stack.iterator();

         Object o;
         while(var6.hasNext()) {
            o = var6.next();
            if (o instanceof String) {
               color = (String)o;
            }
         }

         if (color != null) {
            msg.color(color);
         }

         var6 = stack.iterator();

         while(var6.hasNext()) {
            o = var6.next();
            if (o instanceof Integer) {
               int v = (Integer)o;
               if (v == 1) {
                  msg.bold(true);
               } else if (v == 2) {
                  msg.italic(true);
               } else if (v == 3) {
                  msg.monospace(true);
               }
            }
         }

         parts.add(msg);
      }
   }

   @Nonnull
   public static String stripFormatting(@Nullable String input) {
      return input != null && !input.isEmpty() ? TAG_PATTERN.matcher(input).replaceAll("") : "";
   }
}
