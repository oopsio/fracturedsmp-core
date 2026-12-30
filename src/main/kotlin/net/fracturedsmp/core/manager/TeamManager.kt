package net.fracturedsmp.core.manager

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.util.Text
import net.fracturedsmp.core.util.YamlStore
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import java.util.UUID

data class SmpTeam(
    val id: String,
    var displayName: String,
    var color: NamedTextColor = NamedTextColor.AQUA,
    var kitId: String = "",
    var friendlyFire: Boolean = false,
    val members: MutableSet<UUID> = mutableSetOf()
)

class TeamManager(private val plugin: FracturedCore) {
    private val store = YamlStore(plugin, "teams.yml")
    private val teams = linkedMapOf<String, SmpTeam>()

    private val palette = listOf(
        NamedTextColor.RED, NamedTextColor.BLUE, NamedTextColor.GREEN,
        NamedTextColor.YELLOW, NamedTextColor.AQUA, NamedTextColor.LIGHT_PURPLE,
        NamedTextColor.GOLD, NamedTextColor.WHITE
    )

    init {
        load()
    }

    fun reload() {
        store.reload()
        load()
    }

    private fun load() {
        teams.clear()
        val sec = store.config.getConfigurationSection("teams") ?: return
        for (id in sec.getKeys(false)) {
            val s = sec.getConfigurationSection(id) ?: continue
            val colorName = s.getString("color", "AQUA") ?: "AQUA"
            val color = NamedTextColor.NAMES.value(colorName.lowercase()) ?: NamedTextColor.AQUA
            val members = s.getStringList("members")
                .mapNotNull { runCatching { UUID.fromString(it) }.getOrNull() }
                .toMutableSet()
            teams[id.lowercase()] = SmpTeam(
                id = id.lowercase(),
                displayName = s.getString("displayName", id) ?: id,
                color = color,
                kitId = s.getString("kitId", "") ?: "",
                friendlyFire = s.getBoolean("friendlyFire", false),
                members = members
            )
        }
        syncAllScoreboards()
    }

    fun save() {
        val cfg = store.config
        cfg.set("teams", null)
        for ((id, team) in teams) {
            cfg.set("teams.$id.displayName", team.displayName)
            cfg.set("teams.$id.color", team.color.toString())
            cfg.set("teams.$id.kitId", team.kitId)
            cfg.set("teams.$id.friendlyFire", team.friendlyFire)
            cfg.set("teams.$id.members", team.members.map { it.toString() })
        }
        store.save()
    }

    fun allTeams(): List<SmpTeam> = teams.values.toList()
    fun getTeam(id: String): SmpTeam? = teams[id.lowercase()]

    fun getPlayerTeam(uuid: UUID): SmpTeam? =
        teams.values.firstOrNull { uuid in it.members }

    fun createTeam(name: String, color: NamedTextColor? = null): SmpTeam {
        val id = name.lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        val chosenColor = color ?: palette[teams.size % palette.size]
        val team = SmpTeam(id, name, chosenColor)
        teams[id] = team
        syncTeamScoreboard(team)
        save()
        return team
    }

    fun deleteTeam(id: String) {
        val team = teams.remove(id.lowercase()) ?: return
        val sb = Bukkit.getScoreboardManager().mainScoreboard
        sb.getTeam("f_${team.id}")?.unregister()
        save()
    }

    fun cycleColor(team: SmpTeam) {
        val idx = palette.indexOf(team.color)
        team.color = palette[(idx + 1) % palette.size]
        syncTeamScoreboard(team)
        save()
    }

    fun assignPlayer(uuid: UUID, team: SmpTeam) {
        teams.values.forEach { it.members.remove(uuid) }
        team.members.add(uuid)
        syncAllScoreboards()
        save()
    }

    fun removePlayer(uuid: UUID) {
        teams.values.forEach { it.members.remove(uuid) }
        syncAllScoreboards()
        save()
    }

    fun divideServer(teamCount: Int): Int {
        val count = teamCount.coerceIn(2, 16)
        while (teams.size < count) {
            createTeam("Team ${teams.size + 1}")
        }
        val activeTeams = teams.values.take(count)
        activeTeams.forEach { it.members.clear() }

        val players = Bukkit.getOnlinePlayers().shuffled()
        players.forEachIndexed { idx, player ->
            activeTeams[idx % activeTeams.size].members.add(player.uniqueId)
        }
        syncAllScoreboards()
        save()
        return players.size
    }

    fun giveTeamKit(team: SmpTeam): Int {
        if (team.kitId.isBlank()) return 0
        val kit = plugin.kits.getKit(team.kitId) ?: return 0
        var count = 0
        for (uuid in team.members) {
            val player = Bukkit.getPlayer(uuid) ?: continue
            if (plugin.kits.giveKit(player, kit, force = true)) count++
        }
        return count
    }

    fun refreshPlayerTag(player: Player) {
        val team = getPlayerTeam(player.uniqueId) ?: return
        val sb = Bukkit.getScoreboardManager().mainScoreboard
        val sbTeam = sb.getTeam("f_${team.id}") ?: syncTeamScoreboard(team)
        sbTeam.addEntry(player.name)
    }

    private fun syncAllScoreboards() {
        val sb = Bukkit.getScoreboardManager().mainScoreboard
        sb.teams.filter { it.name.startsWith("f_") }.forEach { it.unregister() }
        teams.values.forEach { syncTeamScoreboard(it) }
    }

    private fun syncTeamScoreboard(team: SmpTeam): org.bukkit.scoreboard.Team {
        val sb = Bukkit.getScoreboardManager().mainScoreboard
        val name = "f_${team.id}".take(16)
        val sbTeam = sb.getTeam(name) ?: sb.registerNewTeam(name)
        sbTeam.color(team.color)
        if (plugin.features.isEnabled(Feature.REC_MODE)) {
            sbTeam.prefix(Text.parse(""))
        } else {
            sbTeam.prefix(Text.parse("<${team.color.asHexString()}>[${team.displayName}] "))
        }
        sbTeam.setAllowFriendlyFire(team.friendlyFire)
        for (uuid in team.members) {
            val offline = Bukkit.getOfflinePlayer(uuid)
            offline.name?.let { sbTeam.addEntry(it) }
        }
        return sbTeam
    }
}

