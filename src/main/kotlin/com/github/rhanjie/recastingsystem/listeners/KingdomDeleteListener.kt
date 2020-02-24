package com.github.rhanjie.recastingsystem.listeners;

import com.github.rhanjie.recastingsystem.RecastingSystem
import com.songoda.kingdoms.events.KingdomDeleteEvent
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.event.Listener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;

class KingdomDeleteListener: Listener {
    @EventHandler(priority = EventPriority.NORMAL)
    public fun onKingdomDelete(event: KingdomDeleteEvent) {
        val plugin = RecastingSystem.access
        val foundryFurnaces = plugin.foundryFurnaces

        val kingdom = event.kingdom
        val kingdomId = kingdom.kingdomUuid.toString()

        val filteredFurnaces = foundryFurnaces.filterValues { it.kingdomId == kingdomId}
        for (filteredFurnace in filteredFurnaces) {
            foundryFurnaces.remove(filteredFurnace.key)
        }

        Bukkit.getPlayer(kingdom.king)?.sendMessage("${ChatColor.GREEN}Pomyślnie usunięto wszystkie królewskie piece hutnicze!")
    }
}