package com.github.rhanjie.recastingsystem.models

import com.github.rhanjie.recastingsystem.RecastingSystem
import nl.knokko.customitems.plugin.CustomItemsPlugin
import nl.knokko.customitems.plugin.set.item.CustomItem
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack


class FoundryFurnace constructor(val location: Location) {
    lateinit var inventory: Inventory
        private set

    private var infoItem = ItemStack(Material.LAVA, 1)
    private var fuel: ItemStack? = null
    private var mixtureContent = mutableMapOf<Material, Int>()

    init {
        this.createInventory()
    }

    private fun createInventory() {
        inventory = Bukkit.createInventory(null, 9, "${ChatColor.GOLD}Piec hutniczy")

        val backgroundItem = ItemStack(Material.BLACK_STAINED_GLASS_PANE, 1)

        inventory.setItem(0, backgroundItem)

        val lavaItem = ItemStack(Material.LAVA, 1)
        inventory.setItem(3, lavaItem)

        inventory.setItem(5, backgroundItem)

        val buttonItem = ItemStack(Material.STONE_BUTTON, 1)
        buttonItem.itemMeta!!.setDisplayName("Odlej")
        inventory.setItem(6, buttonItem)
        buttonItem.itemMeta!!.setDisplayName("Opróżnij")
        inventory.setItem(7, buttonItem)

        inventory.setItem(8, backgroundItem)
    }

    fun serveInteraction(player: Player, event: InventoryClickEvent) {
        val slot = event.slot

        when (slot) {
            0, 3, 5, 8 -> event.isCancelled = true

            1 -> addNewMaterial(player, event)
            2 -> addNewFuel(player, event)
            6 -> castBars(player, event)
            7 -> removeMixture(player, event)
        }
    }

    private fun addNewMaterial(player: Player, event: InventoryClickEvent) {
        val item = event.currentItem

        val action = event.action
        if (action != InventoryAction.PLACE_ONE || item == null) {
            event.isCancelled = true

            return
        }

        val type = item.type
        if (mixtureContent.containsKey(type)) {
            val amount = mixtureContent[type]!! + 1
            mixtureContent[type] = amount
        }

        else mixtureContent[type] = 1

        this.updateInfo()

        player.sendMessage("${ChatColor.GREEN}Dodałeś nowy element do mieszaniny!")
    }

    private fun addNewFuel(player: Player, event: InventoryClickEvent) {
        val item = event.currentItem

        fuel = item
    }

    private fun castBars(player: Player, event: InventoryClickEvent) {
        val ingotName = getIngotFromMixture()
        if (ingotName != "") {
            val ingot: CustomItem = CustomItemsPlugin.getInstance().set.getItem(ingotName)
            player.inventory.addItem(ingot.create(1))

            player.sendMessage("${ChatColor.GREEN}Z mieszaniny wytopiła się nowa wspaniała sztabka!")
        }

        else  player.sendMessage("${ChatColor.RED}Niestety z mieszaniny nie powstała żadna sztabka!")

        mixtureContent.clear()
        this.updateInfo()
    }

    private fun getIngotFromMixture(): String {
        val castingRecipes = RecastingSystem.access.castingRecipes

        for (recipe in castingRecipes) {
            var isThatRecipe = true

            for (element in recipe.value) {
                try {
                    val material = Material.valueOf(element.material)

                    if (!mixtureContent.containsKey(material) || mixtureContent[material] != element.amount) {
                        isThatRecipe = false

                        break
                    }
                }

                catch (exception: IllegalArgumentException) {
                    Bukkit.getLogger().warning("Casting recipe has undefined material!")
                    isThatRecipe = false

                    break
                }
            }

            if (isThatRecipe) {
                return recipe.key
            }
        }

        return ""
    }

    private fun removeMixture(player: Player, event: InventoryClickEvent) {
        event.isCancelled = true

        val action = event.action
        if (action != InventoryAction.PLACE_ALL)
            return

        mixtureContent.clear()
        this.updateInfo()

        player.sendMessage("${ChatColor.GREEN}Wyczysciles mieszanine!")
    }

    private fun updateInfo() {
        val data = infoItem.itemMeta
        data ?: return

        data.setDisplayName("Aktualna mieszanina")

        val description = mutableListOf<String>()
        if (mixtureContent.isNotEmpty()) {
            for (item in mixtureContent) {
                description.add("- ${item.value} ${item.key}")
            }
        }

        else description.add("")

        data.lore = description
        infoItem.itemMeta = data

        inventory.setItem(3, infoItem)
    }
}