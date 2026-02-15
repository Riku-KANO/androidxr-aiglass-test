# Android XR AI Glasses - Troubleshooting Guide

このドキュメントは、Android XR AI Glasses アプリ開発中に遭遇したエラーとその原因・修正方法をまとめたものです。

---

## 1. ビルドエラー: ライブラリの解決失敗

### 1-1. `Unresolved reference 'runtime'`

```
Line 50: implementation(libs.androidx.compose.runtime)
                                                ^ Unresolved reference 'runtime'.
```

**原因**: `gradle/libs.versions.toml` に `androidx-compose-runtime` のライブラリ定義が存在しなかった。

**修正**: バージョンカタログに以下を追加。

```toml
androidx-compose-runtime = { group = "androidx.compose.runtime", name = "runtime" }
```

### 1-2. `Could not find androidx.xr:xr-core`

```
Could not find androidx.xr:xr-core:1.0.0-alpha03.
```

**原因**: `androidx.xr:xr-core` というアーティファクトは Google Maven リポジトリに**存在しない**。Android XR のコアライブラリは `androidx.xr.runtime:runtime` が正しい Maven 座標。

**修正**: `libs.versions.toml` を修正。

```toml
# Before (存在しないアーティファクト)
xrCore = "1.0.0-alpha03"
androidx-xr-core = { group = "androidx.xr", name = "xr-core", version.ref = "xrCore" }

# After (正しいアーティファクト)
xrRuntime = "1.0.0-alpha10"
androidx-xr-runtime = { group = "androidx.xr.runtime", name = "runtime", version.ref = "xrRuntime" }
```

### 1-3. `lifecycle-runtime-compose` の不足

**原因**: `collectAsStateWithLifecycle` を使用しているが、依存ライブラリ `androidx.lifecycle:lifecycle-runtime-compose` がバージョンカタログ・依存関係に未定義だった。

**修正**: バージョンカタログとビルドスクリプトに追加。

```toml
lifecycleRuntimeCompose = "2.9.1"
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycleRuntimeCompose" }
```

---

## 2. ランタイムエラー: Glasses 側に何も表示されない

### 症状

Phone 側の Launch ボタンをタップしても、AI Glasses 側のエミュレーターに何も表示されない。

### 原因

`AndroidManifest.xml` の `requiredDisplayCategory` の値が間違っていた。

```xml
<!-- Before: システムが認識できない値 -->
<string name="display_category_xr_projected">Projected</string>

<!-- After: 公式ドキュメントで定められた値 -->
<string name="display_category_xr_projected">xr_projected</string>
```

Android XR システムは `requiredDisplayCategory` の値として `xr_projected`（小文字、アンダースコア区切り）を要求する。`Projected` ではシステムがこの Activity を Glasses 用の projected activity として認識できず、表示されなかった。

**参考**: [Create your first activity for AI glasses](https://developer.android.com/develop/xr/jetpack-xr-sdk/ai-glasses/first-activity)

---

## 3. 音声認識エラー: マイク入力が無音

### 症状

```
AppOps  system_server  E  Attribution not found: uid=... pkg=...(null) op=RECORD_AUDIO
GlassesMainActivity    D  rms=-2.0
GlassesMainActivity    E  onError: No speech match (code=7)
```

`rms=-2.0` はマイクから音声データが一切入力されていないことを示す。`code=7`（`ERROR_NO_MATCH`）は無音のためマッチする音声パターンがなかったことを意味する。

### 試行した Context と結果

| Context | 結果 | エラー |
|---------|------|--------|
| `this` | 無音 (rms=-2.0) | `Attribution not found` + code=7 |
| `createProjectedDeviceContext(this)` | 無音 (rms=-2.0) | `Attribution not found` + code=7 |
| `createHostDeviceContext(this)` | 権限エラー | code=9 (`ERROR_INSUFFICIENT_PERMISSIONS`) |

### 各 Context の解説

- **`this`**: Glasses activity の context。すでに projected context であり、Glasses のハードウェアにルーティングされる。エミュレーターでは Glasses 側に物理マイクがないため無音になる。
- **`createProjectedDeviceContext(this)`**: Phone 側のコードから Glasses ハードウェアにアクセスする場合に使う API。Glasses activity 内からは不要（`this` と同じ結果になる）。
- **`createHostDeviceContext(this)`**: Glasses activity から Phone のハードウェアにアクセスする場合に使う API。Phone のマイクにルーティングされるが、SpeechRecognizer の内部権限チェック（`context.checkCallingOrSelfPermission(RECORD_AUDIO)`）が host context に対して失敗するため `ERROR_INSUFFICIENT_PERMISSIONS` が発生する。

### 正しい修正

公式 ASR ドキュメントに従い `SpeechRecognizer.createOnDeviceSpeechRecognizer(this)` を使用する。

```kotlin
speechRecognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
```

**参考**: [Handle audio input from AI glasses using ASR](https://developer.android.com/develop/xr/jetpack-xr-sdk/asr)

### エミュレーターのマイク設定

エミュレーターで音声認識をテストするには、Extended Controls > **Microphone** を有効にして PC のマイクをエミュレーターにルーティングする必要がある。

**参考**: [Run your app on the AI glasses emulator](https://developer.android.com/develop/xr/jetpack-xr-sdk/run/emulator/ai-glasses)

---

## 4. 音声認識エラー: 言語モデルが利用不可

### 症状

```
GlassesMainActivity  E  onError: Unknown error (13) (code=13)
```

### 原因

エラーコード 13 は `ERROR_LANGUAGE_UNAVAILABLE`。`createOnDeviceSpeechRecognizer` で作成した on-device recognizer に、指定した日本語（`ja-JP`）のオフラインモデルがエミュレーターにダウンロードされていなかった。

```kotlin
// このインテント設定で ja-JP を要求
putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
```

### 修正

On-device recognizer で言語エラーが発生した場合、自動的にネットワーク版 (`createSpeechRecognizer`) にフォールバックして再試行するロジックを実装。

```kotlin
override fun onError(error: Int) {
    if (usingOnDevice && (error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED
                || error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)) {
        switchToNetworkRecognizer()
        startListening()
        return
    }
    // ...
}
```

---

## 参考: Android XR の Context モデル

Projected activity（Glasses 側で表示される Activity）のコードは **Phone 上で動作**し、画面だけが Glasses に投影される。

| API | 用途 | 呼び出し元 |
|-----|------|-----------|
| `this`（activity context） | Glasses のハードウェアにアクセス | Glasses activity 内 |
| `createProjectedDeviceContext(activity)` | Glasses のハードウェアにアクセス | **Phone 側**のコード |
| `createHostDeviceContext(activity)` | Phone のハードウェアにアクセス | Glasses activity 内 |

AI Glasses は Bluetooth ヘッドセットとして Phone に接続されるため、Glasses のマイク入力は Bluetooth 経由で Phone にルーティングされる。
