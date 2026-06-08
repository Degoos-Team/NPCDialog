package com.hytale.npcdialog.ui

import com.hypixel.hytale.codec.Codec
import com.hypixel.hytale.codec.KeyedCodec
import com.hypixel.hytale.codec.builder.BuilderCodec
import com.hypixel.hytale.component.Ref
import com.hypixel.hytale.component.Store
import com.hypixel.hytale.logger.HytaleLogger
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType
import com.hypixel.hytale.server.core.Message
import com.hypixel.hytale.server.core.entity.entities.Player
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage
import com.hypixel.hytale.server.core.ui.builder.EventData
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder
import com.hypixel.hytale.server.core.universe.PlayerRef
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore
import com.hytale.npcdialog.NPCDialogPlugin
import com.hytale.npcdialog.model.DialogAnswer
import com.hytale.npcdialog.model.DialogPage
import com.hytale.npcdialog.model.NPC
import com.hytale.npcdialog.util.Clickable
import com.hytale.npcdialog.util.ClickableKind
import com.hytale.npcdialog.util.DialogMarkdownParser
import com.hytale.npcdialog.util.DialogTextFormatter
import com.hytale.npcdialog.util.PlainText
import com.hytale.npcdialog.util.executeDialogCommand
import com.hytale.npcdialog.util.executeDialogCommandDeferred
import java.util.UUID
import java.util.logging.Level

class NPCDialogViewPage(
    playerRef: PlayerRef,
    private val plugin: NPCDialogPlugin,
    private val npcId: UUID
) : InteractiveCustomUIPage<DialogPageData>(playerRef, CustomPageLifetime.CanDismiss, DialogPageData.CODEC) {

    private var currentPageId: UUID? = null
    private var processingEvent = false

    companion object {
        private val REQUIREMENT_PAGE_ID = UUID(0L, 0L)
        private val FINISHED_PAGE_ID = UUID(0L, 1L)
    }

    override fun build(
        ref: Ref<EntityStore>,
        commandBuilder: UICommandBuilder,
        eventBuilder: UIEventBuilder,
        store: Store<EntityStore>
    ) {
        commandBuilder.append("Pages/NPCDialog_Dialog.ui")
        val npc = plugin.getNPCManager()?.getNPC(npcId)
        if (npc == null) {
            commandBuilder.set("#NPCName.TextSpans", DialogTextFormatter.format("Unknown"))
            commandBuilder.set("#DialogTitle.TextSpans", DialogTextFormatter.format("NPC not found"))
            commandBuilder.set("#DialogContent.TextSpans", DialogTextFormatter.format("This NPC could not be loaded."))
            return
        }

        val player = store.getComponent(ref, Player.getComponentType()) as? Player

        if (currentPageId == null) {
            currentPageId = npc.firstPageId
            val questHandler = plugin.getQuestHandler()
            if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                val playerId = playerRef.uuid
                if (questHandler.isInteractionFinished(playerId, npcId)) {
                    currentPageId = FINISHED_PAGE_ID
                }
            }
            if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                if (player != null && !questHandler.checkNPCPrerequisites(player, npcId)) {
                    currentPageId = REQUIREMENT_PAGE_ID
                } else {
                    val playerId = playerRef.uuid
                    questHandler.recordNPCInteraction(playerId, npcId)
                }
            }
        }

        when {
            REQUIREMENT_PAGE_ID == currentPageId -> buildRequirementPage(npc, commandBuilder, eventBuilder)
            FINISHED_PAGE_ID == currentPageId -> buildFinishedPage(npc, commandBuilder, eventBuilder)
            else -> buildNormalPage(npc, commandBuilder, eventBuilder)
        }
    }

    private fun buildRequirementPage(npc: NPC, commandBuilder: UICommandBuilder, eventBuilder: UIEventBuilder) {
        val currentPage = npc.requirementPage
        val requiredNPCIds: MutableList<UUID> = ArrayList()
        if (currentPage != null) {
            for (buttonName in arrayOf("next", "previous", "close")) {
                val requirement = currentPage.getButtonRequirement(buttonName)
                if (requirement != null && requirement.hasNPCPrerequisite()) {
                    val buttonPrereqs: List<UUID> = requirement.requiredNPCPrerequisiteIds
                    if (buttonPrereqs.isNotEmpty()) {
                        requiredNPCIds.addAll(buttonPrereqs)
                    }
                }
            }
        }

        val playerId = playerRef.uuid
        val questHandler = plugin.getQuestHandler()
        var prereqNPCName = "Unknown NPC"
        if (questHandler != null && questHandler.isQuestSystemAvailable() && requiredNPCIds.isNotEmpty()) {
            for (requiredNPCId in requiredNPCIds) {
                if (!questHandler.hasTalkedToNPC(playerId, requiredNPCId)) {
                    val prereqNPC = plugin.getNPCManager()?.getNPC(requiredNPCId)
                    prereqNPCName = prereqNPC?.name ?: "Unknown NPC"
                    break
                }
            }
        }

        val npcName = npc.name ?: "Unknown NPC"
        var dialogTitle = npc.requirementsNotMetTitle
        if (dialogTitle.isNullOrBlank()) {
            dialogTitle = currentPage?.title?.takeUnless { it.isBlank() } ?: "Requirements Not Met"
        }

        var dialogContent: String? = npc.npcPrerequisiteFailureMessage?.takeUnless { it.isBlank() }
        if (dialogContent == null) {
            dialogContent = currentPage?.content?.takeUnless { it.isBlank() }
        }
        if (dialogContent.isNullOrBlank()) {
            dialogContent = "You must talk to {prereqNPC} first before speaking with {npc}!"
        }
        dialogContent = dialogContent.replace("{prereqNPC}", prereqNPCName).replace("{npc}", npcName)

        commandBuilder.set("#NPCName.TextSpans", DialogTextFormatter.format(npcName))
        commandBuilder.set("#DialogTitle.TextSpans", DialogTextFormatter.format(dialogTitle))
        commandBuilder.set("#DialogContent.TextSpans", DialogTextFormatter.format(dialogContent))
        commandBuilder.set("#PreviousButton.Visible", false)
        commandBuilder.set("#NextButton.Visible", false)
        commandBuilder.set("#CloseButton.Visible", true)
        val closeButtonText = currentPage?.closeButtonText?.takeUnless { it.isBlank() } ?: "Close"
        commandBuilder.set("#CloseButton.Text", DialogTextFormatter.stripFormatting(closeButtonText))
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Action", "close"), false)
        for (i in 1..6) {
            commandBuilder.set("#AnswerButton$i.Visible", false)
        }
    }

    private fun buildFinishedPage(npc: NPC, commandBuilder: UICommandBuilder, eventBuilder: UIEventBuilder) {
        val currentPage = npc.getOrCreateFinishedPage()
        val currentNPCName = npc.name ?: "Unknown NPC"

        var finishedTitle = currentPage.title?.takeUnless { it.isBlank() }
        if (finishedTitle == null) {
            finishedTitle = npc.requirementsNotMetTitle?.takeUnless { it.isBlank() }
        }
        if (finishedTitle == null) {
            finishedTitle = npc.requirementPage?.title?.takeUnless { it.isBlank() }
        }
        if (finishedTitle.isNullOrBlank()) {
            finishedTitle = "Interaction Finished"
        }

        var dialogContent = currentPage.content?.takeUnless { it.isBlank() }
        if (dialogContent == null) {
            dialogContent = npc.npcPrerequisiteFailureMessage?.takeUnless { it.isBlank() }
        }
        if (dialogContent == null) {
            dialogContent = npc.requirementPage?.content?.takeUnless { it.isBlank() }
        }
        if (dialogContent.isNullOrBlank()) {
            dialogContent = "You have already completed this interaction."
        }

        commandBuilder.set("#NPCName.TextSpans", DialogTextFormatter.format(currentNPCName))
        commandBuilder.set("#DialogTitle.TextSpans", DialogTextFormatter.format(finishedTitle))
        commandBuilder.set("#DialogContent.TextSpans", DialogTextFormatter.format(dialogContent))
        commandBuilder.set("#PreviousButton.Visible", false)
        commandBuilder.set("#NextButton.Visible", false)
        commandBuilder.set("#CloseButton.Visible", true)
        commandBuilder.set("#CustomButton1.Visible", false)
        commandBuilder.set("#CustomButton2.Visible", false)

        var closeButtonText = currentPage.closeButtonText?.takeUnless { it.isBlank() }
        if (closeButtonText == null) {
            closeButtonText = npc.requirementPage?.closeButtonText?.takeUnless { it.isBlank() }
        }
        if (closeButtonText.isNullOrBlank()) {
            closeButtonText = "Close"
        }
        commandBuilder.set("#CloseButton.Text", DialogTextFormatter.stripFormatting(closeButtonText))
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Action", "close"), false)
        for (i in 1..6) {
            commandBuilder.set("#AnswerButton$i.Visible", false)
        }
    }

    /**
     * Renders the dialog page content into the UI.
     *
     * If the parsed content contains no [Clickable] segments, the existing plain-text path is
     * preserved exactly: a single [DialogTextFormatter]-formatted [Message] is set on
     * `#DialogContent.TextSpans` and `#ClickableElements` remains hidden. This guarantees
     * zero regression for pages without markdown syntax.
     *
     * When at least one [Clickable] segment is present, the content is rendered as an ordered
     * inline sequence inside `#ClickableElements` (LayoutMode: Left, wrapping):
     * - [PlainText] segments -> a [Label] node whose `TextSpans` is set via [DialogTextFormatter].
     *   Consecutive plain-text segments are joined with [Message.join] into a single Label to
     *   avoid spurious inline breaks between adjacent text runs (Issue 3a fix).
     * - [Clickable] LINK segments -> a [TextButton] bound with `Action=clickableLinkOpen` and
     *   `ClickableIndex=<N>`. Assumption A1 (client-side `Message.link`) failed in live testing —
     *   this fallback uses a server-handled event that re-parses the segment and opens the URL
     *   or displays it to the player (Issue 2 fix).
     * - [Clickable] COMMAND segments -> a [TextButton] bound with `Action=clickableConfirm` and
     *   `ClickableIndex=<N>` where N is the 0-based index among ALL [Clickable] segments.
     *
     * [DialogTextFormatter.format] is applied to each button label so `{#color}text{/}` tags
     * render correctly (Issue 3b fix). TextSpans is set on the TextButton node after creation.
     *
     * Index convention: `clickableIndex` counts ALL [Clickable] segments (LINK and COMMAND)
     * in document order. Both [handleClickableConfirm] and [handleClickableLinkOpen] use the
     * same counter when resolving the clicked segment server-side via re-parse.
     */
    private fun renderDialogContent(
        commandBuilder: UICommandBuilder,
        eventBuilder: UIEventBuilder,
        content: String
    ) {
        val segments = DialogMarkdownParser.parse(content)
        val hasClickable = segments.any { it is Clickable }

        if (!hasClickable) {
            commandBuilder.set("#DialogContent.TextSpans", DialogTextFormatter.format(content))
            commandBuilder.set("#ClickableElements.Visible", false)
            commandBuilder.set("#DialogContent.Visible", true)
            return
        }

        commandBuilder.set("#DialogContent.Visible", false)
        commandBuilder.set("#ClickableElements.Visible", true)
        commandBuilder.clear("#ClickableElements")

        // One LayoutMode:Left row per newline inside the LayoutMode:Top #ClickableElements group.
        // Both LINK and COMMAND segments become TextButtons — Message.link() corrupts TextSpans rendering,
        // so all interactivity is driven by server events.
        // linkIndex counts only LINK segments; commandIndex counts only COMMAND segments.
        // commandBuilder.set(path.TextSpans, message) works on inline-created nodes (confirmed by
        // pure-text lines rendering correctly), so TextSpans are set in a second pass after appendInline.
        val lines = content.split("\n")
        var lineIndex = 0
        var linkIndex = 0
        var commandIndex = 0

        for (line in lines) {
            val lineSegments = DialogMarkdownParser.parse(line)
            val lineId = "DLine$lineIndex"

            if (lineSegments.isEmpty() || lineSegments.all { it is PlainText && (it as PlainText).text.isBlank() }) {
                commandBuilder.appendInline("#ClickableElements",
                    "Group #${lineId}Sp { LayoutMode: Left; Anchor: (Height: 8); }")
                lineIndex++
                continue
            }

            // First pass: build the inline child-node definitions.
            // Adjacent PlainText segments are collapsed into one Label node.
            // LINK → blue TextButton; COMMAND → green TextButton.
            // Text is left empty here; TextSpans are set in the second pass via commandBuilder.set().
            val childDefs = StringBuilder()
            var textNodeIdx = 0
            var linkNodeIdx = 0
            var cmdNodeIdx = 0
            var pendingText = false

            for (seg in lineSegments) {
                when (seg) {
                    is PlainText -> if (!pendingText) {
                        childDefs.append("Label #${lineId}P$textNodeIdx { Style: (TextColor: #ffffff(1), FontSize: 14); } ")
                        pendingText = true
                    }
                    is Clickable -> {
                        if (pendingText) { textNodeIdx++; pendingText = false }
                        when (seg.kind) {
                            ClickableKind.LINK ->
                                childDefs.append(
                                    "TextButton #${lineId}L$linkNodeIdx { Text: \"\"; Anchor: (Height: 20); " +
                                    "Style: (Default: (Background: (Color: #00000000), LabelStyle: (TextColor: #aaddff(1), FontSize: 14)), " +
                                    "Hovered: (Background: (Color: #00000000), LabelStyle: (TextColor: #cceeff(1), FontSize: 14))); } "
                                ).also { linkNodeIdx++ }
                            ClickableKind.COMMAND ->
                                childDefs.append(
                                    "TextButton #${lineId}C$cmdNodeIdx { Text: \"\"; Anchor: (Height: 20); " +
                                    "Style: (Default: (Background: (Color: #00000000), LabelStyle: (TextColor: #aaffaa(1), FontSize: 14)), " +
                                    "Hovered: (Background: (Color: #00000000), LabelStyle: (TextColor: #ccffcc(1), FontSize: 14))); } "
                                ).also { cmdNodeIdx++ }
                        }
                    }
                }
            }

            commandBuilder.appendInline("#ClickableElements",
                "Group #$lineId { LayoutMode: Left; Anchor: (Height: 22); $childDefs}")

            // Second pass: set TextSpans and event bindings.
            // Consecutive PlainText segments are joined into one Message before being set on the Label.
            val textBuf = mutableListOf<Message>()
            textNodeIdx = 0; linkNodeIdx = 0; cmdNodeIdx = 0

            fun flushText() {
                if (textBuf.isEmpty()) return
                val joined = if (textBuf.size == 1) textBuf[0] else Message.join(*textBuf.toTypedArray())
                commandBuilder.set("#$lineId #${lineId}P$textNodeIdx.TextSpans", joined)
                textNodeIdx++
                textBuf.clear()
            }

            for (seg in lineSegments) {
                when (seg) {
                    is PlainText -> textBuf.add(DialogTextFormatter.format(seg.text))
                    is Clickable -> {
                        flushText()
                        when (seg.kind) {
                            ClickableKind.LINK -> {
                                commandBuilder.set(
                                    "#$lineId #${lineId}L$linkNodeIdx.TextSpans",
                                    DialogTextFormatter.format(seg.label)
                                )
                                eventBuilder.addEventBinding(
                                    CustomUIEventBindingType.Activating,
                                    "#$lineId #${lineId}L$linkNodeIdx",
                                    EventData.of("Action", "clickableLinkOpen")
                                        .append("ClickableIndex", linkIndex.toString()),
                                    false
                                )
                                linkNodeIdx++; linkIndex++
                            }
                            ClickableKind.COMMAND -> {
                                commandBuilder.set(
                                    "#$lineId #${lineId}C$cmdNodeIdx.TextSpans",
                                    DialogTextFormatter.format(seg.label)
                                )
                                eventBuilder.addEventBinding(
                                    CustomUIEventBindingType.Activating,
                                    "#$lineId #${lineId}C$cmdNodeIdx",
                                    EventData.of("Action", "clickableConfirm")
                                        .append("ClickableIndex", commandIndex.toString()),
                                    false
                                )
                                cmdNodeIdx++; commandIndex++
                            }
                        }
                    }
                }
            }
            flushText()
            lineIndex++
        }
    }

    private fun buildNormalPage(npc: NPC, commandBuilder: UICommandBuilder, eventBuilder: UIEventBuilder) {
        val capturedPageId = currentPageId
        val currentPage: DialogPage? = when {
            REQUIREMENT_PAGE_ID == capturedPageId -> null
            capturedPageId != null -> npc.getPage(capturedPageId)
            else -> npc.getFirstPage()
        }

        if (currentPage == null) {
            commandBuilder.set("#NPCName.TextSpans", DialogTextFormatter.format(npc.name))
            commandBuilder.set("#DialogTitle.TextSpans", DialogTextFormatter.format(npc.name))
            commandBuilder.set("#DialogContent.TextSpans", DialogTextFormatter.format("No dialog content available."))
            return
        }

        val allPages: List<DialogPage> = npc.pages
        var currentPageIndex = -1
        for (i in allPages.indices) {
            if (allPages[i].pageId == currentPage.pageId) {
                currentPageIndex = i
                break
            }
        }

        commandBuilder.set("#NPCName.TextSpans", DialogTextFormatter.format(npc.name))
        commandBuilder.set("#DialogTitle.TextSpans", DialogTextFormatter.format(
            currentPage.title?.takeUnless { it.isBlank() } ?: npc.displayTitle
        ))
        val dialogContent = currentPage.content ?: ""
        renderDialogContent(commandBuilder, eventBuilder, dialogContent)

        var answerIndex = 0
        for (answer in currentPage.answers) {
            if (answerIndex < 6) {
                val buttonRef = "#AnswerButton${answerIndex + 1}"
                commandBuilder.set("$buttonRef.Text", DialogTextFormatter.stripFormatting(answer.text ?: ""))
                commandBuilder.set("$buttonRef.Visible", true)
                eventBuilder.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    buttonRef,
                    EventData.of("Action", "answer").append("AnswerId", answer.answerId.toString()),
                    false
                )
                answerIndex++
            }
        }
        for (i in answerIndex until 6) {
            commandBuilder.set("#AnswerButton${i + 1}.Visible", false)
        }

        val hasPrevious = currentPageIndex > 0
        val hasNext = currentPageIndex >= 0 && currentPageIndex < allPages.size - 1
        val enablePrevious = currentPage.isEnablePreviousButton
        if (hasPrevious && enablePrevious) {
            commandBuilder.set("#PreviousButton.Visible", true)
            val prevText = currentPage.previousButtonText?.takeUnless { it.isBlank() } ?: "Previous"
            commandBuilder.set("#PreviousButton.Text", DialogTextFormatter.stripFormatting(prevText))
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#PreviousButton", EventData.of("Action", "previous"), false)
        } else {
            commandBuilder.set("#PreviousButton.Visible", false)
        }

        if (hasNext) {
            commandBuilder.set("#NextButton.Visible", true)
            val nextText = currentPage.nextButtonText?.takeUnless { it.isBlank() } ?: "Next"
            commandBuilder.set("#NextButton.Text", DialogTextFormatter.stripFormatting(nextText))
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#NextButton", EventData.of("Action", "next"), false)
        } else {
            commandBuilder.set("#NextButton.Visible", false)
        }

        val isLastPage = currentPageIndex >= 0 && currentPageIndex == allPages.size - 1
        val canClose = !npc.isPreventCloseUntilLastPage || isLastPage
        commandBuilder.set("#CloseButton.Visible", canClose)
        if (canClose) {
            val closeText = currentPage.closeButtonText?.takeUnless { it.isBlank() } ?: "Close"
            commandBuilder.set("#CloseButton.Text", DialogTextFormatter.stripFormatting(closeText))
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Action", "close"), false)
        }

        if (currentPage.isEnableCustomButton1) {
            commandBuilder.set("#CustomButton1.Visible", true)
            val cb1Text = currentPage.customButton1Text?.takeUnless { it.isBlank() } ?: "Custom Button 1"
            commandBuilder.set("#CustomButton1.Text", DialogTextFormatter.stripFormatting(cb1Text))
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CustomButton1", EventData.of("Action", "custom1"), false)
        } else {
            commandBuilder.set("#CustomButton1.Visible", false)
        }

        if (currentPage.isEnableCustomButton2) {
            commandBuilder.set("#CustomButton2.Visible", true)
            val cb2Text = currentPage.customButton2Text?.takeUnless { it.isBlank() } ?: "Custom Button 2"
            commandBuilder.set("#CustomButton2.Text", DialogTextFormatter.stripFormatting(cb2Text))
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CustomButton2", EventData.of("Action", "custom2"), false)
        } else {
            commandBuilder.set("#CustomButton2.Visible", false)
        }
    }

    override fun handleDataEvent(ref: Ref<EntityStore>, store: Store<EntityStore>, data: DialogPageData) {
        if (processingEvent) return
        processingEvent = true
        try {
            super.handleDataEvent(ref, store, data)
            val player = store.getComponent(ref, Player.getComponentType()) as? Player ?: return
            if (data.Action == null) return

            when (data.Action) {
                "answer" -> handleAnswer(player, data, store)
                "next" -> handleNext(player, store)
                "previous" -> handlePrevious(player)
                "close" -> handleClose(player, store)
                "custom1" -> handleCustomButton1(player, store)
                "custom2" -> handleCustomButton2(player, store)
                "clickableConfirm" -> handleClickableConfirm(player, data, ref, store)
                "clickableLinkOpen" -> handleClickableLinkOpen(player, data)
            }
        } finally {
            processingEvent = false
        }
    }

    private fun handleClose(player: Player, store: Store<EntityStore>) {
        if (FINISHED_PAGE_ID == currentPageId) {
            close()
            return
        }
        if (REQUIREMENT_PAGE_ID == currentPageId) {
            val npc = plugin.getNPCManager()?.getNPC(npcId)
            var closeCmd: String? = null
            if (npc != null) {
                val requirementPage = npc.requirementPage
                if (requirementPage != null) {
                    checkButtonRequirementsAndRewards(player, requirementPage, "close")
                    if (!requirementPage.closeButtonCommand.isNullOrBlank()) {
                        closeCmd = requirementPage.closeButtonCommand
                    }
                }
            }
            close()
            if (closeCmd != null) {
                executeCommandDeferred(player, closeCmd, store)
            }
            return
        }

        val npc = plugin.getNPCManager()?.getNPC(npcId)
        if (npc == null) {
            close()
            return
        }
        val allPages: List<DialogPage> = npc.pages
        var currentPageIndex = -1
        for (i in allPages.indices) {
            if (allPages[i].pageId == currentPageId) {
                currentPageIndex = i
                break
            }
        }
        val isLastPage = currentPageIndex >= 0 && currentPageIndex == allPages.size - 1
        val canClose = !npc.isPreventCloseUntilLastPage || isLastPage
        if (!canClose) return

        val pageId = currentPageId ?: return
        val currentPage = npc.getPage(pageId)
        var closeCmd: String? = null
        if (currentPage != null) {
            if (!checkButtonRequirementsAndRewards(player, currentPage, "close")) return
            if (currentPage.isCloseButtonLast) {
                val questHandler = plugin.getQuestHandler()
                if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                    questHandler.markInteractionAsFinished(playerRef.uuid, npcId)
                }
            }
            if (!currentPage.closeButtonCommand.isNullOrBlank()) {
                closeCmd = currentPage.closeButtonCommand
            }
        }
        close()
        if (closeCmd != null) {
            executeCommandDeferred(player, closeCmd, store)
        }
    }

    private fun handleAnswer(player: Player, data: DialogPageData, store: Store<EntityStore>) {
        if (data.AnswerId.isNullOrBlank()) return
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val capturedPageId = currentPageId
        val currentPage = if (capturedPageId != null) npc.getPage(capturedPageId) else npc.getFirstPage()
        if (currentPage == null) return
        try {
            val answerId = UUID.fromString(data.AnswerId)
            val answer: DialogAnswer? = currentPage.answers.firstOrNull { it.answerId == answerId }
            if (answer != null) {
                val answerCmd = answer.command?.takeUnless { it.isBlank() }
                if (answer.nextPageId != null) {
                    if (answerCmd != null) {
                        executeCommand(player, answerCmd)
                    }
                    currentPageId = answer.nextPageId
                    rebuild()
                } else {
                    close()
                    if (answerCmd != null) {
                        executeCommandDeferred(player, answerCmd, store)
                    }
                }
            }
        } catch (e: IllegalArgumentException) {
            (plugin.logger.at(Level.WARNING).withCause(e) as HytaleLogger.Api).log("Invalid answer ID")
        }
    }

    private fun executeCommand(player: Player, command: String) {
        executeDialogCommand(plugin, player, playerRef, command)
    }

    private fun executeCommandDeferred(player: Player, command: String, store: Store<EntityStore>) {
        executeDialogCommandDeferred(plugin, player, playerRef, command, store)
    }

    /**
     * Handles the `clickableConfirm` action emitted when a player clicks a COMMAND-type
     * clickable element rendered by [renderDialogContent].
     *
     * Security note (T-06-03): the command string is never taken from the client payload.
     * Instead, [data.ClickableIndex] is used only to look up the clicked element by re-parsing
     * the current page's content fresh via [DialogMarkdownParser] (Pitfall 4: no stale cache).
     * A forged or stale index that does not resolve to a [ClickableKind.COMMAND] segment
     * returns silently — no command is executed.
     *
     * Index convention: [ClickableIndex] is the 0-based index among ALL [Clickable] segments
     * in document order (both LINK and COMMAND share the `clickableIndex` counter in
     * [renderDialogContent]). The guard `segment.kind != COMMAND` ensures only COMMAND
     * segments proceed to the confirm modal.
     */
    private fun handleClickableConfirm(
        player: Player,
        data: DialogPageData,
        ref: Ref<EntityStore>,
        store: Store<EntityStore>
    ) {
        val index = data.ClickableIndex?.toIntOrNull() ?: return
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val capturedPageId = currentPageId ?: return
        val page = npc.getPage(capturedPageId) ?: return
        // Re-parse fresh (Pitfall 4). commandIndex counts only COMMAND segments, matching
        // the commandIndex counter in renderDialogContent — so filter to COMMAND only here.
        val commandSegments = DialogMarkdownParser.parse(page.content)
            .filterIsInstance<Clickable>()
            .filter { it.kind == ClickableKind.COMMAND }
        val segment = commandSegments.getOrNull(index) ?: return
        val target = segment.target
        // Use the markdown title as the confirmation message when provided;
        // fall back to the visible label so the player always sees something meaningful.
        val confirmMessage = segment.title ?: segment.label
        val confirmPage = NPCDialogCommandConfirmPage(playerRef, confirmMessage) {
            executeCommandDeferred(player, target, store)
        }
        player.pageManager.openCustomPage(ref, store, confirmPage)
    }

    private fun handleClickableLinkOpen(player: Player, data: DialogPageData) {
        val index = data.ClickableIndex?.toIntOrNull() ?: return
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val capturedPageId = currentPageId ?: return
        val page = npc.getPage(capturedPageId) ?: return
        val linkSegments = DialogMarkdownParser.parse(page.content)
            .filterIsInstance<Clickable>()
            .filter { it.kind == ClickableKind.LINK }
        val segment = linkSegments.getOrNull(index) ?: return
        playerRef.sendMessage(
            Message.join(
                Message.raw("Link: ").color("#aaddff"),
                Message.raw(segment.target).color("#ffffff")
            )
        )
    }

    private fun handleNext(player: Player, store: Store<EntityStore>) {
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        if (REQUIREMENT_PAGE_ID == currentPageId) {
            val requirementPage = npc.requirementPage
            val questHandler = plugin.getQuestHandler()
            if (requirementPage != null) {
                if (!checkButtonRequirementsAndRewards(player, requirementPage, "next")) return
                if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                    questHandler.recordNPCInteraction(playerRef.uuid, npcId)
                }
            } else {
                if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                    questHandler.recordNPCInteraction(playerRef.uuid, npcId)
                }
            }
            val firstPage = npc.getFirstPage()
            if (firstPage != null) {
                currentPageId = firstPage.pageId
                rebuild()
            } else {
                close()
            }
            return
        }

        val pageId = currentPageId ?: return
        val currentPage = npc.getPage(pageId) ?: return
        if (!checkButtonRequirementsAndRewards(player, currentPage, "next")) return

        if (currentPage.isNextButtonLast) {
            val questHandler = plugin.getQuestHandler()
            if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                questHandler.markInteractionAsFinished(playerRef.uuid, npcId)
            }
            val nextCmd = currentPage.nextButtonCommand?.takeUnless { it.isBlank() }
            close()
            if (nextCmd != null) {
                executeCommandDeferred(player, nextCmd, store)
            }
            return
        }

        val hasNextCommand = !currentPage.nextButtonCommand.isNullOrBlank()
        val allPages: List<DialogPage> = npc.pages
        if (allPages.isEmpty()) return
        var currentPageIndex = -1
        for (i in allPages.indices) {
            if (allPages[i].pageId == currentPageId) {
                currentPageIndex = i
                break
            }
        }
        val hasNextPage = currentPageIndex >= 0 && currentPageIndex < allPages.size - 1
        if (hasNextCommand && !hasNextPage) {
            val nextCmd = currentPage.nextButtonCommand ?: return
            close()
            executeCommandDeferred(player, nextCmd, store)
        } else if (hasNextPage) {
            currentPageId = allPages[currentPageIndex + 1].pageId
            if (hasNextCommand) {
                val nextCmd = currentPage.nextButtonCommand ?: return
                close()
                executeCommandDeferred(player, nextCmd, store)
            } else {
                rebuild()
            }
        }
    }

    private fun checkButtonRequirementsAndRewards(player: Player, page: DialogPage, buttonName: String): Boolean {
        val questHandler = plugin.getQuestHandler()
        if (questHandler == null || !questHandler.isQuestSystemAvailable()) return true
        if (!questHandler.checkButtonRequirements(player, page, buttonName)) return false
        questHandler.giveButtonRewards(player, page, buttonName)
        return true
    }

    private fun handleCustomButton1(player: Player, store: Store<EntityStore>) {
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val pageId = currentPageId ?: return
        val currentPage = npc.getPage(pageId) ?: return
        if (!checkButtonRequirementsAndRewards(player, currentPage, "customButton1")) return
        if (currentPage.isCustomButton1Last) {
            val questHandler = plugin.getQuestHandler()
            if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                questHandler.markInteractionAsFinished(playerRef.uuid, npcId)
            }
        }
        val cmd1 = currentPage.customButton1Command?.takeUnless { it.isBlank() }
        close()
        if (cmd1 != null) {
            executeCommandDeferred(player, cmd1, store)
        }
    }

    private fun handleCustomButton2(player: Player, store: Store<EntityStore>) {
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val pageId = currentPageId ?: return
        val currentPage = npc.getPage(pageId) ?: return
        if (!checkButtonRequirementsAndRewards(player, currentPage, "customButton2")) return
        if (currentPage.isCustomButton2Last) {
            val questHandler = plugin.getQuestHandler()
            if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                questHandler.markInteractionAsFinished(playerRef.uuid, npcId)
            }
        }
        val cmd2 = currentPage.customButton2Command?.takeUnless { it.isBlank() }
        close()
        if (cmd2 != null) {
            executeCommandDeferred(player, cmd2, store)
        }
    }

    private fun handlePrevious(player: Player) {
        val npc = plugin.getNPCManager()?.getNPC(npcId) ?: return
        val pageId = currentPageId ?: return
        val currentPage = npc.getPage(pageId) ?: return
        if (!checkButtonRequirementsAndRewards(player, currentPage, "previous")) return
        if (currentPage.isPreviousButtonLast) {
            val questHandler = plugin.getQuestHandler()
            if (questHandler != null && questHandler.isQuestSystemAvailable()) {
                questHandler.markInteractionAsFinished(playerRef.uuid, npcId)
            }
            close()
            return
        }
        val allPages: List<DialogPage> = npc.pages
        if (allPages.isEmpty()) return
        var currentPageIndex = -1
        for (i in allPages.indices) {
            if (allPages[i].pageId == currentPageId) {
                currentPageIndex = i
                break
            }
        }
        if (currentPageIndex > 0) {
            currentPageId = allPages[currentPageIndex - 1].pageId
            rebuild()
        }
    }
}

class DialogPageData {
    var Action: String? = null
    var AnswerId: String? = null
    var ClickableIndex: String? = null

    companion object {
        val CODEC: BuilderCodec<DialogPageData> = BuilderCodec.builder(DialogPageData::class.java) { DialogPageData() }
            .addField(
                KeyedCodec("Action", Codec.STRING),
                { d, v -> (d as DialogPageData).Action = v as? String },
                { d -> (d as DialogPageData).Action }
            )
            .addField(
                KeyedCodec("AnswerId", Codec.STRING),
                { d, v -> (d as DialogPageData).AnswerId = v as? String },
                { d -> (d as DialogPageData).AnswerId }
            )
            .addField(
                KeyedCodec("ClickableIndex", Codec.STRING),
                { d, v -> (d as DialogPageData).ClickableIndex = v as? String },
                { d -> (d as DialogPageData).ClickableIndex }
            )
            .build()
    }
}
