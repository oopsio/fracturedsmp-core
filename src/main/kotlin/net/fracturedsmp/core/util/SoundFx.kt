package net.fracturedsmp.core.util

import org.bukkit.Sound
import org.bukkit.entity.Player

object SoundFx {
    fun click(p: Player) = p.playSound(p.location, Sound.UI_BUTTON_CLICK, 0.5f, 1.15f)
    fun toggleOn(p: Player) = p.playSound(p.location, Sound.BLOCK_NOTE_BLOCK_PLING, 0.6f, 1.6f)
    fun toggleOff(p: Player) = p.playSound(p.location, Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.8f)
    fun success(p: Player) = p.playSound(p.location, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.3f)
    fun error(p: Player) = p.playSound(p.location, Sound.ENTITY_VILLAGER_NO, 0.6f, 1.0f)
    fun open(p: Player) = p.playSound(p.location, Sound.BLOCK_CHEST_OPEN, 0.4f, 1.2f)
}

