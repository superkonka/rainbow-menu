package com.example.rainbow_menu

import android.animation.*
import android.content.Context
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.animation.*
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import kotlin.math.*

/**
 * 幸运转盘自定义View
 */
class LuckyWheelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var items: List<WheelItem> = listOf()
    private var colors: List<Int> = listOf()
    
    // 绘制相关
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    // 转盘参数
    private var centerX = 0f
    private var centerY = 0f
    private var radius = 0f
    private var currentRotation = 0f
    
    // 动画
    private var animator: ValueAnimator? = null
    private var isSpinning = false
    
    // 回调
    var onSpinEndListener: ((Int) -> Unit)? = null
    var onSpinStartListener: (() -> Unit)? = null
    var onItemLongClickListener: ((Int) -> Boolean)? = null
    
    data class WheelItem(
        val emoji: String,
        val name: String,
        val color: Int
    )
    
    // 触摸检测
    private var longPressHandler: Handler? = null
    private var longPressRunnable: Runnable? = null
    private var touchDownX = 0f
    private var touchDownY = 0f
    private val LONG_PRESS_DURATION = 500L // 500ms长按
    
    init {
        // 文字画笔设置
        textPaint.apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        
        // 边框画笔
        borderPaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.WHITE
        }
        
        // 阴影画笔
        shadowPaint.apply {
            color = Color.parseColor("#33000000")
            style = Paint.Style.FILL
        }
    }
    
    /**
     * 设置转盘数据
     */
    fun setItems(newItems: List<WheelItem>) {
        items = newItems
        colors = generateColors(newItems.size)
        invalidate()
    }
    
    /**
     * 生成渐变色
     */
    private fun generateColors(count: Int): List<Int> {
        val baseColors = listOf(
            Color.parseColor("#FF6B6B"), // 红
            Color.parseColor("#4ECDC4"), // 青
            Color.parseColor("#45B7D1"), // 蓝
            Color.parseColor("#96CEB4"), // 绿
            Color.parseColor("#FFEAA7"), // 黄
            Color.parseColor("#DDA0DD"), // 紫
            Color.parseColor("#98D8C8"), // 薄荷
            Color.parseColor("#F7DC6F"), // 金黄
        )
        return List(count) { index ->
            baseColors[index % baseColors.size]
        }
    }
    
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        centerX = w / 2f
        centerY = h / 2f
        radius = minOf(w, h) / 2f - 20f // 留出边距
    }
    
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        if (items.isEmpty()) return
        
        canvas.save()
        canvas.rotate(currentRotation, centerX, centerY)
        
        val sweepAngle = 360f / items.size
        
        items.forEachIndexed { index, item ->
            val startAngle = index * sweepAngle - 90f // -90度让第一个从顶部开始
            
            // 绘制扇形
            paint.apply {
                style = Paint.Style.FILL
                color = colors[index]
            }
            
            canvas.drawArc(
                centerX - radius,
                centerY - radius,
                centerX + radius,
                centerY + radius,
                startAngle,
                sweepAngle,
                true,
                paint
            )
            
            // 绘制边框
            canvas.drawArc(
                centerX - radius,
                centerY - radius,
                centerX + radius,
                centerY + radius,
                startAngle,
                sweepAngle,
                true,
                borderPaint
            )
            
            // 绘制文字和图标 - 计算扇形中心位置
            val angleRad = Math.toRadians((startAngle + sweepAngle / 2).toDouble())
            val textRadius = radius * 0.65f
            val textX = centerX + (cos(angleRad) * textRadius).toFloat()
            val textY = centerY + (sin(angleRad) * textRadius).toFloat()
            
            // 计算文字应该反向旋转的角度，使其保持水平
            // 当前扇形中心角度 = startAngle + sweepAngle / 2
            // 由于canvas已经旋转了currentRotation，所以文字需要反向旋转
            val textAngle = startAngle + sweepAngle / 2 + currentRotation
            
            // 保存画布状态
            canvas.save()
            
            // 移动到文字位置，然后反向旋转，让文字水平
            canvas.translate(textX, textY)
            canvas.rotate(-textAngle)
            
            // 绘制图标（emoji）- 现在在旋转后的本地坐标系中
            textPaint.textSize = radius * 0.18f
            canvas.drawText(item.emoji, 0f, -textPaint.textSize * 0.3f, textPaint)
            
            // 绘制文字（名称）
            textPaint.textSize = radius * 0.10f
            canvas.drawText(item.name, 0f, textPaint.textSize * 1.5f, textPaint)
            
            // 恢复画布状态
            canvas.restore()
        }
        
        canvas.restore()
        
        // 绘制中心圆
        paint.apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        canvas.drawCircle(centerX, centerY, radius * 0.12f, paint)
        
        // 中心圆边框
        paint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.parseColor("#6200EA")
        }
        canvas.drawCircle(centerX, centerY, radius * 0.12f, paint)
        
        // 中心装饰
        paint.apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#6200EA")
        }
        canvas.drawCircle(centerX, centerY, radius * 0.06f, paint)
    }
    
    /**
     * 开始旋转
     * @param duration 动画时长（毫秒）
     */
    fun spin(duration: Long = 4000) {
        if (isSpinning || items.isEmpty()) return
        
        isSpinning = true
        onSpinStartListener?.invoke()
        
        // 计算目标角度：至少旋转5圈，随机停在某个扇形
        val minRounds = 5
        val extraRotation = (360 * minRounds) + (0..359).random()
        val targetRotation = currentRotation + extraRotation
        
        animator?.cancel()
        
        animator = ValueAnimator.ofFloat(currentRotation, targetRotation).apply {
            this.duration = duration
            interpolator = AnticipateOvershootInterpolator(1.5f) // 先回拉再加速，最后过冲回弹
            
            addUpdateListener { animation ->
                currentRotation = animation.animatedValue as Float
                invalidate()
            }
            
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    isSpinning = false
                    // 计算结果（考虑当前旋转角度）
                    val normalizedRotation = (360 - (currentRotation % 360)) % 360
                    val sectorAngle = 360f / items.size
                    val selectedIndex = (normalizedRotation / sectorAngle).toInt() % items.size
                    onSpinEndListener?.invoke(selectedIndex)
                }
            })
            
            start()
        }
    }
    
    /**
     * 轻触回弹效果
     */
    fun pressEffect() {
        if (isSpinning) return
        
        val scaleDown = ObjectAnimator.ofPropertyValuesHolder(
            this,
            PropertyValuesHolder.ofFloat("scaleX", 1f, 0.95f),
            PropertyValuesHolder.ofFloat("scaleY", 1f, 0.95f)
        ).apply {
            duration = 100
        }
        
        val scaleUp = ObjectAnimator.ofPropertyValuesHolder(
            this,
            PropertyValuesHolder.ofFloat("scaleX", 0.95f, 1f),
            PropertyValuesHolder.ofFloat("scaleY", 0.95f, 1f)
        ).apply {
            duration = 200
            interpolator = OvershootInterpolator(2f)
        }
        
        AnimatorSet().apply {
            playSequentially(scaleDown, scaleUp)
            start()
        }
    }
    
    /**
     * 是否正在旋转
     */
    fun isSpinning() = isSpinning
    
    /**
     * 获取当前选中的索引
     */
    fun getSelectedIndex(): Int {
        val normalizedRotation = (360 - (currentRotation % 360)) % 360
        val sectorAngle = 360f / items.size
        return (normalizedRotation / sectorAngle).toInt() % items.size
    }
    
    /**
     * 根据触摸坐标计算扇形索引
     */
    private fun getSectorIndexAt(x: Float, y: Float): Int {
        // 检查是否有数据
        if (items.isEmpty()) return -1
        
        // 计算相对于中心的距离和角度
        val dx = x - centerX
        val dy = y - centerY
        val distance = sqrt(dx * dx + dy * dy)
        
        // 检查是否在转盘范围内（排除中心区域）
        if (distance > radius || distance < radius * 0.12f) {
            return -1
        }
        
        // 计算角度（考虑当前旋转）
        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        angle = (angle + 360) % 360 // 归一化到0-360
        
        // 考虑转盘当前旋转角度
        val effectiveAngle = (angle - currentRotation + 360) % 360
        
        val sectorAngle = 360f / items.size
        return (effectiveAngle / sectorAngle).toInt() % items.size
    }
    
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchDownX = event.x
                touchDownY = event.y
                
                // 清除之前的回调
                longPressRunnable?.let { longPressHandler?.removeCallbacks(it) }
                
                // 开始长按检测
                longPressHandler = Handler(Looper.getMainLooper())
                val runnable = Runnable {
                    if (!isSpinning) {
                        val index = getSectorIndexAt(touchDownX, touchDownY)
                        if (index >= 0 && index < items.size) {
                            val consumed = onItemLongClickListener?.invoke(index) ?: false
                            if (consumed) {
                                // 触发震动反馈
                                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                            }
                        }
                    }
                }
                longPressRunnable = runnable
                longPressHandler?.postDelayed(runnable, LONG_PRESS_DURATION)
                return true
            }
            
            MotionEvent.ACTION_MOVE -> {
                // 如果移动距离过大，取消长按
                val dx = event.x - touchDownX
                val dy = event.y - touchDownY
                if (sqrt(dx * dx + dy * dy) > 20) {
                    longPressRunnable?.let { longPressHandler?.removeCallbacks(it) }
                    longPressRunnable = null
                }
            }
            
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                longPressRunnable?.let { longPressHandler?.removeCallbacks(it) }
                longPressRunnable = null
            }
        }
        return super.onTouchEvent(event)
    }
}

/**
 * 转盘指针View
 */
class WheelPointerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        val width = width.toFloat()
        val height = height.toFloat()
        
        // 绘制指针三角形
        path.apply {
            reset()
            moveTo(width / 2f, 0f)
            lineTo(width * 0.8f, height * 0.7f)
            lineTo(width * 0.5f, height)
            lineTo(width * 0.2f, height * 0.7f)
            close()
        }
        
        paint.apply {
            color = Color.parseColor("#FF5252")
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, paint)
        
        // 指针边框
        paint.apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawPath(path, paint)
        
        // 指针中心圆
        paint.apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(width / 2f, height * 0.7f, width * 0.1f, paint)
    }
}
