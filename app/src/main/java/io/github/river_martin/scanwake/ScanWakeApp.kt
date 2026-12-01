package io.github.river_martin.scanwake

import android.app.Application
import androidx.camera.camera2.Camera2Config
import androidx.camera.core.CameraXConfig
import io.github.river_martin.scanwake.util.FileLogger

class ScanWakeApp : Application(), CameraXConfig.Provider {

    override fun onCreate() {
        super.onCreate()
        FileLogger.init(this)
    }

    override fun getCameraXConfig(): CameraXConfig {
        return Camera2Config.defaultConfig()
    }
}
