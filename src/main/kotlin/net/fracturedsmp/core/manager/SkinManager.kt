package net.fracturedsmp.core.manager

import com.destroystokyo.paper.profile.ProfileProperty
import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.util.Text.sendBad
import net.fracturedsmp.core.util.Text.sendGood
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import java.util.UUID

class SkinManager(private val plugin: FracturedCore) {
    private val originalProperties = mutableMapOf<UUID, Set<ProfileProperty>>()
    private val currentSkinName = mutableMapOf<UUID, String>()

    fun getPool(): List<String> = plugin.config.getStringList("random_skin_pool")

    fun addToPool(username: String) {
        val pool = getPool().toMutableList()
        if (pool.none { it.equals(username, ignoreCase = true) }) {
            pool.add(username)
            plugin.config.set("random_skin_pool", pool)
            plugin.saveConfig()
        }
    }

    fun removeFromPool(username: String) {
        val pool = getPool().filterNot { it.equals(username, ignoreCase = true) }
        plugin.config.set("random_skin_pool", pool)
        plugin.saveConfig()
    }

    fun getCurrentSkin(uuid: UUID): String? = currentSkinName[uuid]

    fun setSkin(target: Player, javaUsername: String, feedback: Player? = target) {

        originalProperties.putIfAbsent(target.uniqueId, target.playerProfile.properties.toSet())

        Bukkit.getScheduler().runTaskAsynchronously(plugin, Runnable {
            try {
                val sourceProfile = Bukkit.createProfile(javaUsername)
                val completed = sourceProfile.complete(true)
                val textures = sourceProfile.properties.firstOrNull { it.name == "textures" }

                if (!completed || textures == null) {
                    Bukkit.getScheduler().runTask(plugin, Runnable {
                        feedback?.sendBad("Could not fetch skin for <#f8fafc>$javaUsername<${net.fracturedsmp.core.util.Text.BAD}>.")
                    })
                    return@Runnable
                }

                Bukkit.getScheduler().runTask(plugin, Runnable {
                    if (!target.isOnline) return@Runnable
                    val profile = target.playerProfile
                    profile.clearProperties()
                    profile.setProperty(textures)
                    target.playerProfile = profile
                    currentSkinName[target.uniqueId] = javaUsername
                    feedback?.sendGood("Skin for <#f8fafc>${target.name}<${net.fracturedsmp.core.util.Text.GOOD}> set to <#f8fafc>$javaUsername<${net.fracturedsmp.core.util.Text.GOOD}>.")
                })
            } catch (ex: Exception) {
                Bukkit.getScheduler().runTask(plugin, Runnable {
                    feedback?.sendBad("Failed to load skin: ${ex.message}")
                })
            }
        })
    }

    fun setRandomSkin(target: Player, feedback: Player? = null): String? {
        val pool = getPool()
        if (pool.isEmpty()) return null
        val chosen = pool.random()
        setSkin(target, chosen, feedback)
        return chosen
    }

    fun setRandomSkinAll(): Int {
        val pool = getPool()
        if (pool.isEmpty()) return 0
        var count = 0
        for (p in Bukkit.getOnlinePlayers()) {
            setSkin(p, pool.random(), null)
            count++
        }
        return count
    }

    fun resetSkin(target: Player) {
        val saved = originalProperties.remove(target.uniqueId) ?: return
        val profile = target.playerProfile
        profile.clearProperties()
        saved.forEach { profile.setProperty(it) }
        target.playerProfile = profile
        currentSkinName.remove(target.uniqueId)
    }
}

