package com.hytale.npcdialog.util

import com.hypixel.hytale.server.core.Message
import java.util.regex.Pattern

object DialogTextFormatter {
    private val TAG_PATTERN: Pattern = Pattern.compile("\\{(/|b|i|m|#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{3}))\\}")
    private const val STACK_BOLD = 1
    private const val STACK_ITALIC = 2
    private const val STACK_MONO = 3
    private const val STACK_COLOR = 4

    @JvmStatic
    fun format(input: String?): Message {
        if (input.isNullOrEmpty()) return Message.raw("")
        val parts: MutableList<Message> = ArrayList()
        val run = StringBuilder()
        val stack: MutableList<Any> = ArrayList()   // KT-10: MutableList<Any> — holds Int constants AND String hex values
        val m = TAG_PATTERN.matcher(input)
        var lastEnd = 0
        while (m.find()) {
            run.append(input, lastEnd, m.start())
            val tag = m.group(1)
            when {
                tag == "/" -> { flush(run, stack, parts); if (stack.isNotEmpty()) stack.removeAt(stack.size - 1) }
                tag == "b" -> { flush(run, stack, parts); stack.add(STACK_BOLD) }
                tag == "i" -> { flush(run, stack, parts); stack.add(STACK_ITALIC) }
                tag == "m" -> { flush(run, stack, parts); stack.add(STACK_MONO) }
                tag.startsWith("#") -> {
                    val hex = m.group(2)
                    if (!hex.isNullOrEmpty()) {
                        val full = if (hex.length == 3) "${hex[0]}${hex[0]}${hex[1]}${hex[1]}${hex[2]}${hex[2]}" else hex
                        flush(run, stack, parts)
                        stack.add("#$full")
                    } else {
                        run.append(m.group(0))
                    }
                }
                else -> run.append(m.group(0))
            }
            lastEnd = m.end()
        }
        run.append(input.substring(lastEnd))
        flush(run, stack, parts)
        return when {
            parts.isEmpty() -> Message.raw("")
            parts.size == 1 -> parts[0]
            else -> Message.join(*parts.toTypedArray())
        }
    }

    private fun flush(run: StringBuilder, stack: MutableList<Any>, parts: MutableList<Message>) {
        val s = run.toString()
        run.setLength(0)
        if (s.isEmpty()) return
        val msg = Message.raw(s)
        val color = stack.filterIsInstance<String>().lastOrNull()
        if (color != null) msg.color(color)
        for (o in stack) {
            if (o is Int) when (o) {
                STACK_BOLD -> msg.bold(true)
                STACK_ITALIC -> msg.italic(true)
                STACK_MONO -> msg.monospace(true)
            }
        }
        parts.add(msg)
    }

    @JvmStatic
    fun stripFormatting(input: String?): String {
        if (input.isNullOrEmpty()) return ""
        return TAG_PATTERN.matcher(input).replaceAll("")
    }
}
