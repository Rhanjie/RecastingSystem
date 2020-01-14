package com.github.rhanjie.recastingsystem.utilities.database

import java.sql.Connection
import java.sql.SQLException

class Transaction(private val connection: Connection) {
    @Throws(SQLException::class)
    fun start() {
        this.connection.autoCommit = false
    }

    @Throws(SQLException::class)
    fun commit() {
        this.connection.commit()
        this.connection.autoCommit = true
    }

    @Throws(SQLException::class)
    fun rollback() {
        this.connection.rollback()
        this.connection.autoCommit = true
    }
}