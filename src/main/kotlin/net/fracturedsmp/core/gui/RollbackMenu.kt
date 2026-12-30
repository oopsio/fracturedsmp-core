package net.fracturedsmp.core.gui

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.ui.GuiMenu
import net.fracturedsmp.core.util.Items
import net.fracturedsmp.core.util.SoundFx
import net.fracturedsmp.core.util.Text
import net.fracturedsmp.core.util.Text.sendBad
import net.fracturedsmp.core.util.Text.sendGood
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import java.util.UUID

class RollbackPlayersMenu(
    private val plugin: FracturedCore,
    player: Player
) : GuiMenu(player, "<${Text.INFO}><bold>Inventory Rollback</bold>", 6) {

    override fun build() {
        fillBorder()
        val slots = innerSlots()
        val uuids = plugin.rollbacks.playersWithSnapshots()

        uuids.take(slots.size).forEachIndexed { idx, uuid ->
            val offline = Bukkit.getOfflinePlayer(uuid)
            val count = plugin.rollbacks.getSnapshots(uuid).size
            set(
                slots[idx],
                Items.skullOffline(
                    uuid,
                    "<${Text.LIGHT}>${offline.name ?: uuid.toString().take(8)}",
                    "<${Text.MUTED}>Backups: <${Text.INFO}>$count",
                    "<${Text.ACCENT}>Click to open"
                )
            ) { RollbackDetailMenu(plugin, player, uuid).open() }
        }

        set(
            45, Items.make(
                Material.CLOCK,
                "<${Text.GOOD}>Snapshot All Online",
                "<${Text.MUTED}>Capture current state of all players"
            )
        ) {
            val n = plugin.rollbacks.captureAll("Manual Snapshot")
            player.sendGood("Captured $n snapshots.")
            SoundFx.success(player)
            refresh()
        }

        set(49, Items.backButton("Admin Panel")) { AdminMainMenu(plugin, player).open() }
    }
}

class RollbackDetailMenu(
    private val plugin: FracturedCore,
    player: Player,
    private val targetUuid: UUID
) : GuiMenu(player, "<${Text.INFO}><bold>Snapshots</bold> <${Text.DARK}>• <${Text.LIGHT}>${Bukkit.getOfflinePlayer(targetUuid).name ?: "Player"}", 5) {

    override fun build() {
        fillBorder()
        val snaps = plugin.rollbacks.getSnapshots(targetUuid)
        val slots = innerSlots()

        snaps.take(slots.size).forEachIndexed { idx, snap ->
            set(
                slots[idx],
                Items.make(
                    Material.CHEST,
                    "<${Text.ACCENT}>#${idx + 1} <${Text.LIGHT}>${snap.timestamp}",
                    "<${Text.MUTED}>Reason: <${Text.INFO}>${snap.reason}",
                    "<${Text.MUTED}>HP: ${snap.health.toInt()} | Food: ${snap.foodLevel} | Lvl: ${snap.level}",
                    "<${Text.MUTED}>XYZ: ${snap.location.blockX}, ${snap.location.blockY}, ${snap.location.blockZ}",
                    "",
                    "<${Text.GOOD}>Click to restore to online player"
                )
            ) {
                val target = Bukkit.getPlayer(targetUuid)
                if (target == null) {
                    player.sendBad("Player must be online to restore inventory.")
                    SoundFx.error(player)
                } else {
                    plugin.rollbacks.restore(target, snap)
                    player.sendGood("Restored ${target.name} to snapshot ${snap.timestamp}!")
                    target.sendGood("Your inventory was restored by an admin.")
                    SoundFx.success(player)
                }
            }
        }

        set(40, Items.backButton("Rollback Players")) { RollbackPlayersMenu(plugin, player).open() }
    }
}

