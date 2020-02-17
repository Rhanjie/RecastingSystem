package com.github.rhanjie.recastingsystem

import com.github.rhanjie.recastingsystem.commands.PluginCommands
import com.github.rhanjie.recastingsystem.listeners.*
import com.github.rhanjie.recastingsystem.models.FoundryFurnace
import com.github.rhanjie.recastingsystem.models.ItemModel
import com.github.rhanjie.recastingsystem.utilities.ConfigManager
import com.github.rhanjie.recastingsystem.utilities.UsefulMethods
import com.github.rhanjie.recastingsystem.utilities.database.DatabaseManager
import nl.knokko.customitems.plugin.CustomItemsPlugin
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import java.util.*

class RecastingSystem : JavaPlugin() {
    companion object {
        lateinit var access: RecastingSystem
        lateinit var version: String
    }

    lateinit var databaseManager: DatabaseManager
        private set

    var foundryFurnaces = mutableMapOf<Location, FoundryFurnace>()
    var castingRecipes = mutableMapOf<String, List<ItemModel>>()
    var fuelItems = mutableMapOf<String, Int>()

    override fun onEnable() {
        access = this
        version = "1.0"

        ConfigManager.loadAll()

        this.initMySQL()
        this.registerCommands()
        this.registerListeners()

        this.loadCastingRecipes()
        this.loadFoundryFurnaceToCache()
        this.loadFuelItemsToList()

        val minute = 1200L.toInt()
        this.server.scheduler.scheduleSyncRepeatingTask(this,
            { UsefulMethods.collectTaxes() }, 0L, (minute * 15).toLong())
    }

    override fun onDisable() {
        UsefulMethods.saveAllFoundryFurnacesStateToDatabase()
        UsefulMethods.saveAllFoundryFurnacesContentToDatabase()
    }

    fun reload() {
        castingRecipes.clear()
        fuelItems.clear()

        this.reloadConfig()
        ConfigManager.loadAll()

        this.initMySQL()

        this.loadCastingRecipes()
        this.loadFuelItemsToList()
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
            """CREATE TABLE IF NOT EXISTS foundry_furnaces(id INT AUTO_INCREMENT NOT NULL PRIMARY KEY, 
            world_uuid VARCHAR(100) NOT NULL, pos_x INT NOT NULL, pos_y INT NOT NULL, pos_z INT NOT NULL, last_tax_date DATETIME NOT NULL, 
            fuel_amount INT NOT NULL DEFAULT 0, item_result VARCHAR(30) NOT NULL DEFAULT "") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;"""

        databaseManager.updateQuery().setQuery(createFoundryFurnacesListTable)!!.execute()

        val createFoundryFurnacesMixtureContentTable =
            """CREATE TABLE IF NOT EXISTS foundry_furnaces_content(id INT AUTO_INCREMENT NOT NULL PRIMARY KEY, 
            furnace_id INT, item VARCHAR(30) NOT NULL, amount INT NOT NULL, KEY furnace_id (furnace_id), 
            FOREIGN KEY (furnace_id) REFERENCES foundry_furnaces(id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;"""

        databaseManager.updateQuery().setQuery(createFoundryFurnacesMixtureContentTable)!!.execute()
    }

    private fun registerCommands() {
        this.getCommand("rs")!!.setExecutor(PluginCommands())
    }

    private fun registerListeners() {
        val manager = this.server.pluginManager

        manager.registerEvents(OpenFurnaceListener(), this)
        manager.registerEvents(FurnaceMenuInteractionListener(), this)
        manager.registerEvents(RemoveFurnaceListener(), this)
        manager.registerEvents(CloseFurnaceWindowListener(), this)
        manager.registerEvents(ExplosionProtectListener(), this)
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

    private fun loadCastingRecipes() {
        val logger = Bukkit.getLogger()

        val recipes = config.getConfigurationSection("Recipes")!!.getKeys(false)
        loop@for (ingotName in recipes) {
            try {
                Material.valueOf(ingotName)
            }

            catch(exception: IllegalArgumentException) {
                val ingot = CustomItemsPlugin.getInstance().set.getItem(ingotName)
                if (ingot == null) {
                    logger.warning("[RecastingSystem] Znaleziono nieistniejący item ($ingotName)! Ignoruję przepis...")

                    continue
                }
            }

            if (ingotName in castingRecipes) {
                logger.warning("[RecastingSystem] Znaleziono duplikat! Ignoruję przepis...")

                continue
            }

            val rawElements = config.getConfigurationSection("Recipes.$ingotName")!!.getKeys(false)
            val elements = mutableListOf<ItemModel>()

            for (element in rawElements) {
                try {
                    Material.valueOf(element)
                }

                catch(exception: IllegalArgumentException) {
                    logger.warning("[RecastingSystem] Niepoprawny materiał w recepturze! Ignoruję przepis...")

                    continue@loop
                }

                val amount = config.getInt("Recipes.$ingotName.$element")
                elements.add(ItemModel(element, amount))
            }

            castingRecipes[ingotName] = elements
        }
    }

    private fun loadFoundryFurnaceToCache() {
        val data = UsefulMethods.getAllFoundryFurnacesFromDatabase()
        data?: return

        while(data.next()) {
            val id = data.getInt("id")
            val kingdomId = data.getString("kingdom_id")
            val x = data.getInt("pos_x").toDouble()
            val y = data.getInt("pos_y").toDouble()
            val z = data.getInt("pos_z").toDouble()
            val lastTaxDate = data.getTimestamp("kingdom_id")
            val fuelAmount = data.getInt("fuel_amount")
            val itemResult = data.getString("item_result")

            val uuid = data.getString("world_uuid")
            val world = Bukkit.getWorld(UUID.fromString(uuid))

            val location = Location(world, x, y, z)
            if (foundryFurnaces.containsKey(location)) {
                Bukkit.getLogger().warning("[NoticeBoard] Znaleziono zdublowane " +
                        "obiekty pieców hutniczych w bazie danych!")

                continue
            }

            if (location.block.type != Material.FURNACE) {
                Bukkit.getLogger().warning("[NoticeBoard] Zapisany w bazie danych piec hutniczy" +
                        "nie istnieje na serwerze! Spróbuję go usunąć...")

                UsefulMethods.removeBrokenFoundryFurnace(location)
                continue
            }

            var item: ItemStack? = null
            if (itemResult != "") {
                lateinit var material: Material
                try {
                    material = Material.valueOf(itemResult)
                    item = ItemStack(material, 1)
                }

                catch (exception: IllegalArgumentException) {
                    val customItem = CustomItemsPlugin.getInstance().set.getItem(itemResult)
                    if (customItem == null) {
                        Bukkit.getLogger().warning("Niepoprawny materiał w bazie danych! Ignoruję...")

                        continue
                    }

                    else item = customItem.create(1)
                }
            }

            foundryFurnaces[location] = FoundryFurnace(id, kingdomId, lastTaxDate, fuelAmount, item)
        }

        this.loadFoundryFurnaceContentToCache()
    }

    private fun loadFoundryFurnaceContentToCache() {
        val data = UsefulMethods.getAllFoundryFurnacesContentFromDatabase()
        data?: return

        while(data.next()) {
            val furnaceId = data.getInt("furnace_id")
            val itemName = data.getString("item")
            val amount = data.getInt("amount")

            lateinit var material: Material

            try {
                material = Material.valueOf(itemName)
            }

            catch (exception: IllegalArgumentException) {
                Bukkit.getLogger().warning("Niepoprawny materiał w bazie danych! Ignoruję...")

                continue
            }

            val filteredFurnaces = foundryFurnaces.filterValues {
                    foundryFurnace -> foundryFurnace.id == furnaceId
            }

            if (filteredFurnaces.size != 1) {
                Bukkit.getLogger().warning("Znaleziono kilka piecy hutniczych o tym samym ID!")
            }

            for (furnace in filteredFurnaces) {
                (furnace.value).mixtureContent[material] = amount

                (furnace.value).updateInfo()
            }
        }
    }

    private fun loadFuelItemsToList() {
        val fuels = config.getConfigurationSection("Furnace.Fuel")!!.getValues(false)

        for (fuel in fuels) {
            fuelItems[fuel.key] = (fuel.value as Int)
        }
    }

    /*player.getAttribute(Attribute.GENERIC_ARMOR)!!.addModifier(
        AttributeModifier("generic.armor", 7.0, AttributeModifier.Operation.ADD_NUMBER)
    )*/
}