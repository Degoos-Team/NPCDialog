package com.hytale.npcdialog.util

import java.util.regex.Pattern

/**
 * Parses raw dialog page content containing markdown-style inline syntax into an ordered
 * list of [DialogSegment] values — plain text spans and clickable spans.
 *
 * Supported syntaxes (D-01, D-02):
 *   - `[label](target)` — labeled clickable element
 *   - `[label](target "title")` or `[label](target 'title')` — labeled clickable with confirmation title
 *   - `<target>`        — auto-link where the trimmed target is also the visible label
 *
 * Classification rule (D-09):
 *   A target whose trimmed value starts with `/` is a [ClickableKind.COMMAND];
 *   any other target is a [ClickableKind.LINK].
 *
 * Malformed or unterminated syntax is emitted as literal [PlainText], never throws.
 *
 * This is the CLK-01 deliverable (reinterpreted post-pivot as the markdown parser that
 * encodes clickable elements in the existing page text field — D-08 cancelled; no model
 * change, no new DialogPage field).
 */
object DialogMarkdownParser {

    /**
     * Combined pattern matching two alternatives in a single left-to-right scan:
     *   Group 1: label text    (labeled form)
     *   Group 2: full parens content — target + optional title (labeled form)
     *   Group 3: target text   (auto-link form `<target>`)
     *
     * Title is extracted from group 2 via [splitTargetTitle] after the match.
     * The labeled form uses `[^\]]*` so unterminated delimiters fall through as
     * literal text (T-06-01: no backtracking explosion).
     */
    private val CLICKABLE_PATTERN: Pattern = Pattern.compile(
        "\\[([^\\]]*)]\\(([^)]*)\\)|<([^>]+)>"
    )

    /** Trailing `"title"` or `'title'` separated from the target by whitespace. */
    private val TITLE_SUFFIX: Pattern = Pattern.compile(
        """^(.*?)\s+"([^"]*)"\s*$|^(.*?)\s+'([^']*)'\s*$"""
    )

    /**
     * Splits the raw parentheses content (target + optional quoted title) into its parts.
     * Returns `Pair(trimmedTarget, title?)` where title is null when absent.
     */
    private fun splitTargetTitle(raw: String): Pair<String, String?> {
        val m = TITLE_SUFFIX.matcher(raw.trim())
        return if (m.matches()) {
            val target = (m.group(1) ?: m.group(3) ?: "").trim()
            val title  = (m.group(2) ?: m.group(4) ?: "").takeIf { it.isNotEmpty() }
            Pair(target, title)
        } else {
            Pair(raw.trim(), null)
        }
    }

    /**
     * Parses [content] into an ordered list of [DialogSegment] values.
     *
     * Returns an empty list when [content] is null or blank so callers (plan 06-02)
     * can guard with a simple `isEmpty()` check.
     */
    @JvmStatic
    fun parse(content: String?): List<DialogSegment> {
        if (content.isNullOrEmpty()) return emptyList()

        val segments = mutableListOf<DialogSegment>()
        val plainBuffer = StringBuilder()
        val matcher = CLICKABLE_PATTERN.matcher(content)
        var lastEnd = 0

        while (matcher.find()) {
            // Accumulate text between the previous match and this one
            if (matcher.start() > lastEnd) {
                plainBuffer.append(content, lastEnd, matcher.start())
            }

            // Flush any accumulated plain text before emitting the clickable
            if (plainBuffer.isNotEmpty()) {
                segments.add(PlainText(plainBuffer.toString()))
                plainBuffer.setLength(0)
            }

            val labeledTarget = matcher.group(2)  // labeled form target; null if auto-link matched
            val autoTarget = matcher.group(3)     // auto-link target; null if labeled form matched

            val segment = if (labeledTarget != null) {
                // Labeled form: [label](target) or [label](target "title")
                val rawLabel = matcher.group(1) ?: ""
                val (trimmedTarget, title) = splitTargetTitle(labeledTarget)
                val visibleLabel = rawLabel.ifBlank { trimmedTarget }
                val kind = if (trimmedTarget.startsWith("/")) ClickableKind.COMMAND else ClickableKind.LINK
                Clickable(label = visibleLabel, target = trimmedTarget, kind = kind, title = title)
            } else {
                // Auto-link form: <target> — no title support
                val trimmedTarget = (autoTarget ?: "").trim()
                val kind = if (trimmedTarget.startsWith("/")) ClickableKind.COMMAND else ClickableKind.LINK
                Clickable(label = trimmedTarget, target = trimmedTarget, kind = kind)
            }

            segments.add(segment)
            lastEnd = matcher.end()
        }

        // Flush any remaining plain text after the last match
        if (lastEnd < content.length) {
            plainBuffer.append(content.substring(lastEnd))
        }
        if (plainBuffer.isNotEmpty()) {
            segments.add(PlainText(plainBuffer.toString()))
        }

        return segments
    }
}

// ---------------------------------------------------------------------------
// Segment type hierarchy
// ---------------------------------------------------------------------------

/** A parsed segment of dialog page content. */
sealed class DialogSegment

/**
 * A run of plain text (may still contain [DialogTextFormatter] formatting tags).
 * The raw text is passed through unchanged so the formatter can process it later.
 */
data class PlainText(val text: String) : DialogSegment()

/**
 * A clickable span carrying the visible [label], the resolved [target], the
 * [kind] that determines how clicking is handled in the player view (plan 06-02),
 * and an optional [title] extracted from `[label](target "title")` syntax.
 * For COMMAND segments the title is used as the confirmation modal message;
 * for LINK segments it is currently unused.
 */
data class Clickable(
    val label: String,
    val target: String,
    val kind: ClickableKind,
    val title: String? = null
) : DialogSegment()

/** Distinguishes how a [Clickable] segment is handled when the player clicks it (D-09). */
enum class ClickableKind {
    /** A URL — opens Hytale's built-in URL confirmation modal (D-03). */
    LINK,

    /** A player-executable command (target starts with `/`) — opens a custom confirm modal (D-04). */
    COMMAND
}
