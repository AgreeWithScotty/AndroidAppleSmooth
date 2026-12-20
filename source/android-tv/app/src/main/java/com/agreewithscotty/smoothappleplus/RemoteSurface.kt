package com.agreewithscotty.smoothappleplus

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.FrameLayout

/** A remote-controlled pointer for Apple's touch UI. Typing stays with WebView and the IME. */
class RemoteSurface @JvmOverloads constructor(context: Context, private val home: Boolean = false) : FrameLayout(context) {
    private val dp = resources.displayMetrics.density
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG)
    private var px = 0f
    private var py = 0f
    private var visible = true
    private val hide = Runnable { visible = false; invalidate() }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (oldw == 0) {
            px = if (home) w - 78 * dp else w / 2f
            py = if (home) 34 * dp else h / 2f
        }
        constrain()
    }

    private fun constrain() {
        px = px.coerceIn(0f, width.toFloat())
        py = py.coerceIn(0f, height.toFloat())
    }

    private fun showPointer() {
        visible = true
        removeCallbacks(hide)
        postDelayed(hide, 6000)
        invalidate()
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (!visible) return
        pen.style = Paint.Style.STROKE
        pen.color = Color.BLACK
        pen.strokeWidth = 5 * dp
        canvas.drawCircle(px, py, 9 * dp, pen)
        pen.color = Color.WHITE
        pen.strokeWidth = 2.5f * dp
        canvas.drawCircle(px, py, 9 * dp, pen)
        pen.style = Paint.Style.FILL
        canvas.drawCircle(px, py, 2 * dp, pen)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val key = event.keyCode
        val select = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_BUTTON_A
        val dx = when (key) {
            KeyEvent.KEYCODE_DPAD_LEFT -> -1
            KeyEvent.KEYCODE_DPAD_RIGHT -> 1
            else -> 0
        }
        val dy = when (key) {
            KeyEvent.KEYCODE_DPAD_UP -> -1
            KeyEvent.KEYCODE_DPAD_DOWN -> 1
            else -> 0
        }
        if (!select && dx == 0 && dy == 0) return super.dispatchKeyEvent(event)
        if (event.action != KeyEvent.ACTION_DOWN) return true
        val wasVisible = visible
        showPointer()
        if (select) {
            if (event.repeatCount == 0 && wasVisible) {
                val now = SystemClock.uptimeMillis()
                for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                    val tap = MotionEvent.obtain(now, now, action, px, py, 0)
                    tap.source = InputDevice.SOURCE_TOUCHSCREEN
                    dispatchTouchEvent(tap)
                    tap.recycle()
                }
                // After selecting the top-right control, start near the middle of the dialog.
                if (home && px > width * .85 && py < height * .15) {
                    px = width / 2f
                    py = height / 2f
                    removeCallbacks(hide)
                    postDelayed(hide, 30000)
                }
            }
            return true
        }
        val step = dp * if (event.repeatCount > 4) 32 else 18
        px += dx * step
        py += dy * step
        if (py < 0 || py > height) scrollPage(dy)
        constrain()
        return true
    }

    private fun scrollPage(direction: Int) {
        val now = SystemClock.uptimeMillis()
        val mouse = MotionEvent.PointerProperties().apply { toolType = MotionEvent.TOOL_TYPE_MOUSE }
        val point = MotionEvent.PointerCoords().apply {
            x = px
            y = height / 2f
            setAxisValue(MotionEvent.AXIS_VSCROLL, -direction * 2f)
        }
        val wheel = MotionEvent.obtain(now, now, MotionEvent.ACTION_SCROLL, 1, arrayOf(mouse),
            arrayOf(point), 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0)
        dispatchGenericMotionEvent(wheel)
        wheel.recycle()
    }
}
