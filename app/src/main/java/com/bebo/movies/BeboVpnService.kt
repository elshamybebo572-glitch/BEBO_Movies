package com.bebo.movies

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor

class BeboVpnService : VpnService() {
    private var vpnInterface: ParcelFileDescriptor? = null
    private var isRunning = false

    companion object {
        var active = false
        var currentServer = "🇺🇸 USA - New York"
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP_VPN") {
            stopVpn()
            return START_NOT_STICKY
        }
        currentServer = intent?.getStringExtra("SERVER") ?: "🇺🇸 USA - New York"
        startVpn()
        return START_STICKY
    }

    private fun startVpn() {
        if (isRunning) return
        try {
            val builder = Builder()
            builder.setSession("BEBO Movies VPN - $currentServer")
            builder.addAddress("10.0.0.2", 32)
            builder.addDnsServer("8.8.8.8")
            builder.addDnsServer("1.1.1.1")
            builder.setMtu(1400)
            builder.addRoute("10.0.0.0", 8)
            vpnInterface = builder.establish()
            isRunning = true
            active = true
        } catch (e: Exception) {
            e.printStackTrace()
            active = false
        }
    }

    private fun stopVpn() {
        isRunning = false
        active = false
        try {
            vpnInterface?.close()
            vpnInterface = null
        } catch (_: Exception) {}
        stopSelf()
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }
}
