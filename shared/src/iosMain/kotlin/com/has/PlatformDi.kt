package com.has

import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.has.data.db.HasDatabase
import org.koin.dsl.module

actual val platformModule =
    module {
        single<HasDatabase> {
            HasDatabase(NativeSqliteDriver(HasDatabase.Schema, "has.db"))
        }
    }
