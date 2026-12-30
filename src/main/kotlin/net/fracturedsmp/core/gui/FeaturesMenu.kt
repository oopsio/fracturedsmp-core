package net.fracturedsmp.core.gui

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.manager.Feature
import net.fracturedsmp.core.ui.Dialogs
import net.fracturedsmp.core.ui.GuiMenu
import net.fracturedsmp.core.util.Items
import net.fracturedsmp.core.util.SoundFx
import net.fracturedsmp.core.util.Text
import org.bukkit.Material
import org.bukkit.entity.Player

class FeaturesMenu(
    private val plugin: FracturedCore,
    player: Player,
    private val page: Int = 0
) : GuiMenu(player, "<${Text.GOOD}><bold>Features</bold> <${Text.DARK}>• <${Text.MUTED}>Page ${page + 1}", 6) {

    override fun build() {
        fillBorder()
        val f = plugin.features
        val all = Feature.entries
        val slots = innerSlots()
        val perPage = 21
        val pageItems = all.drop(page * perPage).take(perPage)

        pageItems.forEachIndexed { idx, feat ->
            val enabled = f.isEnabled(feat)
            set(
                slots[idx],
                Items.toggle(
                    feat.displayName,
                    enabled,
                    feat.description,
                    onMat = feat.icon,
                    offMat = Material.GRAY_DYE
                )
            ) {
                val now = f.toggle(feat)
                if (now) SoundFx.toggleOn(player) else SoundFx.toggleOff(player)
                refresh()
            }
        }

        set(
            37, Items.make(
                Material.ENDER_EYE,
                "<${Text.INFO}>Death Radius: <${Text.LIGHT}>${f.deathMessageRadius.toInt()} blocks",
                "<${Text.MUTED}>0 = everyone, higher = nearby only",
                "<${Text.ACCENT}>Click to edit"
            )
        ) {
            Dialogs.numberInput(
                player,
                "<${Text.INFO}>Death Message Radius",
                "Distance in blocks where players see death messages and hear the sound. 0 = everyone.",
                "Blocks",
                f.deathMessageRadius.toInt(),
                0, 10000,
                onCancel = { FeaturesMenu(plugin, player, page).open() }
            ) { value ->
                f.deathMessageRadius = value.toDouble()
                SoundFx.success(player)
                FeaturesMenu(plugin, player, page).open()
            }
        }

        set(
            38, Items.make(
                Material.WITHER_ROSE,
                "<${Text.BAD}>Deathban Reason",
                "<${Text.MUTED}>Current: <${Text.LIGHT}>${f.deathbanReason.take(32)}",
                "<${Text.ACCENT}>Click to edit"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.BAD}>Deathban Reason",
                "Message shown to players banned on death.",
                "Reason",
                f.deathbanReason,
                160,
                onCancel = { FeaturesMenu(plugin, player, page).open() }
            ) { value ->
                if (value.isNotBlank()) f.deathbanReason = value
                SoundFx.success(player)
                FeaturesMenu(plugin, player, page).open()
            }
        }

        set(
            39, Items.make(
                Material.IRON_DOOR,
                "<${Text.ACCENT}>Server Lock Message",
                "<${Text.MUTED}>Edit the message shown when locked",
                "<${Text.ACCENT}>Click to edit"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.ACCENT}>Server Lock Message",
                "Shown to players when joining while the server is locked.",
                "Message",
                f.lockMessage,
                256,
                multiline = true,
                onCancel = { FeaturesMenu(plugin, player, page).open() }
            ) { value ->
                if (value.isNotBlank()) f.lockMessage = value
                SoundFx.success(player)
                FeaturesMenu(plugin, player, page).open()
            }
        }

        set(
            40, Items.make(
                Material.CLOCK,
                "<${Text.INFO}>Max Rollbacks: <${Text.LIGHT}>${f.maxRollbacksPerPlayer}",
                "<${Text.MUTED}>Saved backups kept per player",
                "<${Text.ACCENT}>Click to edit"
            )
        ) {
            Dialogs.numberInput(
                player,
                "<${Text.INFO}>Max Rollbacks Per Player",
                "How many inventory snapshots to keep per player.",
                "Amount",
                f.maxRollbacksPerPlayer,
                1, 50,
                onCancel = { FeaturesMenu(plugin, player, page).open() }
            ) { value ->
                f.maxRollbacksPerPlayer = value
                SoundFx.success(player)
                FeaturesMenu(plugin, player, page).open()
            }
        }

        if (page > 0) set(45, Items.prevPage()) { FeaturesMenu(plugin, player, page - 1).open() }
        set(49, Items.backButton("Admin Panel")) { AdminMainMenu(plugin, player).open() }
        if ((page + 1) * perPage < all.size) set(53, Items.nextPage()) { FeaturesMenu(plugin, player, page + 1).open() }
    }
}

