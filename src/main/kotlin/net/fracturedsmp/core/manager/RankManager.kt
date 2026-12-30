package net.fracturedsmp.core.manager

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.util.Text
import net.fracturedsmp.core.util.YamlStore
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.permissions.PermissionAttachment
import java.util.UUID

data class SmpRank(
    val id: String,
    var displayName: String,
    var prefix: String = "",
    var color: NamedTextColor = NamedTextColor.WHITE,
    var priority: Int = 0,
    var isDefault: Boolean = false,
    val permissions: MutableList<String> = mutableListOf()
)

class RankManager(private val plugin: FracturedCore) {
    private val store = YamlStore(plugin, "ranks.yml")
    private val ranks = linkedMapOf<String, SmpRank>()
    private val playerRanks = mutableMapOf<UUID, String>()
    private val attachments = mutableMapOf<UUID, PermissionAttachment>()

    private val palette = listOf(
        NamedTextColor.WHITE, NamedTextColor.GRAY, NamedTextColor.AQUA,
        NamedTextColor.GREEN, NamedTextColor.YELLOW, NamedTextColor.GOLD,
        NamedTextColor.RED, NamedTextColor.LIGHT_PURPLE, NamedTextColor.BLUE
    )

    init {
        load()
    }

    fun reload() {
        store.reload()
        load()
        refreshAllPlayers()
    }

    private fun load() {
        ranks.clear()
        playerRanks.clear()
        val cfg = store.config

        val sec = cfg.getConfigurationSection("ranks")
        if (sec == null || sec.getKeys(false).isEmpty()) {
            seedDefaults()
        } else {
            for (id in sec.getKeys(false)) {
                val s = sec.getConfigurationSection(id) ?: continue
                val colorName = s.getString("color", "WHITE") ?: "WHITE"
                val color = NamedTextColor.NAMES.value(colorName.lowercase()) ?: NamedTextColor.WHITE
                ranks[id.lowercase()] = SmpRank(
                    id = id.lowercase(),
                    displayName = s.getString("displayName", id) ?: id,
                    prefix = s.getString("prefix", "") ?: "",
                    color = color,
                    priority = s.getInt("priority", 0),
                    isDefault = s.getBoolean("default", false),
                    permissions = s.getStringList("permissions").toMutableList()
                )
            }
        }

        val usersSec = cfg.getConfigurationSection("players")
        if (usersSec != null) {
            for (uuidStr in usersSec.getKeys(false)) {
                val uuid = runCatching { UUID.fromString(uuidStr) }.getOrNull() ?: continue
                val rankId = usersSec.getString(uuidStr) ?: continue
                if (rankId.lowercase() in ranks) {
                    playerRanks[uuid] = rankId.lowercase()
                }
            }
        }
    }

    private fun seedDefaults() {
        ranks["owner"] = SmpRank(
            id = "owner",
            displayName = "Owner",
            prefix = "<#ff5c6c><bold>OWNER</bold> <#475569>| ",
            color = NamedTextColor.RED,
            priority = 100,
            permissions = mutableListOf(
                "fractured.admin",
                "fractured.voice.bypass",
                "fractured.chat.bypass",
                "fractured.lock.bypass",
                "fractured.vanish.see",
                "fractured.kits.use",
                "fractured.nick.use",
                "fractured.skin.use",
                "fractured.teams.manage",
                "fractured.spawn.use",
                "fractured.rec.manage",
                "fractured.mod.use",
                "fractured.rollback.use"
            )
        )
        ranks["creator"] = SmpRank(
            id = "creator",
            displayName = "Creator",
            prefix = "<#c4b5fd><bold>CREATOR</bold> <#475569>| ",
            color = NamedTextColor.LIGHT_PURPLE,
            priority = 50,
            permissions = mutableListOf(
                "fractured.voice.bypass",
                "fractured.chat.bypass",
                "fractured.lock.bypass",
                "fractured.kits.use"
            )
        )
        ranks["trusted"] = SmpRank(
            id = "trusted",
            displayName = "Trusted",
            prefix = "<#5eead4><bold>TRUSTED</bold> <#475569>| ",
            color = NamedTextColor.AQUA,
            priority = 25,
            permissions = mutableListOf(
                "fractured.voice.bypass",
                "fractured.lock.bypass"
            )
        )
        ranks["player"] = SmpRank(
            id = "player",
            displayName = "Player",
            prefix = "",
            color = NamedTextColor.WHITE,
            priority = 0,
            isDefault = true,
            permissions = mutableListOf()
        )
        save()
    }

    fun save() {
        val cfg = store.config
        cfg.set("ranks", null)
        for ((id, rank) in ranks) {
            cfg.set("ranks.$id.displayName", rank.displayName)
            cfg.set("ranks.$id.prefix", rank.prefix)
            cfg.set("ranks.$id.color", rank.color.toString())
            cfg.set("ranks.$id.priority", rank.priority)
            cfg.set("ranks.$id.default", rank.isDefault)
            cfg.set("ranks.$id.permissions", rank.permissions)
        }
        cfg.set("players", null)
        for ((uuid, rankId) in playerRanks) {
            cfg.set("players.$uuid", rankId)
        }
        store.save()
    }

    fun allRanks(): List<SmpRank> = ranks.values.sortedByDescending { it.priority }
    fun getRank(id: String): SmpRank? = ranks[id.lowercase()]
    fun getDefaultRank(): SmpRank = ranks.values.firstOrNull { it.isDefault } ?: ranks.values.minBy { it.priority }

    fun getPlayerRank(uuid: UUID): SmpRank {
        val id = playerRanks[uuid]
        return (if (id != null) ranks[id] else null) ?: getDefaultRank()
    }

    fun createRank(name: String): SmpRank {
        val id = name.lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        val rank = SmpRank(
            id = id,
            displayName = name,
            prefix = "<#93c5fd><bold>${name.uppercase()}</bold> <#475569>| ",
            color = NamedTextColor.AQUA,
            priority = 10
        )
        ranks[id] = rank
        save()
        return rank
    }

    fun deleteRank(id: String): Boolean {
        val key = id.lowercase()
        val rank = ranks[key] ?: return false
        if (rank.isDefault || ranks.size <= 1) return false
        ranks.remove(key)
        playerRanks.entries.removeIf { it.value == key }
        save()
        refreshAllPlayers()
        return true
    }

    fun setDefault(rank: SmpRank) {
        ranks.values.forEach { it.isDefault = false }
        rank.isDefault = true
        save()
        refreshAllPlayers()
    }

    fun cycleColor(rank: SmpRank) {
        val idx = palette.indexOf(rank.color)
        rank.color = palette[(idx + 1) % palette.size]
        save()
        refreshAllVisuals()
    }

    fun addPermission(rank: SmpRank, perm: String) {
        val clean = perm.trim()
        if (clean.isNotEmpty() && clean !in rank.permissions) {
            rank.permissions.add(clean)
            save()
            refreshAllPermissions()
        }
    }

    fun removePermission(rank: SmpRank, perm: String) {
        rank.permissions.remove(perm)
        save()
        refreshAllPermissions()
    }

    fun assignPlayer(uuid: UUID, rank: SmpRank) {
        if (rank.isDefault) {
            playerRanks.remove(uuid)
        } else {
            playerRanks[uuid] = rank.id
        }
        save()
        Bukkit.getPlayer(uuid)?.let { applyToPlayer(it) }
    }

    fun applyToPlayer(player: Player) {
        applyPermissions(player)
        applyVisuals(player)
    }

    fun applyPermissions(player: Player) {
        clearAttachment(player.uniqueId)
        val rank = getPlayerRank(player.uniqueId)
        if (rank.permissions.isEmpty()) return
        val attachment = player.addAttachment(plugin)
        for (node in rank.permissions) {
            val value = !node.startsWith("-")
            val cleanNode = node.removePrefix("-")
            attachment.setPermission(cleanNode, value)
        }
        attachments[player.uniqueId] = attachment
        player.recalculatePermissions()
    }

    fun applyVisuals(player: Player) {
        val name = plugin.nicks.getDisplayOrReal(player)
        val recMode = plugin.features.isEnabled(Feature.REC_MODE)

        if (recMode) {
            val vanilla = Text.parse(name)
            player.displayName(vanilla)
            player.playerListName(vanilla)
            return
        }

        val rank = getPlayerRank(player.uniqueId)
        val display = if (rank.prefix.isNotBlank()) {
            Text.parse("${rank.prefix}<${rank.color.asHexString()}>$name")
        } else {
            Text.parse("<${rank.color.asHexString()}>$name")
        }
        player.displayName(display)
        player.playerListName(display)
    }

    fun clearAttachment(uuid: UUID) {
        val old = attachments.remove(uuid) ?: return
        Bukkit.getPlayer(uuid)?.removeAttachment(old)
    }

    fun refreshAllPermissions() {
        Bukkit.getOnlinePlayers().forEach { applyPermissions(it) }
    }

    fun refreshAllVisuals() {
        Bukkit.getOnlinePlayers().forEach { applyVisuals(it) }
    }

    fun refreshAllPlayers() {
        Bukkit.getOnlinePlayers().forEach { applyToPlayer(it) }
    }

    fun formatChatPrefix(player: Player): String {
        val name = plugin.nicks.getDisplayOrReal(player)
        if (plugin.features.isEnabled(Feature.REC_MODE)) return name
        val rank = getPlayerRank(player.uniqueId)
        return if (rank.prefix.isNotBlank()) {
            "${rank.prefix}<${rank.color.asHexString()}>$name"
        } else {
            "<${rank.color.asHexString()}>$name"
        }
    }
}

