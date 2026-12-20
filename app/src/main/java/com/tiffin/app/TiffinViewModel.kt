package com.tiffin.app

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException

internal const val TRIAL_PRICE = 1
internal const val MONTHLY_PRICE = 249
internal const val TRIAL_DURATION_MILLIS = 24L * 60 * 60 * 1_000
private const val TRIAL_TIMESTAMP = "trial_started_at"
private const val LAUNCH_COUNT = "launch_count"
private const val OFFER_LAUNCH = 3

internal class TiffinViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = KitchenRepository(application)
    private val preferences = application.getSharedPreferences("tiffin", Context.MODE_PRIVATE)
    private val analytics: Analytics = LogcatAnalytics
    private var registeredLaunch = false

    var kitchenList by mutableStateOf<KitchenListState>(KitchenListState.Loading)
        private set

    var trialStartedAt by mutableStateOf(preferences.getLong(TRIAL_TIMESTAMP, 0L))
        private set

    var isPurchasing by mutableStateOf(false)
        private set

    var purchaseError by mutableStateOf(false)
        private set

    init {
        loadKitchens()
    }

    fun registerLaunch(restoringActivity: Boolean): Boolean {
        if (registeredLaunch || restoringActivity) {
            registeredLaunch = true
            return false
        }
        registeredLaunch = true

        val launches = preferences.getInt(LAUNCH_COUNT, 0)
        if (launches < OFFER_LAUNCH) {
            val saved = preferences.edit().putInt(LAUNCH_COUNT, launches + 1).commit()
            if (!saved) Log.w("Tiffin", "Unable to save the launch count")
        }
        analytics.track("app_opened")
        return launches + 1 == OFFER_LAUNCH && trialStartedAt == 0L
    }

    fun loadKitchens() {
        kitchenList = KitchenListState.Loading
        viewModelScope.launch {
            kitchenList = withContext(Dispatchers.IO) {
                try {
                    val kitchens = repository.load()
                    if (kitchens.isEmpty()) KitchenListState.Empty else KitchenListState.Ready(kitchens)
                } catch (error: IOException) {
                    Log.w("Tiffin", "Unable to read the local kitchen catalog", error)
                    KitchenListState.Error
                } catch (error: JSONException) {
                    Log.w("Tiffin", "Invalid local kitchen catalog", error)
                    KitchenListState.Error
                }
            }
        }
    }

    fun viewKitchen(kitchenId: String) {
        analytics.track("kitchen_viewed", mapOf("kitchen_id" to kitchenId))
    }

    fun viewPaywall(source: String) {
        purchaseError = false
        analytics.track("paywall_viewed", mapOf("source" to source))
    }

    fun startTrial(now: Long) {
        if (trialStartedAt != 0L || isPurchasing) return
        purchaseError = false
        isPurchasing = true
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                val committed = preferences.edit().putLong(TRIAL_TIMESTAMP, now).commit()
                if (!committed) {
                    // SharedPreferences changes its in-memory value before writing to disk.
                    preferences.edit().remove(TRIAL_TIMESTAMP).apply()
                }
                committed
            }
            if (saved) {
                trialStartedAt = now
                analytics.track("trial_started")
            } else {
                purchaseError = true
            }
            isPurchasing = false
        }
    }
}
