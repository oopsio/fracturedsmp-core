package net.fracturedsmp.core.listener

import io.papermc.paper.event.player.AsyncChatEvent
import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.manager.Feature
import net.fracturedsmp.core.util.BookHelper
import net.fracturedsmp.core.util.Text
import org.bukkit.Bukkit
import org.bukkit.Sound
import org.bukkit.entity.Player
import org.bukkit.entity.Projectile
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.player.AsyncPlayerPreLoginEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerMoveEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.player.PlayerRespawnEvent

class EventListeners(private val plugin: FracturedCore) : Listener {

    @EventHandler(priority = EventPriority.HIGHEST)
    fun onPreLogin(event: AsyncPlayerPreLoginEvent) {
        val ip = event.address.hostAddress
        if (plugin.mod.isBlacklisted(event.uniqueId, event.name, ip)) {
            event.disallow(
                AsyncPlayerPreLoginEvent.Result.KICK_BANNED,
                Text.parse("<${Text.BAD}><bold>FRACTURED SMP</bold>\n\n<#e2e8f0>You are blacklisted from this server.")
            )
            return
        }

        if (plugin.features.isEnabled(Feature.SERVER_LOCK)) {
            val offline = Bukkit.getOfflinePlayer(event.uniqueId)
            val allowed = offline.isOp || plugin.perms.isTrusted(event.uniqueId)
            if (!allowed) {
                event.disallow(
                    AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Text.parse(plugin.features.lockMessage)
                )
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    fun onJoin(event: PlayerJoinEvent) {
        val player = event.player
        val f = plugin.features

        if ((f.isEnabled(Feature.REC_MODE) && f.isEnabled(Feature.REC_HIDE_JOIN_QUIT)) ||
            (f.isEnabled(Feature.VANISH_HIDE_JOIN_QUIT) && plugin.mod.isVanished(player.uniqueId))
        ) {
            event.joinMessage(null)
        }

        plugin.mod.applyVanishForViewer(player)
        if (plugin.mod.isVanished(player.uniqueId)) {
            plugin.mod.applyVanishState(player)
        }

        plugin.nicks.applyOnJoin(player)
        plugin.ranks.applyToPlayer(player)
        plugin.teams.refreshPlayerTag(player)

        if (f.isEnabled(Feature.JOIN_BOOK)) {
            Bukkit.getScheduler().runTaskLater(plugin, Runnable {
                if (player.isOnline) {
                    BookHelper.openFor(plugin, player)
                }
            }, 20L)
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    fun onQuit(event: PlayerQuitEvent) {
        val player = event.player
        val f = plugin.features
        if ((f.isEnabled(Feature.REC_MODE) && f.isEnabled(Feature.REC_HIDE_JOIN_QUIT)) ||
            (f.isEnabled(Feature.VANISH_HIDE_JOIN_QUIT) && plugin.mod.isVanished(player.uniqueId))
        ) {
            event.quitMessage(null)
        }
        plugin.ranks.clearAttachment(player.uniqueId)
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onChat(event: AsyncChatEvent) {
        val player = event.player
        val f = plugin.features

        if (plugin.mod.isMuted(player.uniqueId)) {
            event.isCancelled = true
            player.sendMessage(Text.parse(f.getStringSetting("player_muted_message", "<${Text.BAD}>You are muted.")))
            return
        }

        if (f.isEnabled(Feature.REC_MODE) && f.isEnabled(Feature.REC_DISABLE_CHAT)) {
            event.isCancelled = true
            player.sendMessage(Text.parse(f.getStringSetting("rec_chat_blocked_message", "<${Text.ACCENT}>Chat is disabled during recording mode.")))
            return
        }

        if (f.isEnabled(Feature.CHAT_MUTE) && !plugin.perms.has(player, "chat_bypass")) {
            event.isCancelled = true
            player.sendMessage(Text.parse(f.getStringSetting("chat_muted_message", "<${Text.BAD}>Global chat is currently muted.")))
            return
        }

        event.renderer { source, _, message, _ ->
            val prefix = plugin.ranks.formatChatPrefix(source)
            Text.parsePlain("$prefix <white>» ")
                .append(message)
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    fun onDeath(event: PlayerDeathEvent) {
        val player = event.entity
        val f = plugin.features
        val deathLoc = player.location

        if (f.isEnabled(Feature.ROLLBACK_ON_DEATH)) {
            plugin.rollbacks.capture(player, "Death")
        }

        if (f.isEnabled(Feature.KEEP_INVENTORY)) {
            event.keepInventory = true
            event.keepLevel = true
            event.drops.clear()
            event.droppedExp = 0
        }

        val useRadius = f.isEnabled(Feature.DEATH_MESSAGE_RADIUS) && f.deathMessageRadius > 0.0
        val radiusSq = f.deathMessageRadius * f.deathMessageRadius
        val recipients: List<Player> = if (useRadius) {
            Bukkit.getOnlinePlayers().filter {
                it.world.uid == deathLoc.world.uid && it.location.distanceSquared(deathLoc) <= radiusSq
            }
        } else {
            Bukkit.getOnlinePlayers().toList()
        }

        if (f.isEnabled(Feature.WITHER_DEATH_SOUND)) {
            val vol = f.witherVolume
            val pitch = f.witherPitch
            recipients.forEach { it.playSound(it.location, Sound.ENTITY_WITHER_SPAWN, vol, pitch) }
        }

        if (f.isEnabled(Feature.DEATHBAN) && !player.isOp) {
            val displayName = plugin.nicks.getDisplayOrReal(player)
            event.deathMessage(null)

            val killedMsg = Text.parse("<white>$displayName was killed")
            val leftMsg = Text.parse("<yellow>$displayName left the game")
            recipients.forEach {
                it.sendMessage(killedMsg)
                it.sendMessage(leftMsg)
            }

            val reason = f.deathbanReason
            Bukkit.getScheduler().runTaskLater(plugin, Runnable {
                plugin.mod.banPlayer(player, reason)
            }, 1L)
        } else if (useRadius) {

            val vanilla = event.deathMessage()
            if (vanilla != null) {
                event.deathMessage(null)
                recipients.forEach { it.sendMessage(vanilla) }
            }
        }
    }

    @EventHandler
    fun onRespawn(event: PlayerRespawnEvent) {
        if (!plugin.features.isEnabled(Feature.KITS)) return
        val deathKits = plugin.kits.deathKits()
        if (deathKits.isEmpty()) return

        val player = event.player
        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            if (player.isOnline) {
                plugin.kits.giveKit(player, deathKits.random(), force = true)
            }
        }, 5L)
    }

    @EventHandler(ignoreCancelled = true)
    fun onDamage(event: EntityDamageByEntityEvent) {
        val victim = event.entity as? Player ?: return
        val attacker = when (val damager = event.damager) {
            is Player -> damager
            is Projectile -> damager.shooter as? Player
            else -> null
        } ?: return

        if (attacker.uniqueId == victim.uniqueId) return

        if (!plugin.features.isEnabled(Feature.PVP)) {
            event.isCancelled = true
            return
        }

        if (plugin.features.isEnabled(Feature.TEAMS)) {
            val teamA = plugin.teams.getPlayerTeam(attacker.uniqueId)
            val teamB = plugin.teams.getPlayerTeam(victim.uniqueId)
            if (teamA != null && teamB != null && teamA.id == teamB.id && !teamA.friendlyFire) {
                event.isCancelled = true
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    fun onMove(event: PlayerMoveEvent) {
        if (!plugin.mod.isFrozen(event.player.uniqueId)) return
        if (event.from.x != event.to.x || event.from.y != event.to.y || event.from.z != event.to.z) {
            event.to = event.from
        }
    }

    @EventHandler(ignoreCancelled = true)
    fun onBreak(event: BlockBreakEvent) {
        if (plugin.mod.isFrozen(event.player.uniqueId)) event.isCancelled = true
    }

    @EventHandler(ignoreCancelled = true)
    fun onPlace(event: BlockPlaceEvent) {
        if (plugin.mod.isFrozen(event.player.uniqueId)) event.isCancelled = true
    }
}

