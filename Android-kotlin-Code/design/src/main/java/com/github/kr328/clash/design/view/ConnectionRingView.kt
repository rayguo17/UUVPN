package com.github.kr328.clash.design.view

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import android.provider.Settings
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import com.github.kr328.clash.design.R

/**
 * 品牌连接环（设计师 v2 spec 替代 Lottie）。
 * 尺寸由布局 @dimen/lv_ring_size 驱动，内部按 min(w,h) 算几何 → 随 sw 桶自动缩放。
 * 三态：OFF 静态渐变环 / CONNECTING 旋转弧（禁点由接线方控制）/ ON sweep 渐变＋呼吸柔光。
 * 动画全局关闭时降级静态。
 */
class ConnectionRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class RingState { OFF, CONNECTING, ON }

    var state: RingState = RingState.OFF
        set(value) {
            if (field == value) return
            field = value
            animator?.cancel()
            animator = null
            rebuildPaints()
            startAnimIfNeeded()
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private var animator: ValueAnimator? = null
    private var glowAlpha = 0.8f
    private var breathScale = 1f
    private var spinAngle = 0f

    private val animsEnabled: Boolean
        get() = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f

    private fun color(id: Int) = ContextCompat.getColor(context, id)

    private fun withAlpha(alpha: Int, c: Int) = Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildPaints()
    }

    private fun rebuildPaints() {
        val d = minOf(width, height).toFloat()
        if (d <= 0f) return
        val s = resources.getDimension(R.dimen.lv_ring_width)
        // spec v2.1: reserve inset so breath scale + glow stay inside view bounds
        val inset = maxOf(resources.getDimension(R.dimen.lv_ring_inset), d * 0.06f)
        val usable = d - 2 * inset
        val cx = d / 2f
        val cy = d / 2f
        val r = (usable - s) / 2f
        val coreR = r - s / 2f

        ringPaint.strokeWidth = s
        ringPaint.strokeCap = Paint.Cap.BUTT
        ringPaint.shader = when (state) {
            RingState.OFF -> LinearGradient(
                d * 0.1f, d * 0.05f, d * 0.9f, d * 0.95f,
                color(R.color.lv_ring_idle_start), color(R.color.lv_ring_idle_end), Shader.TileMode.CLAMP
            )
            RingState.ON -> SweepGradient(
                cx, cy,
                intArrayOf(color(R.color.lv_ring_c1), color(R.color.lv_grad_start), color(R.color.lv_ring_c3), color(R.color.lv_ring_c1)),
                floatArrayOf(0f, .33f, .66f, 1f)
            ).apply { setLocalMatrix(Matrix().apply { setRotate(200f, cx, cy) }) }
            RingState.CONNECTING -> null
        }
        if (state == RingState.CONNECTING) {
            ringPaint.color = withAlpha(0x80, color(R.color.lv_blue))
        }
        if (state == RingState.ON) {
            ringPaint.setShadowLayer(inset * 0.7f, 0f, 0f, withAlpha((0x4D * glowAlpha).toInt(), color(R.color.lv_grad_start)))
            setLayerType(LAYER_TYPE_SOFTWARE, null)
        } else {
            ringPaint.clearShadowLayer()
            setLayerType(LAYER_TYPE_NONE, null)
        }

        corePaint.shader = RadialGradient(
            cx, cy - coreR * 0.4f, coreR * 1.05f,
            color(R.color.lv_ring_core_start), color(R.color.lv_ring_core_end), Shader.TileMode.CLAMP
        )
    }

    private fun startAnimIfNeeded() {
        if (!animsEnabled) return
        when (state) {
            RingState.ON -> animator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 1400
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener {
                    val t = it.animatedValue as Float
                    glowAlpha = 0.55f + (1.0f - 0.55f) * t
                    breathScale = 1.0f + 0.02f * t
                    rebuildPaints()
                    invalidate()
                }
                start()
            }
            RingState.CONNECTING -> animator = ValueAnimator.ofFloat(0f, 360f).apply {
                duration = 1100
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                addUpdateListener {
                    spinAngle = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
            RingState.OFF -> Unit
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val d = minOf(width, height).toFloat()
        if (d <= 0f) return
        val s = resources.getDimension(R.dimen.lv_ring_width)
        val inset = maxOf(resources.getDimension(R.dimen.lv_ring_inset), d * 0.06f)
        val usable = d - 2 * inset
        val cx = width / 2f
        val cy = height / 2f
        val r = (usable - s) / 2f
        val coreR = r - s / 2f

        canvas.drawCircle(cx, cy, coreR, corePaint)
        canvas.save()
        canvas.scale(breathScale, breathScale, cx, cy)
        if (state == RingState.CONNECTING) {
            canvas.rotate(spinAngle, cx, cy)
            canvas.drawArc(cx - r, cy - r, cx + r, cy + r, 0f, 90f, false, ringPaint)
        } else {
            canvas.drawCircle(cx, cy, r, ringPaint)
        }
        canvas.restore()
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }
}
