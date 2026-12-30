package net.fracturedsmp.core.manager

import de.maxhenkel.voicechat.api.BukkitVoicechatService
import de.maxhenkel.voicechat.api.VoicechatApi
import de.maxhenkel.voicechat.api.VoicechatPlugin
import de.maxhenkel.voicechat.api.events.EventRegistration
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent
import de.maxhenkel.voicechat.api.events.PlayerConnectedEvent
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent
import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.util.Text
import org.bukkit.Bukkit
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class VoiceChatBridge(private val plugin: FracturedCore) {
    private var hooked = false
    private val connectedPlayers = ConcurrentHashMap.newKeySet<UUID>()
    private val lastWarnAt = ConcurrentHashMap<UUID, Long>()

    fun registerRequired(): Boolean {
        if (!Bukkit.getPluginManager().isPluginEnabled("voicechat")) {
            plugin.logger.severe("Simple Voice Chat (voicechat) is REQUIRED for FracturedCore! Disabling plugin.")
            return false
        }
        return try {
            val service = plugin.server.servicesManager.load(BukkitVoicechatService::class.java)
            if (service == null) {
                plugin.logger.severe("BukkitVoicechatService not found! Is Simple Voice Chat installed correctly?")
                return false
            }
            service.registerPlugin(VoiceMutePlugin(plugin, this))
            hooked = true
            plugin.logger.info("Simple Voice Chat hooked successfully (required dependency).")
            true
        } catch (t: Throwable) {
            plugin.logger.severe("Failed to hook Simple Voice Chat: ${t.message}")
            false
        }
    }

    fun isHooked(): Boolean = hooked
    fun isConnected(uuid: UUID): Boolean = uuid in connectedPlayers
    fun connectedCount(): Int = connectedPlayers.size

    private fun markConnected(uuid: UUID) {
        connectedPlayers.add(uuid)
    }

    private fun markDisconnected(uuid: UUID) {
        connectedPlayers.remove(uuid)
        lastWarnAt.remove(uuid)
    }

    private fun warnThrottled(uuid: UUID, message: String) {
        val now = System.currentTimeMillis()
        val prev = lastWarnAt[uuid] ?: 0L
        if (now - prev < 2500L) return
        lastWarnAt[uuid] = now
        val player = Bukkit.getPlayer(uuid) ?: return
        Bukkit.getScheduler().runTask(plugin, Runnable {
            if (player.isOnline) {
                player.sendActionBar(Text.parse(message))
            }
        })
    }

    private class VoiceMutePlugin(
        private val plugin: FracturedCore,
        private val bridge: VoiceChatBridge
    ) : VoicechatPlugin {
        override fun getPluginId(): String = "fracturedcore"

        override fun initialize(api: VoicechatApi) {}

        override fun registerEvents(registration: EventRegistration) {
            registration.registerEvent(PlayerConnectedEvent::class.java) { event ->
                bridge.markConnected(event.connection.player.uuid)
            }

            registration.registerEvent(PlayerDisconnectedEvent::class.java) { event ->
                bridge.markDisconnected(event.playerUuid)
            }

            registration.registerEvent(MicrophonePacketEvent::class.java) { event ->
                val conn = event.senderConnection ?: return@registerEvent
                val uuid = conn.player.uuid

                if (plugin.mod.isVcMuted(uuid)) {
                    event.cancel()
                    bridge.warnThrottled(uuid, "<${Text.BAD}>Your voice chat is muted.")
                    return@registerEvent
                }

                val player = Bukkit.getPlayer(uuid) ?: return@registerEvent
                val canBypass = player.isOp ||
                    plugin.perms.isTrusted(player) ||
                    plugin.perms.has(player, "voice_bypass")
                if (canBypass) return@registerEvent

                if (plugin.features.isEnabled(Feature.VOICE_CHAT_MUTE)) {
                    event.cancel()
                    bridge.warnThrottled(uuid, "<${Text.BAD}>Voice chat is muted. Only OPs & Trusted can speak.")
                    return@registerEvent
                }

                if (plugin.features.isEnabled(Feature.REC_MODE) && plugin.features.isEnabled(Feature.REC_MUTE_VOICE)) {
                    event.cancel()
                    bridge.warnThrottled(uuid, "<${Text.ACCENT}>Voice chat is muted during Recording Mode.")
                }
            }
        }
    }
}

