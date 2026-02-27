package com.example.rainbow_menu

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class CalendarActivity : AppCompatActivity() {
    
    private lateinit var tvMonthYear: TextView
    private lateinit var tvCurrentDate: TextView
    private lateinit var tvSelectedDateTitle: TextView
    private lateinit var calendarRecyclerView: RecyclerView
    private lateinit var timelineRecyclerView: RecyclerView
    private lateinit var btnPrevMonth: ImageButton
    private lateinit var btnNextMonth: ImageButton
    private lateinit var btnPrevDate: ImageButton
    private lateinit var btnNextDate: ImageButton
    private lateinit var btnToday: TextView
    private lateinit var btnExpandCalendar: LinearLayout
    private lateinit var ivExpandArrow: ImageView
    private lateinit var calendarExpandArea: LinearLayout
    private lateinit var dateNavigator: LinearLayout
    
    private val calendar = Calendar.getInstance()
    private var selectedDate: String = ""
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val displayFormat = SimpleDateFormat("M月d日", Locale.getDefault())
    private val fullDisplayFormat = SimpleDateFormat("yyyy年M月d日", Locale.getDefault())
    private val monthYearFormat = SimpleDateFormat("yyyy年M月", Locale.getDefault())
    
    private var isCalendarExpanded = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)
        
        selectedDate = OrderManager.getTodayString()
        initViews()
        setupCalendar()
        setupTimeline()
        
        // 同步当前日期到 OrderManager
        OrderManager.setCurrentDate(selectedDate)
    }
    
    private fun getTodayString(): String {
        return dateFormat.format(Date())
    }
    
    private fun initViews() {
        tvMonthYear = findViewById(R.id.tvMonthYear)
        tvCurrentDate = findViewById(R.id.tvCurrentDate)
        tvSelectedDateTitle = findViewById(R.id.tvSelectedDate)
        calendarRecyclerView = findViewById(R.id.calendarRecyclerView)
        timelineRecyclerView = findViewById(R.id.timelineRecyclerView)
        btnPrevMonth = findViewById(R.id.btnPrevMonth)
        btnNextMonth = findViewById(R.id.btnNextMonth)
        btnPrevDate = findViewById(R.id.btnPrevDate)
        btnNextDate = findViewById(R.id.btnNextDate)
        btnToday = findViewById(R.id.btnToday)
        btnExpandCalendar = findViewById(R.id.btnExpandCalendar)
        ivExpandArrow = findViewById(R.id.ivExpandArrow)
        calendarExpandArea = findViewById(R.id.calendarExpandArea)
        dateNavigator = findViewById(R.id.dateNavigator)
        
        findViewById<TextView>(R.id.tvBack).setOnClickListener { finish() }
        
        // 月份切换
        btnPrevMonth.setOnClickListener {
            calendar.add(Calendar.MONTH, -1)
            updateCalendar()
        }
        
        btnNextMonth.setOnClickListener {
            calendar.add(Calendar.MONTH, 1)
            updateCalendar()
        }
        
        // 日期切换（收起模式下）
        btnPrevDate.setOnClickListener {
            val currentCal = Calendar.getInstance().apply {
                time = dateFormat.parse(selectedDate)!!
            }
            currentCal.add(Calendar.DAY_OF_MONTH, -1)
            selectedDate = dateFormat.format(currentCal.time)
            calendar.time = currentCal.time
            updateCurrentDateDisplay()
            updateTimeline()
            if (isCalendarExpanded) {
                updateCalendar()
            }
        }
        
        btnNextDate.setOnClickListener {
            val currentCal = Calendar.getInstance().apply {
                time = dateFormat.parse(selectedDate)!!
            }
            currentCal.add(Calendar.DAY_OF_MONTH, 1)
            selectedDate = dateFormat.format(currentCal.time)
            calendar.time = currentCal.time
            updateCurrentDateDisplay()
            updateTimeline()
            if (isCalendarExpanded) {
                updateCalendar()
            }
        }
        
        btnToday.setOnClickListener {
            calendar.time = Date()
            selectedDate = getTodayString()
            updateCurrentDateDisplay()
            updateCalendar()
            updateTimeline()
            if (isCalendarExpanded) {
                toggleCalendar()
            }
        }
        
        // 展开/收起日历
        btnExpandCalendar.setOnClickListener {
            toggleCalendar()
        }
    }
    
    private fun toggleCalendar() {
        isCalendarExpanded = !isCalendarExpanded
        
        if (isCalendarExpanded) {
            // 展开
            ivExpandArrow.setImageResource(R.drawable.ic_expand_less)
            calendarExpandArea.visibility = View.VISIBLE
            calendarExpandArea.alpha = 0f
            calendarExpandArea.translationY = -50f
            calendarExpandArea.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(250)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .start()
            updateCalendar()
        } else {
            // 收起
            ivExpandArrow.setImageResource(R.drawable.ic_expand_more)
            calendarExpandArea.animate()
                .alpha(0f)
                .translationY(-50f)
                .setDuration(200)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .withEndAction {
                    calendarExpandArea.visibility = View.GONE
                }
                .start()
        }
    }
    
    private fun setupCalendar() {
        calendarRecyclerView.layoutManager = GridLayoutManager(this, 7)
        updateCurrentDateDisplay()
        updateCalendar()
    }
    
    private fun updateCurrentDateDisplay() {
        val date = dateFormat.parse(selectedDate)!!
        tvCurrentDate.text = fullDisplayFormat.format(date)
    }
    
    private fun updateCalendar() {
        tvMonthYear.text = monthYearFormat.format(calendar.time)
        
        val days = generateCalendarDays()
        calendarRecyclerView.adapter = CalendarAdapter(days) { day ->
            if (day.isCurrentMonth) {
                selectedDate = day.dateString
                updateCurrentDateDisplay()
                updateTimeline()
                updateCalendar()
                // 选中后自动收起
                if (isCalendarExpanded) {
                    toggleCalendar()
                }
            }
        }
    }
    
    private fun generateCalendarDays(): List<CalendarDay> {
        val days = mutableListOf<CalendarDay>()
        val tempCal = calendar.clone() as Calendar
        
        tempCal.set(Calendar.DAY_OF_MONTH, 1)
        val firstDayOfWeek = tempCal.get(Calendar.DAY_OF_WEEK) - 1
        val daysInMonth = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        
        // 上月日期
        tempCal.add(Calendar.MONTH, -1)
        val daysInPrevMonth = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        for (i in firstDayOfWeek - 1 downTo 0) {
            val date = Calendar.getInstance().apply {
                time = tempCal.time
                set(Calendar.DAY_OF_MONTH, daysInPrevMonth - i)
            }
            days.add(CalendarDay(
                date.get(Calendar.DAY_OF_MONTH),
                dateFormat.format(date.time),
                false,
                dateFormat.format(date.time) == selectedDate
            ))
        }
        
        // 当月日期
        tempCal.add(Calendar.MONTH, 1)
        for (i in 1..daysInMonth) {
            tempCal.set(Calendar.DAY_OF_MONTH, i)
            val dateString = dateFormat.format(tempCal.time)
            days.add(CalendarDay(
                i,
                dateString,
                true,
                dateString == selectedDate,
                OrderManager.hasOrders(dateString)
            ))
        }
        
        // 下月日期
        val remaining = 42 - days.size
        for (i in 1..remaining) {
            val date = Calendar.getInstance().apply {
                time = tempCal.time
                add(Calendar.MONTH, 1)
                set(Calendar.DAY_OF_MONTH, i)
            }
            days.add(CalendarDay(
                i,
                dateFormat.format(date.time),
                false,
                dateFormat.format(date.time) == selectedDate
            ))
        }
        
        return days
    }
    
    private fun setupTimeline() {
        timelineRecyclerView.layoutManager = LinearLayoutManager(this)
        updateTimeline()
    }
    
    private fun updateTimeline() {
        val date = dateFormat.parse(selectedDate)!!
        tvSelectedDateTitle.text = displayFormat.format(date)
        timelineRecyclerView.adapter = TimelineAdapter(
            OrderManager.getDayOrders(selectedDate),
            onAddClick = { mealTime ->
                showAddFoodDialog(mealTime)
            },
            onRemoveClick = { mealTime, foodIndex ->
                OrderManager.removeFromOrder(selectedDate, mealTime, foodIndex)
                updateTimeline()
            }
        )
    }
    
    private fun showAddFoodDialog(mealTime: MealTime) {
        val dialog = Dialog(this, R.style.FullWidthDialog)
        val view = layoutInflater.inflate(R.layout.dialog_add_food_timeline, null)
        
        view.findViewById<TextView>(R.id.tvDialogTitle).text = "${mealTime.emoji} 添加${mealTime.displayName}"
        
        val container = view.findViewById<LinearLayout>(R.id.foodContainer)
        val allFoods = FoodData.breakfastFoods + FoodData.dinnerFoods
        
        allFoods.forEach { food ->
            val foodView = createFoodSelectionItem(food) {
                OrderManager.addToOrder(food, selectedDate, mealTime)
                updateTimeline()
                dialog.dismiss()
            }
            container.addView(foodView)
        }
        
        view.findViewById<Button>(R.id.btnCancel).setOnClickListener { dialog.dismiss() }
        
        dialog.setContentView(view)
        
        // 设置弹窗宽度为屏幕宽度的90%
        val window = dialog.window
        window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        
        dialog.show()
    }
    
    private fun createFoodSelectionItem(food: Food, onClick: () -> Unit): View {
        return layoutInflater.inflate(R.layout.item_food_select, null).apply {
            findViewById<TextView>(R.id.tvEmoji).text = food.emoji
            findViewById<TextView>(R.id.tvName).text = food.name
            findViewById<TextView>(R.id.tvCategory).text = food.category.title
            setOnClickListener { onClick() }
        }
    }
    
    data class CalendarDay(
        val day: Int,
        val dateString: String,
        val isCurrentMonth: Boolean,
        val isSelected: Boolean = false,
        val hasOrders: Boolean = false
    )
    
    // 日历适配器
    class CalendarAdapter(
        private val days: List<CalendarDay>,
        private val onDayClick: (CalendarDay) -> Unit
    ) : RecyclerView.Adapter<CalendarAdapter.DayViewHolder>() {
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_calendar_day, parent, false)
            return DayViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
            holder.bind(days[position], onDayClick)
        }
        
        override fun getItemCount() = days.size
        
        class DayViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvDay: TextView = itemView.findViewById(R.id.tvDay)
            private val dotIndicator: View = itemView.findViewById(R.id.dotIndicator)
            
            fun bind(day: CalendarDay, onClick: (CalendarDay) -> Unit) {
                tvDay.text = day.day.toString()
                
                when {
                    day.isSelected -> {
                        tvDay.setBackgroundResource(R.drawable.calendar_day_selected)
                        tvDay.setTextColor(ContextCompat.getColor(itemView.context, R.color.white))
                    }
                    !day.isCurrentMonth -> {
                        tvDay.setBackgroundResource(0)
                        tvDay.setTextColor(ContextCompat.getColor(itemView.context, R.color.ios_gray3))
                    }
                    else -> {
                        tvDay.setBackgroundResource(0)
                        tvDay.setTextColor(ContextCompat.getColor(itemView.context, R.color.purple_dark))
                    }
                }
                
                dotIndicator.visibility = if (day.hasOrders && day.isCurrentMonth) View.VISIBLE else View.GONE
                
                itemView.setOnClickListener { onClick(day) }
            }
        }
    }
    
    // 时间线适配器
    class TimelineAdapter(
        private val orders: List<MealOrder>,
        private val onAddClick: (MealTime) -> Unit,
        private val onRemoveClick: (MealTime, Int) -> Unit
    ) : RecyclerView.Adapter<TimelineAdapter.TimelineViewHolder>() {
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TimelineViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_timeline, parent, false)
            return TimelineViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: TimelineViewHolder, position: Int) {
            holder.bind(orders[position], onAddClick, onRemoveClick)
        }
        
        override fun getItemCount() = orders.size
        
        class TimelineViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val mealIcon: TextView = itemView.findViewById(R.id.mealIcon)
            private val mealName: TextView = itemView.findViewById(R.id.mealName)
            private val mealTime: TextView = itemView.findViewById(R.id.mealTime)
            private val foodsContainer: LinearLayout = itemView.findViewById(R.id.foodsContainer)
            private val btnAdd: Button = itemView.findViewById(R.id.btnAdd)
            private val timelineLine: View = itemView.findViewById(R.id.timelineLine)
            private val timelineDot: View = itemView.findViewById(R.id.timelineDot)
            
            fun bind(
                order: MealOrder,
                onAddClick: (MealTime) -> Unit,
                onRemoveClick: (MealTime, Int) -> Unit
            ) {
                mealIcon.text = order.mealTime.emoji
                mealName.text = order.mealTime.displayName
                mealTime.text = "${String.format("%02d", order.mealTime.startHour)}:00-${String.format("%02d", order.mealTime.endHour)}:00"
                
                val color = ContextCompat.getColor(itemView.context, order.mealTime.colorRes)
                timelineLine.setBackgroundColor(color)
                (timelineDot.background as? android.graphics.drawable.GradientDrawable)?.apply {
                    setColor(color)
                }
                
                foodsContainer.removeAllViews()
                if (order.foods.isEmpty()) {
                    val emptyView = TextView(itemView.context).apply {
                        text = "还没有点餐，点击添加"
                        textSize = 14f
                        setTextColor(ContextCompat.getColor(itemView.context, R.color.ios_secondary_label))
                        alpha = 0.6f
                    }
                    foodsContainer.addView(emptyView)
                } else {
                    order.foods.forEachIndexed { index, food ->
                        val foodChip = createFoodChip(food) {
                            onRemoveClick(order.mealTime, index)
                        }
                        foodsContainer.addView(foodChip)
                    }
                }
                
                btnAdd.setOnClickListener { onAddClick(order.mealTime) }
            }
            
            private fun createFoodChip(food: Food, onRemove: () -> Unit): View {
                return LayoutInflater.from(itemView.context).inflate(R.layout.item_calendar_food, null).apply {
                    findViewById<TextView>(R.id.tvEmoji).text = food.emoji
                    findViewById<TextView>(R.id.tvName).text = food.name
                    findViewById<TextView>(R.id.tvPrice).text = "${food.price}金币"
                    findViewById<ImageButton>(R.id.btnRemove).setOnClickListener { onRemove() }
                }
            }
        }
    }
}
