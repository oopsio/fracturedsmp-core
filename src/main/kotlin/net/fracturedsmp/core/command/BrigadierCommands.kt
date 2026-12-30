package net.fracturedsmp.core.command

import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.gui.*
import net.fracturedsmp.core.manager.Feature
import net.fracturedsmp.core.util.BookHelper
import net.fracturedsmp.core.util.SoundFx
import net.fracturedsmp.core.util.Text
import net.fracturedsmp.core.util.Text.sendBad
import net.fracturedsmp.core.util.Text.sendGood
import net.fracturedsmp.core.util.Text.sendWarn
import org.bukkit.Bukkit
import org.bukkit.attribute.Attribute
import org.bukkit.entity.Player

object BrigadierCommands {

    private fun isOp(src: CommandSourceStack): Boolean = src.sender.isOp

    private fun requirePlayer(src: CommandSourceStack): Player? {
        val p = src.sender as? Player
        if (p == null) src.sender.sendBad("Only players can use this command.")
        return p
    }

    private fun aliasEnabled(plugin: FracturedCore, src: CommandSourceStack): Boolean =
        isOp(src) && plugin.features.isEnabled(Feature.COMMAND_ALIASES)

    fun register(plugin: FracturedCore) {
        plugin.lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            val cmd = event.registrar()

            cmd.register(
                Commands.literal("fadmin")
                    .requires { isOp(it) }
                    .executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        AdminMainMenu(plugin, p).open()
                        SoundFx.open(p)
                        Command.SINGLE_SUCCESS
                    }
                    .then(Commands.literal("reload").executes { ctx ->
                        plugin.reloadAll()
                        ctx.source.sender.sendGood("Reloaded all FracturedCore configs.")
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("features").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        FeaturesMenu(plugin, p).open()
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("kits").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        KitsMenu(plugin, p).open()
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("teams").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        TeamsMenu(plugin, p).open()
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("ranks").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        RanksMenu(plugin, p).open()
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("spawns").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        SpawnsMenu(plugin, p).open()
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("players").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        PlayersMenu(plugin, p).open()
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("rollback").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        RollbackPlayersMenu(plugin, p).open()
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("perms").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        PermissionsMenu(plugin, p).open()
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("utils").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        UtilitiesMenu(plugin, p).open()
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("book").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        BookHelper.openFor(plugin, p)
                        Command.SINGLE_SUCCESS
                    })
                    .build(),
                "Main Fractured SMP admin panel",
                listOf("fa", "fractured")
            )

            cmd.register(
                Commands.literal("rec")
                    .requires { aliasEnabled(plugin, it) }
                    .executes { ctx ->
                        val now = plugin.features.toggle(Feature.REC_MODE)
                        plugin.ranks.refreshAllVisuals()
                        ctx.source.sender.sendGood("Recording Mode is now ${if (now) "on" else "off"}.")
                        Command.SINGLE_SUCCESS
                    }
                    .then(Commands.literal("start").executes { ctx ->
                        plugin.features.setEnabled(Feature.REC_MODE, true)
                        plugin.ranks.refreshAllVisuals()
                        ctx.source.sender.sendGood("Recording Mode started.")
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("stop").executes { ctx ->
                        plugin.features.setEnabled(Feature.REC_MODE, false)
                        plugin.ranks.refreshAllVisuals()
                        ctx.source.sender.sendWarn("Recording Mode stopped.")
                        Command.SINGLE_SUCCESS
                    })
                    .build(),
                "Toggle Recording Mode"
            )

            cmd.register(
                Commands.literal("rank")
                    .requires { aliasEnabled(plugin, it) }
                    .executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        RanksMenu(plugin, p).open()
                        Command.SINGLE_SUCCESS
                    }
                    .build(),
                "Open Ranks Manager",
                listOf("ranks")
            )

            cmd.register(
                Commands.literal("lock")
                    .requires { aliasEnabled(plugin, it) }
                    .executes { ctx ->
                        val now = plugin.features.toggle(Feature.SERVER_LOCK)
                        if (now) ctx.source.sender.sendWarn("Server is now <bold>LOCKED</bold>.")
                        else ctx.source.sender.sendGood("Server is now <bold>UNLOCKED</bold>.")
                        Command.SINGLE_SUCCESS
                    }
                    .build(),
                "Toggle server lock"
            )

            cmd.register(
                Commands.literal("skin")
                    .requires { aliasEnabled(plugin, it) }
                    .executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        NickSkinMenu(plugin, p).open()
                        Command.SINGLE_SUCCESS
                    }
                    .then(
                        Commands.literal("set")
                            .then(Commands.argument("username", StringArgumentType.word()).executes { ctx ->
                                val p = requirePlayer(ctx.source) ?: return@executes 0
                                val name = StringArgumentType.getString(ctx, "username")
                                plugin.skins.setSkin(p, name, p)
                                Command.SINGLE_SUCCESS
                            })
                    )
                    .then(Commands.literal("random").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        plugin.skins.setRandomSkin(p, p)
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("reset").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        plugin.skins.resetSkin(p)
                        p.sendGood("Skin reset.")
                        Command.SINGLE_SUCCESS
                    })
                    .build(),
                "Change player skin"
            )

            cmd.register(
                Commands.literal("nick")
                    .requires { aliasEnabled(plugin, it) }
                    .executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        NickSkinMenu(plugin, p).open()
                        Command.SINGLE_SUCCESS
                    }
                    .then(Commands.literal("random").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        val n = plugin.nicks.randomize(p, alsoSkin = true)
                        p.sendGood("Randomized nick to <#f8fafc>$n<${Text.GOOD}>.")
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("reset").executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        plugin.nicks.resetNick(p)
                        p.sendGood("Nickname reset.")
                        Command.SINGLE_SUCCESS
                    })
                    .then(Commands.literal("set").then(Commands.argument("name", StringArgumentType.word()).executes { ctx ->
                        val p = requirePlayer(ctx.source) ?: return@executes 0
                        val n = StringArgumentType.getString(ctx, "name")
                        plugin.nicks.setNick(p, n)
                        p.sendGood("Nickname set to <#f8fafc>$n<${Text.GOOD}>.")
                        Command.SINGLE_SUCCESS
                    }))
                    .build(),
                "Nickname management"
            )

            cmd.register(simpleTogglePlayer(plugin, "vanish", listOf("v")) { p ->
                val now = plugin.mod.toggleVanish(p)
                p.sendGood("Vanish ${if (now) "enabled" else "disabled"}.")
            }, "Toggle vanish", listOf("v"))

            cmd.register(targetCmd(plugin, "freeze") { sender, target ->
                val now = plugin.mod.toggleFreeze(target.uniqueId)
                sender.sendGood("${target.name} is now ${if (now) "frozen" else "unfrozen"}.")
            }, "Freeze or unfreeze a player")

            cmd.register(targetCmd(plugin, "mute") { sender, target ->
                val now = plugin.mod.toggleMute(target.uniqueId)
                sender.sendGood("${target.name} is now ${if (now) "muted" else "unmuted"}.")
            }, "Mute or unmute a player")

            cmd.register(targetCmd(plugin, "invsee") { sender, target ->
                sender.openInventory(target.inventory)
            }, "Inspect a player's inventory")

            cmd.register(targetCmd(plugin, "endersee") { sender, target ->
                sender.openInventory(target.enderChest)
            }, "Inspect a player's enderchest", listOf("ecsee"))

            cmd.register(targetCmd(plugin, "tphere") { sender, target ->
                target.teleport(sender.location)
                sender.sendGood("Teleported ${target.name} to you.")
            }, "Teleport a player to you")

            cmd.register(simpleTogglePlayer(plugin, "tpall") { p ->
                val n = plugin.spawns.teleportAll(p.location)
                p.sendGood("Teleported $n players to you.")
            }, "Teleport all players to you")

            cmd.register(simpleTogglePlayer(plugin, "heal") { p ->
                val max = p.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0
                p.health = max
                p.fireTicks = 0
                p.sendGood("Healed!")
            }, "Heal yourself")

            cmd.register(simpleTogglePlayer(plugin, "feed") { p ->
                p.foodLevel = 20
                p.saturation = 20f
                p.sendGood("Fed!")
            }, "Feed yourself")

            cmd.register(
                Commands.literal("chatmute")
                    .requires { aliasEnabled(plugin, it) }
                    .executes { ctx ->
                        val now = plugin.features.toggle(Feature.CHAT_MUTE)
                        ctx.source.sender.sendGood("Global chat mute is now ${if (now) "ON" else "OFF"}.")
                        Command.SINGLE_SUCCESS
                    }.build(),
                "Toggle global chat mute"
            )

            cmd.register(
                Commands.literal("vcmute")
                    .requires { aliasEnabled(plugin, it) }
                    .executes { ctx ->
                        val now = plugin.features.toggle(Feature.VOICE_CHAT_MUTE)
                        ctx.source.sender.sendGood("Global voice chat mute is now ${if (now) "ON" else "OFF"}.")
                        Command.SINGLE_SUCCESS
                    }
                    .then(
                        Commands.argument("player", StringArgumentType.word())
                            .suggests { _, builder ->
                                Bukkit.getOnlinePlayers().forEach { builder.suggest(it.name) }
                                builder.buildFuture()
                            }
                            .executes { ctx ->
                                val name = StringArgumentType.getString(ctx, "player")
                                val target = Bukkit.getPlayerExact(name)
                                if (target == null) {
                                    ctx.source.sender.sendBad("Player '$name' is not online.")
                                    return@executes 0
                                }
                                val now = plugin.mod.toggleVcMute(target.uniqueId)
                                ctx.source.sender.sendGood("${target.name} voice chat is now ${if (now) "MUTED" else "UNMUTED"}.")
                                Command.SINGLE_SUCCESS
                            }
                    ).build(),
                "Toggle global or per-player voice chat mute"
            )

            cmd.register(
                Commands.literal("clearchat")
                    .requires { aliasEnabled(plugin, it) }
                    .executes { _ ->
                        repeat(100) { Bukkit.broadcast(Text.parse(" ")) }
                        Bukkit.broadcast(Text.parse("${Text.PREFIX}<${Text.MUTED}>Chat cleared."))
                        Command.SINGLE_SUCCESS
                    }.build(),
                "Clear server chat",
                listOf("cc")
            )

            cmd.register(
                Commands.literal("clearallinv")
                    .requires { aliasEnabled(plugin, it) }
                    .executes { ctx ->
                        Bukkit.getOnlinePlayers().forEach { it.inventory.clear() }
                        ctx.source.sender.sendWarn("Cleared all online players' inventories.")
                        Command.SINGLE_SUCCESS
                    }.build(),
                "Clear all online inventories"
            )

            cmd.register(
                Commands.literal("bc")
                    .requires { aliasEnabled(plugin, it) }
                    .then(Commands.argument("message", StringArgumentType.greedyString()).executes { ctx ->
                        val msg = StringArgumentType.getString(ctx, "message")
                        Bukkit.broadcast(Text.parse("\n<${Text.PRIMARY}><bold>ANNOUNCEMENT</bold> <${Text.DARK}>» <${Text.LIGHT}>$msg\n"))
                        Command.SINGLE_SUCCESS
                    }).build(),
                "Broadcast a message",
                listOf("broadcast")
            )

            cmd.register(
                Commands.literal("pardon")
                    .requires { aliasEnabled(plugin, it) }
                    .then(Commands.argument("player", StringArgumentType.word()).executes { ctx ->
                        val name = StringArgumentType.getString(ctx, "player")
                        plugin.mod.pardonByName(name)
                        ctx.source.sender.sendGood("Pardoned <#f8fafc>$name<${Text.GOOD}>.")
                        Command.SINGLE_SUCCESS
                    }).build(),
                "Unban and un-blacklist a player"
            )
        }
    }

    private fun simpleTogglePlayer(
        plugin: FracturedCore,
        name: String,
        @Suppress("UNUSED_PARAMETER") aliases: List<String> = emptyList(),
        action: (Player) -> Unit
    ) = Commands.literal(name)
        .requires { aliasEnabled(plugin, it) }
        .executes { ctx ->
            val p = requirePlayer(ctx.source) ?: return@executes 0
            action(p)
            Command.SINGLE_SUCCESS
        }
        .build()

    private fun targetCmd(
        plugin: FracturedCore,
        name: String,
        action: (Player, Player) -> Unit
    ) = Commands.literal(name)
        .requires { aliasEnabled(plugin, it) }
        .then(Commands.argument("player", StringArgumentType.word())
            .suggests { _, builder ->
                Bukkit.getOnlinePlayers().forEach { builder.suggest(it.name) }
                builder.buildFuture()
            }
            .executes { ctx ->
                val sender = requirePlayer(ctx.source) ?: return@executes 0
                val targetName = StringArgumentType.getString(ctx, "player")
                val target = Bukkit.getPlayerExact(targetName)
                if (target == null) {
                    sender.sendBad("Player '$targetName' is not online.")
                    return@executes 0
                }
                action(sender, target)
                Command.SINGLE_SUCCESS
            })
        .build()
}

