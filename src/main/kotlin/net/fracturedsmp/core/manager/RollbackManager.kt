package net.fracturedsmp.core.manager

import net.fracturedsmp.core.FracturedCore
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

data class InventorySnapshot(
    val id: String,
    val timestamp: String,
    val reason: String,
    val contents: Array<ItemStack?>,
    val armor: Array<ItemStack?>,
    val offhand: ItemStack?,
    val enderChest: Array<ItemStack?>,
    val health: Double,
    val foodLevel: Int,
    val level: Int,
    val exp: Float,
    val location: Location
)

class RollbackManager(private val plugin: FracturedCore) {
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss")
    private val snapshots = mutableMapOf<UUID, MutableList<InventorySnapshot>>()

    fun capture(player: Player, reason: String = "Manual"): InventorySnapshot {
        val inv = player.inventory
        val snap = InventorySnapshot(
            id = UUID.randomUUID().toString().take(8),
            timestamp = LocalTime.now().format(timeFmt),
            reason = reason,
            contents = Array(36) { inv.getItem(it)?.clone() },
            armor = Array(4) { inv.armorContents.getOrNull(it)?.clone() },
            offhand = inv.itemInOffHand.clone(),
            enderChest = Array(27) { player.enderChest.getItem(it)?.clone() },
            health = player.health,
            foodLevel = player.foodLevel,
            level = player.level,
            exp = player.exp,
            location = player.location.clone()
        )
        val list = snapshots.getOrPut(player.uniqueId) { mutableListOf() }
        list.add(0, snap)
        val max = plugin.features.maxRollbacksPerPlayer
        while (list.size > max) list.removeAt(list.lastIndex)
        return snap
    }

    fun captureAll(reason: String = "Mass Snapshot"): Int {
        var count = 0
        for (p in Bukkit.getOnlinePlayers()) {
            capture(p, reason)
            count++
        }
        return count
    }

    fun getSnapshots(uuid: UUID): List<InventorySnapshot> = snapshots[uuid] ?: emptyList()

    fun playersWithSnapshots(): List<UUID> = snapshots.keys.filter { !snapshots[it].isNullOrEmpty() }

    fun restore(player: Player, snap: InventorySnapshot) {
        val inv = player.inventory
        inv.clear()
        for (i in 0 until 36) inv.setItem(i, snap.contents.getOrNull(i)?.clone())
        inv.armorContents = Array(4) { snap.armor.getOrNull(it)?.clone() }
        inv.setItemInOffHand(snap.offhand?.clone())

        player.enderChest.clear()
        for (i in 0 until 27) player.enderChest.setItem(i, snap.enderChest.getOrNull(i)?.clone())

        val maxHp = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH)?.value ?: 20.0
        player.health = snap.health.coerceIn(1.0, maxHp)
        player.foodLevel = snap.foodLevel
        player.level = snap.level
        player.exp = snap.exp
    }
}

