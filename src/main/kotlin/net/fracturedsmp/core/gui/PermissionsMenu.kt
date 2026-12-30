package net.fracturedsmp.core.gui

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.ui.Dialogs
import net.fracturedsmp.core.ui.GuiMenu
import net.fracturedsmp.core.util.Items
import net.fracturedsmp.core.util.SoundFx
import net.fracturedsmp.core.util.Text
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player

class PermissionsMenu(
    private val plugin: FracturedCore,
    player: Player
) : GuiMenu(player, "<${Text.PURPLE}><bold>Access & Trusted</bold>", 6) {

    override fun build() {
        fillBorder()
        val nodes = plugin.perms.allNodes().entries.toList()
        val slots = innerSlots()

        nodes.take(21).forEachIndexed { idx, (key, node) ->
            set(
                slots[idx],
                Items.make(
                    Material.PAPER,
                    "<${Text.INFO}>$key",
                    "<${Text.MUTED}>Access: <${Text.LIGHT}>$node",
                    "",
                    "<${Text.ACCENT}>Click to edit"
                )
            ) {
                Dialogs.textInput(
                    player,
                    "<${Text.PURPLE}>Edit Permission: $key",
                    "Enter the permission node for this feature.",
                    "Permission Node",
                    node,
                    64,
                    onCancel = { PermissionsMenu(plugin, player).open() }
                ) { next ->
                    if (next.isNotBlank()) {
                        plugin.perms.setNode(key, next)
                        SoundFx.success(player)
                    }
                    PermissionsMenu(plugin, player).open()
                }
            }
        }

        set(
            40, Items.make(
                Material.EMERALD,
                "<${Text.GOOD}><bold>Trusted Players</bold>",
                "<${Text.MUTED}>Players who can always talk and join",
                "<${Text.MUTED}>Count: <${Text.LIGHT}>${plugin.perms.trustedUuids().size}",
                "",
                "<${Text.ACCENT}>Click to open"
            )
        ) { TrustedPlayersMenu(plugin, player).open() }

        set(49, Items.backButton("Admin Panel")) { AdminMainMenu(plugin, player).open() }
    }
}

class TrustedPlayersMenu(
    private val plugin: FracturedCore,
    player: Player
) : GuiMenu(player, "<${Text.GOOD}><bold>Trusted Players</bold>", 6) {

    override fun build() {
        fillBorder()
        val slots = innerSlots()
        val online = Bukkit.getOnlinePlayers().toList()

        online.take(slots.size).forEachIndexed { idx, target ->
            val trusted = plugin.perms.isTrusted(target.uniqueId)
            set(
                slots[idx],
                Items.skull(
                    target,
                    "${if (trusted) "<${Text.GOOD}>" else "<${Text.MUTED}>"}${target.name}",
                    "<${Text.MUTED}>Trusted: ${if (trusted) "<${Text.GOOD}>YES" else "<${Text.BAD}>NO"}",
                    if (target.isOp) "<${Text.ACCENT}>Always trusted" else "<${Text.ACCENT}>Click to toggle"
                )
            ) {
                val now = plugin.perms.toggleTrusted(target.uniqueId)
                if (now) SoundFx.toggleOn(player) else SoundFx.toggleOff(player)
                refresh()
            }
        }

        set(49, Items.backButton("Permissions")) { PermissionsMenu(plugin, player).open() }
    }
}

