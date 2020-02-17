package com.github.rhanjie.recastingsystem.utilities

import com.github.rhanjie.recastingsystem.RecastingSystem
import com.github.rhanjie.recastingsystem.models.FoundryFurnace
import com.github.rhanjie.recastingsystem.utilities.database.Transaction
import com.songoda.kingdoms.manager.game.GameManagement
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.Material
import java.sql.ResultSet
import java.sql.Timestamp
import java.time.LocalDateTime
import java.util.*

class UsefulMethods {
    companion object {
        private val plugin = RecastingSystem.access
        private val databaseManager = plugin.databaseManager

        fun addFoundryFurnace(kingdomId: String, location: Location): Boolean {
            location.world ?: return false

            val query = databaseManager.updateQuery()
            val preparedStatement = query.setQuery(
                "INSERT INTO foundry_furnaces (kingdom_id, world_uuid, pos_x, pos_y, pos_z, last_tax_date) " +
                "VALUES (?, ?, ?, ?, ?, now()) ON DUPLICATE KEY UPDATE world_uuid = world_uuid;")

            preparedStatement ?: return false

            val uuid: String = location.world?.uid.toString()
            preparedStatement.setString(1, kingdomId)
            preparedStatement.setString(2, uuid)
            preparedStatement.setInt(3, location.blockX)
            preparedStatement.setInt(4, location.blockY)
            preparedStatement.setInt(5, location.blockZ)

            query.execute()

            val resultSet = preparedStatement.generatedKeys
            if (!resultSet.next()) {
                Bukkit.getLogger().severe("[RecastingSystem] Nie udało się zarejestrować pieca hutniczego w bazie danych!")

                return false
            }

            val id = resultSet.getInt(1)
            val foundryFurnaces = plugin.foundryFurnaces
            val currentTime = Timestamp.valueOf(LocalDateTime.now())

            foundryFurnaces[location] = FoundryFurnace(id, kingdomId, currentTime, 0, null)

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
                "UPDATE foundry_furnaces SET last_tax_date = ?, fuel_amount = ?, item_result = ? WHERE id = ?;")

            if (preparedStatement == null) {
                Bukkit.getLogger().severe("[RecastingSystem] Coś poszło nie tak podczas zapisywania zawartości pieców hutniczych do bazy danych!")

                return
            }

            val foundryFurnaces = plugin.foundryFurnaces
            for (foundryFurnacePair in foundryFurnaces) {
                val foundryFurnace = foundryFurnacePair.value

                preparedStatement.setTimestamp(1, foundryFurnace.lastTaxDate)
                preparedStatement.setInt(2, foundryFurnace.amountToUse)
                preparedStatement.setString(3, foundryFurnace.getResultItemName())
                preparedStatement.setInt(4, foundryFurnace.id)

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

        fun removeFoundryFurnace(id: Int): Boolean {
            var deleteQuery = databaseManager.updateQuery()
            var preparedStatement = deleteQuery.setQuery(
                "DELETE FROM foundry_furnaces_content WHERE furnace_id = ?;")

            if (preparedStatement == null) {
                Bukkit.getLogger().severe("[RecastingSystem] Coś poszło nie tak podczas " +
                        "usuwania zawartości pieców hutniczych z bazy danych!")

                return false
            }

            preparedStatement.setInt(1, id)
            deleteQuery.execute()

            deleteQuery = databaseManager.updateQuery()
            preparedStatement = deleteQuery.setQuery("DELETE FROM foundry_furnaces WHERE id = ?;")

            if (preparedStatement == null) {
                Bukkit.getLogger().severe("[RecastingSystem] Coś poszło nie tak podczas " +
                        "usuwania pieca hutniczych z bazy danych!")

                return false
            }

            preparedStatement.setInt(1, id)
            deleteQuery.execute()

            return true
        }

        fun removeBrokenFoundryFurnace(location: Location) {
            val selectQuery = databaseManager.selectQuery()
            var preparedStatement = selectQuery.setQuery(
                "SELECT id FROM foundry_furnaces WHERE world_uuid = ? AND pos_x = ? AND pos_y = ? AND pos_z = ?;")

            if (preparedStatement == null) {
                Bukkit.getLogger().severe("[RecastingSystem] Coś poszło nie tak podczas " +
                        "pobierania id pieca hutniczego z bazy danych!")

                return
            }

            preparedStatement.setString(1, location.world.toString())
            preparedStatement.setInt(2, location.blockX)
            preparedStatement.setInt(3, location.blockY)
            preparedStatement.setInt(4, location.blockZ)
            selectQuery.execute()

            val result = selectQuery.resultSet
            if (result == null || !result.next()) {
                Bukkit.getLogger().severe("[RecastingSystem] Problem z pobraniem id pieca hutniczego na podanej pozycji!")

                return
            }

            val id = result.getInt("id")

            var deleteQuery = databaseManager.updateQuery()
            preparedStatement = deleteQuery.setQuery(
                "DELETE FROM foundry_furnaces_content WHERE furnace_id = ?;")

            if (preparedStatement == null) {
                Bukkit.getLogger().severe("[RecastingSystem] Coś poszło nie tak podczas " +
                        "usuwania zawartości pieców hutniczych z bazy danych!")

                return
            }

            preparedStatement.setInt(1, id)
            deleteQuery.execute()

            deleteQuery = databaseManager.updateQuery()
            preparedStatement = deleteQuery.setQuery("DELETE FROM foundry_furnaces WHERE id = ?;")

            if (preparedStatement == null) {
                Bukkit.getLogger().severe("[RecastingSystem] Coś poszło nie tak podczas " +
                        "usuwania pieca hutniczych z bazy danych!")

                return
            }

            preparedStatement.setInt(1, id)
            deleteQuery.execute()

            Bukkit.getLogger().info("[RecastingSystem] Pomyślnie usunięto uszkodzony piec hutniczy!")
        }

        fun collectTaxes() {
            Bukkit.getLogger().info("[RecastingSystem] Nastał moment pobrania podatków")

            val kingdomsManager = GameManagement.getKingdomManager()

            val foundryFurnaces = plugin.foundryFurnaces
            for (foundryFurnacePair in foundryFurnaces.toList()) {
                val foundryFurnace = foundryFurnacePair.second
                val kingdomId = foundryFurnace.kingdomId

                val offlineKingdom = kingdomsManager.kingdomList[UUID.fromString(kingdomId)]
                if (offlineKingdom == null) {
                    Bukkit.getLogger().severe("[RecastingSystem] W bazie danych istnieje odwołanie do nieistniejącego królestwa!")

                    continue
                }

                val kingdom = offlineKingdom.kingdom

                val currentTime = LocalDateTime.now()
                val extraHours = plugin.config.getLong("Furnace.TaxHoursTime")
                val time = foundryFurnace.lastTaxDate.toLocalDateTime().plusHours(extraHours)

                if (currentTime.isAfter(time)) {
                    if (!kingdomsManager.kingdomList.containsKey(UUID.fromString(kingdomId))) {
                        Bukkit.getLogger().severe("[RecastingSystem] W bazie danych istnieje odwołanie do nieistniejącego królestwa!")

                        continue
                    }

                    val tax = plugin.config.getInt("Furnace.TaxCost")
                    val owner = Bukkit.getPlayer(kingdom.king)

                    if (kingdom.resourcepoints < tax) {
                        val block = foundryFurnacePair.first.block
                        block.type = Material.AIR

                        foundryFurnaces.remove(foundryFurnacePair.first)
                        removeFoundryFurnace(foundryFurnace.id)

                        owner?.sendMessage("${ChatColor.RED}Twoje królestwo nie stać na " +
                                "opłacenie podatku za piec hutniczy, który został usunięty!")

                        continue
                    }

                    kingdom.resourcepoints -= tax
                    foundryFurnace.lastTaxDate = Timestamp.valueOf(currentTime)

                    owner?.sendMessage("Pobrano podatek w wysokości ${ChatColor.GOLD}$tax${ChatColor.WHITE}!")
                }
            }

        }
    }
}