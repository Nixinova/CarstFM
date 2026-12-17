package com.nixinova.carstfm.app.adaptor

import androidx.car.app.CarContext

class FileReader(private val carContext: CarContext) {
    fun readFile(path: String): String
    {
        return carContext.assets
            .open(path)
            .bufferedReader()
            .use { it.readText() }
    }
}
