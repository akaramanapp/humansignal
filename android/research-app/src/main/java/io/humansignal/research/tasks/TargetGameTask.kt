package io.humansignal.research.tasks

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import io.humansignal.research.Marks
import io.humansignal.research.R
import io.humansignal.research.Task
import io.humansignal.research.dp
import io.humansignal.research.dpf
import kotlin.math.abs
import kotlin.math.hypot

/**
 * T3b Hedef oyunu: 20 saniye boyunca art arda hedefler — bazıları dokunma, bazıları yönü gösterilen
 * kaydırma hedefleri. Bir hedefte başarı (dokunma ya da doğru yönde >10dp kaydırma) anında yeni bir
 * hedef gösterir. Dokunma verisi SDK'nın mevcut TouchCollector'ı tarafından zaten toplanır; burada ikinci
 * kez kaydedilmez (yalnızca `Marks` ile hedef/konum/sonuç bilgisi işaretlenir, §4.3 diğer görevlerle aynı
 * şekilde). Kod listede `t3` (kart kaydırma) ile `t4` (PIN girişi) arasına eklenir; mevcut görevlerin
 * `code`/`name` değerleri (ve bot/dok tablolarındaki numaraları) bozulmasın diye kendi kodu `t8`'dir.
 */
class TargetGameTask : Task("t8", "target_game", "Hedef oyunu", 1) {
    private var container: FrameLayout? = null
    private var endAt = 0L
    private var targetsShown = 0
    private var hits = 0
    private var misses = 0

    private val ticker = object : Runnable {
        override fun run() {
            val c = container ?: return
            val leftMs = endAt - SystemClock.uptimeMillis()
            if (leftMs <= 0) { finish(); return }
            c.postDelayed(this, 250)
        }
    }

    override fun startTrial(trial: Int, container: FrameLayout) {
        this.container = container
        this.endAt = SystemClock.uptimeMillis() + DURATION_MS
        targetsShown = 0
        hits = 0
        misses = 0
        host.setInstruction("Beliren hedeflere dokunun ya da oku yönünde kaydırın.")
        container.setOnClickListener {
            misses++
            Marks.mark("target_miss", mapOf("task" to name, "trial" to trial.toString()))
        }
        container.post {
            host.trialStarted(mapOf("duration_s" to (DURATION_MS / 1000).toString()))
            ticker.run()
            spawnNext()
        }
    }

    override fun cleanup() {
        container?.removeCallbacks(ticker)
        container = null
    }

    private fun finish() {
        val c = container ?: return
        c.removeCallbacks(ticker)
        c.removeAllViews()
        c.setOnClickListener(null)
        container = null
        host.trialEnded("ok", mapOf(
            "targets_shown" to targetsShown.toString(),
            "hits" to hits.toString(),
            "misses" to misses.toString(),
        ))
    }

    private fun spawnNext() {
        val c = container ?: return
        if (SystemClock.uptimeMillis() >= endAt) return // ticker bitişi işleyecek
        c.removeAllViews()
        val ctx = c.context
        val radius = ctx.dp(RADIUS_DP)
        val d = radius * 2
        val margin = ctx.dp(RADIUS_DP + MARGIN_EXTRA_DP)
        val isSwipe = host.random.nextBoolean()
        val dir = Dir.entries[host.random.nextInt(Dir.entries.size)]

        c.post {
            val w = c.width - 2 * margin
            val h = c.height - 2 * margin
            if (w <= 0 || h <= 0) { Marks.mark("target_game_no_space", mapOf("task" to name)); return@post }
            val cx = margin + host.random.nextInt(w + 1) + radius
            val cy = margin + host.random.nextInt(h + 1) + radius

            val target: View = if (isSwipe) SwipeTarget(ctx, dir) { ok -> onResult(ok, isSwipe, dir, cx, cy) }
            else TapTarget(ctx) { onResult(true, isSwipe, dir, cx, cy) }
            target.id = R.id.task_t8_target
            target.contentDescription = if (isSwipe) "task_t8_target_swipe_${dir.wire}" else "task_t8_target_tap"
            val lp = FrameLayout.LayoutParams(d, d).apply { leftMargin = cx - radius; topMargin = cy - radius }
            c.addView(target, lp)
            targetsShown++
            Marks.mark("target_game_target", mapOf(
                "task" to name, "n" to targetsShown.toString(), "type" to (if (isSwipe) "swipe" else "tap"),
                "dir" to (if (isSwipe) dir.wire else ""), "x" to cx.toString(), "y" to cy.toString(), "r_px" to radius.toString(),
            ))
        }
    }

    private fun onResult(ok: Boolean, isSwipe: Boolean, dir: Dir, x: Int, y: Int) {
        if (SystemClock.uptimeMillis() >= endAt) return
        if (ok) hits++ else misses++
        Marks.mark(if (ok) "target_hit" else "target_miss", mapOf(
            "task" to name, "type" to (if (isSwipe) "swipe" else "tap"), "dir" to (if (isSwipe) dir.wire else ""),
            "x" to x.toString(), "y" to y.toString(),
        ))
        if (ok) spawnNext() // başarısızlıkta hedef yerinde kalır (tekrar denenebilir), §2 kuralı: "başarılı harekette yeni hedef göster"
    }

    private enum class Dir(val wire: String, val dx: Int, val dy: Int, val arrow: String) {
        UP("up", 0, -1, "↑"), DOWN("down", 0, 1, "↓"), LEFT("left", -1, 0, "←"), RIGHT("right", 1, 0, "→"),
    }

    private class TapTarget(ctx: Context, onHit: () -> Unit) : View(ctx) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0x1e, 0x88, 0xe5) }
        init { setOnClickListener { onHit() } }
        override fun onDraw(c: Canvas) = c.drawCircle(width / 2f, height / 2f, minOf(width, height) / 2f, paint)
    }

    /** Dairenin içinde ok simgesi; >10dp kaydırma doğru yöndeyse başarı, yanlış yöndeyse kaçırma sayılır. */
    private class SwipeTarget(ctx: Context, private val dir: Dir, private val onResult: (Boolean) -> Unit) : View(ctx) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0x6d, 0x4c, 0x41) }
        private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textAlign = Paint.Align.CENTER; textSize = ctx.dpf(28f)
        }
        private val thresholdPx = ctx.dp(SWIPE_THRESHOLD_DP)
        private var downX = 0f
        private var downY = 0f

        override fun onDraw(c: Canvas) {
            c.drawCircle(width / 2f, height / 2f, minOf(width, height) / 2f, paint)
            val fm = arrowPaint.fontMetrics
            c.drawText(dir.arrow, width / 2f, height / 2f - (fm.ascent + fm.descent) / 2f, arrowPaint)
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY }
                MotionEvent.ACTION_UP -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (hypot(dx.toDouble(), dy.toDouble()) > thresholdPx) {
                        val matches = if (abs(dx) > abs(dy)) (dx > 0) == (dir.dx > 0) && dir.dy == 0
                        else (dy > 0) == (dir.dy > 0) && dir.dx == 0
                        onResult(matches)
                    }
                }
            }
            return true
        }
    }

    private companion object {
        const val DURATION_MS = 20_000L
        const val RADIUS_DP = 38
        const val MARGIN_EXTRA_DP = 20
        const val SWIPE_THRESHOLD_DP = 10
    }
}
