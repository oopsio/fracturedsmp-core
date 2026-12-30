package net.fracturedsmp.core.util

import net.fracturedsmp.core.FracturedCore
import net.kyori.adventure.inventory.Book
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.entity.Player

object BookHelper {

    fun buildInstructionsBook(plugin: FracturedCore): Book {
        val title = Text.parse(plugin.features.joinBookTitle)
        val author = Text.parse(plugin.features.joinBookAuthor)
        val raw = plugin.features.joinBookText

        val pages = splitIntoPages(raw).map { Text.parsePlain(it) }
        return Book.book(title, author, if (pages.isEmpty()) listOf(Component.text("No instructions set.")) else pages)
    }

    fun openFor(plugin: FracturedCore, player: Player) {
        player.openBook(buildInstructionsBook(plugin))
    }

    fun openForAll(plugin: FracturedCore): Int {
        val book = buildInstructionsBook(plugin)
        var count = 0
        for (p in Bukkit.getOnlinePlayers()) {
            p.openBook(book)
            count++
        }
        return count
    }

    private fun splitIntoPages(text: String, maxChars: Int = 220): List<String> {
        val normalized = text.replace("\\n", "\n")
        if (normalized.isBlank()) return emptyList()

        val pages = mutableListOf<String>()
        var current = StringBuilder()

        for (line in normalized.split("\n")) {
            if (current.length + line.length + 1 > maxChars && current.isNotEmpty()) {
                pages.add(current.toString().trimEnd())
                current = StringBuilder()
            }
            if (current.isNotEmpty()) current.append("\n")
            current.append(line)
        }
        if (current.isNotEmpty()) pages.add(current.toString().trimEnd())
        return pages
    }
}

