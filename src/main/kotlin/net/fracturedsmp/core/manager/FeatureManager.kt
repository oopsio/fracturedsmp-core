package net.fracturedsmp.core.manager

import net.fracturedsmp.core.FracturedCore
import org.bukkit.Material

enum class Feature(
    val key: String,
    val displayName: String,
    val description: String,
    val icon: Material,
    val defaultValue: Boolean
) {
    PVP("pvp", "PvP", "Allow players to damage each other", Material.NETHERITE_SWORD, true),
    DEATHBAN("deathban", "Deathban", "Ban players when they die", Material.SKELETON_SKULL, true),
    KEEP_INVENTORY("keep_inventory", "Keep Inventory", "Players keep their items when they die", Material.TOTEM_OF_UNDYING, false),
    WITHER_DEATH_SOUND("wither_death_sound", "Death Sound", "Play the wither sound when someone dies", Material.WITHER_ROSE, true),
    DEATH_MESSAGE_RADIUS("death_message_radius", "Local Death Messages", "Only nearby players see deaths & hear sound", Material.ENDER_EYE, false),
    REC_MODE("rec_mode", "Recording Mode", "Quiet chat and clean names during recording", Material.SPYGLASS, false),
    REC_DISABLE_CHAT("rec_disable_chat", "Recording: Mute Chat", "Disable public chat while recording", Material.BOOK, true),
    REC_MUTE_VOICE("rec_mute_voice", "Recording: Mute Voice", "Only trusted players can talk while recording", Material.SCULK_SENSOR, false),
    REC_HIDE_JOIN_QUIT("rec_hide_join_quit", "Recording: Hide Joins", "Hide join & leave messages while recording", Material.OAK_DOOR, true),
    CHAT_MUTE("chat_mute", "Global Chat Mute", "Mute server chat for everyone", Material.PAPER, false),
    VOICE_CHAT_MUTE("voice_chat_mute", "Voice Chat Mute", "Only trusted players can talk in voice chat", Material.NOTE_BLOCK, false),
    SERVER_LOCK("server_lock", "Server Lock", "Only trusted players can join", Material.IRON_DOOR, false),
    JOIN_BOOK("join_book", "Welcome Book", "Show the instructions book on join", Material.WRITTEN_BOOK, true),
    RANDOM_NICKNAMES("random_nicknames", "Nicknames", "Allow custom & random nicknames", Material.NAME_TAG, true),
    SKINS("skins", "Skins", "Allow custom & random skins", Material.PLAYER_HEAD, true),
    TEAMS("teams", "Teams", "Create teams, split players & team kits", Material.WHITE_BANNER, true),
    KITS("kits", "Kits", "Custom kits, categories & death kits", Material.CHEST, true),
    COMMAND_ALIASES("command_aliases", "Shortcut Commands", "Enable quick commands like /rec and /lock", Material.COMMAND_BLOCK, true),
    ROLLBACK_ON_DEATH("rollback_on_death", "Death Backups", "Save player items automatically on death", Material.CLOCK, true),
    VANISH_HIDE_JOIN_QUIT("vanish_hide_join_quit", "Vanish: Hide Joins", "Hide join & leave messages while vanished", Material.GLASS, true);
}

class FeatureManager(private val plugin: FracturedCore) {

    fun isEnabled(feature: Feature): Boolean =
        plugin.config.getBoolean("features.${feature.key}", feature.defaultValue)

    fun setEnabled(feature: Feature, enabled: Boolean) {
        plugin.config.set("features.${feature.key}", enabled)
        plugin.saveConfig()
    }

    fun toggle(feature: Feature): Boolean {
        val next = !isEnabled(feature)
        setEnabled(feature, next)
        return next
    }

    var deathMessageRadius: Double
        get() = plugin.config.getDouble("settings.death_message_radius_blocks", 60.0)
        set(value) {
            plugin.config.set("settings.death_message_radius_blocks", value)
            plugin.saveConfig()
        }

    var deathbanReason: String
        get() = plugin.config.getString("settings.deathban_reason", "<#ff5c6c>You have been eliminated from the Fractured SMP.") ?: ""
        set(value) {
            plugin.config.set("settings.deathban_reason", value)
            plugin.saveConfig()
        }

    var lockMessage: String
        get() = plugin.config.getString("settings.lock_message", "<#ff5c6c><bold>FRACTURED SMP</bold>\n<#e2e8f0>The server is currently locked.") ?: ""
        set(value) {
            plugin.config.set("settings.lock_message", value)
            plugin.saveConfig()
        }

    var joinBookTitle: String
        get() = plugin.config.getString("settings.join_book_title", "Event Instructions") ?: "Event Instructions"
        set(value) {
            plugin.config.set("settings.join_book_title", value)
            plugin.saveConfig()
        }

    var joinBookAuthor: String
        get() = plugin.config.getString("settings.join_book_author", "Fractured SMP") ?: "Fractured SMP"
        set(value) {
            plugin.config.set("settings.join_book_author", value)
            plugin.saveConfig()
        }

    var joinBookText: String
        get() = plugin.config.getString("settings.join_book_text", "Welcome to Fractured SMP!") ?: ""
        set(value) {
            plugin.config.set("settings.join_book_text", value)
            plugin.saveConfig()
        }

    var maxRollbacksPerPlayer: Int
        get() = plugin.config.getInt("settings.max_rollbacks_per_player", 10)
        set(value) {
            plugin.config.set("settings.max_rollbacks_per_player", value.coerceIn(1, 50))
            plugin.saveConfig()
        }

    var witherVolume: Float
        get() = plugin.config.getDouble("settings.wither_sound_volume", 1.2).toFloat()
        set(value) {
            plugin.config.set("settings.wither_sound_volume", value.toDouble())
            plugin.saveConfig()
        }

    var witherPitch: Float
        get() = plugin.config.getDouble("settings.wither_sound_pitch", 1.0).toFloat()
        set(value) {
            plugin.config.set("settings.wither_sound_pitch", value.toDouble())
            plugin.saveConfig()
        }

    fun getStringSetting(path: String, fallback: String): String =
        plugin.config.getString("settings.$path", fallback) ?: fallback
}

