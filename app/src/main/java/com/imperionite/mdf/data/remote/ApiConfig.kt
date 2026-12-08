package com.imperionite.mdf.data.remote

import com.imperionite.mdf.BuildConfig

object ApiConfig {
    const val BASE_URL: String = BuildConfig.MDF_API_BASE_URL
    const val CONNECT_TIMEOUT_SECONDS = 20L
    const val READ_TIMEOUT_SECONDS = 30L
}