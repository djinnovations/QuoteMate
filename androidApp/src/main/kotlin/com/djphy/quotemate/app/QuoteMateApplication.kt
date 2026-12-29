package com.djphy.quotemate.app

import android.app.Application
import com.djphy.quotemate.shared.initKoin
import org.koin.android.ext.koin.androidContext

class QuoteMateApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin { androidContext(this@QuoteMateApplication) }
    }
}
