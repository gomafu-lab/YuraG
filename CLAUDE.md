# CLAUDE.md

このリポジトリ（ゆらG / YuraG）での開発・リリース時のルールです。

## GitHub Release への APK 格納手順

APK を GitHub Release に格納する際は、ローカルから `gh release create` / `gh release upload` で直接アップロードせず、必ず GitHub Actions ワークフロー（`.github/workflows/release-apk.yml`）を使用してください。

詳細は `docs/RELEASE.md` を参照してください。

### 最短手順

1. 新バージョンの場合は `app/build.gradle.kts` の `versionCode` / `versionName` を更新し、デフォルトブランチ（`claude/adoring-thompson-igl22z`）へ反映する。
2. 以下のいずれかでワークフローを起動する:
   - **タグプッシュ（推奨）**:
     ```sh
     git tag v<versionName>
     git push origin v<versionName>
     ```
   - **手動実行（`gh` が使える場合）**:
     ```sh
     gh workflow run release-apk.yml --ref claude/adoring-thompson-igl22z
     ```
3. GitHub Actions（`Build and Release APK`）が単体テスト・デバッグ APK ビルド・GitHub Release への `YuraG-v<versionName>-debug.apk` 添付を自動実行する。既存リリースがある場合は `--clobber` で APK が上書き更新される。
