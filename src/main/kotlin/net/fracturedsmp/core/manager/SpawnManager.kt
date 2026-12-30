package net.fracturedsmp.core.manager

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.util.YamlStore
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.entity.Player

class SpawnManager(private val plugin: FracturedCore) {
    private val store = YamlStore(plugin, "spawns.yml")

    fun reload() = store.reload()

    fun setMainSpawn(location: Location) {
        store.config.set("main", location)
        store.save()
    }

    fun getMainSpawn(): Location? =
        store.config.getLocation("main") ?: Bukkit.getWorlds().firstOrNull()?.spawnLocation

    fun setCustomSpawn(name: String, location: Location) {
        store.config.set("custom.${name.lowercase()}", location)
        store.save()
    }

    fun getCustomSpawn(name: String): Location? =
        store.config.getLocation("custom.${name.lowercase()}")

    fun deleteCustomSpawn(name: String) {
        store.config.set("custom.${name.lowercase()}", null)
        store.save()
    }

    fun listCustomSpawns(): Map<String, Location> {
        val sec = store.config.getConfigurationSection("custom") ?: return emptyMap()
        val out = linkedMapOf<String, Location>()
        for (key in sec.getKeys(false)) {
            sec.getLocation(key)?.let { out[key] = it }
        }
        return out
    }

    fun teleportAll(location: Location): Int {
        var count = 0
        for (p in Bukkit.getOnlinePlayers()) {
            p.teleport(location)
            count++
        }
        return count
    }

    fun teleportToMain(player: Player): Boolean {
        val loc = getMainSpawn() ?: return false
        return player.teleport(loc)
    }
}

