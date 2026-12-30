package net.fracturedsmp.core

import net.fracturedsmp.core.command.BrigadierCommands
import net.fracturedsmp.core.listener.EventListeners
import net.fracturedsmp.core.manager.*
import net.fracturedsmp.core.ui.GuiMenu
import org.bukkit.plugin.java.JavaPlugin

class FracturedCore : JavaPlugin() {

    lateinit var features: FeatureManager
        private set
    lateinit var perms: PermissionManager
        private set
    lateinit var ranks: RankManager
        private set
    lateinit var nicks: NickManager
        private set
    lateinit var skins: SkinManager
        private set
    lateinit var kits: KitManager
        private set
    lateinit var teams: TeamManager
        private set
    lateinit var spawns: SpawnManager
        private set
    lateinit var mod: ModerationManager
        private set
    lateinit var rollbacks: RollbackManager
        private set
    lateinit var voice: VoiceChatBridge
        private set

    override fun onEnable() {
        saveDefaultConfig()

        features = FeatureManager(this)
        perms = PermissionManager(this)
        ranks = RankManager(this)
        nicks = NickManager(this)
        skins = SkinManager(this)
        kits = KitManager(this)
        teams = TeamManager(this)
        spawns = SpawnManager(this)
        mod = ModerationManager(this)
        rollbacks = RollbackManager(this)
        voice = VoiceChatBridge(this)

        if (!voice.registerRequired()) {
            server.pluginManager.disablePlugin(this)
            return
        }

        server.pluginManager.registerEvents(GuiMenu, this)
        server.pluginManager.registerEvents(EventListeners(this), this)

        BrigadierCommands.register(this)

        logger.info("FracturedCore v${pluginMeta.version} enabled! Use /fadmin in-game.")
    }

    override fun onDisable() {
        kits.save()
        teams.save()
        logger.info("FracturedCore disabled.")
    }

    fun reloadAll() {
        reloadConfig()
        perms.reload()
        ranks.reload()
        kits.reload()
        teams.reload()
        spawns.reload()
        mod.reload()
    }
}

