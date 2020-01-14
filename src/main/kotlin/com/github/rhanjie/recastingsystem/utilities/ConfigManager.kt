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
        private lateinit var quests: ArrayList<String>
        private var questsFile: File? = null

        val noticeBoardBlock = Material.CHISELED_STONE_BRICKS

        var questConfiguration: YamlConfiguration? = null

        fun get(id: String): Any? {
            return config.get(id)
        }

        fun loadAll() {
            val dataFolder = RecastingSystem.access.dataFolder

            if (!dataFolder.exists())
                dataFolder.mkdir()

            this.createDefaultConfigIfNotExist()

            questsFile = File(dataFolder.absolutePath, "quests.yml")
            questConfiguration = YamlConfiguration.loadConfiguration(questsFile!!)
            questConfiguration!!.options().copyDefaults(true)
            questConfiguration!!.save(questsFile!!)

            quests = ArrayList()
            val section = questConfiguration!!.getConfigurationSection("Quests")
            val keys: Set<String> = section!!.getKeys(false)
            for (key in keys) {
                Bukkit.getLogger().info("[RecastingSystem] Wczytano quest o nazwie: '$key'")

                quests.add(key)
            }
        }

        private fun createDefaultConfigIfNotExist() {
            config.options().copyDefaults(true)

            config.addDefault("MySQL.Hostname", "localhost")
            config.addDefault("MySQL.Port", "3306")
            config.addDefault("MySQL.Database", "noticeboard_plugin")
            config.addDefault("MySQL.Username", "root")
            config.addDefault("MySQL.Password", "")

            config.addDefault("RecastingSystem.ResetNoticesTime", 6)
            config.addDefault("RecastingSystem.NoticeAmount", 12)
            config.addDefault("RecastingSystem.PlayerMaxQuests", 2)
            config.addDefault("RecastingSystem.QuestExpireTime", 2)

            RecastingSystem.access.saveConfig()
        }

        fun getRandomQuestName(): String {
            return quests.random()
        }
    }
}