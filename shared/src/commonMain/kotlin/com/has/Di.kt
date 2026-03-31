package com.has

import com.has.api.BvgApi
import com.has.api.BvgApiClient
import com.has.api.NominatimApi
import com.has.api.NominatimClient
import com.has.data.DepartureRepository
import com.has.data.RouteDataSource
import com.has.data.RouteRepository
import com.has.data.db.HasDatabase
import com.has.presentation.AdminViewModel
import com.has.presentation.MainViewModel
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Shared Koin module. Platform-specific modules provide [HasDatabase] via [platformModule].
 */
val sharedModule =
    module {
        single<BvgApi> { BvgApiClient() }
        single<NominatimApi> { NominatimClient() }
        single<RouteDataSource> { RouteRepository(get()) }
        single { DepartureRepository(get(), get()) }
        factory { MainViewModel(get(), get()) }
        factory { AdminViewModel(get(), get(), get()) }
    }

/** Implemented per-platform — provides SQLDelight database driver. */
expect val platformModule: Module
