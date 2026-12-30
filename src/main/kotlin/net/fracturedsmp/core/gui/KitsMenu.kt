package net.fracturedsmp.core.gui

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.manager.Kit
import net.fracturedsmp.core.ui.Dialogs
import net.fracturedsmp.core.ui.GuiMenu
import net.fracturedsmp.core.util.Items
import net.fracturedsmp.core.util.SoundFx
import net.fracturedsmp.core.util.Text
import net.fracturedsmp.core.util.Text.sendGood
import net.fracturedsmp.core.util.Text.sendWarn
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player

class KitsMenu(
    private val plugin: FracturedCore,
    player: Player,
    private val selectedCategory: String? = null
) : GuiMenu(player, "<${Text.ACCENT}><bold>Kits</bold> <${Text.DARK}>• <${Text.MUTED}>${selectedCategory ?: "All"}", 6) {

    override fun build() {
        fillBorder()

        val cats = plugin.kits.getCategories()
        set(
            1, Items.make(
                if (selectedCategory == null) Material.BOOK else Material.PAPER,
                if (selectedCategory == null) "<${Text.GOOD}><bold>All Categories</bold>" else "<${Text.MUTED}>All Categories",
                glow = selectedCategory == null
            )
        ) { KitsMenu(plugin, player, null).open() }

        cats.take(6).forEachIndexed { idx, cat ->
            val active = selectedCategory.equals(cat, ignoreCase = true)
            set(
                2 + idx,
                Items.make(
                    if (active) Material.CHEST_MINECART else Material.CHEST,
                    if (active) "<${Text.GOOD}><bold>$cat</bold>" else "<${Text.INFO}>$cat",
                    "<${Text.MUTED}>${plugin.kits.kitsInCategory(cat).size} kits",
                    glow = active
                )
            ) { KitsMenu(plugin, player, cat).open() }
        }

        val kits = if (selectedCategory == null) plugin.kits.allKits() else plugin.kits.kitsInCategory(selectedCategory)
        val slots = innerSlots()
        kits.take(slots.size).forEachIndexed { idx, kit ->
            set(
                slots[idx],
                Items.make(
                    kit.icon,
                    "<${Text.ACCENT}><bold>${kit.displayName}</bold>",
                    "<${Text.MUTED}>Category: <${Text.LIGHT}>${kit.category}",
                    "<${Text.MUTED}>Cooldown: <${Text.LIGHT}>${kit.cooldownSeconds}s",
                    "<${Text.MUTED}>One-Time: ${if (kit.oneTime) "<${Text.GOOD}>YES" else "<${Text.MUTED}>NO"}",
                    "<${Text.MUTED}>Death Kit: ${if (kit.deathKit) "<${Text.BAD}>YES" else "<${Text.MUTED}>NO"}",
                    "<${Text.MUTED}>Random Pool: ${if (kit.randomPool) "<${Text.GOOD}>YES" else "<${Text.MUTED}>NO"}",
                    if (kit.permission.isNotBlank()) "<${Text.MUTED}>Perm: <${Text.INFO}>${kit.permission}" else "<${Text.MUTED}>Perm: <${Text.GOOD}>None",
                    "",
                    "<${Text.GOOD}>Left-Click: Edit kit",
                    "<${Text.INFO}>Right-Click: Give to self"
                )
            ) { event ->
                if (event.isRightClick) {
                    plugin.kits.giveKit(player, kit, force = true)
                    SoundFx.success(player)
                } else {
                    KitDetailMenu(plugin, player, kit).open()
                }
            }
        }

        set(
            45, Items.make(
                Material.ANVIL,
                "<${Text.GOOD}><bold>+ Create Kit</bold>",
                "<${Text.MUTED}>Saves your current inventory,",
                "<${Text.MUTED}>armor, offhand & enderchest"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.GOOD}>Create New Kit",
                "Saves your current inventory, armor, offhand & enderchest!",
                "Kit Name",
                "",
                32,
                onCancel = { KitsMenu(plugin, player, selectedCategory).open() }
            ) { name ->
                if (name.isNotBlank()) {
                    val kit = plugin.kits.createFromPlayer(name, player, selectedCategory ?: "General")
                    player.sendGood("Created kit <#f8fafc>${kit.displayName}<${Text.GOOD}>!")
                    SoundFx.success(player)
                    KitDetailMenu(plugin, player, kit).open()
                } else {
                    KitsMenu(plugin, player, selectedCategory).open()
                }
            }
        }

        set(
            46, Items.make(
                Material.OAK_SIGN,
                "<${Text.INFO}>+ Add Category",
                "<${Text.MUTED}>Create a custom kit category"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.INFO}>New Kit Category",
                "Enter a name for the new category.",
                "Category Name",
                "",
                24,
                onCancel = { KitsMenu(plugin, player, selectedCategory).open() }
            ) { cat ->
                if (cat.isNotBlank()) plugin.kits.addCategory(cat)
                SoundFx.success(player)
                KitsMenu(plugin, player, cat.ifBlank { selectedCategory }).open()
            }
        }

        set(
            52, Items.make(
                Material.ENDER_CHEST,
                "<${Text.PURPLE}><bold>Random Kit (All)</bold>",
                "<${Text.MUTED}>Gives every online player a random kit",
                "<${Text.MUTED}>from ${selectedCategory ?: "all categories"}"
            )
        ) {
            val count = plugin.kits.giveRandomKitAll(selectedCategory)
            if (count > 0) {
                player.sendGood("Gave random kits to <${Text.LIGHT}>$count<${Text.GOOD}> players!")
                SoundFx.success(player)
            } else {
                player.sendWarn("No kits in random pool!")
                SoundFx.error(player)
            }
        }

        set(49, Items.backButton("Admin Panel")) { AdminMainMenu(plugin, player).open() }
    }
}

class KitDetailMenu(
    private val plugin: FracturedCore,
    player: Player,
    private val kit: Kit
) : GuiMenu(player, "<${Text.ACCENT}><bold>Kit:</bold> <${Text.LIGHT}>${kit.displayName}", 5) {

    override fun build() {
        fillBorder()

        set(
            10, Items.make(
                Material.CHEST,
                "<${Text.GOOD}>Give To Self",
                "<${Text.MUTED}>Equip inventory, armor, offhand & echest"
            )
        ) {
            plugin.kits.giveKit(player, kit, force = true)
            SoundFx.success(player)
        }

        set(
            11, Items.make(
                Material.BEACON,
                "<${Text.INFO}>Give To All Online",
                "<${Text.MUTED}>Force-gives this kit to everyone"
            )
        ) {
            val count = plugin.kits.giveAll(kit, force = true)
            player.sendGood("Gave <#f8fafc>${kit.displayName}<${Text.GOOD}> to $count players.")
            SoundFx.success(player)
        }

        set(
            12, Items.make(
                Material.PLAYER_HEAD,
                "<${Text.ACCENT}>Give To Player",
                "<${Text.MUTED}>Pick an online player"
            )
        ) { KitGivePlayerMenu(plugin, player, kit).open() }

        set(
            14, Items.make(
                Material.CLOCK,
                "<${Text.INFO}>Cooldown: <${Text.LIGHT}>${kit.cooldownSeconds}s",
                "<${Text.ACCENT}>Click to edit"
            )
        ) {
            Dialogs.numberInput(
                player,
                "<${Text.INFO}>Kit Cooldown",
                "Cooldown in seconds (0 = none).",
                "Seconds",
                kit.cooldownSeconds.toInt(),
                0, 86400,
                onCancel = { KitDetailMenu(plugin, player, kit).open() }
            ) { sec ->
                kit.cooldownSeconds = sec.toLong()
                plugin.kits.save()
                SoundFx.success(player)
                KitDetailMenu(plugin, player, kit).open()
            }
        }

        set(
            15, Items.make(
                Material.TRIPWIRE_HOOK,
                "<${Text.PURPLE}>Access: <${Text.LIGHT}>${kit.permission.ifBlank { "Everyone" }}",
                "<${Text.ACCENT}>Click to edit"
            )
        ) {
            Dialogs.textInput(
                player,
                "<${Text.PURPLE}>Kit Permission",
                "Leave blank so anyone can claim it.",
                "Permission Node",
                kit.permission,
                64,
                onCancel = { KitDetailMenu(plugin, player, kit).open() }
            ) { perm ->
                kit.permission = perm
                plugin.kits.save()
                SoundFx.success(player)
                KitDetailMenu(plugin, player, kit).open()
            }
        }

        set(
            16, Items.make(
                Material.OAK_SIGN,
                "<${Text.ACCENT}>Category: <${Text.LIGHT}>${kit.category}",
                "<${Text.ACCENT}>Click to change"
            )
        ) {
            val cats = plugin.kits.getCategories()
            val idx = cats.indexOfFirst { it.equals(kit.category, ignoreCase = true) }
            kit.category = cats[(idx + 1) % cats.size]
            plugin.kits.save()
            SoundFx.click(player)
            refresh()
        }

        set(19, Items.toggle("One-Time Kit", kit.oneTime, "Players can only claim once")) {
            kit.oneTime = !kit.oneTime
            plugin.kits.save()
            if (kit.oneTime) SoundFx.toggleOn(player) else SoundFx.toggleOff(player)
            refresh()
        }

        set(20, Items.toggle("Death Kit", kit.deathKit, "Auto-given on respawn", onMat = Material.SKELETON_SKULL)) {
            kit.deathKit = !kit.deathKit
            plugin.kits.save()
            if (kit.deathKit) SoundFx.toggleOn(player) else SoundFx.toggleOff(player)
            refresh()
        }

        set(21, Items.toggle("Random Pool", kit.randomPool, "Included in random kit rolls", onMat = Material.ENDER_CHEST)) {
            kit.randomPool = !kit.randomPool
            plugin.kits.save()
            if (kit.randomPool) SoundFx.toggleOn(player) else SoundFx.toggleOff(player)
            refresh()
        }

        set(
            23, Items.make(
                Material.CRAFTING_TABLE,
                "<${Text.GOOD}>Save From My Inventory",
                "<${Text.MUTED}>Updates items, armor, offhand & enderchest"
            )
        ) {
            plugin.kits.updateFromPlayer(kit, player)
            player.sendGood("Updated kit <#f8fafc>${kit.displayName}<${Text.GOOD}> from your inventory!")
            SoundFx.success(player)
        }

        set(
            24, Items.make(
                Material.MILK_BUCKET,
                "<${Text.INFO}>Reset Claims/Cooldowns",
                "<${Text.MUTED}>Let players claim this kit again"
            )
        ) {
            plugin.kits.resetClaims(kit.id)
            player.sendGood("Reset claims & cooldowns for <#f8fafc>${kit.displayName}.")
            SoundFx.success(player)
        }

        set(
            25, Items.make(
                Material.TNT,
                "<${Text.BAD}><bold>Delete Kit</bold>",
                "<${Text.MUTED}>Permanently remove this kit"
            )
        ) {
            Dialogs.confirm(
                player,
                "<${Text.BAD}>Delete Kit?",
                "Permanently delete kit '${kit.displayName}'?",
                onNo = { KitDetailMenu(plugin, player, kit).open() },
                onYes = {
                    plugin.kits.deleteKit(kit.id)
                    player.sendWarn("Deleted kit ${kit.displayName}.")
                    KitsMenu(plugin, player).open()
                }
            )
        }

        set(40, Items.backButton("Kits")) { KitsMenu(plugin, player, kit.category).open() }
    }
}

class KitGivePlayerMenu(
    private val plugin: FracturedCore,
    player: Player,
    private val kit: Kit
) : GuiMenu(player, "<${Text.ACCENT}>Give Kit: <${Text.LIGHT}>${kit.displayName}", 5) {

    override fun build() {
        fillBorder()
        val slots = innerSlots()
        Bukkit.getOnlinePlayers().take(slots.size).forEachIndexed { idx, target ->
            set(slots[idx], Items.skull(target, "<${Text.LIGHT}>${target.name}", "<${Text.ACCENT}>Click to give kit")) {
                plugin.kits.giveKit(target, kit, force = true, sender = player)
                SoundFx.success(player)
            }
        }
        set(40, Items.backButton("Kit Details")) { KitDetailMenu(plugin, player, kit).open() }
    }
}

