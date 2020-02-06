package com.github.rhanjie.recastingsystem.utilities

import com.github.rhanjie.recastingsystem.RecastingSystem
import com.github.rhanjie.recastingsystem.models.FoundryFurnace
import com.github.rhanjie.recastingsystem.utilities.database.Transaction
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

            val id = resultSet.getInt(1)
            val foundryFurnaces = plugin.foundryFurnaces

            foundryFurnaces[location] = FoundryFurnace(id, 0, null)

            return true
        }

        fun getAllFoundryFurnacesFromDatabase(): ResultSet? {
            val query = databaseManager.selectQuery()
            query.setQuery("SELECT * FROM foundry_furnaces;")
            query.execute()

            return query.resultSet
        }

        fun getAllFoundryFurnacesContentFromDatabase(): ResultSet? {
            val query = databaseManager.selectQuery()
            query.setQuery("SELECT * FROM foundry_furnaces_content;")
            query.execute()

            return query.resultSet
        }

        fun saveAllFoundryFurnacesStateToDatabase() {
            val transaction: Transaction = databaseManager.transaction()
            transaction.start()

            val query = databaseManager.updateQuery()
            val preparedStatement = query.setQuery(
                "UPDATE foundry_furnaces SET fuel_amount = ?, item_result = ? WHERE id = ?;")

            if (preparedStatement == null) {
                Bukkit.getLogger().severe("[RecastingSystem] Coś poszło nie tak podczas zapisywania zawartości pieców hutniczych do bazy danych!")

                return
            }

            val foundryFurnaces = plugin.foundryFurnaces
            for (foundryFurnace in foundryFurnaces) {
                val obj = foundryFurnace.value

                preparedStatement.setInt(1, obj.amountToUse)
                preparedStatement.setString(2, obj.getResultItemName())
                preparedStatement.setInt(3, obj.id)

                query.execute()
            }

            transaction.commit()
        }

        fun saveAllFoundryFurnacesContentToDatabase() {
            val deleteQuery = databaseManager.updateQuery()
            deleteQuery.setQuery("DELETE FROM foundry_furnaces_content;")
            deleteQuery.execute()

            val transaction: Transaction = databaseManager.transaction()
            transaction.start()

            val query = databaseManager.updateQuery()
            val preparedStatement = query.setQuery(
                "INSERT INTO foundry_furnaces_content (furnace_id, item, amount) " +
                "VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE furnace_id = furnace_id;")

            if (preparedStatement == null) {
                Bukkit.getLogger().severe("[RecastingSystem] Coś poszło nie tak podczas zapisywania zawartości pieców hutniczych do bazy danych!")

                return
            }

            val foundryFurnaces = plugin.foundryFurnaces
            for (foundryFurnace in foundryFurnaces) {
                val obj = foundryFurnace.value

                for (content in obj.mixtureContent) {
                    preparedStatement.setInt(1, obj.id)
                    preparedStatement.setString(2, content.key.toString())
                    preparedStatement.setInt(3, content.value)

                    query.execute()
                }
            }

            transaction.commit()
        }

        fun removeFoundryFurnace(location: Location) {
            val foundryFurnaces = plugin.foundryFurnaces
            if (!foundryFurnaces.containsKey(location)) {
                return
            }

            val id = foundryFurnaces[location]!!.id

            var deleteQuery = databaseManager.updateQuery()
            var preparedStatement = deleteQuery.setQuery(
                "DELETE FROM foundry_furnaces_content WHERE furnace_id = ?;")

            if (preparedStatement == null) {
                Bukkit.getLogger().severe("[RecastingSystem] Coś poszło nie tak podczas " +
                        "zapisywania zawartości pieców hutniczych do bazy danych!")

                return
            }

            preparedStatement.setInt(1, id)
            deleteQuery.execute()

            deleteQuery = databaseManager.updateQuery()
            preparedStatement = deleteQuery.setQuery("DELETE FROM foundry_furnaces WHERE id = $id;")

            if (preparedStatement == null) {
                Bukkit.getLogger().severe("[RecastingSystem] Coś poszło nie tak podczas " +
                        "zapisywania zawartości pieców hutniczych do bazy danych!")

                return
            }

            preparedStatement.setInt(1, id)

            deleteQuery.execute()
        }
    }
}