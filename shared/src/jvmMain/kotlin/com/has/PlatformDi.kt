package com.has

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.has.data.db.HasDatabase
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module =
    module {
        single {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            HasDatabase.Schema.create(driver)
            HasDatabase(driver)
        }
    }
