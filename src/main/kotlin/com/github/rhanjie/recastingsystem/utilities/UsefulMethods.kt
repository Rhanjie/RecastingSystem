package com.github.rhanjie.recastingsystem.utilities

import com.github.rhanjie.recastingsystem.utilities.database.UpdateQuery
import com.github.rhanjie.recastingsystem.RecastingSystem
import com.github.rhanjie.recastingsystem.utilities.cache.NoticeBoardModel
import com.github.rhanjie.recastingsystem.utilities.cache.QuestModel
import com.github.rhanjie.recastingsystem.utilities.cache.QuestType
import de.tr7zw.nbtapi.NBTItem
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import java.sql.ResultSet
import java.sql.Timestamp
import java.time.LocalDateTime

class UsefulMethods {
    companion object {
        private val plugin = RecastingSystem.access
        private val databaseManager = plugin.databaseManager

        fun addNoticeBoard(location: Location): Boolean {
            location.world ?: return false

            val query = databaseManager.updateQuery()
            val preparedStatement = query.setQuery(
                "INSERT INTO notice_boards (world_uuid, pos_x, pos_y, pos_z) " +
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
                Bukkit.getLogger().severe("Nie udało się zarejestrować tablicy ogłoszeń w bazie danych!")

                return false
            }

            val noticeBoards = plugin.noticeBoards

            val id = resultSet.getInt(1)
            val size = plugin.config.getInt("RecastingSystem.NoticeAmount")
            noticeBoards[location] = NoticeBoardModel(id, size)

            return true
        }

        fun activateQuest(quest: QuestModel, noticeBoardId: Int, playerUUID: String): Int {
            val query = databaseManager.updateQuery()
            val preparedStatement = query.setQuery(
                "INSERT INTO notice_board_quests (name, notice_board_id, owner_id, created_at, remove_at) " +
                        "VALUES (?, ?, ?, now(), ?) ON DUPLICATE KEY UPDATE owner_id = owner_id;")

            preparedStatement ?: return -1

            preparedStatement.setString(1, quest.name)
            preparedStatement.setInt(2, noticeBoardId)
            preparedStatement.setString(3, playerUUID)

            val config = plugin.config
            var currentTime = LocalDateTime.now()
            val additionalHours = config.getLong("RecastingSystem.QuestExpireTime")
            currentTime = currentTime.plusHours(additionalHours)

            val timestamp = Timestamp.valueOf(currentTime)
            preparedStatement.setTimestamp(4, timestamp)

            query.execute()

            val resultSet = preparedStatement.generatedKeys
            if (!resultSet.next()) {
                Bukkit.getLogger().severe("Nie udało się zarejestrować zadania w bazie danych!")

                return -1
            }

            val activeQuests = plugin.activeQuests
            val id = resultSet.getInt(1)

            val hours = config.getLong("RecastingSystem.QuestExpireTime")
            val expireTime = LocalDateTime.now().plusHours(hours)

            quest.playerUuid = playerUUID
            quest.expireTime = expireTime
            activeQuests[id] = quest

            return id
        }

        fun removeNoticeBoard(location: Location) {
            val query = databaseManager.updateQuery()
            val preparedStatement = query.setQuery(
                "DELETE FROM notice_boards WHERE world_uuid = ? AND pos_x = ? AND pos_y = ? AND pos_z = ?;")

            val uuid: String = location.world?.uid.toString()

            preparedStatement ?: return
            preparedStatement.setString(1, uuid)
            preparedStatement.setInt(2, location.blockX)
            preparedStatement.setInt(3, location.blockY)
            preparedStatement.setInt(4, location.blockZ)

            query.execute()

            plugin.noticeBoards.remove(location)
        }

        fun removeActiveQuest(id: Int) {
            val query = databaseManager.updateQuery()
            val preparedStatement = query.setQuery(
                "DELETE FROM notice_board_quests WHERE id = ?")

            preparedStatement ?: return
            preparedStatement.setInt(1, id)

            query.execute()

            plugin.activeQuests.remove(id)
        }

        fun getActiveQuests(): MutableMap<Int, QuestModel> {
            return plugin.activeQuests
        }

        fun getNoticeBoards(): MutableMap<Location, NoticeBoardModel> {
            return plugin.noticeBoards
        }

        fun getAllNoticeBoardsFromDatabase(): ResultSet? {
            val query = databaseManager.selectQuery()
            query.setQuery("SELECT * FROM notice_boards;")
            query.execute()

            return query.resultSet
        }

        fun removeAllExpiredQuests() {
            val query = databaseManager.updateQuery()
            query.setQuery("DELETE FROM notice_board_quests WHERE remove_at < now();")
            query.execute()
        }

        fun getAllActiveQuestsFromDatabase(): ResultSet? {
            val query = databaseManager.selectQuery()
            query.setQuery("SELECT * FROM notice_board_quests;")
            query.execute()

            return query.resultSet
        }

        fun getQuestFromConfig(id: Int, name: String): QuestModel? {
            val questConfig = ConfigManager.questConfiguration
            questConfig ?: return null

            val prefix = "Quests.$name"
            val rawType = questConfig.getString("$prefix.type")

            val type: QuestType?
            rawType ?: return null
            type = when(rawType.toUpperCase()) {
                "ITEM" -> QuestType.ITEM
                "KILL" -> QuestType.KILL
                else   -> null
            }

            type ?: return null

            val description = questConfig.getString("$prefix.lore")
            val targets = mutableMapOf<String, Int>()
            val targetsSection = questConfig.getConfigurationSection("$prefix.target")!!.getKeys(false)
            for (target in targetsSection) {
                val rewardAmount = questConfig.getInt("$prefix.target.${target.toUpperCase()}")

                targets[target] = rewardAmount
            }

            val rewardItems = mutableMapOf<String, Int>()
            val rewardsSection = questConfig.getConfigurationSection("$prefix.reward")!!.getKeys(false)
            for (rewardType in rewardsSection) {
                val rewardAmount = questConfig.getInt("$prefix.reward.$rewardType")

                rewardItems[rewardType] = rewardAmount
            }

            return QuestModel(name, description, type, id, targets, rewardItems)
        }

        fun checkIfPlayerHasLessQuestsThanMax(playerUUID: String): Boolean {
            val activeQuests = plugin.activeQuests
            val filteredQuests = activeQuests.filterValues {
                it.playerUuid == playerUUID
            }

            val maxQuests = plugin.config.getInt("RecastingSystem.PlayerMaxQuests")

            return filteredQuests.size < maxQuests
        }

        fun getAllQuestNotesFromInventory(): List<ItemStack> {
            //TODO: Finish it

            return listOf()
        }

        fun updateItemQuestNoteNBT(quest: QuestModel, player: Player, note: ItemStack): ItemStack {
            val itemNbt = NBTItem(note)
            val inventory = player.inventory

            val targets = quest.targets
            for (target in targets) {
                val materialName = target.key.toUpperCase()
                val material = Material.valueOf(materialName)

                var sum = 0
                val foundItems = inventory.all(material)
                for (foundItem in foundItems) {
                    sum += foundItem.value.amount
                }

                itemNbt.setInteger("quest_$materialName", sum)
            }

            return itemNbt.item
        }

        fun splitLongDescriptionToLines(text: String, splitter: String): List<String> {
            val words = text.split(splitter)
            val lines = mutableListOf<String>()

            var i = 0
            var line = "${ChatColor.GOLD}Opis: ${ChatColor.WHITE}"

            for (word in words) {
                line += "$word "

                if (++i > 4) {
                    lines.add(line)

                    line = "${ChatColor.WHITE} "
                    i = 0
                }
            }

            lines.add(line)
            return lines
        }
    }
}