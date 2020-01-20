package com.github.rhanjie.recastingsystem.listeners

import com.github.rhanjie.recastingsystem.RecastingSystem
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent

class FurnaceMenuInteractionListener : Listener {
    @EventHandler(priority = EventPriority.NORMAL)
    fun onMenuInteract(event: InventoryClickEvent) {
        val player = event.whoClicked as? Player ?: return

        val location = player.getTargetBlock(null, 10).location
        val furnances = RecastingSystem.access.foundryFurnances

        if (!furnances.containsKey(location)) {
            return
        }

        val furnance = furnances[location]!!
        if (event.clickedInventory != furnance.inventory) {
            return
        }

        furnance.serveInteraction(player, event)
    }
}