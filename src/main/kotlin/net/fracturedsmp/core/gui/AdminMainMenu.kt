package net.fracturedsmp.core.gui

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.manager.Feature
import net.fracturedsmp.core.ui.Dialogs
import net.fracturedsmp.core.ui.GuiMenu
import net.fracturedsmp.core.util.Items
import net.fracturedsmp.core.util.SoundFx
import net.fracturedsmp.core.util.Text
import net.fracturedsmp.core.util.Text.sendGood
import net.fracturedsmp.core.util.Text.sendWarn
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player

class AdminMainMenu(
    private val plugin: FracturedCore,
    player: Player
) : GuiMenu(player, "<${Text.PRIMARY}><bold>FRACTURED SMP</bold> <${Text.DARK}>• <${Text.LIGHT}>Admin Panel", 6) {

    override fun build() {
        fillBorder()

        val f = plugin.features
        val rec = f.isEnabled(Feature.REC_MODE)
        val lock = f.isEnabled(Feature.SERVER_LOCK)

        set(
            4, Items.make(
                Material.NETHER_STAR,
                "<${Text.PRIMARY}><bold>Fractured SMP</bold>",
                "<${Text.MUTED}>Event & Server Controls",
                "",
                "<${Text.MUTED}>Recording Mode: ${if (rec) "<${Text.GOOD}>On" else "<${Text.BAD}>Off"}",
                "<${Text.MUTED}>Server Lock: ${if (lock) "<${Text.ACCENT}>Locked" else "<${Text.GOOD}>Open"}"
            )
        )

        set(
            19, Items.make(
                Material.COMPARATOR,
                "<${Text.GOOD}><bold>Feature Toggles</bold>",
                "<${Text.MUTED}>Enable or disable any plugin feature",
                "<${Text.MUTED}>Edit death radius, sounds & messages",
                "",
                "<${Text.ACCENT}>Click to open"
            )
        ) { FeaturesMenu(plugin, player).open() }

        set(
            20, Items.make(
                Material.CHEST,
                "<${Text.ACCENT}><bold>Kits & Categories</bold>",
                "<${Text.MUTED}>Inventory, armor, offhand & enderchest",
                "<${Text.MUTED}>Cooldowns, one-time, death & random kits",
                "<${Text.MUTED}>Total kits: <${Text.LIGHT}>${plugin.kits.allKits().size}",
                "",
                "<${Text.ACCENT}>Click to open"
            )
        ) { KitsMenu(plugin, player).open() }

        set(
            21, Items.make(
                Material.WHITE_BANNER,
                "<${Text.INFO}><bold>Teams</bold>",
                "<${Text.MUTED}>Create teams, assign players, auto-divide",
                "<${Text.MUTED}>Custom team kits & friendly fire",
                "<${Text.MUTED}>Total teams: <${Text.LIGHT}>${plugin.teams.allTeams().size}",
                "",
                "<${Text.ACCENT}>Click to open"
            )
        ) { TeamsMenu(plugin, player).open() }

        set(
            22, Items.make(
                Material.SHIELD,
                "<${Text.BAD}><bold>Players & Moderation</bold>",
                "<${Text.MUTED}>Ban, blacklist, mute, freeze, vanish",
                "<${Text.MUTED}>Heal, feed, invsee, endersee, TP",
                "",
                "<${Text.ACCENT}>Click to open"
            )
        ) { PlayersMenu(plugin, player).open() }

        set(
            23, Items.make(
                Material.ENDER_PEARL,
                "<${Text.PURPLE}><bold>Spawns</bold>",
                "<${Text.MUTED}>Main spawn & custom event spawns",
                "<${Text.MUTED}>Teleport self or whole server",
                "",
                "<${Text.ACCENT}>Click to open"
            )
        ) { SpawnsMenu(plugin, player).open() }

        set(
            24, Items.make(
                Material.NAME_TAG,
                "<${Text.GOOD}><bold>Nicknames & Skins</bold>",
                "<${Text.MUTED}>Random name generator & custom nicks",
                "<${Text.MUTED}>Java username skins & nick skin pool",
                "",
                "<${Text.ACCENT}>Click to open"
            )
        ) { NickSkinMenu(plugin, player).open() }

        set(
            25, Items.make(
                Material.COMMAND_BLOCK,
                "<${Text.ACCENT}><bold>Utilities & Recording</bold>",
                "<${Text.MUTED}>Welcome book, announcements",
                "<${Text.MUTED}>Clear chat, world & teleport tools",
                "",
                "<${Text.ACCENT}>Click to open"
            )
        ) { UtilitiesMenu(plugin, player).open() }

        set(
            30, Items.make(
                Material.CLOCK,
                "<${Text.INFO}><bold>Inventory Rollback</bold>",
                "<${Text.MUTED}>Restore player inv, armor & enderchest",
                "<${Text.MUTED}>from death or manual snapshots",
                "",
                "<${Text.ACCENT}>Click to open"
            )
        ) { RollbackPlayersMenu(plugin, player).open() }

        set(
            31, Items.make(
                Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE,
                "<${Text.PURPLE}><bold>Ranks</bold>",
                "<${Text.MUTED}>Owner, Creator, Trusted, Player & more",
                "<${Text.MUTED}>Edit tags & what each rank can do",
                "",
                "<${Text.ACCENT}>Click to open"
            )
        ) { RanksMenu(plugin, player).open() }

        set(
            32, Items.make(
                Material.TRIPWIRE_HOOK,
                "<${Text.PURPLE}><bold>Access & Trusted</bold>",
                "<${Text.MUTED}>Edit who can use each feature",
                "<${Text.MUTED}>Choose trusted players",
                "",
                "<${Text.ACCENT}>Click to open"
            )
        ) { PermissionsMenu(plugin, player).open() }

        set(
            38, Items.toggle("Recording Mode", rec, "Keep chat quiet during events")
        ) {
            val now = f.toggle(Feature.REC_MODE)
            plugin.ranks.refreshAllVisuals()
            if (now) {
                SoundFx.toggleOn(player)
                player.sendGood("Recording Mode turned on.")
            } else {
                SoundFx.toggleOff(player)
                player.sendWarn("Recording Mode turned off.")
            }
            refresh()
        }

        set(
            40, Items.toggle("Server Lock", lock, "Only trusted players can join")
        ) {
            val now = f.toggle(Feature.SERVER_LOCK)
            if (now) {
                SoundFx.toggleOn(player)
                player.sendWarn("Server is now locked.")
            } else {
                SoundFx.toggleOff(player)
                player.sendGood("Server is now open.")
            }
            refresh()
        }

        set(
            42, Items.make(
                Material.PAPER,
                "<${Text.INFO}><bold>Announcement</bold>",
                "<${Text.MUTED}>Send a message to everyone",
                "",
                "<${Text.ACCENT}>Click to write"
            )
        ) {
            Dialogs.textInput(
                player = player,
                title = "<${Text.PRIMARY}>Announcement",
                description = "Write a message to send to everyone online.",
                label = "Message",
                maxLength = 256,
                onCancel = { AdminMainMenu(plugin, player).open() }
            ) { msg ->
                if (msg.isNotBlank()) {
                    Bukkit.broadcast(Text.parse("\n<${Text.PRIMARY}><bold>ANNOUNCEMENT</bold> <${Text.DARK}>» <${Text.LIGHT}>$msg\n"))
                    SoundFx.success(player)
                }
                AdminMainMenu(plugin, player).open()
            }
        }

        set(49, Items.closeButton()) { player.closeInventory() }
        set(
            53, Items.make(
                Material.RECOVERY_COMPASS,
                "<${Text.GOOD}>Reload",
                "<${Text.MUTED}>Refresh saved settings"
            )
        ) {
            plugin.reloadAll()
            SoundFx.success(player)
            player.sendGood("Settings reloaded.")
            refresh()
        }
    }
}

