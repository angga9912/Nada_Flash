package id.nadaflash.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Titik masuk aplikasi; @HiltAndroidApp membuat container dependency Hilt. */
@HiltAndroidApp
class NadaFlashApp : Application()
