# Tiffin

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

- Browse the bundled kitchens and open one to see its menu preview. Starting the simulated trial unlocks full menus and delivery windows immediately.
- To see the automatic paywall, start fresh and open the app three times, ending the app process between opens. Rotation, resuming from the background, and Android restoring a saved screen do not count as launches. You can also open the paywall from **Subscribe** before starting the trial.
- Start the ₹1 demo trial, force-stop the app, and reopen it. The purchase stays active. The label changes from **Trial active** to **Membership active** after 24 elapsed hours. Tiffin never charges money.
- To reset the trial and launch count on a test device, run `adb shell pm clear com.tiffin.app`.

## Analytics

Filter Logcat by `TiffinAnalytics` to see `app_opened`, `kitchen_viewed`, `paywall_viewed`, and `trial_started`. Together they cover a user's path from opening Tiffin through discovery, seeing the offer, and starting the trial.
