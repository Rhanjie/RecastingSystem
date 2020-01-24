package com.github.rhanjie.recastingsystem.listeners

import com.github.rhanjie.recastingsystem.RecastingSystem
import org.bukkit.Material
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerInteractEvent

class OpenFurnaceListener: Listener {
    @EventHandler(priority = EventPriority.NORMAL)
    public fun onOpenFurnace(event: PlayerInteractEvent) {
        val player = event.player
        val block = event.clickedBlock
        block ?: return

        if (block.type != Material.FURNACE)
            return

        val location = block.location
        val foundryFurnaces = RecastingSystem.access.foundryFurnaces

        if (!foundryFurnaces.containsKey(location))
            return

        val foundryFurnace = foundryFurnaces[location]!!
        event.isCancelled = true

        player.openInventory(foundryFurnace.inventory)
    }
}