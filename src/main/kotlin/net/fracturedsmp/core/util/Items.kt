package net.fracturedsmp.core.util

import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemFlag
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.SkullMeta

object Items {

    fun make(
        material: Material,
        name: String,
        vararg lore: String,
        amount: Int = 1,
        glow: Boolean = false
    ): ItemStack {
        val item = ItemStack(material, amount)
        val meta = item.itemMeta ?: return item
        meta.displayName(Text.parse(name))
        if (lore.isNotEmpty()) {
            meta.lore(lore.map { Text.parse(it) })
        }
        meta.addItemFlags(
            ItemFlag.HIDE_ATTRIBUTES,
            ItemFlag.HIDE_ADDITIONAL_TOOLTIP,
            ItemFlag.HIDE_ENCHANTS
        )
        if (glow) {
            meta.setEnchantmentGlintOverride(true)
        }
        item.itemMeta = meta
        return item
    }

    fun toggle(
        name: String,
        enabled: Boolean,
        vararg description: String,
        onMat: Material = Material.LIME_DYE,
        offMat: Material = Material.GRAY_DYE
    ): ItemStack {
        val status = if (enabled) "<${Text.GOOD}><bold>ENABLED</bold>" else "<${Text.BAD}><bold>DISABLED</bold>"
        val loreLines = buildList {
            description.forEach { add("<${Text.MUTED}>$it") }
            add("")
            add("<${Text.MUTED}>Status: $status")
            add("<${Text.ACCENT}>Click to toggle")
        }
        return make(
            if (enabled) onMat else offMat,
            if (enabled) "<${Text.GOOD}>$name" else "<${Text.MUTED}>$name",
            *loreLines.toTypedArray(),
            glow = enabled
        )
    }

    fun skull(owner: Player, name: String, vararg lore: String): ItemStack {
        val item = ItemStack(Material.PLAYER_HEAD)
        val meta = item.itemMeta as? SkullMeta ?: return item
        meta.owningPlayer = owner
        meta.displayName(Text.parse(name))
        if (lore.isNotEmpty()) meta.lore(lore.map { Text.parse(it) })
        item.itemMeta = meta
        return item
    }

    fun skullOffline(uuid: java.util.UUID, name: String, vararg lore: String): ItemStack {
        val item = ItemStack(Material.PLAYER_HEAD)
        val meta = item.itemMeta as? SkullMeta ?: return item
        meta.owningPlayer = Bukkit.getOfflinePlayer(uuid)
        meta.displayName(Text.parse(name))
        if (lore.isNotEmpty()) meta.lore(lore.map { Text.parse(it) })
        item.itemMeta = meta
        return item
    }

    fun filler(material: Material = Material.GRAY_STAINED_GLASS_PANE): ItemStack =
        make(material, " ")

    fun backButton(label: String = "Back"): ItemStack =
        make(Material.ARROW, "<${Text.ACCENT}>← $label", "<${Text.MUTED}>Return to previous menu")

    fun closeButton(): ItemStack =
        make(Material.BARRIER, "<${Text.BAD}>Close", "<${Text.MUTED}>Close this menu")

    fun prevPage(): ItemStack =
        make(Material.SPECTRAL_ARROW, "<${Text.INFO}>← Previous Page")

    fun nextPage(): ItemStack =
        make(Material.SPECTRAL_ARROW, "<${Text.INFO}>Next Page →")
}

