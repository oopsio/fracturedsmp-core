package net.fracturedsmp.core.gui

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.ui.Dialogs
import net.fracturedsmp.core.ui.GuiMenu
import net.fracturedsmp.core.util.Items
import net.fracturedsmp.core.util.SoundFx
import net.fracturedsmp.core.util.Text
import net.fracturedsmp.core.util.Text.sendGood
import net.fracturedsmp.core.util.Text.sendWarn
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.attribute.Attribute
import org.bukkit.entity.Player

class PlayersMenu(
    private val plugin: FracturedCore,
    player: Player
) : GuiMenu(player, "<${Text.BAD}><bold>Players & Moderation</bold>", 6) {

    override fun build() {
        fillBorder()
        val slots = innerSlots()
        val online = Bukkit.getOnlinePlayers().toList()

        online.take(slots.size).forEachIndexed { idx, target ->
            val team = plugin.teams.getPlayerTeam(target.uniqueId)
            val badges = buildList {
                if (plugin.mod.isMuted(target.uniqueId)) add("<${Text.ACCENT}>Muted")
                if (plugin.mod.isVcMuted(target.uniqueId)) add("<${Text.BAD}>VC Muted")
                if (plugin.voice.isConnected(target.uniqueId)) add("<${Text.GOOD}>VC")
                if (plugin.mod.isFrozen(target.uniqueId)) add("<${Text.INFO}>Frozen")
                if (plugin.mod.isVanished(target.uniqueId)) add("<${Text.PURPLE}>Vanished")
                if (plugin.perms.isTrusted(target.uniqueId)) add("<${Text.GOOD}>Trusted")
            }
            set(
                slots[idx],
                Items.skull(
                    target,
                    "<${Text.LIGHT}>${target.name}",
                    "<${Text.MUTED}>HP: <${Text.BAD}>${target.health.toInt()} <${Text.DARK}>• <${Text.MUTED}>Food: <${Text.ACCENT}>${target.foodLevel}",
                    "<${Text.MUTED}>Team: ${team?.displayName ?: "None"}",
                    if (badges.isNotEmpty()) badges.joinToString(" <${Text.DARK}>| ") else "<${Text.MUTED}>No flags",
                    "",
                    "<${Text.ACCENT}>Click to manage player"
                )
            ) { PlayerActionMenu(plugin, player, target).open() }
        }

        set(
            45, Items.make(
                Material.LIME_DYE,
                "<${Text.GOOD}>Pardon Player",
                "<${Text.MUTED}>Unban & remove from blacklist"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.GOOD}>Pardon Player",
                "Enter the username to unban / un-blacklist.",
                "Username",
                "",
                16,
                onCancel = { PlayersMenu(plugin, player).open() }
            ) { name ->
                if (name.isNotBlank()) {
                    plugin.mod.pardonByName(name)
                    player.sendGood("Pardoned <#f8fafc>$name<${Text.GOOD}>!")
                    SoundFx.success(player)
                }
                PlayersMenu(plugin, player).open()
            }
        }

        set(
            47, Items.toggle("Vanish (Me)", plugin.mod.isVanished(player.uniqueId), "Hide yourself from non-staff", onMat = Material.GLASS)
        ) {
            val now = plugin.mod.toggleVanish(player)
            if (now) SoundFx.toggleOn(player) else SoundFx.toggleOff(player)
            player.sendGood("Vanish ${if (now) "enabled" else "disabled"}.")
            refresh()
        }

        set(49, Items.backButton("Admin Panel")) { AdminMainMenu(plugin, player).open() }
    }
}

class PlayerActionMenu(
    private val plugin: FracturedCore,
    player: Player,
    private val target: Player
) : GuiMenu(player, "<${Text.LIGHT}><bold>${target.name}</bold> <${Text.DARK}>• <${Text.BAD}>Actions", 5) {

    override fun build() {
        fillBorder()

        set(4, Items.skull(target, "<${Text.LIGHT}><bold>${target.name}</bold>", "<${Text.MUTED}>HP: ${target.health.toInt()} | Food: ${target.foodLevel}"))

        set(10, Items.make(Material.GOLDEN_APPLE, "<${Text.GOOD}>Heal", "<${Text.MUTED}>Restore full health")) {
            val max = target.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0
            target.health = max
            target.fireTicks = 0
            player.sendGood("Healed ${target.name}.")
            SoundFx.success(player)
        }

        set(11, Items.make(Material.COOKED_BEEF, "<${Text.ACCENT}>Feed", "<${Text.MUTED}>Restore hunger & saturation")) {
            target.foodLevel = 20
            target.saturation = 20f
            player.sendGood("Fed ${target.name}.")
            SoundFx.success(player)
        }

        set(12, Items.make(Material.GLISTERING_MELON_SLICE, "<${Text.INFO}>Set Health", "<${Text.ACCENT}>Click to edit")) {
            Dialogs.numberInput(
                player, "<${Text.INFO}>Set Health: ${target.name}", "Health in half-hearts (20 = 10 hearts).",
                "Health", target.health.toInt(), 1, 200,
                onCancel = { PlayerActionMenu(plugin, player, target).open() }
            ) { hp ->
                val max = target.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0
                target.health = hp.toDouble().coerceAtMost(max)
                SoundFx.success(player)
                PlayerActionMenu(plugin, player, target).open()
            }
        }

        set(13, Items.make(Material.CHEST, "<${Text.ACCENT}>InvSee", "<${Text.MUTED}>Inspect live inventory")) {
            player.openInventory(target.inventory)
        }

        set(14, Items.make(Material.ENDER_CHEST, "<${Text.PURPLE}>EnderSee", "<${Text.MUTED}>Inspect live enderchest")) {
            player.openInventory(target.enderChest)
        }

        set(15, Items.make(Material.ENDER_PEARL, "<${Text.INFO}>TP To Player")) {
            player.teleport(target.location)
            SoundFx.success(player)
        }

        set(16, Items.make(Material.CHORUS_FRUIT, "<${Text.INFO}>TP Here")) {
            target.teleport(player.location)
            player.sendGood("Teleported ${target.name} to you.")
            SoundFx.success(player)
        }

        set(19, Items.toggle("Chat Mute", plugin.mod.isMuted(target.uniqueId), "Per-player chat mute")) {
            val now = plugin.mod.toggleMute(target.uniqueId)
            if (now) SoundFx.toggleOn(player) else SoundFx.toggleOff(player)
            refresh()
        }

        set(20, Items.toggle("Voice Mute", plugin.mod.isVcMuted(target.uniqueId), "Per-player voice chat mute", onMat = Material.NOTE_BLOCK)) {
            val now = plugin.mod.toggleVcMute(target.uniqueId)
            if (now) SoundFx.toggleOn(player) else SoundFx.toggleOff(player)
            refresh()
        }

        set(21, Items.toggle("Freeze", plugin.mod.isFrozen(target.uniqueId), "Lock movement & actions", onMat = Material.PACKED_ICE)) {
            val now = plugin.mod.toggleFreeze(target.uniqueId)
            if (now) SoundFx.toggleOn(player) else SoundFx.toggleOff(player)
            refresh()
        }

        set(22, Items.toggle("Vanish", plugin.mod.isVanished(target.uniqueId), "Hide from non-staff", onMat = Material.GLASS)) {
            val now = plugin.mod.toggleVanish(target)
            if (now) SoundFx.toggleOn(player) else SoundFx.toggleOff(player)
            refresh()
        }

        set(23, Items.make(Material.LIGHTNING_ROD, "<${Text.ACCENT}>Smite", "<${Text.MUTED}>Cosmetic lightning strike")) {
            target.world.strikeLightningEffect(target.location)
            SoundFx.success(player)
        }

        set(24, Items.make(Material.BUCKET, "<${Text.BAD}>Clear Inventory")) {
            target.inventory.clear()
            player.sendWarn("Cleared ${target.name}'s inventory.")
            SoundFx.toggleOff(player)
        }

        set(25, Items.make(Material.BARRIER, "<${Text.BAD}><bold>Ban</bold>", "<${Text.MUTED}>Ban this player from the server")) {
            Dialogs.textInput(
                player, "<${Text.BAD}>Ban ${target.name}", "Enter the ban reason.", "Reason",
                "Eliminated by staff.", 120,
                onCancel = { PlayerActionMenu(plugin, player, target).open() }
            ) { reason ->
                plugin.mod.banPlayer(target, reason.ifBlank { "Banned by admin." })
                player.sendWarn("Banned ${target.name}.")
                PlayersMenu(plugin, player).open()
            }
        }

        set(31, Items.make(Material.BEDROCK, "<${Text.BAD}><bold>Blacklist</bold>", "<${Text.MUTED}>Permanently block this player")) {
            Dialogs.textInput(
                player, "<${Text.BAD}>Blacklist ${target.name}", "Block this player permanently.", "Reason",
                "Blacklisted from Fractured SMP.", 120,
                onCancel = { PlayerActionMenu(plugin, player, target).open() }
            ) { reason ->
                plugin.mod.blacklistPlayer(target, reason.ifBlank { "Blacklisted." })
                player.sendWarn("Blacklisted ${target.name}.")
                PlayersMenu(plugin, player).open()
            }
        }

        set(40, Items.backButton("Players")) { PlayersMenu(plugin, player).open() }
    }
}

