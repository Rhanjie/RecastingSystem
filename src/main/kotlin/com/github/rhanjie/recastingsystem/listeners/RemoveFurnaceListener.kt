package com.github.rhanjie.recastingsystem.listeners

import com.github.rhanjie.recastingsystem.RecastingSystem
import com.github.rhanjie.recastingsystem.utilities.UsefulMethods
import org.bukkit.ChatColor
import org.bukkit.Material
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent

class RemoveFurnaceListener: Listener {
    @EventHandler(priority = EventPriority.NORMAL)
    public fun onNoticeBoardClick(event: BlockBreakEvent) {
        if (!onValidate(event)) {
            return
        }

        val player = event.player

        val location = event.block.location
        UsefulMethods.removeFoundryFurnace(location)

        player.sendMessage("${ChatColor.GREEN}Usunąłeś piec hutniczy!")
    }

    private fun onValidate(event: BlockBreakEvent): Boolean {
        val block = event.block
        if (block.type != Material.FURNACE) {
            return false
        }

        val foundryFurnaces = RecastingSystem.access.foundryFurnaces
        if (!foundryFurnaces.containsKey(block.location)) {
            return false
        }

        return true
    }
}