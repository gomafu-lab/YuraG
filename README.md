# ゆらG(YuraG)

車内に固定したAndroid端末で、体が振られる向きと強さを円と点で表示するアプリです。
仕様は [docs/SPEC.md](docs/SPEC.md) にあります。

## インストール

[apk/YuraG-debug.apk](apk/YuraG-debug.apk) を端末(Android 13以上)にダウンロードして開きます。デバッグ署名の最新版です。

## ビルド

JDK 17以上と Android SDK(Platform 36)が必要です。Android Studio で開くか、次を実行します。

```sh
./gradlew :app:testDebugUnitTest   # 単体テスト
./gradlew :app:assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
```

## 使い方

1. 横向きにした端末をナビ付近のスタンドに固定し、画面を乗員側へ向ける
2. 平坦な場所に停車し、「調整を始める」を押す(約2.5秒、端末に触れない)
3. 走り始めると点が動く。直進の加減速が合計3秒分たまると「前方向: 確定」になる

設定と調整は停車中に行ってください。走行中は画面を注視しないでください。

## リリース

GitHub Release への APK 格納手順は [docs/RELEASE.md](docs/RELEASE.md) を参照してください。
