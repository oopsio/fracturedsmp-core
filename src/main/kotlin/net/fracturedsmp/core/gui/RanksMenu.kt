package net.fracturedsmp.core.gui

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.manager.SmpRank
import net.fracturedsmp.core.ui.Dialogs
import net.fracturedsmp.core.ui.GuiMenu
import net.fracturedsmp.core.util.Items
import net.fracturedsmp.core.util.SoundFx
import net.fracturedsmp.core.util.Text
import net.fracturedsmp.core.util.Text.sendBad
import net.fracturedsmp.core.util.Text.sendGood
import net.fracturedsmp.core.util.Text.sendWarn
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player

class RanksMenu(
    private val plugin: FracturedCore,
    player: Player
) : GuiMenu(player, "<${Text.PURPLE}><bold>Ranks Manager</bold>", 6) {

    override fun build() {
        fillBorder()
        val slots = innerSlots()
        val all = plugin.ranks.allRanks()

        all.take(slots.size).forEachIndexed { idx, rank ->
            val preview = if (rank.prefix.isNotBlank()) "${rank.prefix}<${rank.color.asHexString()}>Steve" else "<${rank.color.asHexString()}>Steve (no prefix)"
            set(
                slots[idx],
                Items.make(
                    if (rank.isDefault) Material.NAME_TAG else Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE,
                    "<${rank.color.asHexString()}><bold>${rank.displayName}</bold>${if (rank.isDefault) " <${Text.GOOD}>(Default)" else ""}",
                    "<${Text.MUTED}>Preview: $preview",
                    "<${Text.MUTED}>Priority: <${Text.LIGHT}>${rank.priority}",
                    "<${Text.MUTED}>Permissions: <${Text.INFO}>${rank.permissions.size}",
                    "",
                    "<${Text.ACCENT}>Click to edit rank"
                )
            ) { RankDetailMenu(plugin, player, rank).open() }
        }

        set(
            45, Items.make(
                Material.ANVIL,
                "<${Text.GOOD}><bold>+ Create Rank</bold>",
                "<${Text.MUTED}>Pick a name for the new rank"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.PURPLE}>Create New Rank",
                "Enter a name for the new rank.",
                "Rank Name",
                "",
                24,
                onCancel = { RanksMenu(plugin, player).open() }
            ) { name ->
                if (name.isNotBlank()) {
                    val created = plugin.ranks.createRank(name)
                    player.sendGood("Created rank ${created.displayName}!")
                    SoundFx.success(player)
                    RankDetailMenu(plugin, player, created).open()
                } else {
                    RanksMenu(plugin, player).open()
                }
            }
        }

        set(49, Items.backButton("Admin Panel")) { AdminMainMenu(plugin, player).open() }
    }
}

class RankDetailMenu(
    private val plugin: FracturedCore,
    player: Player,
    private val rank: SmpRank
) : GuiMenu(player, "<${rank.color.asHexString()}><bold>Rank:</bold> <${Text.LIGHT}>${rank.displayName}", 5) {

    override fun build() {
        fillBorder()

        val preview = if (rank.prefix.isNotBlank()) "${rank.prefix}<${rank.color.asHexString()}>Steve" else "<${rank.color.asHexString()}>Steve (no prefix)"
        set(4, Items.make(Material.NAME_TAG, "<${rank.color.asHexString()}><bold>${rank.displayName}</bold>", "<${Text.MUTED}>Preview: $preview", "<${Text.MUTED}>Priority: ${rank.priority}"))

        set(
            10, Items.make(
                Material.OAK_SIGN,
                "<${Text.ACCENT}>Edit Prefix",
                "<${Text.MUTED}>Leave blank for no tag"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.ACCENT}>Prefix: ${rank.displayName}",
                "Leave blank for no tag.",
                "Prefix",
                rank.prefix,
                64,
                onCancel = { RankDetailMenu(plugin, player, rank).open() }
            ) { next ->
                rank.prefix = next
                plugin.ranks.save()
                plugin.ranks.refreshAllVisuals()
                SoundFx.success(player)
                RankDetailMenu(plugin, player, rank).open()
            }
        }

        set(
            11, Items.make(
                Material.WHITE_DYE,
                "<${rank.color.asHexString()}>Cycle Color",
                "<${Text.MUTED}>Current: <${rank.color.asHexString()}>${rank.color}"
            )
        ) {
            plugin.ranks.cycleColor(rank)
            SoundFx.click(player)
            refresh()
        }

        set(
            12, Items.make(
                Material.EXPERIENCE_BOTTLE,
                "<${Text.INFO}>Priority: <${Text.LIGHT}>${rank.priority}",
                "<${Text.ACCENT}>Click to edit"
            )
        ) {
            Dialogs.numberInput(
                player,
                "<${Text.INFO}>Rank Priority",
                "Higher priority sorts first in the menu.",
                "Priority",
                rank.priority,
                0, 1000,
                onCancel = { RankDetailMenu(plugin, player, rank).open() }
            ) { p ->
                rank.priority = p
                plugin.ranks.save()
                SoundFx.success(player)
                RankDetailMenu(plugin, player, rank).open()
            }
        }

        set(
            14, Items.make(
                Material.TRIPWIRE_HOOK,
                "<${Text.PURPLE}><bold>Permissions (${rank.permissions.size})</bold>",
                "<${Text.MUTED}>Add or remove permission nodes"
            )
        ) { RankPermissionsMenu(plugin, player, rank).open() }

        set(
            15, Items.make(
                Material.PLAYER_HEAD,
                "<${Text.GOOD}><bold>Assign Players</bold>",
                "<${Text.MUTED}>Click players to give this rank"
            )
        ) { RankAssignMenu(plugin, player, rank).open() }

        set(
            16, Items.toggle("Default Rank", rank.isDefault, "Given to players with no rank", onMat = Material.EMERALD)
        ) {
            plugin.ranks.setDefault(rank)
            SoundFx.toggleOn(player)
            refresh()
        }

        set(
            24, Items.make(
                Material.TNT,
                "<${Text.BAD}><bold>Delete Rank</bold>",
                if (rank.isDefault) "<${Text.BAD}>Cannot delete default rank" else "<${Text.MUTED}>Permanently remove this rank"
            )
        ) {
            if (rank.isDefault) {
                player.sendBad("Cannot delete the default rank.")
                SoundFx.error(player)
                return@set
            }
            Dialogs.confirm(
                player,
                "<${Text.BAD}>Delete Rank?",
                "Delete rank '${rank.displayName}'?",
                onNo = { RankDetailMenu(plugin, player, rank).open() },
                onYes = {
                    plugin.ranks.deleteRank(rank.id)
                    player.sendWarn("Deleted rank ${rank.displayName}.")
                    RanksMenu(plugin, player).open()
                }
            )
        }

        set(40, Items.backButton("Ranks")) { RanksMenu(plugin, player).open() }
    }
}

class RankPermissionsMenu(
    private val plugin: FracturedCore,
    player: Player,
    private val rank: SmpRank
) : GuiMenu(player, "<${Text.PURPLE}>Perms: <${Text.LIGHT}>${rank.displayName}", 6) {

    override fun build() {
        fillBorder()
        val slots = innerSlots()

        rank.permissions.take(slots.size).forEachIndexed { idx, perm ->
            set(
                slots[idx],
                Items.make(
                    Material.PAPER,
                    "<${Text.INFO}>$perm",
                    "<${Text.BAD}>Click to remove"
                )
            ) {
                plugin.ranks.removePermission(rank, perm)
                SoundFx.toggleOff(player)
                refresh()
            }
        }

        set(
            45, Items.make(
                Material.ANVIL,
                "<${Text.GOOD}>+ Add Access",
                "<${Text.MUTED}>Grant a feature to this rank"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.GOOD}>Add Access",
                "Enter what this rank should be able to use.",
                "Access",
                "",
                64,
                onCancel = { RankPermissionsMenu(plugin, player, rank).open() }
            ) { node ->
                if (node.isNotBlank()) {
                    plugin.ranks.addPermission(rank, node)
                    SoundFx.success(player)
                }
                RankPermissionsMenu(plugin, player, rank).open()
            }
        }

        set(49, Items.backButton("Rank Details")) { RankDetailMenu(plugin, player, rank).open() }
    }
}

class RankAssignMenu(
    private val plugin: FracturedCore,
    player: Player,
    private val rank: SmpRank
) : GuiMenu(player, "<${Text.GOOD}>Assign Rank: <${Text.LIGHT}>${rank.displayName}", 5) {

    override fun build() {
        fillBorder()
        val slots = innerSlots()
        Bukkit.getOnlinePlayers().take(slots.size).forEachIndexed { idx, target ->
            val current = plugin.ranks.getPlayerRank(target.uniqueId)
            val hasThis = current.id == rank.id
            set(
                slots[idx],
                Items.skull(
                    target,
                    "${if (hasThis) "<${Text.GOOD}>" else "<${Text.LIGHT}>"}${target.name}",
                    "<${Text.MUTED}>Current Rank: <${current.color.asHexString()}>${current.displayName}",
                    if (hasThis) "<${Text.GOOD}>Already has this rank" else "<${Text.ACCENT}>Click to assign"
                )
            ) {
                plugin.ranks.assignPlayer(target.uniqueId, rank)
                player.sendGood("Assigned ${rank.displayName} to ${target.name}!")
                SoundFx.success(player)
                refresh()
            }
        }
        set(40, Items.backButton("Rank Details")) { RankDetailMenu(plugin, player, rank).open() }
    }
}

