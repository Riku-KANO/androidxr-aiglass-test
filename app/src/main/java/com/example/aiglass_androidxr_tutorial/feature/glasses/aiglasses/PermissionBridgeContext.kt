package com.example.aiglass_androidxr_tutorial.feature.glasses.aiglasses

import android.content.Context
import android.content.ContextWrapper

/**
 * Host device context の権限チェックを、アプリ本体の権限状態で補正する ContextWrapper。
 *
 * ProjectedPermissionsResultContract で付与済みの権限が host context 側で
 * 反映されない問題を回避する。SpeechRecognizer の内部権限チェック
 * (checkCallingOrSelfPermission) が host context に対して DENIED を返すため、
 * アプリ本体のコンテキストで権限を確認するようオーバーライドする。
 */
class PermissionBridgeContext(
    hostContext: Context,
    private val appContext: Context
) : ContextWrapper(hostContext) {

    override fun checkPermission(permission: String, pid: Int, uid: Int): Int =
        appContext.checkPermission(permission, pid, uid)

    override fun checkCallingOrSelfPermission(permission: String): Int =
        appContext.checkCallingOrSelfPermission(permission)
}
