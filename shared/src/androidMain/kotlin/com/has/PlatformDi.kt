package com.has

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.has.data.db.HasDatabase
import org.koin.dsl.module

actual val platformModule =
    module {
        single<HasDatabase> {
            val context: Context = get()
            HasDatabase(AndroidSqliteDriver(HasDatabase.Schema, context, "has.db"))
        }
    }
