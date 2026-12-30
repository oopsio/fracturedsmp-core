package net.fracturedsmp.core.util

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.text.minimessage.MiniMessage
import org.bukkit.command.CommandSender

object Text {
    private val mm = MiniMessage.miniMessage()

    const val PRIMARY = "#ff5c6c"
    const val ACCENT = "#ffb74d"
    const val GOOD = "#5eead4"
    const val BAD = "#f87171"
    const val INFO = "#93c5fd"
    const val MUTED = "#94a3b8"
    const val DARK = "#475569"
    const val LIGHT = "#f8fafc"
    const val PURPLE = "#c4b5fd"

    const val PREFIX = "<#ff5c6c><bold>FRACTURED</bold> <#475569>» <#f8fafc>"

    fun parse(raw: String): Component =
        mm.deserialize(raw).decoration(TextDecoration.ITALIC, false)

    fun parsePlain(raw: String): Component =
        mm.deserialize(raw)

    fun strip(component: Component): String =
        net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(component)

    fun CommandSender.send(message: String) {
        sendMessage(mm.deserialize("$PREFIX$message"))
    }

    fun CommandSender.sendRaw(message: String) {
        sendMessage(mm.deserialize(message))
    }

    fun CommandSender.sendGood(message: String) = send("<$GOOD>$message")
    fun CommandSender.sendBad(message: String) = send("<$BAD>$message")
    fun CommandSender.sendWarn(message: String) = send("<$ACCENT>$message")
    fun CommandSender.sendInfo(message: String) = send("<$INFO>$message")
}

