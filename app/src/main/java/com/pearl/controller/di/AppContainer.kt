package com.pearl.controller.di

import android.content.Context
import com.pearl.controller.data.IPresetStorage
import com.pearl.controller.data.PresetRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val presetStorage: IPresetStorage by lazy {
        PresetRepository(appContext)
    }
}
