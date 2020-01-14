package com.github.rhanjie.recastingsystem.utilities.database

import com.github.rhanjie.recastingsystem.RecastingSystem
import org.bukkit.Bukkit
import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException

class DatabaseManager constructor(connectionString: String, user: String, password: String) {
    private lateinit var connection: Connection
    private var connectionString: String? = null
    private var user: String? = null
    private var password: String? = null

    init {
        this.setConnectionDetails(connectionString, user, password)

        this.reconnect()
    }

    private fun setConnectionDetails(connectionString: String, user: String, password: String) {
        this.connectionString = connectionString
        this.user = user
        this.password = password
    }

    fun selectQuery(): SelectQuery {
        return SelectQuery(this)
    }

    fun updateQuery(): UpdateQuery {
        return UpdateQuery(this)
    }

    @Throws(SQLException::class)
    fun getConnection(): Connection {
        if (this.connection.isClosed) {
            this.reconnect()
        }

        return this.connection
    }

    fun transaction(): Transaction {
        return Transaction(this.connection)
    }

    fun reconnect() {
        try {
            this.connection = DriverManager.getConnection(this.connectionString!!, this.user, this.password)
        }

        catch (exception: SQLException) {
            Bukkit.getLogger().severe("[RecastingSystem] Couldn't connect to database! Disabling plugin...")
            Bukkit.getPluginManager().disablePlugin(RecastingSystem.access)

            exception.printStackTrace()
        }
    }
}