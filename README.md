# Battery Mobile

一款以 Kotlin 與 Jetpack Compose 開發的 Android 電池資訊 App。介面與資料均在裝置本機運作，不需要網路或帳號。

## 功能

- 即時電量、充電狀態、電流、電壓與溫度
- 電池健康狀態、電池技術與充電來源
- 支援裝置顯示預估充滿時間
- 自動記錄充電開始、結束、電量變化、時長與最高溫度
- 首頁顯示上次充電時間
- Room 本機充電歷史與最近七次充入電量圖表
- Material 3 深色介面

> Android 不會向一般第三方 App 提供安裝前的完整充電歷史，因此「上次充電」會從安裝 Battery Mobile 後開始記錄。部分即時電流或預估時間也可能因裝置廠商而無法取得。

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
