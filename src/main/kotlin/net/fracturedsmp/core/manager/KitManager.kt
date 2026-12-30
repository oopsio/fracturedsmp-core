package net.fracturedsmp.core.manager

import net.fracturedsmp.core.FracturedCore
import net.fracturedsmp.core.util.Text.sendBad
import net.fracturedsmp.core.util.Text.sendGood
import net.fracturedsmp.core.util.YamlStore
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import java.util.UUID

data class Kit(
    val id: String,
    var displayName: String,
    var category: String = "General",
    var icon: Material = Material.CHEST,
    var permission: String = "",
    var cooldownSeconds: Long = 0,
    var oneTime: Boolean = false,
    var deathKit: Boolean = false,
    var randomPool: Boolean = true,
    var contents: List<ItemStack?> = List(36) { null },
    var armor: List<ItemStack?> = List(4) { null },
    var offhand: ItemStack? = null,
    var enderChest: List<ItemStack?> = List(27) { null }
)

class KitManager(private val plugin: FracturedCore) {
    private val store = YamlStore(plugin, "kits.yml")
    private val kits = linkedMapOf<String, Kit>()
    private val categories = linkedSetOf("General", "PvP", "Event", "Team", "Death", "Starter")

    private val cooldowns = mutableMapOf<UUID, MutableMap<String, Long>>()
    private val claimedOneTime = mutableMapOf<UUID, MutableSet<String>>()

    init {
        load()
    }

    fun reload() {
        store.reload()
        load()
    }

    private fun load() {
        kits.clear()
        val cfg = store.config
        categories.addAll(cfg.getStringList("categories"))

        val kitsSec = cfg.getConfigurationSection("kits")
        if (kitsSec != null) {
            for (id in kitsSec.getKeys(false)) {
                val s = kitsSec.getConfigurationSection(id) ?: continue
                val iconName = s.getString("icon", "CHEST") ?: "CHEST"
                val kit = Kit(
                    id = id.lowercase(),
                    displayName = s.getString("displayName", id) ?: id,
                    category = s.getString("category", "General") ?: "General",
                    icon = Material.matchMaterial(iconName) ?: Material.CHEST,
                    permission = s.getString("permission", "") ?: "",
                    cooldownSeconds = s.getLong("cooldownSeconds", 0),
                    oneTime = s.getBoolean("oneTime", false),
                    deathKit = s.getBoolean("deathKit", false),
                    randomPool = s.getBoolean("randomPool", true),
                    contents = readItems(s.getList("contents"), 36),
                    armor = readItems(s.getList("armor"), 4),
                    offhand = s.getItemStack("offhand"),
                    enderChest = readItems(s.getList("enderChest"), 27)
                )
                kits[kit.id] = kit
                categories.add(kit.category)
            }
        }

        claimedOneTime.clear()
        val claimSec = cfg.getConfigurationSection("claims")
        if (claimSec != null) {
            for (uuidStr in claimSec.getKeys(false)) {
                val uuid = runCatching { UUID.fromString(uuidStr) }.getOrNull() ?: continue
                claimedOneTime[uuid] = claimSec.getStringList(uuidStr).toMutableSet()
            }
        }
    }

    fun save() {
        val cfg = store.config
        cfg.set("categories", categories.toList())
        cfg.set("kits", null)

        for ((id, kit) in kits) {
            val base = "kits.$id"
            cfg.set("$base.displayName", kit.displayName)
            cfg.set("$base.category", kit.category)
            cfg.set("$base.icon", kit.icon.name)
            cfg.set("$base.permission", kit.permission)
            cfg.set("$base.cooldownSeconds", kit.cooldownSeconds)
            cfg.set("$base.oneTime", kit.oneTime)
            cfg.set("$base.deathKit", kit.deathKit)
            cfg.set("$base.randomPool", kit.randomPool)
            cfg.set("$base.contents", kit.contents)
            cfg.set("$base.armor", kit.armor)
            cfg.set("$base.offhand", kit.offhand)
            cfg.set("$base.enderChest", kit.enderChest)
        }

        cfg.set("claims", null)
        for ((uuid, set) in claimedOneTime) {
            cfg.set("claims.$uuid", set.toList())
        }
        store.save()
    }

    @Suppress("UNCHECKED_CAST")
    private fun readItems(raw: List<*>?, size: Int): List<ItemStack?> {
        val out = MutableList<ItemStack?>(size) { null }
        raw?.forEachIndexed { idx, value ->
            if (idx < size && value is ItemStack) {
                out[idx] = value.clone()
            }
        }
        return out
    }

    fun allKits(): List<Kit> = kits.values.toList()
    fun getKit(id: String): Kit? = kits[id.lowercase()]
    fun getCategories(): List<String> = categories.toList()

    fun addCategory(name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty()) {
            categories.add(clean)
            save()
        }
    }

    fun kitsInCategory(category: String): List<Kit> =
        kits.values.filter { it.category.equals(category, ignoreCase = true) }

    fun deathKits(): List<Kit> = kits.values.filter { it.deathKit }

    fun createFromPlayer(idRaw: String, source: Player, category: String = "General"): Kit {
        val id = idRaw.lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        val inv = source.inventory
        val kit = Kit(
            id = id,
            displayName = idRaw,
            category = category,
            icon = inv.itemInMainHand.takeIf { it.type != Material.AIR }?.type ?: Material.CHEST,
            contents = List(36) { inv.getItem(it)?.clone() },
            armor = List(4) { inv.armorContents.getOrNull(it)?.clone() },
            offhand = inv.itemInOffHand.takeIf { it.type != Material.AIR }?.clone(),
            enderChest = List(27) { source.enderChest.getItem(it)?.clone() }
        )
        kits[id] = kit
        categories.add(category)
        save()
        return kit
    }

    fun updateFromPlayer(kit: Kit, source: Player) {
        val inv = source.inventory
        kit.contents = List(36) { inv.getItem(it)?.clone() }
        kit.armor = List(4) { inv.armorContents.getOrNull(it)?.clone() }
        kit.offhand = inv.itemInOffHand.takeIf { it.type != Material.AIR }?.clone()
        kit.enderChest = List(27) { source.enderChest.getItem(it)?.clone() }
        save()
    }

    fun deleteKit(id: String) {
        kits.remove(id.lowercase())
        save()
    }

    fun resetClaims(kitId: String) {
        claimedOneTime.values.forEach { it.remove(kitId.lowercase()) }
        cooldowns.values.forEach { it.remove(kitId.lowercase()) }
        save()
    }

    fun remainingCooldownSeconds(player: Player, kit: Kit): Long {
        if (player.isOp || kit.cooldownSeconds <= 0) return 0
        val last = cooldowns[player.uniqueId]?.get(kit.id) ?: return 0
        val elapsed = (System.currentTimeMillis() - last) / 1000L
        return (kit.cooldownSeconds - elapsed).coerceAtLeast(0)
    }

    fun hasClaimedOneTime(player: Player, kit: Kit): Boolean =
        kit.id in (claimedOneTime[player.uniqueId] ?: emptySet())

    fun giveKit(target: Player, kit: Kit, force: Boolean = false, sender: Player? = null): Boolean {
        if (!force) {
            if (kit.permission.isNotBlank() && !target.isOp && !target.hasPermission(kit.permission)) {
                (sender ?: target).sendBad("No permission for kit <#f8fafc>${kit.displayName}")
                return false
            }
            if (kit.oneTime && !target.isOp && hasClaimedOneTime(target, kit)) {
                (sender ?: target).sendBad("Kit <#f8fafc>${kit.displayName}<${net.fracturedsmp.core.util.Text.BAD}> is one-time and already claimed.")
                return false
            }
            val rem = remainingCooldownSeconds(target, kit)
            if (rem > 0) {
                (sender ?: target).sendBad("Kit <#f8fafc>${kit.displayName}<${net.fracturedsmp.core.util.Text.BAD}> is on cooldown (${rem}s left).")
                return false
            }
        }

        val inv = target.inventory
        inv.clear()
        for (i in 0 until 36) {
            inv.setItem(i, kit.contents.getOrNull(i)?.clone())
        }
        inv.armorContents = Array(4) { kit.armor.getOrNull(it)?.clone() }
        inv.setItemInOffHand(kit.offhand?.clone() ?: ItemStack(Material.AIR))

        target.enderChest.clear()
        for (i in 0 until 27) {
            target.enderChest.setItem(i, kit.enderChest.getOrNull(i)?.clone())
        }

        if (!force && kit.cooldownSeconds > 0) {
            cooldowns.getOrPut(target.uniqueId) { mutableMapOf() }[kit.id] = System.currentTimeMillis()
        }
        if (!force && kit.oneTime) {
            claimedOneTime.getOrPut(target.uniqueId) { mutableSetOf() }.add(kit.id)
            save()
        }

        target.sendGood("Received kit <#f8fafc>${kit.displayName}<${net.fracturedsmp.core.util.Text.GOOD}>!")
        return true
    }

    fun giveAll(kit: Kit, force: Boolean = true): Int {
        var count = 0
        for (p in Bukkit.getOnlinePlayers()) {
            if (giveKit(p, kit, force = force)) count++
        }
        return count
    }

    fun giveRandomKit(target: Player, category: String? = null): Kit? {
        val pool = kits.values.filter {
            it.randomPool && (category == null || it.category.equals(category, ignoreCase = true))
        }
        if (pool.isEmpty()) return null
        val chosen = pool.random()
        giveKit(target, chosen, force = true)
        return chosen
    }

    fun giveRandomKitAll(category: String? = null): Int {
        var count = 0
        for (p in Bukkit.getOnlinePlayers()) {
            if (giveRandomKit(p, category) != null) count++
        }
        return count
    }
}

