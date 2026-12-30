package net.fracturedsmp.core.gui

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.ui.Dialogs
import net.fracturedsmp.core.ui.GuiMenu
import net.fracturedsmp.core.util.Items
import net.fracturedsmp.core.util.SoundFx
import net.fracturedsmp.core.util.Text
import net.fracturedsmp.core.util.Text.sendGood
import net.fracturedsmp.core.util.Text.sendWarn
import org.bukkit.Material
import org.bukkit.entity.Player

class NickSkinMenu(
    private val plugin: FracturedCore,
    player: Player
) : GuiMenu(player, "<${Text.GOOD}><bold>Nicknames & Skins</bold>", 5) {

    override fun build() {
        fillBorder()

        val curNick = plugin.nicks.getNick(player.uniqueId) ?: "None"
        val curSkin = plugin.skins.getCurrentSkin(player.uniqueId) ?: "Default"

        set(
            4, Items.skull(
                player,
                "<${Text.LIGHT}>${player.name}",
                "<${Text.MUTED}>Nickname: <${Text.GOOD}>$curNick",
                "<${Text.MUTED}>Skin: <${Text.INFO}>$curSkin",
                "<${Text.MUTED}>Skin Pool Size: <${Text.LIGHT}>${plugin.skins.getPool().size}"
            )
        )

        set(
            19, Items.make(
                Material.NAME_TAG,
                "<${Text.GOOD}>Set Custom Nick",
                "<${Text.MUTED}>Choose your own nickname"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.GOOD}>Set Nickname",
                "Enter a custom nickname (max 16 chars).",
                "Nickname",
                curNick.takeIf { it != "None" } ?: "",
                16,
                onCancel = { NickSkinMenu(plugin, player).open() }
            ) { nick ->
                if (nick.isNotBlank()) {
                    plugin.nicks.setNick(player, nick)
                    player.sendGood("Nickname set to <#f8fafc>$nick<${Text.GOOD}>!")
                    SoundFx.success(player)
                }
                NickSkinMenu(plugin, player).open()
            }
        }

        set(
            20, Items.make(
                Material.EXPERIENCE_BOTTLE,
                "<${Text.ACCENT}>Random Nick + Skin",
                "<${Text.MUTED}>Gives you a random name & skin"
            )
        ) {
            val generated = plugin.nicks.randomize(player, alsoSkin = true)
            player.sendGood("Randomized nick to <#f8fafc>$generated<${Text.GOOD}> with a random skin!")
            SoundFx.success(player)
            refresh()
        }

        set(
            21, Items.make(
                Material.ENDER_EYE,
                "<${Text.PURPLE}>Randomize ALL (Nick + Skin)",
                "<${Text.MUTED}>Gives every online player a random",
                "<${Text.MUTED}>nickname and random skin"
            )
        ) {
            val n = plugin.nicks.randomizeAll(alsoSkin = true)
            player.sendGood("Randomized nick & skin for $n players!")
            SoundFx.success(player)
        }

        set(
            22, Items.make(
                Material.MILK_BUCKET,
                "<${Text.BAD}>Reset My Nick & Skin",
                "<${Text.MUTED}>Restore original name & skin"
            )
        ) {
            plugin.nicks.resetNick(player)
            plugin.skins.resetSkin(player)
            player.sendWarn("Reset your nickname and skin.")
            SoundFx.toggleOff(player)
            refresh()
        }

        set(
            23, Items.make(
                Material.PLAYER_HEAD,
                "<${Text.INFO}>Set Skin",
                "<${Text.MUTED}>Use any Java Minecraft username"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.INFO}>Set Skin",
                "Enter a valid Java Edition username.",
                "Java Username",
                "",
                16,
                onCancel = { NickSkinMenu(plugin, player).open() }
            ) { name ->
                if (name.isNotBlank()) {
                    plugin.skins.setSkin(player, name, player)
                }
                NickSkinMenu(plugin, player).open()
            }
        }

        set(
            24, Items.make(
                Material.MAGMA_CREAM,
                "<${Text.ACCENT}>Random Skin (Me)",
                "<${Text.MUTED}>Pick from the random skin pool"
            )
        ) {
            val picked = plugin.skins.setRandomSkin(player, player)
            if (picked != null) {
                SoundFx.success(player)
            } else {
                player.sendWarn("Random skin pool is empty!")
                SoundFx.error(player)
            }
        }

        set(
            25, Items.make(
                Material.BOOKSHELF,
                "<${Text.INFO}>Edit Random Skin Pool",
                "<${Text.MUTED}>Add/remove Java usernames",
                "<${Text.MUTED}>Pool size: ${plugin.skins.getPool().size}"
            )
        ) { SkinPoolMenu(plugin, player).open() }

        set(40, Items.backButton("Admin Panel")) { AdminMainMenu(plugin, player).open() }
    }
}

class SkinPoolMenu(
    private val plugin: FracturedCore,
    player: Player
) : GuiMenu(player, "<${Text.INFO}><bold>Random Skin Pool</bold>", 6) {

    override fun build() {
        fillBorder()
        val slots = innerSlots()
        val pool = plugin.skins.getPool()

        pool.take(slots.size).forEachIndexed { idx, name ->
            set(
                slots[idx],
                Items.make(
                    Material.PLAYER_HEAD,
                    "<${Text.LIGHT}>$name",
                    "<${Text.GOOD}>Left-Click: Apply to me",
                    "<${Text.BAD}>Right-Click: Remove from pool"
                )
            ) { event ->
                if (event.isRightClick) {
                    plugin.skins.removeFromPool(name)
                    SoundFx.toggleOff(player)
                    refresh()
                } else {
                    plugin.skins.setSkin(player, name, player)
                    SoundFx.success(player)
                }
            }
        }

        set(
            45, Items.make(
                Material.ANVIL,
                "<${Text.GOOD}>+ Add Username",
                "<${Text.MUTED}>Add a Java username to the pool"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.GOOD}>Add Skin Username",
                "Enter a Java Edition username to add to the random pool.",
                "Username",
                "",
                16,
                onCancel = { SkinPoolMenu(plugin, player).open() }
            ) { name ->
                if (name.isNotBlank()) {
                    plugin.skins.addToPool(name)
                    SoundFx.success(player)
                }
                SkinPoolMenu(plugin, player).open()
            }
        }

        set(49, Items.backButton("Nick & Skins")) { NickSkinMenu(plugin, player).open() }
    }
}

