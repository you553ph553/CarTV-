package com.example.car.auto

import android.content.pm.ApplicationInfo
import androidx.car.app.CarAppService
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

/**
 * Point d'entrée officiel Jetpack Car App Library pour Android Auto.
 * - En debug uniquement (`FLAG_DEBUGGABLE`), autorise le Desktop Head Unit (DHU).
 * - En release, applique la liste blanche officielle des hôtes approuvés.
 */
class CartvCarAppService : CarAppService() {

    override fun createHostValidator(): HostValidator {
        return if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            HostValidator.Builder(applicationContext)
                .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
                .build()
        }
    }

    override fun onCreateSession(): Session = CartvCarSession()
}
