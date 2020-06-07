package com.github.rhanjie.recastingsystem.commands

import com.github.rhanjie.recastingsystem.RecastingSystem
import com.github.rhanjie.recastingsystem.utilities.UsefulMethods
import org.bukkit.ChatColor
import org.bukkit.Material
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

class PluginCommands : CommandExecutor {
    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (args.isEmpty())
            return this.helpCommand(sender)

        val argument = args[0].toLowerCase()
        if (argument == "r" || argument == "reload") {
            return this.reloadCommand(sender)
        }

        if (sender !is Player) {
            sender.sendMessage("Tylko gracz może używać komend tego pluginu")

            return false
        }

        when (argument) {
            "h", "help"         -> return this.helpCommand(sender)
            "i", "info"         -> return this.infoCommand(sender)
            "f", "furnace"      -> return this.createFurnaceCommand(sender)

            else -> sender.sendMessage("${ChatColor.RED}Nieznana komenda!")
        }

        return false
    }

    private fun helpCommand(sender: CommandSender): Boolean {
        val help = StringBuilder().apply {
            append("--- [LISTA KOMEND] ---\n")
            append("${ChatColor.GREEN}/rs help\n")
            append("${ChatColor.GREEN}/rs info\n")
            append("${ChatColor.GREEN}/rs reload\n")
            append("${ChatColor.GREEN}/rs furnace\n")
        }

        sender.sendMessage(help.toString())
        return true
    }

    private fun infoCommand(player: Player): Boolean {
        //DO NOT MODIFY THIS METHOD

        val help = StringBuilder().apply {
            append("${ChatColor.WHITE}------ ${ChatColor.GREEN}RecastingSystem ${RecastingSystem.version}" +
                    "(for minecraft ${ChatColor.GOLD}1.13.2${ChatColor.WHITE}) ------\n")
            append("${ChatColor.GOLD}Author: ${ChatColor.WHITE}Marcin 'RhAnjiE' Dyla\n")
            append("${ChatColor.GOLD}Github: ${ChatColor.WHITE}https://github.com/Rhanjie\n")
            append("${ChatColor.GOLD}Linkedin: ${ChatColor.WHITE}https://linkedin.com/in/rhanjie/\n")
        }

        player.sendMessage(help.toString())
        return true
    }

    private fun reloadCommand(sender: CommandSender): Boolean {
        if (!sender.hasPermission("RecastingSystem.Admin.Reload")) {
            sender.sendMessage("${ChatColor.RED}Nie masz uprawnień, aby używać tej komendy!")

            return false
        }

        RecastingSystem.access.reload()
        sender.sendMessage("${ChatColor.GOLD}[RecastingSystem] ${ChatColor.GREEN}Plugin został przeładowany!")

        return true
    }

    private fun createFurnaceCommand(player: Player): Boolean {
        //TODO: Check if player has permission to place blocks on the area

        val config = RecastingSystem.access.config
        val furnaceCreateCost = config.getInt("Furnace.CreateCost")
        //TODO: Get money from player using vault api

        val ignoredMaterials = setOf(
            Material.AIR, Material.CAVE_AIR, Material.VOID_AIR,
            Material.GRASS, Material.CHORUS_FLOWER)

        val block = player.getTargetBlock(ignoredMaterials, 10)
        val location = block.location
        location.y += 1

        val foundryFurnaces = RecastingSystem.access.foundryFurnaces
        if (foundryFurnaces.containsKey(location)) {
            player.sendMessage("${ChatColor.RED}Na podanej pozycji juz istnieje piec hutniczy!")

            return false
        }

        location.block.type = Material.FURNACE

        UsefulMethods.addFoundryFurnace(player.uniqueId.toString(), location)
        player.sendMessage("${ChatColor.GREEN}Stworzyłeś piec hutniczy!")
        player.sendMessage("Pobrano ${ChatColor.GOLD}$furnaceCreateCost ${ChatColor.WHITE}punktów zasobów")

        return true
    }
}