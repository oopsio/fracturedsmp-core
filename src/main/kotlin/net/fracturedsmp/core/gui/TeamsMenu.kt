package net.fracturedsmp.core.gui

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.manager.SmpTeam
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

class TeamsMenu(
    private val plugin: FracturedCore,
    player: Player
) : GuiMenu(player, "<${Text.INFO}><bold>Teams Manager</bold>", 6) {

    override fun build() {
        fillBorder()
        val slots = innerSlots()
        val teams = plugin.teams.allTeams()

        teams.take(slots.size).forEachIndexed { idx, team ->
            val onlineCount = team.members.count { Bukkit.getPlayer(it) != null }
            set(
                slots[idx],
                Items.make(
                    Material.WHITE_BANNER,
                    "<${team.color.asHexString()}><bold>${team.displayName}</bold>",
                    "<${Text.MUTED}>Members: <${Text.LIGHT}>${team.members.size} ($onlineCount online)",
                    "<${Text.MUTED}>Kit: <${Text.INFO}>${team.kitId.ifBlank { "None" }}",
                    "<${Text.MUTED}>Friendly Fire: ${if (team.friendlyFire) "<${Text.BAD}>ON" else "<${Text.GOOD}>OFF"}",
                    "",
                    "<${Text.ACCENT}>Click to manage"
                )
            ) { TeamDetailMenu(plugin, player, team).open() }
        }

        set(
            45, Items.make(
                Material.ANVIL,
                "<${Text.GOOD}><bold>+ Create Team</bold>",
                "<${Text.MUTED}>Pick a name for the new team"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.GOOD}>Create Team",
                "Enter a name for the new team.",
                "Team Name",
                "",
                24,
                onCancel = { TeamsMenu(plugin, player).open() }
            ) { name ->
                if (name.isNotBlank()) {
                    val t = plugin.teams.createTeam(name)
                    player.sendGood("Created team ${t.displayName}!")
                    SoundFx.success(player)
                }
                TeamsMenu(plugin, player).open()
            }
        }

        set(
            47, Items.make(
                Material.COMPASS,
                "<${Text.ACCENT}><bold>Auto-Divide Server</bold>",
                "<${Text.MUTED}>Split all online players evenly",
                "<${Text.MUTED}>across N balanced teams"
            )
        ) {
            Dialogs.numberInput(
                player,
                "<${Text.ACCENT}>Auto-Divide Server",
                "How many teams should online players be divided into?",
                "Team Count",
                2,
                2, 16,
                onCancel = { TeamsMenu(plugin, player).open() }
            ) { count ->
                val divided = plugin.teams.divideServer(count)
                player.sendGood("Divided <${Text.LIGHT}>$divided<${Text.GOOD}> players across <${Text.LIGHT}>$count<${Text.GOOD}> teams!")
                SoundFx.success(player)
                TeamsMenu(plugin, player).open()
            }
        }

        set(49, Items.backButton("Admin Panel")) { AdminMainMenu(plugin, player).open() }
    }
}

class TeamDetailMenu(
    private val plugin: FracturedCore,
    player: Player,
    private val team: SmpTeam
) : GuiMenu(player, "<${team.color.asHexString()}><bold>${team.displayName}</bold>", 5) {

    override fun build() {
        fillBorder()

        set(
            10, Items.make(
                Material.PLAYER_HEAD,
                "<${Text.GOOD}>Assign Players",
                "<${Text.MUTED}>Add/remove online players",
                "<${Text.MUTED}>Current: ${team.members.size}"
            )
        ) { TeamAssignMenu(plugin, player, team).open() }

        set(
            12, Items.make(
                Material.WHITE_DYE,
                "<${team.color.asHexString()}>Cycle Color",
                "<${Text.MUTED}>Current: <${team.color.asHexString()}>${team.color}"
            )
        ) {
            plugin.teams.cycleColor(team)
            SoundFx.click(player)
            refresh()
        }

        set(
            14, Items.make(
                Material.CHEST,
                "<${Text.ACCENT}>Team Kit: <${Text.LIGHT}>${team.kitId.ifBlank { "None" }}",
                "<${Text.MUTED}>Click to assign a kit"
            )
        ) {
            val kits = plugin.kits.allKits()
            if (kits.isEmpty()) {
                player.sendWarn("No kits exist yet! Create one first.")
                SoundFx.error(player)
            } else {
                val cur = kits.indexOfFirst { it.id == team.kitId }
                val next = kits[(cur + 1) % kits.size]
                team.kitId = next.id
                plugin.teams.save()
                SoundFx.success(player)
                refresh()
            }
        }

        set(
            16, Items.make(
                Material.BEACON,
                "<${Text.GOOD}>Give Team Kit",
                "<${Text.MUTED}>Equip every online member with",
                "<${Text.MUTED}>${team.kitId.ifBlank { "(no kit set)" }}"
            )
        ) {
            val n = plugin.teams.giveTeamKit(team)
            player.sendGood("Gave team kit to $n member(s) of ${team.displayName}.")
            SoundFx.success(player)
        }

        set(
            20, Items.toggle("Friendly Fire", team.friendlyFire, "Allow teammates to hit each other", onMat = Material.IRON_SWORD)
        ) {
            team.friendlyFire = !team.friendlyFire
            plugin.teams.save()
            if (team.friendlyFire) SoundFx.toggleOn(player) else SoundFx.toggleOff(player)
            refresh()
        }

        set(
            24, Items.make(
                Material.TNT,
                "<${Text.BAD}><bold>Delete Team</bold>",
                "<${Text.MUTED}>Remove team & unassign members"
            )
        ) {
            Dialogs.confirm(
                player,
                "<${Text.BAD}>Delete Team?",
                "Delete team '${team.displayName}'?",
                onNo = { TeamDetailMenu(plugin, player, team).open() },
                onYes = {
                    plugin.teams.deleteTeam(team.id)
                    TeamsMenu(plugin, player).open()
                }
            )
        }

        set(40, Items.backButton("Teams")) { TeamsMenu(plugin, player).open() }
    }
}

class TeamAssignMenu(
    private val plugin: FracturedCore,
    player: Player,
    private val team: SmpTeam
) : GuiMenu(player, "<${Text.INFO}>Assign to ${team.displayName}", 5) {

    override fun build() {
        fillBorder()
        val slots = innerSlots()
        Bukkit.getOnlinePlayers().take(slots.size).forEachIndexed { idx, target ->
            val inTeam = target.uniqueId in team.members
            set(
                slots[idx],
                Items.skull(
                    target,
                    "${if (inTeam) "<${Text.GOOD}>" else "<${Text.MUTED}>"}${target.name}",
                    if (inTeam) "<${Text.GOOD}>In this team (click to remove)" else "<${Text.ACCENT}>Click to add to team"
                )
            ) {
                if (inTeam) {
                    plugin.teams.removePlayer(target.uniqueId)
                    SoundFx.toggleOff(player)
                } else {
                    plugin.teams.assignPlayer(target.uniqueId, team)
                    SoundFx.toggleOn(player)
                }
                refresh()
            }
        }
        set(40, Items.backButton("Team Details")) { TeamDetailMenu(plugin, player, team).open() }
    }
}

