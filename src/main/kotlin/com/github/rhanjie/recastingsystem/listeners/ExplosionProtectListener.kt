package com.github.rhanjie.recastingsystem.listeners

import org.bukkit.Material
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityExplodeEvent

class ExplosionProtectListener: Listener {
    @EventHandler(priority = EventPriority.NORMAL)
    public fun onExplosion(event: EntityExplodeEvent) {
        val blocks = event.blockList().toTypedArray()

        for (block in blocks) {
            if (block.type == Material.FURNACE) {
                event.blockList().remove(block)
            }
        }
    }
}