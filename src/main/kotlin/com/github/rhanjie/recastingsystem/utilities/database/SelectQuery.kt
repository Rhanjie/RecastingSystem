package com.github.rhanjie.recastingsystem.utilities.database

import java.sql.SQLException
import java.sql.SQLTimeoutException

class SelectQuery internal constructor(database: DatabaseManager) : Query(database) {
    override fun execute(): Boolean {
        if (this.preparedStatement == null)
            return false

        try {
            this.resultSet = this.preparedStatement!!.executeQuery()

            return true
        }

        catch (exception: SQLTimeoutException) {
            this.database.reconnect()

            return this.execute()
        }

        catch (exception: SQLException) {
            exception.printStackTrace()

            return false
        }
    }
}