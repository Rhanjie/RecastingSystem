package com.github.rhanjie.recastingsystem.listeners

import com.github.rhanjie.recastingsystem.RecastingSystem
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent

class FurnaceMenuInteractionListener : Listener {
    @EventHandler(priority = EventPriority.NORMAL)
    fun onMenuInteract(event: InventoryClickEvent) {
        val player = event.whoClicked as? Player ?: return
        val clickedInventory = event.clickedInventory

        if (!event.view.title.contains("Piec hutniczy"))
            return

        if (event.action == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            event.isCancelled = true

            return
        }

        val furnaces = RecastingSystem.access.foundryFurnaces
        for (element in furnaces) {
            val furnace = element.value

            if (clickedInventory != furnace.inventory)
                continue

            furnace.serveInteraction(player, event)
            return
        }
    }
}