package com.github.rhanjie.recastingsystem.utilities

import com.github.rhanjie.recastingsystem.RecastingSystem
import com.github.rhanjie.recastingsystem.models.FoundryFurnace
import org.bukkit.Bukkit
import org.bukkit.Location
import java.sql.ResultSet

class UsefulMethods {
    companion object {
        private val plugin = RecastingSystem.access
        private val databaseManager = plugin.databaseManager

        fun addFoundryFurnace(location: Location): Boolean {
            location.world ?: return false

            val query = databaseManager.updateQuery()
            val preparedStatement = query.setQuery(
                "INSERT INTO foundry_furnaces (world_uuid, pos_x, pos_y, pos_z) " +
                        "VALUES (?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE world_uuid = world_uuid;")

            preparedStatement ?: return false

            val uuid: String = location.world?.uid.toString()
            preparedStatement.setString(1, uuid)
            preparedStatement.setInt(2, location.blockX)
            preparedStatement.setInt(3, location.blockY)
            preparedStatement.setInt(4, location.blockZ)

            query.execute()

            val resultSet = preparedStatement.generatedKeys
            if (!resultSet.next()) {
                Bukkit.getLogger().severe("[RecastingSystem] Nie udało się zarejestrować pieca hutniczego w bazie danych!")

                return false
            }

            val foundryFurnaces = plugin.foundryFurnaces
            foundryFurnaces[location] = FoundryFurnace(location)

            return true
        }

        fun getAllFoundryFurnacesFromDatabase(): ResultSet? {
            val query = databaseManager.selectQuery()
            query.setQuery("SELECT * FROM foundry_furnaces;")
            query.execute()

            return query.resultSet
        }
    }
}