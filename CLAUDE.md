# Project: AI Glass Android XR Tutorial

## Overview
Android XR AI Glasses向けチュートリアルアプリ。Phone（ホスト）とGlasses（projected）の2画面構成。

## Tech Stack
- Language: Kotlin (100%)
- UI: Jetpack Compose + Glimmer (XR design system)
- Build: Gradle Kotlin DSL + Version Catalog (`gradle/libs.versions.toml`)
- Min/Target SDK: 36 (Android XR requires VANILLA_ICE_CREAM+)
- Key libs: CameraX, SpeechRecognizer, TextToSpeech, XR Projected/Runtime
- Package: `com.example.aiglass_androidxr_tutorial`

## Android Architecture Guidelines

このプロジェクトは Google 公式アーキテクチャガイドラインに従う。

### レイヤー構造
- **UI Layer**: Composable (stateless) + ViewModel (`StateFlow<UiState>`)
- **Domain Layer**: UseCase クラス（複雑なビジネスロジックがある場合）
- **Data Layer**: Repository (single source of truth) + DataSource

### 原則
- **UDF (Unidirectional Data Flow)**: State flows down, events flow up
- ViewModel に Context/Activity/Fragment の参照を持たせない
- ViewModel はスクリーンレベルでのみ使用
- `collectAsStateWithLifecycle()` で StateFlow を収集
- Fake > Mock（テストダブルは Fake 実装を優先）
- 依存関係はコンストラクタインジェクション優先

### Kotlin スタイル
- Class: `PascalCase`, Function/Property: `camelCase`, Constants: `SCREAMING_SNAKE_CASE`
- backing property: `_uiState` (underscore prefix)
- `sealed class`/`sealed interface` で有限型を表現
- 日本語コメント可（コード・API名は英語）

### ビルド・依存管理
- 依存バージョンは `gradle/libs.versions.toml` で一元管理（ハードコード禁止）
- `app/build.gradle.kts` では `implementation(libs.xxx)` 形式で参照

## Skills (Custom Slash Commands)

| コマンド | 用途 |
|---------|------|
| `/review [file]` | Android公式ガイドラインに基づくコードレビュー |
| `/add-feature <説明>` | レイヤー構造に沿った新機能の設計・実装 |
| `/fix-bug <説明>` | 体系的なバグ調査・修正 |
| `/refactor <対象>` | アーキテクチャ準拠リファクタリング |
| `/test [対象]` | テストピラミッドに基づくテスト作成 |
| `/build [debug\|release\|lint\|clean]` | ビルド実行・エラー解決 |
| `/compose-check [file]` | Compose ベストプラクティスチェック |

## Build Commands
```bash
./gradlew assembleDebug           # デバッグビルド
./gradlew assembleRelease         # リリースビルド
./gradlew test                    # ユニットテスト
./gradlew connectedAndroidTest    # インストルメンテーションテスト
./gradlew lint                    # Lint チェック
./gradlew check                   # テスト + Lint 一括
```

## Important Notes
- Android XR API は alpha版。API変更に注意
- `ProjectedContext.createHostDeviceContext()` で Phone のハードウェアにアクセス
- Glasses側の権限リクエストは `ProjectedPermissionsResultContract` を使用
- Glasses側 UI は Glimmer コンポーネント、Phone側は Material3
