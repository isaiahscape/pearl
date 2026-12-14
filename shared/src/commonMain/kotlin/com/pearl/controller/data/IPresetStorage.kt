package com.pearl.controller.data

import com.pearl.controller.shared.model.Preset

interface IPresetStorage {
    fun load(): List<Preset>
    fun save(presets: List<Preset>)
}
