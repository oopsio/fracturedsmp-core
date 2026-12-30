package net.fracturedsmp.core.ui

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.input.DialogInput
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.fracturedsmp.core.util.Text
import net.kyori.adventure.text.event.ClickCallback
import org.bukkit.entity.Player
import java.time.Duration

object Dialogs {

    private fun callbackOptions(): ClickCallback.Options =
        ClickCallback.Options.builder()
            .uses(1)
            .lifetime(Duration.ofMinutes(5))
            .build()

    fun textInput(
        player: Player,
        title: String,
        description: String,
        label: String,
        initial: String = "",
        maxLength: Int = 64,
        multiline: Boolean = false,
        onCancel: (() -> Unit)? = null,
        onSubmit: (String) -> Unit
    ) {
        val inputKey = "value"
        val input = DialogInput.text(inputKey, Text.parse(label))
            .initial(initial)
            .maxLength(maxLength)
            .width(if (multiline) 320 else 240)
            .apply {
                if (multiline) {
                    multiline(io.papermc.paper.registry.data.dialog.input.TextDialogInput.MultilineOptions.create(8, 120))
                }
            }
            .build()

        val confirmBtn = ActionButton.builder(Text.parse("<${Text.GOOD}>Confirm"))
            .tooltip(Text.parse("<${Text.MUTED}>Save & submit"))
            .action(
                DialogAction.customClick(
                    { view, _ ->
                        val text = view.getText(inputKey) ?: ""
                        onSubmit(text.trim())
                    },
                    callbackOptions()
                )
            )
            .build()

        val cancelBtn = ActionButton.builder(Text.parse("<${Text.BAD}>Cancel"))
            .tooltip(Text.parse("<${Text.MUTED}>Go back"))
            .action(
                DialogAction.customClick(
                    { _, _ -> onCancel?.invoke() },
                    callbackOptions()
                )
            )
            .build()

        val dialog = Dialog.create { builder ->
            builder.empty()
                .base(
                    DialogBase.builder(Text.parse(title))
                        .body(listOf(DialogBody.plainMessage(Text.parse("<${Text.MUTED}>$description"))))
                        .inputs(listOf(input))
                        .build()
                )
                .type(DialogType.confirmation(confirmBtn, cancelBtn))
        }

        player.showDialog(dialog)
    }

    fun confirm(
        player: Player,
        title: String,
        description: String,
        yesLabel: String = "<${Text.GOOD}>Yes",
        noLabel: String = "<${Text.BAD}>No",
        onNo: (() -> Unit)? = null,
        onYes: () -> Unit
    ) {
        val yesBtn = ActionButton.builder(Text.parse(yesLabel))
            .action(DialogAction.customClick({ _, _ -> onYes() }, callbackOptions()))
            .build()

        val noBtn = ActionButton.builder(Text.parse(noLabel))
            .action(DialogAction.customClick({ _, _ -> onNo?.invoke() }, callbackOptions()))
            .build()

        val dialog = Dialog.create { builder ->
            builder.empty()
                .base(
                    DialogBase.builder(Text.parse(title))
                        .body(listOf(DialogBody.plainMessage(Text.parse("<${Text.MUTED}>$description"))))
                        .build()
                )
                .type(DialogType.confirmation(yesBtn, noBtn))
        }

        player.showDialog(dialog)
    }

    fun numberInput(
        player: Player,
        title: String,
        description: String,
        label: String,
        initial: Int,
        min: Int = 0,
        max: Int = 10000,
        onCancel: (() -> Unit)? = null,
        onSubmit: (Int) -> Unit
    ) {
        textInput(
            player = player,
            title = title,
            description = "$description\n<${Text.INFO}>Range: $min – $max",
            label = label,
            initial = initial.toString(),
            maxLength = 12,
            onCancel = onCancel
        ) { raw ->
            val parsed = raw.toIntOrNull()
            if (parsed == null || parsed !in min..max) {
                player.sendMessage(Text.parse("${Text.PREFIX}<${Text.BAD}>Please enter a valid number between $min and $max."))
                onCancel?.invoke()
                return@textInput
            }
            onSubmit(parsed)
        }
    }
}

