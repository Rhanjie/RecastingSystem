package com.github.rhanjie.recastingsystem.utilities

import com.github.rhanjie.recastingsystem.RecastingSystem
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.configuration.file.YamlConfiguration
import java.io.File


class ConfigManager {
    companion object {
        private var config: FileConfiguration = RecastingSystem.access.config

        fun get(id: String): Any? {
            return config.get(id)
        }

        fun loadAll() {
            val dataFolder = RecastingSystem.access.dataFolder

            if (!dataFolder.exists())
                dataFolder.mkdir()

            this.createDefaultConfigIfNotExist()
        }

        private fun createDefaultConfigIfNotExist() {
            config.options().copyDefaults(true)

            config.addDefault("MySQL.Hostname", "localhost")
            config.addDefault("MySQL.Port", "3306")
            config.addDefault("MySQL.Database", "noticeboard_plugin")
            config.addDefault("MySQL.Username", "root")
            config.addDefault("MySQL.Password", "")

            config.addDefault("Furnace.Fuel", mapOf(
                Material.STICK.toString()to 5,
                Material.LAVA_BUCKET.toString() to 100
            ))

            config.addDefault("Furnace.CreateCost", 50)
            config.addDefault("Furnace.TaxCost", 25)
            config.addDefault("Furnace.RemoveCost", 35)
            config.addDefault("Furnace.TaxHoursTime", 2)

            config.addDefault("Recipes.IRON_INGOT", mapOf(
                Material.IRON_ORE.toString() to 1
            ))

            config.addDefault("Recipes.steel", mapOf(
                Material.IRON_ORE.toString() to 1,
                Material.FLINT.toString() to 5
            ))

            config.addDefault("Recipes.silver", mapOf(
                Material.IRON_ORE.toString() to 1,
                Material.GOLD_ORE.toString() to 1,
                Material.FLINT.toString() to 3
            ))

            config.addDefault("Recipes.arcanium", mapOf(
                Material.IRON_ORE.toString() to 1,
                Material.FLINT.toString() to 10,
                Material.NETHER_WART.toString() to 2
            ))

            RecastingSystem.access.saveConfig()
        }
    }
}