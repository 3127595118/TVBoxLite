package com.afuse.tvboxlite.ui

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi

/** 画中画辅助 */
object PipHelper {
    @RequiresApi(Build.VERSION_CODES.O)
    fun enter(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        runCatching {
            val a = ctx as? Activity ?: return
            a.enterPictureInPictureMode(
                android.app.PictureInPictureParams.Builder().build()
            )
        }
    }
}
