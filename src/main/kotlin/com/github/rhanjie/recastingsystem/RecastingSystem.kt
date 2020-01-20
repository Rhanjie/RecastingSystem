package com.github.rhanjie.recastingsystem

import com.github.rhanjie.recastingsystem.listeners.FurnaceMenuInteractionListener
import com.github.rhanjie.recastingsystem.listeners.OpenFurnaceListener
import com.github.rhanjie.recastingsystem.models.FoundryFurnance
import com.github.rhanjie.recastingsystem.utilities.ConfigManager
import com.github.rhanjie.recastingsystem.utilities.database.DatabaseManager
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.plugin.java.JavaPlugin

class RecastingSystem : JavaPlugin() {
    companion object {
        lateinit var access: RecastingSystem
        lateinit var version: String
    }

    lateinit var databaseManager: DatabaseManager
        private set

    var foundryFurnances = mutableMapOf<Location, FoundryFurnance>()

    override fun onEnable() {
        access = this
        version = "1.0-Snapshot"

        ConfigManager.loadAll()

        this.initMySQL()
        this.registerCommands()
        this.registerListeners()
    }

    fun reload() {
        this.reloadConfig()
        ConfigManager.loadAll()

        this.initMySQL()
    }

    private fun initMySQL() {
        if (!this.isDatabaseDriverAvailable()) {
            System.err.println("[RecastingSystem] Sterownik JDBC jest niedostępny!")
            this.server.pluginManager.disablePlugin(this)

            return
        }

        if (!this.connectToDatabase()) {
            System.err.println("[RecastingSystem] Nie można połączyć się z bazą danych!")
            this.pluginLoader.disablePlugin(this)

            return
        }

        val createFoundryFurnacesListTable =
            "CREATE TABLE IF NOT EXISTS foundry_furnaces(id INT AUTO_INCREMENT NOT NULL PRIMARY KEY, " +
                    "world_uuid VARCHAR(100) NOT NULL, pos_x INT NOT NULL, pos_y INT NOT NULL, pos_z INT NOT NULL) " +
                    "ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;"

        databaseManager.updateQuery().setQuery(createFoundryFurnacesListTable)!!.execute()
    }

    private fun registerCommands() {
        //this.getCommand("rs")!!.setExecutor(PluginCommands())
    }

    private fun registerListeners() {
        val manager = this.server.pluginManager

        manager.registerEvents(OpenFurnaceListener(), this)
        manager.registerEvents(FurnaceMenuInteractionListener(), this)
    }

    private fun isDatabaseDriverAvailable(): Boolean {
        return try {
            Class.forName("com.mysql.jdbc.Driver")

            true
        }

        catch (exception: ClassNotFoundException) {
            exception.printStackTrace()

            Bukkit.getPluginManager().disablePlugin(this)
            false
        }
    }

    private fun connectToDatabase(): Boolean {
        val hostname = config.getString("MySQL.Hostname")
        val port = config.getString("MySQL.Port")
        val database = config.getString("MySQL.Database")
        val username = config.getString("MySQL.Username")
        val password = config.getString("MySQL.Password")

        if (hostname == null || port == null || database == null || username == null || password == null) {
            Bukkit.getPluginManager().disablePlugin(this)

            return false

        }

        val connectionString = "jdbc:mysql://$hostname:$port/$database"
        databaseManager = DatabaseManager(connectionString, username, password)

        return true
    }
}