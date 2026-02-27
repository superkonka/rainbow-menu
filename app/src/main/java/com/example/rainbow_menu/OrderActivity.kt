package com.example.rainbow_menu

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class OrderActivity : AppCompatActivity() {
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvTotal: TextView
    private lateinit var tvItemCount: TextView
    private lateinit var btnBack: TextView
    private lateinit var btnClear: TextView
    private lateinit var btnConfirm: TextView
    private lateinit var emptyState: View
    private lateinit var bottomBar: View
    private lateinit var tvDate: TextView
    private lateinit var btnChangeDate: TextView
    
    private lateinit var orderAdapter: OrderAdapter
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val displayFormat = SimpleDateFormat("M月d日", Locale.getDefault())
    private var currentDate: String = ""
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_ios)
        
        currentDate = OrderManager.getCurrentDate()
        
        initViews()
        setupRecyclerView()
        observeData()
    }
    
    private fun initViews() {
        recyclerView = findViewById(R.id.recyclerView)
        tvTotal = findViewById(R.id.tvTotal)
        tvItemCount = findViewById(R.id.tvItemCount)
        btnBack = findViewById(R.id.btnBack)
        btnClear = findViewById(R.id.btnClear)
        btnConfirm = findViewById(R.id.btnConfirm)
        emptyState = findViewById(R.id.emptyState)
        bottomBar = findViewById(R.id.bottomBar)
        tvDate = findViewById(R.id.tvDate)
        btnChangeDate = findViewById(R.id.btnChangeDate)
        
        btnBack.setOnClickListener { finish() }
        
        btnClear.setOnClickListener {
            if (OrderManager.getDayOrderCount(currentDate) > 0) {
                showClearDialog()
            }
        }
        
        btnConfirm.setOnClickListener {
            confirmOrder()
        }
        
        btnChangeDate.setOnClickListener {
            showDatePicker()
        }
    }
    
    private fun showDatePicker() {
        val dates = listOf(
            OrderManager.getTodayString() to "今天",
            getRelativeDateString(1) to "明天",
            getRelativeDateString(2) to "后天"
        )
        
        val items = dates.map { it.second }.toTypedArray()
        
        AlertDialog.Builder(this, R.style.iOSAlertDialog)
            .setTitle("选择日期")
            .setItems(items) { _, which ->
                currentDate = dates[which].first
                OrderManager.setCurrentDate(currentDate)
                updateUI()
            }
            .show()
    }
    
    private fun getRelativeDateString(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, days)
        return dateFormat.format(cal.time)
    }
    
    private fun showClearDialog() {
        AlertDialog.Builder(this, R.style.iOSAlertDialog)
            .setTitle("清空订单")
            .setMessage("确定要清空 ${displayFormat.format(dateFormat.parse(currentDate)!!)} 的所有菜品吗？")
            .setPositiveButton("清空") { _, _ ->
                OrderManager.clearDayOrders(currentDate)
                updateUI()
                Toast.makeText(this, "订单已清空", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }
    
    private fun setupRecyclerView() {
        recyclerView.layoutManager = LinearLayoutManager(this)
        orderAdapter = OrderAdapter(
            onRemoveClick = { mealTime, foodIndex ->
                OrderManager.removeFromOrder(currentDate, mealTime, foodIndex)
                updateUI()
            },
            onAddClick = { mealTime ->
                // 跳转到首页或显示添加对话框
                startActivity(Intent(this, MainActivity::class.java))
            }
        )
        recyclerView.adapter = orderAdapter
    }
    
    private fun observeData() {
        OrderManager.todayOrderCount.observe(this, Observer {
            updateUI()
        })
    }
    
    override fun onResume() {
        super.onResume()
        updateUI()
    }
    
    private fun updateUI() {
        val orders = OrderManager.getDayOrders(currentDate)
        val totalItems = orders.sumOf { it.foods.size }
        val totalPrice = orders.sumOf { it.getTotalPrice() }
        
        tvDate.text = displayFormat.format(dateFormat.parse(currentDate)!!)
        tvItemCount.text = totalItems.toString()
        tvTotal.text = totalPrice.toString()
        
        orderAdapter.updateData(orders)
        
        if (totalItems == 0) {
            emptyState.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
            bottomBar.visibility = View.GONE
        } else {
            emptyState.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
            bottomBar.visibility = View.VISIBLE
        }
    }
    
    private fun confirmOrder() {
        val success = OrderManager.confirmDayOrders(currentDate)
        if (success) {
            AlertDialog.Builder(this, R.style.iOSAlertDialog)
                .setTitle("点餐成功")
                .setMessage("大厨收到订单啦！正在为你准备美食~")
                .setPositiveButton("好的") { _, _ ->
                    updateUI()
                }
                .setCancelable(false)
                .show()
        } else {
            Toast.makeText(this, "金币不足或订单为空", Toast.LENGTH_SHORT).show()
        }
    }
    
    // 订单适配器 - 按时间段分组展示
    class OrderAdapter(
        private val onRemoveClick: (MealTime, Int) -> Unit,
        private val onAddClick: (MealTime) -> Unit
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        
        private var orders: List<MealOrder> = listOf()
        
        fun updateData(newOrders: List<MealOrder>) {
            orders = newOrders.filter { it.foods.isNotEmpty() }
            notifyDataSetChanged()
        }
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_order_mealtime, parent, false)
            return MealTimeViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            (holder as MealTimeViewHolder).bind(orders[position], onRemoveClick, onAddClick)
        }
        
        override fun getItemCount() = orders.size
        
        class MealTimeViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val mealIcon: TextView = itemView.findViewById(R.id.mealIcon)
            private val mealName: TextView = itemView.findViewById(R.id.mealName)
            private val mealTimeRange: TextView = itemView.findViewById(R.id.mealTimeRange)
            private val mealStatus: TextView = itemView.findViewById(R.id.mealStatus)
            private val foodsContainer: LinearLayout = itemView.findViewById(R.id.foodsContainer)
            private val timelineDot: View = itemView.findViewById(R.id.timelineDot)
            private val timelineLine: View = itemView.findViewById(R.id.timelineLine)
            
            fun bind(
                order: MealOrder,
                onRemoveClick: (MealTime, Int) -> Unit,
                onAddClick: (MealTime) -> Unit
            ) {
                mealIcon.text = order.mealTime.emoji
                mealName.text = order.mealTime.displayName
                mealTimeRange.text = "${String.format("%02d", order.mealTime.startHour)}:00-${String.format("%02d", order.mealTime.endHour)}:00"
                mealStatus.text = order.getStatusText()
                mealStatus.visibility = if (order.isConfirmed) View.VISIBLE else View.GONE
                
                // 设置时间线颜色
                val color = ContextCompat.getColor(itemView.context, order.mealTime.colorRes)
                timelineLine.setBackgroundColor(color)
                (timelineDot.background as? android.graphics.drawable.GradientDrawable)?.apply {
                    setColor(color)
                }
                
                // 显示食物列表
                foodsContainer.removeAllViews()
                order.foods.forEachIndexed { index, food ->
                    val foodView = createFoodView(food) {
                        onRemoveClick(order.mealTime, index)
                    }
                    foodsContainer.addView(foodView)
                }
            }
            
            private fun createFoodView(food: Food, onRemove: () -> Unit): View {
                return LayoutInflater.from(itemView.context).inflate(R.layout.item_food_chip_small, null).apply {
                    findViewById<TextView>(R.id.tvEmoji).text = food.emoji
                    findViewById<TextView>(R.id.tvName).text = food.name
                    findViewById<TextView>(R.id.tvPrice).text = "${food.price}"
                    findViewById<ImageButton>(R.id.btnRemove).setOnClickListener { onRemove() }
                }
            }
        }
    }
}
