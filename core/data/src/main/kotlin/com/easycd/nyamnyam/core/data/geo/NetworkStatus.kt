package com.easycd.nyamnyam.core.data.geo

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.easycd.nyamnyam.domain.port.Connectivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** 인터넷에 연결되어 있는지. 주소 변환은 인터넷이 있어야 한다. */
class NetworkStatus
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : Connectivity {
        override fun isOnline(): Boolean {
            val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
            val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
            return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    }
