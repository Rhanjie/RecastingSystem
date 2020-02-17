package com.github.rhanjie.recastingsystem.listeners

import com.github.rhanjie.recastingsystem.RecastingSystem
import org.bukkit.ChatColor
import org.bukkit.Material
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent

class OpenFurnaceListener: Listener {
    @EventHandler(priority = EventPriority.NORMAL)
    public fun onOpenFurnace(event: PlayerInteractEvent) {
        val player = event.player
        val block = event.clickedBlock
        block ?: return

        if (event.action != Action.RIGHT_CLICK_BLOCK)
            return

        if (block.type != Material.FURNACE)
            return

        val location = block.location
        val foundryFurnaces = RecastingSystem.access.foundryFurnaces

        if (!foundryFurnaces.containsKey(location))
            return

        val foundryFurnace = foundryFurnaces[location]!!
        event.isCancelled = true

        if (foundryFurnace.isUsing) {
            player.sendMessage("${ChatColor.RED}Piec jest aktualnie uzywany przez kogoś innego. Spróbuj ponownie za chwilę")

            return
        }

        player.openInventory(foundryFurnace.inventory)
        foundryFurnace.isUsing = true
    }
}