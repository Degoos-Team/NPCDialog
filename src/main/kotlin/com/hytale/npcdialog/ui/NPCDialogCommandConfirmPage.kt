package com.hytale.npcdialog.ui

import com.hypixel.hytale.codec.Codec
import com.hypixel.hytale.codec.KeyedCodec
import com.hypixel.hytale.codec.builder.BuilderCodec
import com.hypixel.hytale.component.Ref
import com.hypixel.hytale.component.Store
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType
import com.hypixel.hytale.server.core.entity.entities.Player
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage
import com.hypixel.hytale.server.core.ui.builder.EventData
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder
import com.hypixel.hytale.server.core.universe.PlayerRef
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore
import com.hytale.npcdialog.NPCDialogPlugin
import com.hytale.npcdialog.util.DialogTextFormatter
import com.hytale.npcdialog.util.executeDialogCommandDeferred

/**
 * A modal confirmation page shown when a player clicks a COMMAND-type clickable element
 * in a dialog page. Displays the command text and offers Confirm / Cancel buttons.
 *
 * On Confirm: closes the modal, then executes the command as the clicking player
 * (deferred so the close packet is sent first — RESEARCH anti-pattern note, D-05).
 * On Cancel: closes the modal only; the underlying dialog page resurfaces automatically
 * because it remains the registered [InteractiveCustomUIPage] for the interaction (Pitfall 2).
 *
 * Command execution reuses the shared [executeDialogCommandDeferred] utility from
 * [com.hytale.npcdialog.util.CommandExecutor] (same player-selector replacement,
 * console-routing, and LuckPerms permission-grant flow as [NPCDialogViewPage]).
 */
class NPCDialogCommandConfirmPage(
    playerRef: PlayerRef,
    private val plugin: NPCDialogPlugin,
    private val command: String
) : InteractiveCustomUIPage<ConfirmPageData>(playerRef, CustomPageLifetime.CanDismiss, ConfirmPageData.CODEC) {

    override fun build(
        ref: Ref<EntityStore>,
        commandBuilder: UICommandBuilder,
        eventBuilder: UIEventBuilder,
        store: Store<EntityStore>
    ) {
        commandBuilder.append("Pages/NPCDialog_CommandConfirm.ui")
        commandBuilder.set("#CommandText.TextSpans", DialogTextFormatter.format(command))
        eventBuilder.addEventBinding(
            CustomUIEventBindingType.Activating,
            "#ConfirmButton",
            EventData.of("Action", "confirm"),
            false
        )
        eventBuilder.addEventBinding(
            CustomUIEventBindingType.Activating,
            "#CancelButton",
            EventData.of("Action", "cancel"),
            false
        )
    }

    override fun handleDataEvent(
        ref: Ref<EntityStore>,
        store: Store<EntityStore>,
        data: ConfirmPageData
    ) {
        super.handleDataEvent(ref, store, data)
        val player = store.getComponent(ref, Player.getComponentType()) as? Player ?: return
        when (data.Action) {
            "confirm" -> {
                // Close first so the close packet is sent before the command runs (RESEARCH anti-pattern note)
                close()
                executeDialogCommandDeferred(plugin, player, playerRef, command, store)
            }
            "cancel" -> {
                // Close only — dialog page resurfaces automatically (Pitfall 2)
                close()
            }
        }
    }
}

/**
 * Data object carrying the action payload from the confirm modal UI events.
 * Mirrors the [DialogPageData] companion CODEC pattern (Pitfall 3: explicit type annotation).
 */
class ConfirmPageData {
    var Action: String? = null

    companion object {
        val CODEC: BuilderCodec<ConfirmPageData> = BuilderCodec.builder(ConfirmPageData::class.java) { ConfirmPageData() }
            .addField(
                KeyedCodec("Action", Codec.STRING),
                { d, v -> (d as ConfirmPageData).Action = v as? String },
                { d -> (d as ConfirmPageData).Action }
            )
            .build()
    }
}
