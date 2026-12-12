This is a Kotlin Multiplatform project targeting Android, iOS.

* [/iosApp](./iosApp/iosApp) contains an iOS application. Even if you’re sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

* [/shared](./shared/src) is for code that will be shared across your Compose Multiplatform applications.
  It contains several subfolders:
  - [commonMain](./shared/src/commonMain/kotlin) is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./shared/src/iosMain/kotlin) folder would be the right place for such calls.
    Similarly, if you want to edit the Desktop (JVM) specific part, the [jvmMain](./shared/src/jvmMain/kotlin)
    folder is the appropriate location.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…

## Android verification

Use Azul JDK 21 and Android SDK 37.1. The minimum runtime API is 31.
On Windows run:

    gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest
    gradlew.bat :shared:connectedAndroidTest

Run the second command with an API 31+ emulator or connected device visible to adb.
The APK is at androidApp/build/outputs/apk/debug/androidApp-debug.apk.
## Connect Android to the pilot API

Debug builds default to the local API at http://127.0.0.1:18004/api/v1/.
With the API listening on the host loopback, connect a phone or emulator through ADB:

    adb -s DEVICE_SERIAL reverse tcp:18004 tcp:18004
    gradlew.bat :androidApp:assembleDebug

Reapply the reverse mapping after reconnecting the device. For staging or release, supply the HTTPS base URL explicitly:

    gradlew.bat :androidApp:assembleRelease "-PstudentApiBaseUrl=https://your-staging-host/api/v1/"
