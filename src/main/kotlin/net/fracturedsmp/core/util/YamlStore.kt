package net.fracturedsmp.core.util

import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File

class YamlStore(plugin: JavaPlugin, fileName: String) {
    val file = File(plugin.dataFolder, fileName)
    var config: YamlConfiguration = load()
        private set

    private fun load(): YamlConfiguration {
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            file.createNewFile()
        }
        return YamlConfiguration.loadConfiguration(file)
    }

    fun reload() {
        config = load()
    }

    fun save() {
        file.parentFile?.mkdirs()
        config.save(file)
    }
}

