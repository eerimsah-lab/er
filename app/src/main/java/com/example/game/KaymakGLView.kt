package com.example.game

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent

/**
 * Full-bleed GLSurfaceView host for KAYMAK 3D FPS with safe EGL ES 2.0/3.0 config
 * and smooth pointer-drag aiming.
 */
@SuppressLint("ViewConstructor")
class KaymakGLView(
    context: Context,
    val engine: GameEngine,
    graphicsQuality: () -> Int,
) : GLSurfaceView(context) {

    val renderer: KaymakRenderer

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        renderer = KaymakRenderer(engine, graphicsQuality)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        // Right-side look drag is handled by the transparent Compose look pad on top
        // so multi-touch thumb buttons never conflict with camera look.
        return false
    }
}
