package com.tiffin.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val model: TiffinViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(0, 0),
            navigationBarStyle = SystemBarStyle.light(scrim = 0, darkScrim = 0x66000000),
        )
        val showLaunchOffer = model.registerLaunch(restoringActivity = savedInstanceState != null)
        setContent {
            TiffinTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TiffinApp(model, showLaunchOffer)
                }
            }
        }
    }
}

private const val LAUNCH_OFFER = "third_launch"
private const val SUBSCRIBE_OFFER = "subscribe"

@Composable
private fun TiffinApp(model: TiffinViewModel, showLaunchOffer: Boolean) {
    var kitchenId by rememberSaveable { mutableStateOf<String?>(null) }
    var offerSource by rememberSaveable {
        mutableStateOf(if (showLaunchOffer) LAUNCH_OFFER else null)
    }
    var loggedLaunchOffer by rememberSaveable { mutableStateOf(false) }
    val catalogState = rememberSaveableStateHolder()
    val listScroll = rememberLazyListState()
    val hasTrial = model.trialStartedAt != 0L
    val activatesAt = model.trialStartedAt + TRIAL_DURATION_MILLIS
    val offerVisible = offerSource != null && !hasTrial
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(offerSource, hasTrial) {
        if (hasTrial) {
            offerSource = null
        } else if (offerSource == LAUNCH_OFFER && !loggedLaunchOffer) {
            model.viewPaywall(LAUNCH_OFFER)
            loggedLaunchOffer = true
        }
    }
    LaunchedEffect(offerVisible, hasTrial) {
        if (offerVisible || hasTrial) {
            while (true) {
                val currentTime = System.currentTimeMillis()
                now = currentTime
                if (hasTrial && currentTime >= activatesAt) break
                val updateIn = if (hasTrial) {
                    (activatesAt - currentTime).coerceAtMost(30_000)
                } else {
                    30_000
                }
                delay(updateIn)
            }
        }
    }

    fun closeOffer() {
        if (model.isPurchasing) return
        offerSource = null
    }

    BackHandler(enabled = offerVisible || kitchenId != null) {
        if (offerVisible) closeOffer() else kitchenId = null
    }

    val state = model.kitchenList
    val kitchen = (state as? KitchenListState.Ready)?.kitchens?.find { it.id == kitchenId }

    Box(Modifier.fillMaxSize()) {
        when {
            offerVisible -> PaywallScreen(
                activationDate = activationDate(now + TRIAL_DURATION_MILLIS),
                isPurchasing = model.isPurchasing,
                purchaseError = model.purchaseError,
                onClose = ::closeOffer,
                onPurchase = {
                    val purchaseTime = System.currentTimeMillis()
                    if (activationDate(purchaseTime + TRIAL_DURATION_MILLIS) ==
                        activationDate(now + TRIAL_DURATION_MILLIS)
                    ) {
                        model.startTrial(purchaseTime)
                    } else {
                        now = purchaseTime
                    }
                },
            )
            kitchen != null -> KitchenDetailScreen(
                kitchen = kitchen,
                hasTrial = hasTrial,
                subscriptionStatus = if (now < activatesAt) "Trial active" else "Membership active",
                onBack = { kitchenId = null },
                onSubscribe = {
                    model.viewPaywall(SUBSCRIBE_OFFER)
                    offerSource = SUBSCRIBE_OFFER
                },
            )
            kitchenId != null -> CatalogScreen(
                state = if (state is KitchenListState.Ready) KitchenListState.Empty else state,
                listScroll = listScroll,
                onRetry = model::loadKitchens,
                onOpen = {},
                onBack = { kitchenId = null },
            )
            else -> catalogState.SaveableStateProvider("catalog") {
                CatalogScreen(
                    state = state,
                    listScroll = listScroll,
                    onRetry = model::loadKitchens,
                    onOpen = { selected ->
                        kitchenId = selected.id
                        model.viewKitchen(selected.id)
                    },
                )
            }
        }
    }
}
