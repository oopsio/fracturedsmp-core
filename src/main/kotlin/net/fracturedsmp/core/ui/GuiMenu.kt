package net.fracturedsmp.core.ui

import net.fracturedsmp.core.util.Items
import net.fracturedsmp.core.util.SoundFx
import net.fracturedsmp.core.util.Text
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

abstract class GuiMenu(
    protected val player: Player,
    private val title: String,
    private val rows: Int
) : InventoryHolder {

    private val inv: Inventory = Bukkit.createInventory(this, rows * 9, Text.parse(title))
    private val actions = mutableMapOf<Int, (InventoryClickEvent) -> Unit>()
    protected var allowPlayerInventoryClicks = false

    override fun getInventory(): Inventory = inv

    abstract fun build()

    open fun onClose() {}

    fun open() {
        inv.clear()
        actions.clear()
        build()
        player.openInventory(inv)
    }

    fun refresh() {
        inv.clear()
        actions.clear()
        build()
    }

    protected fun set(slot: Int, item: ItemStack, onClick: ((InventoryClickEvent) -> Unit)? = null) {
        if (slot !in 0 until inv.size) return
        inv.setItem(slot, item)
        if (onClick != null) {
            actions[slot] = { event ->
                onClick(event)
            }
        }
    }

    protected fun fill(material: Material = Material.GRAY_STAINED_GLASS_PANE) {
        val pane = Items.filler(material)
        for (i in 0 until inv.size) {
            if (inv.getItem(i) == null) inv.setItem(i, pane)
        }
    }

    protected fun fillBorder(material: Material = Material.BLACK_STAINED_GLASS_PANE) {
        val pane = Items.filler(material)
        val size = inv.size
        for (i in 0 until size) {
            val row = i / 9
            val col = i % 9
            if (row == 0 || row == rows - 1 || col == 0 || col == 8) {
                if (inv.getItem(i) == null) inv.setItem(i, pane)
            }
        }
    }

    protected fun innerSlots(): List<Int> = buildList {
        for (r in 1 until rows - 1) {
            for (c in 1..7) {
                add(r * 9 + c)
            }
        }
    }

    protected fun handleClick(event: InventoryClickEvent) {
        if (event.clickedInventory == inv) {
            event.isCancelled = true
            val action = actions[event.slot] ?: return
            SoundFx.click(player)
            action(event)
        } else if (!allowPlayerInventoryClicks) {
            event.isCancelled = true
        }
    }

    companion object : Listener {
        @EventHandler
        fun onInventoryClick(event: InventoryClickEvent) {
            val holder = event.inventory.holder
            if (holder is GuiMenu) {
                holder.handleClick(event)
            }
        }

        @EventHandler
        fun onInventoryClose(event: InventoryCloseEvent) {
            val holder = event.inventory.holder
            if (holder is GuiMenu) {
                holder.onClose()
            }
        }
    }
}

