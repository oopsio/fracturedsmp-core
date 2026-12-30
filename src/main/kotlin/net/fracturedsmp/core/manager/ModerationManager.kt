package net.fracturedsmp.core.manager

import io.papermc.paper.ban.BanListType
import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.util.Text
import net.fracturedsmp.core.util.YamlStore
import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import java.util.UUID

class ModerationManager(private val plugin: FracturedCore) {
    private val store = YamlStore(plugin, "moderation.yml")

    private val mutedPlayers = mutableSetOf<UUID>()
    private val vcMutedPlayers = mutableSetOf<UUID>()
    private val frozenPlayers = mutableSetOf<UUID>()
    private val vanishedPlayers = mutableSetOf<UUID>()

    private val blacklistedUuids = mutableSetOf<UUID>()
    private val blacklistedIps = mutableSetOf<String>()
    private val blacklistedNames = mutableSetOf<String>()

    init {
        load()
    }

    fun reload() {
        store.reload()
        load()
    }

    private fun load() {
        mutedPlayers.clear()
        mutedPlayers.addAll(store.config.getStringList("muted").mapNotNull { runCatching { UUID.fromString(it) }.getOrNull() })

        vcMutedPlayers.clear()
        vcMutedPlayers.addAll(store.config.getStringList("vc_muted").mapNotNull { runCatching { UUID.fromString(it) }.getOrNull() })

        blacklistedUuids.clear()
        blacklistedUuids.addAll(store.config.getStringList("blacklist.uuids").mapNotNull { runCatching { UUID.fromString(it) }.getOrNull() })

        blacklistedIps.clear()
        blacklistedIps.addAll(store.config.getStringList("blacklist.ips"))

        blacklistedNames.clear()
        blacklistedNames.addAll(store.config.getStringList("blacklist.names").map { it.lowercase() })
    }

    private fun save() {
        store.config.set("muted", mutedPlayers.map { it.toString() })
        store.config.set("vc_muted", vcMutedPlayers.map { it.toString() })
        store.config.set("blacklist.uuids", blacklistedUuids.map { it.toString() })
        store.config.set("blacklist.ips", blacklistedIps.toList())
        store.config.set("blacklist.names", blacklistedNames.toList())
        store.save()
    }

    fun isMuted(uuid: UUID): Boolean = uuid in mutedPlayers

    fun toggleMute(uuid: UUID): Boolean {
        val added = if (uuid in mutedPlayers) {
            mutedPlayers.remove(uuid); false
        } else {
            mutedPlayers.add(uuid); true
        }
        save()
        return added
    }

    fun isVcMuted(uuid: UUID): Boolean = uuid in vcMutedPlayers

    fun toggleVcMute(uuid: UUID): Boolean {
        val added = if (uuid in vcMutedPlayers) {
            vcMutedPlayers.remove(uuid); false
        } else {
            vcMutedPlayers.add(uuid); true
        }
        save()
        return added
    }

    fun isFrozen(uuid: UUID): Boolean = uuid in frozenPlayers

    fun toggleFreeze(uuid: UUID): Boolean =
        if (uuid in frozenPlayers) {
            frozenPlayers.remove(uuid); false
        } else {
            frozenPlayers.add(uuid); true
        }

    fun isVanished(uuid: UUID): Boolean = uuid in vanishedPlayers

    fun toggleVanish(player: Player): Boolean {
        val nowVanished = if (player.uniqueId in vanishedPlayers) {
            vanishedPlayers.remove(player.uniqueId); false
        } else {
            vanishedPlayers.add(player.uniqueId); true
        }
        applyVanishState(player)
        return nowVanished
    }

    fun applyVanishState(target: Player) {
        val vanished = isVanished(target.uniqueId)
        for (viewer in Bukkit.getOnlinePlayers()) {
            if (viewer.uniqueId == target.uniqueId) continue
            if (vanished && !plugin.perms.has(viewer, "vanish_see")) {
                viewer.hidePlayer(plugin, target)
            } else {
                viewer.showPlayer(plugin, target)
            }
        }
    }

    fun applyVanishForViewer(viewer: Player) {
        for (target in Bukkit.getOnlinePlayers()) {
            if (target.uniqueId == viewer.uniqueId) continue
            if (isVanished(target.uniqueId) && !plugin.perms.has(viewer, "vanish_see")) {
                viewer.hidePlayer(plugin, target)
            } else {
                viewer.showPlayer(plugin, target)
            }
        }
    }

    fun banPlayer(target: OfflinePlayer, reason: String) {
        val banList = Bukkit.getBanList(BanListType.PROFILE)
        banList.addBan(target.playerProfile, reason, null as java.util.Date?, "FracturedCore")
        target.player?.kick(Text.parse(reason))
    }

    fun blacklistPlayer(target: OfflinePlayer, reason: String = "<#ff5c6c>You are blacklisted from Fractured SMP.") {
        blacklistedUuids.add(target.uniqueId)
        target.name?.let { blacklistedNames.add(it.lowercase()) }
        target.player?.address?.address?.hostAddress?.let { blacklistedIps.add(it) }
        save()
        banPlayer(target, reason)
    }

    fun isBlacklisted(uuid: UUID, name: String, ip: String?): Boolean =
        uuid in blacklistedUuids || name.lowercase() in blacklistedNames || (ip != null && ip in blacklistedIps)

    fun pardon(target: OfflinePlayer) {
        val profileList = Bukkit.getBanList(BanListType.PROFILE)
        profileList.pardon(target.playerProfile)
        blacklistedUuids.remove(target.uniqueId)
        target.name?.let { blacklistedNames.remove(it.lowercase()) }
        save()
    }

    fun pardonByName(name: String) {
        val offline = Bukkit.getOfflinePlayer(name)
        pardon(offline)
        blacklistedNames.remove(name.lowercase())
        save()
    }
}

