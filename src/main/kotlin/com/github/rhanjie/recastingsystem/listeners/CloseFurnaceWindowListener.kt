package com.github.rhanjie.recastingsystem.listeners

import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent

class CloseFurnaceWindowListener : Listener {
    @EventHandler(priority = EventPriority.NORMAL)
    fun onFurnaceWindowClose(event: InventoryCloseEvent) {
        event.player.sendMessage("onFurnaceWindowClose")

        //TODO: Implement the method
    }
}