package com.github.rhanjie.recastingsystem.listeners

import com.github.rhanjie.recastingsystem.RecastingSystem
import com.github.rhanjie.recastingsystem.utilities.UsefulMethods
import com.songoda.kingdoms.manager.game.GameManagement
import org.bukkit.ChatColor
import org.bukkit.Material
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import java.util.*

class RemoveFurnaceListener: Listener {
    @EventHandler(priority = EventPriority.NORMAL)
    public fun onNoticeBoardDestroy(event: BlockBreakEvent) {
        if (!onValidate(event)) {
            return
        }

        val player = event.player
        val location = event.block.location

        val foundryFurnaces = RecastingSystem.access.foundryFurnaces
        if (!foundryFurnaces.containsKey(location)) {
            return
        }

        val playerManager = GameManagement.getPlayerManager()
        val kingdomPlayer = playerManager.getSession(player)
        val kingdom = kingdomPlayer.kingdom

        if (kingdom == null || kingdom.king != player.uniqueId) {
            player.sendMessage("${ChatColor.RED}Nie możesz niszczyć piecy hutniczych nie będąc zarządcą królestwa!")

            event.isCancelled = true
            return
        }

        val foundryFurnace = foundryFurnaces[location]!!

        val kingdomUuid = UUID.fromString(foundryFurnace.kingdomId)
        if (kingdom.kingdomUuid != kingdomUuid) {
            player.sendMessage("${ChatColor.RED}Podany piec hutniczy należy do innego królestwa!")

            event.isCancelled = true
            return
        }

        val craftingTableRemoveCost = RecastingSystem.access.config.getInt("Furnace.RemoveCost")
        if (kingdom.resourcepoints < craftingTableRemoveCost) {
            player.sendMessage("${ChatColor.RED}Zbyt mało funduszy na usunięcie pieca hutniczego! " +
                    "Potrzeba ${ChatColor.GOLD}$craftingTableRemoveCost")

            event.isCancelled = true
            return
        }

        val id = foundryFurnaces[location]!!.id

        UsefulMethods.removeFoundryFurnace(id)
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