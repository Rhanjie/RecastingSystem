package com.github.rhanjie.recastingsystem.utilities.database

import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.SQLException
import java.sql.Statement

abstract class Query(var database: DatabaseManager) {
    var query: String? = null
        private set

    var resultSet: ResultSet? = null
    var preparedStatement: PreparedStatement? = null

    abstract fun execute(): Boolean

    @Throws(SQLException::class)
    fun setQuery(query: String): PreparedStatement? {
        this.query = query
        this.preparedStatement = this.database.getConnection().prepareStatement(query, Statement.RETURN_GENERATED_KEYS)
        return this.preparedStatement
    }
}
