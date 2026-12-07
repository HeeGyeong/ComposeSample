package com.example.composesample.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.LiveData
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class NetworkUtil(private val context: Context) {
    fun isNetworkConnected(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val isActiveNetwork = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        // 전송 수단(Wi-Fi · 셀룰러)이 아니라 '인터넷에 닿는 망인가'로 본다 — 수단으로 거르면 이더넷 · VPN 만 연결된 기기에서
        // NetworkInterceptor 가 모든 요청을 '연결 끊김'으로 막는다
        return isActiveNetwork.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

class NetworkInterceptor(private val networkUtil: NetworkUtil) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        if (!networkUtil.isNetworkConnected()) {
            throw IOException("Network connection is lost")
        }
        return chain.proceed(chain.request())
    }
}

class NetworkStatusLiveData(context: Context) : LiveData<Boolean>() {
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: android.net.Network) {
            postValue(true)
        }

        override fun onLost(network: android.net.Network) {
            postValue(false)
        }
    }

    override fun onActive() {
        super.onActive()
        val networkRequest = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(networkRequest, networkCallback)
        postValue(isNetworkAvailable())
    }

    override fun onInactive() {
        super.onInactive()
        connectivityManager.unregisterNetworkCallback(networkCallback)
    }

    private fun isNetworkAvailable(): Boolean {
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}