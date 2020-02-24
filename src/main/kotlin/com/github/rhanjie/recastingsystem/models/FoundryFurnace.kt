package com.github.rhanjie.recastingsystem.models

import com.github.rhanjie.recastingsystem.RecastingSystem
import nl.knokko.customitems.plugin.CustomItemsPlugin
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryMoveItemEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import java.sql.Timestamp

class FoundryFurnace constructor(val id: Int, val kingdomId: String, var lastTaxDate: Timestamp, var amountToUse: Int, resultItem: ItemStack?) {
    lateinit var inventory: Inventory
        private set

    private var infoItem = ItemStack(Material.LAVA_BUCKET, 1)
    var mixtureContent = mutableMapOf<Material, Int>()
        private set

    var isUsing = false

    init {
        this.createInventory()

        if (resultItem != null) {
            inventory.setItem(13, resultItem)
        }
    }

    private fun createInventory() {
        inventory = Bukkit.createInventory(null, 18, "${ChatColor.GREEN}Piec hutniczy")

        this.createHintPanel()
        this.updateInfo()

        val buttonItem = ItemStack(Material.STONE_BUTTON, 1)

        this.modifyItemName(buttonItem, "Odlej")
        inventory.setItem(15, buttonItem)

        this.modifyItemName(buttonItem, "Opróżnij")
        inventory.setItem(16, buttonItem)
    }

    private fun createHintPanel() {
        val backgroundItem = ItemStack(Material.BLACK_STAINED_GLASS_PANE, 1)
        this.modifyItemName(backgroundItem, " ")

        for (i in 0..8) {
            inventory.setItem(i, backgroundItem)
        }

        inventory.setItem(9, backgroundItem)
        inventory.setItem(14, backgroundItem)
        inventory.setItem(17, backgroundItem)

        val mainHintItem = ItemStack(Material.ORANGE_STAINED_GLASS_PANE, 1)
        this.modifyItemName(mainHintItem, "Przedmioty można wrzucać tylko pojedynczo! (PPM)")
        inventory.setItem(0, mainHintItem)

        val hintItem = ItemStack(Material.YELLOW_STAINED_GLASS_PANE, 1)

        this.modifyItemName(hintItem, "Miejsce na przedmioty do mieszaniny")
        inventory.setItem(1, hintItem)

        this.modifyItemName(hintItem, "Miejsce na opał")
        inventory.setItem(2, hintItem)

        this.modifyItemName(hintItem, "Informacje o zawartości mieszaniny i stanie ognia")
        inventory.setItem(3, hintItem)

        this.modifyItemName(hintItem, "Tutaj pojawi się przetopiony przedmiot")
        inventory.setItem(4, hintItem)

        this.modifyItemName(hintItem, "Kliknij, aby sprobowac wytopic przedmiot z mieszaniny")
        inventory.setItem(6, hintItem)

        this.modifyItemName(hintItem, "Kliknij, aby usunac mieszanine")
        inventory.setItem(7, hintItem)
    }

    private fun modifyItemName(item: ItemStack, name: String) {
        val data = item.itemMeta!!
        data.setDisplayName(name)

        item.itemMeta = data
    }

    fun serveInteraction(player: Player, event: InventoryClickEvent) {
        when (event.rawSlot) {
            in 0..8, 9, 12, 14, 17 -> event.isCancelled = true

            10 -> addNewMaterial(player, event)
            11 -> addNewFuel(player, event)
            13 -> takeIngot(event)
            15 -> castBars(player, event)
            16 -> removeMixture(player, event)
        }
    }

    fun getResultItemName(): String {
        val name: String
        val item = inventory.getItem(13)
        item ?: return ""

        val customItem = CustomItemsPlugin.getInstance().set.getItem(item)
        name = if (customItem != null) {
            customItem.name
        }

        else item.type.toString()

        return name
    }

    private fun takeIngot(event: InventoryClickEvent) {
        val action = event.action
        if (action != InventoryAction.PICKUP_ALL && action != InventoryAction.PICKUP_HALF) {
            event.isCancelled = true

            return
        }
    }

    private fun addNewMaterial(player: Player, event: InventoryClickEvent) {
        val slot = event.rawSlot

        val buggedItem = inventory.getItem(slot)
        if (buggedItem != null) {
            player.inventory.addItem(buggedItem)

            inventory.clear(slot)
        }

        val action = event.action
        if (action != InventoryAction.PLACE_ONE) {
            event.isCancelled = true
            inventory.clear(slot)

            return
        }

        Bukkit.getScheduler().scheduleSyncDelayedTask(
            RecastingSystem.access, {
                val item = inventory.getItem(slot)

                if (item != null) {
                    inventory.clear(slot)

                    val customItem = CustomItemsPlugin.getInstance().set.getItem(item)
                    if (customItem == null) {
                        val type = item.type
                        if (mixtureContent.containsKey(type)) {
                            val amount = mixtureContent[type]!! + item.amount
                            mixtureContent[type] = amount
                        }

                        else mixtureContent[type] = item.amount

                        this.updateInfo()

                        player.sendMessage("${ChatColor.GREEN}Dodałeś nowy element do mieszaniny!")
                    }

                    else {
                        player.sendMessage("${ChatColor.RED}Nie mozesz spalić niestandardowych przedmiotów!")
                        player.inventory.addItem(item)
                    }
                }
            }, 0L
        )
    }

    private fun addNewFuel(player: Player, event: InventoryClickEvent) {
        val slot = event.rawSlot

        val buggedItem = inventory.getItem(slot)
        if (buggedItem != null) {
            player.inventory.addItem(buggedItem)

            inventory.clear(slot)
        }

        val action = event.action
        if (action != InventoryAction.PLACE_ONE) {
            event.isCancelled = true
            inventory.clear(slot)

            return
        }

        val fuelItems = RecastingSystem.access.fuelItems

        Bukkit.getScheduler().scheduleSyncDelayedTask(
            RecastingSystem.access, {
                val item = inventory.getItem(slot)

                if (item != null) {
                    inventory.clear(slot)

                    val customItem = CustomItemsPlugin.getInstance().set.getItem(item)
                    if (customItem == null) {
                        val type = item.type.toString()
                        if (type in fuelItems.keys) {
                            amountToUse += fuelItems[type]!! * item.amount

                            player.sendMessage("${ChatColor.GREEN}Zwiększyłeś ogień!")
                        }

                        else player.sendMessage("${ChatColor.RED}Wrzuciles do ognia niepalacy sie smiec!")

                        this.updateInfo()
                    }

                    else {
                        player.sendMessage("${ChatColor.RED}Nie mozesz spalić niestandardowych przedmiotów!")

                        player.inventory.addItem(item)
                    }
                }
            }, 0L
        )
    }

    private fun castBars(player: Player, event: InventoryClickEvent) {
        event.isCancelled = true

        if (mixtureContent.isEmpty()) {
            player.sendMessage("${ChatColor.RED}Nie ma z czego przetopić!")

            return
        }

        if (amountToUse <= 0) {
            player.sendMessage("${ChatColor.RED}Rozpal ogień zanim wytopisz sztabkę!")

            return
        }

        if (inventory.getItem(13) != null) {
            player.sendMessage("${ChatColor.RED}Zwolnij miejsce na nową sztabkę!")

            return
        }

        val ingotName = getIngotFromMixture()
        if (ingotName != "") {
            var itemStack: ItemStack? = null

            try {
                val material = Material.valueOf(ingotName)
                itemStack = ItemStack(material)
            }

            catch(exception: IllegalArgumentException) {
                val ingot = CustomItemsPlugin.getInstance().set.getItem(ingotName)
                if (ingot != null) {
                    itemStack = ingot.create(1)
                }
            }

            if (itemStack != null) {
                val displayName = itemStack.itemMeta!!.displayName
                inventory.setItem(13, itemStack)

                player.sendMessage("${ChatColor.GREEN}Z mieszaniny wytopiła się ${ChatColor.GOLD}$displayName${ChatColor.GREEN}!")
            }

            else {
                player.sendMessage("${ChatColor.RED}Niestety z mieszaniny nie powstał żaden przedmiot!")
                Bukkit.getLogger().warning("[RecastingSystem] ($ingotName) nie istnieje!")
            }
        }

        else  player.sendMessage("${ChatColor.RED}Niestety z mieszaniny nie powstała żadna sztabka!")

        amountToUse -= 1
        mixtureContent.clear()
        this.updateInfo()
    }

    private fun getIngotFromMixture(): String {
        val castingRecipes = RecastingSystem.access.castingRecipes

        for (recipe in castingRecipes) {
            var isThatRecipe = true

            if (mixtureContent.size != recipe.value.size)
                continue

            for (element in mixtureContent) {
                val elementName = element.key.toString()
                val amount = element.value

                isThatRecipe = recipe.value.any {
                        checkingElement ->checkingElement.material == elementName && checkingElement.amount == amount
                }

                if (!isThatRecipe)
                    break
            }

            if (isThatRecipe) {
                return recipe.key
            }
        }

        return ""
    }

    private fun removeMixture(player: Player, event: InventoryClickEvent) {
        event.isCancelled = true

        mixtureContent.clear()
        this.updateInfo()

        player.sendMessage("${ChatColor.GREEN}Wyczysciles mieszanine!")
    }

    fun updateInfo() {
        val data = infoItem.itemMeta
        data ?: return

        data.setDisplayName("Aktualna mieszanina")

        val description = mutableListOf<String>()
        if (mixtureContent.isNotEmpty()) {
            for (item in mixtureContent) {
                description.add("${ChatColor.WHITE}- ${item.value} ${item.key}")
            }
        }

        else description.add("${ChatColor.RED}Pustko")

        description.add("")
        if (amountToUse == 0) {
            description.add("${ChatColor.RED}Ogień wygasnął!")
        }

        else description.add("${ChatColor.GREEN}Ognia wystarczy na ${ChatColor.GOLD}$amountToUse${ChatColor.GREEN} użyć")

        data.lore = description
        infoItem.itemMeta = data

        inventory.setItem(12, infoItem)
    }
}