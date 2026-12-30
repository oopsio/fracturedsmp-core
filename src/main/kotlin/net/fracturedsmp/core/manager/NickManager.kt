package net.fracturedsmp.core.manager

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.util.Text
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import java.util.UUID

class NickManager(private val plugin: FracturedCore) {
    private val nicks = mutableMapOf<UUID, String>()

    fun getNick(uuid: UUID): String? = nicks[uuid]

    fun getDisplayOrReal(player: Player): String = nicks[player.uniqueId] ?: player.name

    fun setNick(player: Player, nickname: String) {
        val clean = nickname.trim().take(16)
        nicks[player.uniqueId] = clean
        applyVisuals(player, clean)
    }

    fun resetNick(player: Player) {
        nicks.remove(player.uniqueId)
        plugin.ranks.applyVisuals(player)
        plugin.teams.refreshPlayerTag(player)
    }

    fun randomize(player: Player, alsoSkin: Boolean = false): String {
        val used = nicks.values.map { it.lowercase() }.toSet()
        val generated = NameDataset.generate(used)
        setNick(player, generated)
        if (alsoSkin && plugin.features.isEnabled(Feature.SKINS)) {
            plugin.skins.setRandomSkin(player)
        }
        return generated
    }

    fun randomizeAll(alsoSkin: Boolean = false): Int {
        var count = 0
        for (p in Bukkit.getOnlinePlayers()) {
            randomize(p, alsoSkin)
            count++
        }
        return count
    }

    fun resetAll() {
        for (p in Bukkit.getOnlinePlayers()) {
            resetNick(p)
        }
    }

    fun applyOnJoin(player: Player) {
        val nick = nicks[player.uniqueId] ?: return
        applyVisuals(player, nick)
    }

    private fun applyVisuals(player: Player, nick: String) {
        plugin.ranks.applyVisuals(player)
        plugin.teams.refreshPlayerTag(player)
    }
}

