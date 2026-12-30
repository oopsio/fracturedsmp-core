package net.fracturedsmp.core.gui

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.manager.Feature
import net.fracturedsmp.core.ui.Dialogs
import net.fracturedsmp.core.ui.GuiMenu
import net.fracturedsmp.core.util.BookHelper
import net.fracturedsmp.core.util.Items
import net.fracturedsmp.core.util.SoundFx
import net.fracturedsmp.core.util.Text
import net.fracturedsmp.core.util.Text.sendGood
import net.fracturedsmp.core.util.Text.sendWarn
import org.bukkit.Bukkit
import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.attribute.Attribute
import org.bukkit.entity.Player

class UtilitiesMenu(
    private val plugin: FracturedCore,
    player: Player
) : GuiMenu(player, "<${Text.ACCENT}><bold>Utilities & Recording</bold>", 6) {

    override fun build() {
        fillBorder()
        val f = plugin.features

        set(10, Items.toggle("Recording Mode", f.isEnabled(Feature.REC_MODE), "Keep chat quiet during events", onMat = Material.SPYGLASS)) {
            val now = f.toggle(Feature.REC_MODE)
            plugin.ranks.refreshAllVisuals()
            if (now) SoundFx.toggleOn(player) else SoundFx.toggleOff(player)
            refresh()
        }

        set(
            11, Items.make(
                Material.WRITABLE_BOOK,
                "<${Text.GOOD}>Edit Welcome Book",
                "<${Text.MUTED}>Shown to players when they join"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.GOOD}>Welcome Book",
                "Write the instructions shown to players when they join.",
                "Instructions",
                f.joinBookText,
                2000,
                multiline = true,
                onCancel = { UtilitiesMenu(plugin, player).open() }
            ) { text ->
                f.joinBookText = text
                player.sendGood("Saved Event Instructions book!")
                SoundFx.success(player)
                UtilitiesMenu(plugin, player).open()
            }
        }

        set(12, Items.make(Material.WRITTEN_BOOK, "<${Text.INFO}>Preview Instructions Book")) {
            player.closeInventory()
            BookHelper.openFor(plugin, player)
        }

        set(13, Items.make(Material.ENCHANTED_BOOK, "<${Text.ACCENT}>Send Book To All", "<${Text.MUTED}>Opens book for every online player")) {
            val n = BookHelper.openForAll(plugin)
            player.sendGood("Opened instructions book for $n players.")
            SoundFx.success(player)
        }

        set(19, Items.make(Material.ENDER_PEARL, "<${Text.INFO}>TP All Here")) {
            val n = plugin.spawns.teleportAll(player.location)
            player.sendGood("Teleported $n players to you.")
            SoundFx.success(player)
        }

        set(20, Items.make(Material.GOLDEN_APPLE, "<${Text.GOOD}>Heal All")) {
            Bukkit.getOnlinePlayers().forEach {
                val max = it.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0
                it.health = max
                it.fireTicks = 0
            }
            player.sendGood("Healed all online players.")
            SoundFx.success(player)
        }

        set(21, Items.make(Material.COOKED_BEEF, "<${Text.ACCENT}>Feed All")) {
            Bukkit.getOnlinePlayers().forEach {
                it.foodLevel = 20
                it.saturation = 20f
            }
            player.sendGood("Fed all online players.")
            SoundFx.success(player)
        }

        set(22, Items.make(Material.PAPER, "<${Text.INFO}>Clear Chat")) {
            repeat(100) { Bukkit.broadcast(Text.parse(" ")) }
            Bukkit.broadcast(Text.parse("${Text.PREFIX}<${Text.MUTED}>Chat has been cleared."))
            SoundFx.success(player)
        }

        set(23, Items.make(Material.CLOCK, "<${Text.PURPLE}>Backup All Inventories", "<${Text.MUTED}>Save a restore point for everyone")) {
            val n = plugin.rollbacks.captureAll("Admin Mass Snapshot")
            player.sendGood("Captured rollback snapshots for $n players.")
            SoundFx.success(player)
        }

        set(24, Items.make(Material.TNT, "<${Text.BAD}><bold>Clear ALL Inventories</bold>", "<${Text.MUTED}>Clears everyone's inventory!")) {
            Dialogs.confirm(
                player,
                "<${Text.BAD}>Clear ALL Inventories?",
                "This clears every online player's inventory.",
                onNo = { UtilitiesMenu(plugin, player).open() },
                onYes = {
                    Bukkit.getOnlinePlayers().forEach { it.inventory.clear() }
                    player.sendWarn("Cleared all online players' inventories.")
                    UtilitiesMenu(plugin, player).open()
                }
            )
        }

        set(28, Items.make(Material.SUNFLOWER, "<${Text.ACCENT}>Set Day")) {
            player.world.time = 1000L
            player.sendGood("Time set to Day.")
            SoundFx.success(player)
        }

        set(29, Items.make(Material.BLACK_WOOL, "<${Text.PURPLE}>Set Night")) {
            player.world.time = 13000L
            player.sendGood("Time set to Night.")
            SoundFx.success(player)
        }

        set(30, Items.make(Material.BLUE_ICE, "<${Text.INFO}>Clear Weather")) {
            player.world.setStorm(false)
            player.world.isThundering = false
            player.sendGood("Weather cleared.")
            SoundFx.success(player)
        }

        set(32, Items.make(Material.GRASS_BLOCK, "<${Text.GOOD}>Gamemode: Survival")) {
            player.gameMode = GameMode.SURVIVAL
            SoundFx.success(player)
        }
        set(33, Items.make(Material.BRICKS, "<${Text.ACCENT}>Gamemode: Creative")) {
            player.gameMode = GameMode.CREATIVE
            SoundFx.success(player)
        }
        set(34, Items.make(Material.FEATHER, "<${Text.INFO}>Gamemode: Spectator")) {
            player.gameMode = GameMode.SPECTATOR
            SoundFx.success(player)
        }

        set(49, Items.backButton("Admin Panel")) { AdminMainMenu(plugin, player).open() }
    }
}

