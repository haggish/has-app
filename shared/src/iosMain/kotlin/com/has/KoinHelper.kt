// iosApp/iosApp/KoinHelper.kt  (Kotlin side — compiled into shared framework)
// This is the KMP side that Swift calls to start Koin.

package com.has

import org.koin.core.context.startKoin

fun initKoin() {
    startKoin {
        modules(sharedModule, platformModule)
    }
}
