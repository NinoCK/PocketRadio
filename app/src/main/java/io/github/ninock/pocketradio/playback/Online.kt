package io.github.ninock.pocketradio.playback

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService

/** Whether the phone has a network that offers internet. */
fun Context.isOnline(): Boolean {
    val manager = getSystemService<ConnectivityManager>() ?: return true
    return manager.getNetworkCapabilities(manager.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}
