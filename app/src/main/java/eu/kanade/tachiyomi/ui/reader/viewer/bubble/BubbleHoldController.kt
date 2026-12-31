@file:Suppress("ktlint")

package eu.kanade.tachiyomi.ui.reader.viewer.bubble

import android.graphics.Paint
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Mango: hold a speech bubble to zoom in on it. Sits in front of the viewers, so paged and
 * long strip modes behave the same. Touch logic follows DropSauce's TapGridDispatcher.
 */
class BubbleHoldController(
    private val activity: ComponentActivity,
    private val root: ViewGroup,
    reader: ViewGroup,
    pagePaint: () -> Paint?,
    private val isAllowed: () -> Boolean,
    private val size: () -> Int,
) {
    private val zoom = SpeechBubbleZoom(root, reader, pagePaint)
        .also { activity.onBackPressedDispatcher.addCallback(activity, it) }
    private val slop = ViewConfiguration.get(activity).scaledTouchSlop

    private var job: Job? = null
    private var pending: Runnable? = null
    private var holding = false
    private var dragging = false
    private var closing = false
    private var downX = 0f
    private var downY = 0f
    private var lastUp = 0L

    /** Passes [event] on through [dispatch], swallowing what belongs to the close-up. */
    fun dispatchTouchEvent(event: MotionEvent, dispatch: (MotionEvent) -> Boolean): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> onDown(event)
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                val moved = dx * dx + dy * dy > slop * slop
                if (moved) closing = false
                if (holding && zoom.isEnabled) {
                    if (moved) dragging = true
                    return true
                }
                if (moved) cancel()
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> {
                closing = false
                cancel()
            }
            MotionEvent.ACTION_UP -> {
                val held = event.eventTime - event.downTime >= HOLD_MS
                if (held) pending?.run()
                clearPending()
                // A short press or a drag only peeks: close it again.
                if (holding && (!held || dragging)) dismiss()
                val consumed = (holding && held) || closing
                holding = false
                dragging = false
                closing = false
                lastUp = event.eventTime
                if (consumed) {
                    val cancel = MotionEvent.obtain(event)
                    cancel.action = MotionEvent.ACTION_CANCEL
                    dispatch(cancel)
                    cancel.recycle()
                    return true
                }
            }
        }
        return dispatch(event)
    }

    private fun onDown(event: MotionEvent) {
        clearPending()
        holding = false
        dragging = false
        // A tap only closes the open close-up. A hold can still open another one.
        closing = zoom.isEnabled
        dismiss()
        downX = event.rawX
        downY = event.rawY
        // Second tap of a double tap belongs to the viewer (quick scale).
        if (!closing && event.downTime - lastUp <= ViewConfiguration.getDoubleTapTimeout()) return
        if (!isAllowed()) return
        val showAt = event.downTime + HOLD_MS
        val hold = Runnable {
            pending = null
            if (isAllowed() && zoom.hasPage(downX, downY)) {
                holding = true
                job = activity.lifecycleScope.launch {
                    if (zoom.show(downX, downY, showAt, size())) {
                        root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    }
                }
            }
        }
        pending = hold
        root.postDelayed(hold, event.downTime + PREPARE_MS - SystemClock.uptimeMillis())
    }

    private fun clearPending() {
        pending?.let(root::removeCallbacks)
        pending = null
    }

    private fun cancel() {
        clearPending()
        if (holding) dismiss()
        holding = false
        dragging = false
    }

    fun dismiss(animate: Boolean = true) {
        job?.cancel()
        job = null
        zoom.dismiss(animate)
    }

    private companion object {
        const val PREPARE_MS = 150L
        const val HOLD_MS = 250L
    }
}
