package com.waqeup.app

import android.app.Application
import okhttp3.OkHttpClient

class WaqeupApp : Application() {
    val httpClient: OkHttpClient by lazy { OkHttpClient() }
}
