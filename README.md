# Tiffin

Tiffin is a standalone Android app with a bundled Bengaluru kitchen catalog and an on-device simulated subscription.

## What I cut and why

- Used a fixed set of Bengaluru neighborhoods instead of collecting device location. This keeps kitchen browsing available offline and avoids a permission prompt.
- Showed lunch delivery windows without booking or checkout. The demo concentrates on discovery and the trial flow.

## Build and install

Use JDK 17 or 21 and an Android SDK with Android 35 and Build Tools 35.0.0 installed. Set `ANDROID_HOME` to the SDK directory or open the project in Android Studio and let it configure `local.properties`.

```sh
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Open **Tiffin** from the launcher on Android 7.0 (API 24) or later. On Windows, use `gradlew.bat`.

## Try the app

- Search the bundled kitchens by name, cuisine, or neighborhood and filter by diet and maximum price. Open one to see its menu preview. Starting the simulated trial unlocks full menus and delivery windows immediately.
- To see the automatic paywall, start fresh and open the app three times, ending the app process between opens. Rotation, resuming from the background, and Android restoring a saved screen do not count as launches. You can also open the paywall from **Subscribe** before starting the trial.
- Start the ₹1 demo trial, force-stop the app, and reopen it. The purchase stays active. The label changes from **Trial active** to **Membership active** after 24 elapsed hours. Tiffin never charges money.
- To reset the trial and launch count on a test device, run `adb shell pm clear com.tiffin.app`.

## Analytics

Filter Logcat by `TiffinAnalytics` to see `app_opened`, `kitchen_viewed`, `paywall_viewed`, and `trial_started`. Together they cover a user's path from opening Tiffin through discovery, seeing the offer, and starting the trial.

## Task 2 · Kitchen list code review

1. **The list is temporary and unobservable.** Each recomposition creates an empty list, and `addAll()` on a plain mutable list does not notify Compose, so users may see an empty screen even after data arrives.
2. **The effect is keyed by the mutable result list.** A fresh empty list can compare unequal to the previous list after it fills, restarting the request on recomposition and wasting time and API quota.
3. **The network read blocks the main thread.** `LaunchedEffect` starts on the UI dispatcher, where `URL.readText()` can freeze the screen or cause Android to reject the network call and crash the app.
4. **A secret API key is embedded in the client and sent in the URL.** Someone can recover it from the APK, and the URL can expose it in logs, putting the service quota and billing account at risk.

### Corrected Kotlin

The composable reads observable state from the ViewModel. Tiffin's repository reads the bundled `kitchens.json` asset, so the prototype needs no API credentials. A hosted catalog would keep any privileged upstream key on its server.

```kotlin
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable

@Composable
internal fun KitchenList(vm: TiffinViewModel, onOpen: (Kitchen) -> Unit) {
    CatalogScreen(
        state = vm.kitchenList,
        listScroll = rememberLazyListState(),
        onRetry = vm::loadKitchens,
        onOpen = onOpen,
    )
}
```

The existing `TiffinViewModel` starts the initial load once per ViewModel instance. The repository reads and parses the asset on `Dispatchers.IO`. The screen renders loading, empty, error, and ready states and calls `loadKitchens()` when the user taps **Try again**.

```kotlin
// Listing members of TiffinViewModel
private val repository = KitchenRepository(application)

var kitchenList by mutableStateOf<KitchenListState>(KitchenListState.Loading)
    private set

init {
    loadKitchens()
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
```

## Task 3 · Release note

**Before publishing.** On a small-screen Android 7.0 emulator (API 24) and a Pixel 8 running Android 15 (API 35), browse the bundled catalog in airplane mode and open a kitchen. From a fresh install, verify that the automatic paywall appears on the third cold launch and that **Subscribe** opens it on demand. Check that the disclosure says ₹1 now and names the date 24 hours later for ₹249, including a test near midnight. Rotate on the paywall, start the simulated trial, then kill the background process and force-stop and reopen the app. Confirm that the full menu and delivery window stay available and that the paywall stays hidden.

**Production monitoring.** The most likely regression is the paywall reappearing for a subscriber after a restart. Before rollout, connect the existing analytics interface to a production event sink and attach the app version and an anonymous install ID. Alert if a `paywall_viewed` event follows `trial_started` for the same install. The expected count is zero. QA can check these events in Logcat today.

**11 p.m. rollback.** Halt the staged rollout in Play Console. For users who already updated, build a hotfix from the last known-good source with a higher version code, preserving the application ID and trial data. For a first release with no prior version, ship a targeted fix. Repeat the paid-relaunch check on both devices before resuming rollout.

**Next three builds**

1. Delivery booking with address validation and slot capacity.
2. Real subscription management with renewal status, receipts, and cancellation.
3. Order history and delivery tracking.

## Task 4 · How I used AI

**Tool and share.** I used OpenAI Codex to scaffold the Android project and draft approximately all of the original standalone prototype, including the Compose screens, bundled kitchen data, local trial storage, and Logcat analytics. This build also carries over the catalog filters from the Android revision I uploaded separately. The authorship split for those filters is unverified.

**Best prompt, copied exactly**

> help me complete this assignment step by step, starting with building the Tiffin app in Kotlin and Jetpack Compose

**What went wrong.** The initial theme used `android:windowLightNavigationBar` in its base resources. Android lint caught that the attribute requires API 27 even though the app supports API 24. We removed the attribute and used an AndroidX edge-to-edge scrim for older navigation bars. The next build and lint check passed with zero lint errors.

**Handwritten work.** My handwritten share of this standalone implementation was zero. I provided the spec and directed the work during the build and review.
