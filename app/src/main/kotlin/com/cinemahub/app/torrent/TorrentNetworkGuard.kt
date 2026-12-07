package com.cinemahub.app.torrent

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

object TorrentNetworkGuard {

    /**
     * Returns true when the active validated network uses Wi-Fi (or wired Ethernet).
     * Blocks mobile/cellular data when the user has enabled "Wi-Fi only downloads".
     */
    fun isOnWifiOrUnmeteredLan(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        val hasWifi = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        return hasWifi && hasInternet
    }
}
