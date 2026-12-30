package net.fracturedsmp.core.manager

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.util.YamlStore
import org.bukkit.entity.Player
import java.util.UUID

class PermissionManager(private val plugin: FracturedCore) {
    private val store = YamlStore(plugin, "permissions.yml")

    private val defaultNodes = mapOf(
        "fadmin" to "fractured.admin",
        "voice_bypass" to "fractured.voice.bypass",
        "chat_bypass" to "fractured.chat.bypass",
        "lock_bypass" to "fractured.lock.bypass",
        "vanish_see" to "fractured.vanish.see",
        "kits_use" to "fractured.kits.use",
        "nick_use" to "fractured.nick.use",
        "skin_use" to "fractured.skin.use",
        "teams_manage" to "fractured.teams.manage",
        "spawn_use" to "fractured.spawn.use",
        "rec_manage" to "fractured.rec.manage",
        "mod_use" to "fractured.mod.use",
        "rollback_use" to "fractured.rollback.use"
    )

    init {
        var changed = false
        for ((key, node) in defaultNodes) {
            if (!store.config.contains("nodes.$key")) {
                store.config.set("nodes.$key", node)
                changed = true
            }
        }
        if (changed) store.save()
    }

    fun reload() = store.reload()

    fun allNodes(): Map<String, String> {
        val sec = store.config.getConfigurationSection("nodes") ?: return defaultNodes
        return sec.getKeys(false).associateWith { sec.getString(it, defaultNodes[it] ?: "fractured.$it")!! }
    }

    fun getNode(key: String): String =
        store.config.getString("nodes.$key", defaultNodes[key] ?: "fractured.$key")!!

    fun setNode(key: String, permission: String) {
        store.config.set("nodes.$key", permission)
        store.save()
    }

    fun has(player: Player, key: String): Boolean =
        player.isOp || player.hasPermission(getNode(key))

    fun trustedUuids(): Set<UUID> =
        plugin.config.getStringList("trusted_players")
            .mapNotNull { runCatching { UUID.fromString(it) }.getOrNull() }
            .toSet()

    fun isTrusted(uuid: UUID): Boolean = uuid in trustedUuids()

    fun isTrusted(player: Player): Boolean = player.isOp || isTrusted(player.uniqueId)

    fun toggleTrusted(uuid: UUID): Boolean {
        val list = plugin.config.getStringList("trusted_players").toMutableSet()
        val id = uuid.toString()
        val added = if (id in list) {
            list.remove(id)
            false
        } else {
            list.add(id)
            true
        }
        plugin.config.set("trusted_players", list.toList())
        plugin.saveConfig()
        return added
    }
}

