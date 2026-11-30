# Battery Mobile

一款以 Kotlin 與 Jetpack Compose 開發的 Android 電池資訊 App。介面與資料均在裝置本機運作，不需要網路或帳號。

## 功能

- 即時電量、充電狀態、電流、電壓與溫度
- 電池健康狀態、電池技術與充電來源
- Android 15（API 35）以上且裝置有提供時顯示充電循環次數
- 支援裝置顯示預估充滿時間
- 自動記錄充電開始、結束、電量變化、時長與最高溫度
- 首頁顯示上次充電時間
- Room 本機充電歷史與最近七次充入電量圖表
- Material 3 深色介面

> Android 不會向一般第三方 App 提供安裝前的完整充電歷史，因此「上次充電」會從安裝 Battery Mobile 後開始記錄。充電循環次數優先使用 Android 15 的 `BatteryManager.EXTRA_CYCLE_COUNT` 廣播欄位，再嘗試常見 OEM（例如 Samsung）的 sysfs 節點；都未提供時會顯示「不支援」，不會用不可靠的插拔次數冒充循環次數。部分即時電流或預估時間也可能因裝置廠商而無法取得。

## 技術

- Kotlin 2.0
- Jetpack Compose + Material 3
- Android BatteryManager + BroadcastReceiver
- Room + Coroutines + Flow
- MVVM

## 建置

需要 JDK 17 與 Android SDK 35。

```shell
./gradlew assembleDebug
```

Debug APK 會輸出到 `app/build/outputs/apk/debug/app-debug.apk`。

## iOS release

`iOS/` 是對應的原生 SwiftUI 版本，最低支援 iOS 16。iOS 限制一般 App 只能讀取電量及充電狀態，因此不會提供 Android 版的電流、電壓與溫度。

在沒有 Apple Developer 簽名憑證的開發環境，可建立供後續簽名的未簽名 IPA：

```shell
cd iOS
./package-unsigned-ipa.sh
```

輸出位置為 `iOS/build/BatteryMobile-v1.2.0-ios-unsigned.ipa`。正式安裝、TestFlight 或 App Store 發布前，請在 Xcode 選擇 Apple Developer Team，並使用 `Archive` 與 `Distribute App` 匯出已簽名 IPA。
