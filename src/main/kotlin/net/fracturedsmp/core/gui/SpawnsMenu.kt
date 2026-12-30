package net.fracturedsmp.core.gui

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.ui.Dialogs
import net.fracturedsmp.core.ui.GuiMenu
import net.fracturedsmp.core.util.Items
import net.fracturedsmp.core.util.SoundFx
import net.fracturedsmp.core.util.Text
import net.fracturedsmp.core.util.Text.sendGood
import net.fracturedsmp.core.util.Text.sendWarn
import org.bukkit.Material
import org.bukkit.entity.Player

class SpawnsMenu(
    private val plugin: FracturedCore,
    player: Player
) : GuiMenu(player, "<${Text.PURPLE}><bold>Spawns Manager</bold>", 6) {

    override fun build() {
        fillBorder()

        set(
            4, Items.make(
                Material.BEACON,
                "<${Text.GOOD}><bold>Main Server Spawn</bold>",
                "<${Text.MUTED}>Left-Click: Teleport self",
                "<${Text.MUTED}>Right-Click: Teleport ALL",
                "<${Text.MUTED}>Shift-Click: Set to your location"
            )
        ) { event ->
            when {
                event.isShiftClick -> {
                    plugin.spawns.setMainSpawn(player.location)
                    player.sendGood("Main spawn updated to your location!")
                    SoundFx.success(player)
                }
                event.isRightClick -> {
                    val loc = plugin.spawns.getMainSpawn() ?: return@set
                    val n = plugin.spawns.teleportAll(loc)
                    player.sendGood("Teleported $n players to main spawn.")
                    SoundFx.success(player)
                }
                else -> {
                    plugin.spawns.teleportToMain(player)
                    SoundFx.success(player)
                }
            }
        }

        val custom = plugin.spawns.listCustomSpawns().entries.toList()
        val slots = innerSlots()
        custom.take(slots.size).forEachIndexed { idx, (name, loc) ->
            set(
                slots[idx],
                Items.make(
                    Material.ENDER_PEARL,
                    "<${Text.PURPLE}><bold>$name</bold>",
                    "<${Text.MUTED}>World: <${Text.LIGHT}>${loc.world?.name}",
                    "<${Text.MUTED}>XYZ: <${Text.INFO}>${loc.blockX}, ${loc.blockY}, ${loc.blockZ}",
                    "",
                    "<${Text.GOOD}>Left-Click: TP self",
                    "<${Text.INFO}>Right-Click: TP all here",
                    "<${Text.BAD}>Shift-Click: Delete"
                )
            ) { event ->
                when {
                    event.isShiftClick -> {
                        plugin.spawns.deleteCustomSpawn(name)
                        player.sendWarn("Deleted spawn '$name'.")
                        SoundFx.toggleOff(player)
                        refresh()
                    }
                    event.isRightClick -> {
                        val n = plugin.spawns.teleportAll(loc)
                        player.sendGood("Teleported $n players to '$name'.")
                        SoundFx.success(player)
                    }
                    else -> {
                        player.teleport(loc)
                        SoundFx.success(player)
                    }
                }
            }
        }

        set(
            45, Items.make(
                Material.ANVIL,
                "<${Text.GOOD}><bold>+ Add Custom Spawn</bold>",
                "<${Text.MUTED}>Saves your current location"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.PURPLE}>Create Custom Spawn",
                "Enter a name for this spawn location.",
                "Spawn Name",
                "",
                24,
                onCancel = { SpawnsMenu(plugin, player).open() }
            ) { name ->
                if (name.isNotBlank()) {
                    plugin.spawns.setCustomSpawn(name, player.location)
                    player.sendGood("Saved custom spawn '$name'!")
                    SoundFx.success(player)
                }
                SpawnsMenu(plugin, player).open()
            }
        }

        set(49, Items.backButton("Admin Panel")) { AdminMainMenu(plugin, player).open() }
    }
}

