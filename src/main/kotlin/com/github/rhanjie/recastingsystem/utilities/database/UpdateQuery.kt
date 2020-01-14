package com.github.rhanjie.recastingsystem.utilities.database

import java.sql.ResultSet
import java.sql.SQLException
import java.sql.SQLTimeoutException

class UpdateQuery internal constructor(database: DatabaseManager) : Query(database) {
    private var generatedKeys: ResultSet? = null
    private var affectedRows: Int = 0

    override fun execute(): Boolean {
        try {
            this.executeQuery()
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

    @Throws(SQLException::class)
    private fun executeQuery() {
        if (this.preparedStatement == null)
            return

        this.affectedRows = this.preparedStatement!!.executeUpdate()
        this.resultSet = this.preparedStatement!!.resultSet
        this.generatedKeys = this.preparedStatement!!.generatedKeys
    }

    @Throws(SQLException::class)
    fun getGeneratedKeys(): IntArray {
        val keys = IntArray(this.affectedRows)

        for (i in 0 until this.affectedRows) {
            this.generatedKeys!!.next()
            keys[i] = this.generatedKeys!!.getInt(i + 1)
        }

        return keys
    }
}
