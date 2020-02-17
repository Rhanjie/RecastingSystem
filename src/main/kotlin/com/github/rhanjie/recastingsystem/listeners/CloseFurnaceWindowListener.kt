package com.github.rhanjie.recastingsystem.listeners

import com.github.rhanjie.recastingsystem.RecastingSystem
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryCloseEvent

class CloseFurnaceWindowListener : Listener {
    @EventHandler(priority = EventPriority.NORMAL)
    fun onFurnaceWindowClose(event: InventoryCloseEvent) {
        val closedInventory = event.inventory
        val furnaces = RecastingSystem.access.foundryFurnaces
        for (element in furnaces) {
            val foundryFurnace = element.value

            if (closedInventory != foundryFurnace.inventory)
                continue

            foundryFurnace.isUsing = false
            return
        }
    }
}