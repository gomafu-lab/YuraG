# APK リリース手順書

このリポジトリでは、GitHub Actions ワークフロー（`.github/workflows/release-apk.yml`）を使って単体テスト・デバッグ APK のビルド・GitHub Release への APK 格納を自動化しています。

> **重要**: リモート環境やプロキシ経由の環境から `gh release create` / `gh release upload` で直接 APK をアップロードすると、`uploads.github.com` への認証が `HTTP 401: Bad credentials` で失敗する場合があります。**APK のリリース格納は必ず GitHub Actions（`release-apk.yml`）経由で行ってください。**

---

## 1. バージョンを更新する（新バージョンの場合）

`app/build.gradle.kts` の `versionCode` と `versionName` を更新し、デフォルトブランチ（`claude/adoring-thompson-igl22z`）へマージ・プッシュします。

```kotlin
defaultConfig {
    applicationId = "com.example.yurag"
    minSdk = 33
    targetSdk = 36
    versionCode = 3        // 整数を +1 する
    versionName = "1.2"    // リリースバージョン
}
```

---

## 2. GitHub Actions で APK をビルド＆リリース格納する

以下の **方法 A** または **方法 B** のいずれかを実行します。

### 方法 A: `v*` タグをプッシュする（推奨・`gh` CLI 不要）

`git` だけで完結するため、Claude Code などのエージェント環境でも最も確実です。

```sh
git tag v1.2
git push origin v1.2
```

`v*` 形式のタグがプッシュされると、GitHub Actions（**Build and Release APK**）が自動起動します。

### 方法 B: ワークフローを手動実行する（`workflow_dispatch`）

既存コミットに対してタグ指定（または `app/build.gradle.kts` の `versionName` を使って自動命名）で実行したい場合に使います。

- **CLI から実行する場合**:
  ```sh
  # app/build.gradle.kts の versionName から v<versionName> を自動決定
  gh workflow run release-apk.yml --ref claude/adoring-thompson-igl22z

  # タグを明示指定する場合
  gh workflow run release-apk.yml --ref claude/adoring-thompson-igl22z -f tag=v1.2
  ```
- **GitHub ブラウザから実行する場合**:
  1. リポジトリの **Actions** タブを開く
  2. 左メニューの **Build and Release APK** を選択
  3. **Run workflow** をクリック（`tag` を空のままにすると `v<versionName>` が使われる）

---

## 3. ワークフローが行う処理

`.github/workflows/release-apk.yml` は GitHub の `ubuntu-latest` ランナー上で以下を自動実行します。

1. JDK 17 をセットアップ
2. `./gradlew :app:testDebugUnitTest :app:assembleDebug` で単体テストとデバッグ APK ビルドを実行
3. `app/build/outputs/apk/debug/app-debug.apk` を `YuraG-<tag>-debug.apk` にリネーム
4. `GITHUB_TOKEN`（`contents: write`）を使って GitHub Release へ格納
   - 該当タグのリリースが存在しない場合: `gh release create` で新規リリースを作成して APK を添付
   - 該当タグのリリースが既に存在する場合: `gh release upload --clobber` で APK を上書き更新

---

## 4. 完了確認

CLI で実行状況とリリース内容を確認できます。

```sh
# ワークフローの実行一覧を確認
gh run list --workflow release-apk.yml --limit 5

# 実行完了まで待機
gh run watch <run-id> --exit-status

# リリースに APK が添付されているか確認
gh release view v1.2 --json tagName,name,url,assets
```

---

## 補足・トラブルシューティング

- **同じバージョンの APK を差し替えたい場合**:
  同じタグを指定して方法 B を再実行すると、`--clobber` により既存リリースの APK が上書きされます。
- **APK の署名について**:
  現在リリース用 keystore は未設定のため、Android 端末へ直接インストールできるデバッグ署名済み APK（`YuraG-<tag>-debug.apk`）を配布しています。
- **プライベートリポジトリでの動作**:
  `.github/workflows/release-apk.yml` はプライベート／パブリックどちらのリポジトリでも動作します。
