package com.example.rainbow_menu

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog

class MainActivity : AppCompatActivity() {
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var badgeOrder: TextView
    private lateinit var iconOrder: TextView
    private lateinit var labelOrder: TextView

    private lateinit var foodAdapter: FoodAdapterIOS
    private var currentFoods: List<Food> = listOf()
    private var categories: List<Category> = listOf()
    private var selectedCategory: Category? = null
    private var searchQuery: String = ""
    private lateinit var etSearch: EditText
    private lateinit var btnClearSearch: ImageButton
    
    // 分类选择器相关
    private lateinit var categorySelector: LinearLayout
    private lateinit var tvSelectedCategory: TextView
    private lateinit var tvExpandIcon: TextView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_ios)
        
        FoodData.initDefaultData()
        
        initViews()
        setupTabBar()
        loadFoods()
        observeData()
    }
    
    private fun initViews() {
        recyclerView = findViewById(R.id.recyclerViewFoods)
        badgeOrder = findViewById(R.id.badgeOrder)
        iconOrder = findViewById(R.id.iconOrder)
        labelOrder = findViewById(R.id.labelOrder)

        // 初始化RecyclerView为两列网格布局
        recyclerView.layoutManager = GridLayoutManager(this, 2)
        foodAdapter = FoodAdapterIOS { food ->
            showAddFoodDialog(food)
        }
        recyclerView.adapter = foodAdapter
        
        // 菜单管理按钮
        findViewById<ImageButton>(R.id.btnMenuManager).setOnClickListener {
            startActivity(Intent(this, MenuManagerActivity::class.java))
        }
        
        // 搜索功能
        etSearch = findViewById(R.id.etSearch)
        btnClearSearch = findViewById(R.id.btnClearSearch)
        
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s.toString()
                updateFoodList()
                btnClearSearch.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        
        btnClearSearch.setOnClickListener {
            etSearch.text.clear()
            searchQuery = ""
            updateFoodList()
        }
        
        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                updateFoodList()
                true
            } else {
                false
            }
        }
        
        // 分类选择器初始化
        categorySelector = findViewById(R.id.categorySelector)
        tvSelectedCategory = findViewById(R.id.tvSelectedCategory)
        tvExpandIcon = findViewById(R.id.tvExpandIcon)
        
        categorySelector.setOnClickListener {
            showCategoryDialog()
        }
    }
    
    private fun showCategoryDialog() {
        val dialog = BottomSheetDialog(this, R.style.BottomSheetDialogTheme)
        val view = layoutInflater.inflate(R.layout.dialog_category_selector, null)
        
        val categoryRecyclerView = view.findViewById<RecyclerView>(R.id.categoryRecyclerView)
        
        // 计算每列宽度，自适应列数（约80dp每个分类项）
        val displayMetrics = resources.displayMetrics
        val screenWidth = displayMetrics.widthPixels
        val itemWidth = (80 * displayMetrics.density).toInt()
        val spanCount = (screenWidth - 40) / itemWidth
        
        categoryRecyclerView.layoutManager = GridLayoutManager(this, maxOf(4, spanCount))
        
        // 准备分类数据（包含"全部"）
        val allCategories = mutableListOf<CategoryItem>()
        allCategories.add(CategoryItem(null, "全部", "🍽️", selectedCategory == null))
        categories.forEach { category ->
            allCategories.add(CategoryItem(category, category.title, category.emoji, category == selectedCategory))
        }
        
        val adapter = CategoryDialogAdapter(allCategories) { selectedItem ->
            selectedCategory = selectedItem.category
            updateSelectedCategoryDisplay()
            updateFoodList()
            dialog.dismiss()
        }
        
        categoryRecyclerView.adapter = adapter
        
        dialog.setContentView(view)
        dialog.show()
    }
    
    data class CategoryItem(
        val category: Category?,
        val name: String,
        val emoji: String,
        val isSelected: Boolean
    )
    
    class CategoryDialogAdapter(
        private val items: List<CategoryItem>,
        private val onItemClick: (CategoryItem) -> Unit
    ) : RecyclerView.Adapter<CategoryDialogAdapter.ViewHolder>() {
        
        class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val itemLayout: LinearLayout = itemView.findViewById(R.id.categoryItem)
            val tvEmoji: TextView = itemView.findViewById(R.id.tvEmoji)
            val tvName: TextView = itemView.findViewById(R.id.tvName)
        }
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_category_dialog, parent, false)
            return ViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvEmoji.text = item.emoji
            holder.tvName.text = item.name
            
            // 选中状态样式
            if (item.isSelected) {
                holder.itemLayout.background = ContextCompat.getDrawable(holder.itemView.context, R.drawable.category_grid_item_selected_bg)
                holder.tvName.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.white))
            } else {
                holder.itemLayout.background = ContextCompat.getDrawable(holder.itemView.context, R.drawable.category_grid_item_bg)
                holder.tvName.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.ios_label))
            }
            
            // 点击事件绑定到 itemLayout
            holder.itemLayout.setOnClickListener {
                onItemClick(item)
            }
        }
        
        override fun getItemCount() = items.size
    }
    
    private fun setupTabBar() {
        // 首页按钮
        findViewById<LinearLayout>(R.id.tabHome).setOnClickListener {
            findViewById<androidx.core.widget.NestedScrollView>(R.id.nestedScrollView).smoothScrollTo(0, 0)
        }
        
        // 订单按钮 - 显示今日订单
        findViewById<LinearLayout>(R.id.tabOrder).setOnClickListener {
            startActivity(Intent(this, OrderActivity::class.java))
        }
        
        // 随机按钮
        findViewById<LinearLayout>(R.id.tabRandom).setOnClickListener {
            startActivity(Intent(this, RandomActivity::class.java))
        }
        
        // 日历按钮
        findViewById<LinearLayout>(R.id.tabProfile).setOnClickListener {
            startActivity(Intent(this, CalendarActivity::class.java))
        }
    }
    
    private fun loadFoods() {
        // 显示所有菜品（早餐+午晚餐）
        currentFoods = FoodData.breakfastFoods + FoodData.dinnerFoods
        
        categories = currentFoods.map { it.category }.distinct()
        
        updateSelectedCategoryDisplay()
        updateFoodList()
    }
    
    private fun clearSearch() {
        searchQuery = ""
        etSearch.text.clear()
        btnClearSearch.visibility = View.GONE
        updateFoodList()
    }
    
    private fun updateSelectedCategoryDisplay() {
        val emoji = selectedCategory?.emoji ?: "🍽️"
        val name = selectedCategory?.title ?: "全部"
        tvSelectedCategory.text = "$emoji $name"
    }
    
    private fun updateFoodList() {
        var filtered = currentFoods
        
        // 先按分类过滤
        if (selectedCategory != null) {
            filtered = filtered.filter { it.category == selectedCategory }
        }
        
        // 再按搜索关键词过滤
        if (searchQuery.isNotEmpty()) {
            val query = searchQuery.lowercase()
            filtered = filtered.filter { food ->
                food.name.lowercase().contains(query) ||
                food.category.title.lowercase().contains(query)
            }
        }
        
        foodAdapter.updateList(filtered)
    }
    
    private fun observeData() {
        OrderManager.todayOrderCount.observe(this, Observer { count ->
            if (count > 0) {
                badgeOrder.visibility = View.VISIBLE
                badgeOrder.text = count.toString()
                iconOrder.alpha = 1.0f
                labelOrder.setTextColor(ContextCompat.getColor(this, R.color.purple_accent))
            } else {
                badgeOrder.visibility = View.GONE
                iconOrder.alpha = 0.5f
                labelOrder.setTextColor(ContextCompat.getColor(this, R.color.ios_gray))
            }
        })
    }
    
    // 显示添加食物对话框，选择日期和时间段
    private fun showAddFoodDialog(food: Food) {
        val dialog = android.app.Dialog(this, R.style.FullWidthDialog)
        val view = layoutInflater.inflate(R.layout.dialog_add_food_with_time, null)
        
        view.findViewById<TextView>(R.id.tvFoodEmoji).text = food.emoji
        view.findViewById<TextView>(R.id.tvFoodName).text = food.name
        view.findViewById<TextView>(R.id.tvFoodCategory).text = "${food.category.emoji} ${food.category.title}"
        
        // 日期选择
        val dateGroup = view.findViewById<RadioGroup>(R.id.dateGroup)
        val rbToday = view.findViewById<RadioButton>(R.id.rbToday)
        val rbTomorrow = view.findViewById<RadioButton>(R.id.rbTomorrow)
        
        val todayStr = OrderManager.getTodayString()
        val calendar = java.util.Calendar.getInstance()
        calendar.add(java.util.Calendar.DAY_OF_MONTH, 1)
        val tomorrowStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(calendar.time)
        
        rbToday.text = "今天 (${java.text.SimpleDateFormat("M月d日", java.util.Locale.getDefault()).format(java.util.Date())})"
        rbTomorrow.text = "明天 (${java.text.SimpleDateFormat("M月d日", java.util.Locale.getDefault()).format(calendar.time)})"
        
        // 时间段选择 - 获取所有RadioButton（只显示三餐）
        val rbBreakfast = view.findViewById<RadioButton>(R.id.rbBreakfast)
        val rbLunch = view.findViewById<RadioButton>(R.id.rbLunch)
        val rbDinner = view.findViewById<RadioButton>(R.id.rbDinner)
        
        val mealTimeButtons = listOf(rbBreakfast, rbLunch, rbDinner)
        
        // 设置单选逻辑
        mealTimeButtons.forEach { button ->
            button.setOnClickListener {
                mealTimeButtons.forEach { it.isChecked = false }
                button.isChecked = true
            }
        }
        
        // 根据食物分类推荐时间段
        val recommendedMealTime = when {
            food.category.isBreakfast -> MealTime.BREAKFAST
            food.category == Category.MEAL || food.category == Category.STAPLE -> MealTime.LUNCH
            else -> MealTime.DINNER
        }
        
        // 设置推荐的时间段
        when (recommendedMealTime) {
            MealTime.BREAKFAST -> rbBreakfast.isChecked = true
            MealTime.LUNCH -> rbLunch.isChecked = true
            MealTime.DINNER -> rbDinner.isChecked = true
        }
        
        view.findViewById<Button>(R.id.btnConfirm).setOnClickListener {
            // 获取选中的日期
            val selectedDate = when (dateGroup.checkedRadioButtonId) {
                R.id.rbToday -> todayStr
                R.id.rbTomorrow -> tomorrowStr
                else -> todayStr
            }
            
            // 获取选中的时间段
            val selectedMealTime = when {
                rbBreakfast.isChecked -> MealTime.BREAKFAST
                rbLunch.isChecked -> MealTime.LUNCH
                rbDinner.isChecked -> MealTime.DINNER
                else -> MealTime.BREAKFAST
            }
            
            // 添加到订单
            OrderManager.addToOrder(food, selectedDate, selectedMealTime)
            
            val dateText = if (selectedDate == todayStr) "今天" else "明天"
            Toast.makeText(this, "✅ 已添加到${dateText}${selectedMealTime.displayName}", Toast.LENGTH_SHORT).show()
            
            dialog.dismiss()
        }
        
        view.findViewById<Button>(R.id.btnCancel).setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.setContentView(view)
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }
    
    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    
    override fun onResume() {
        super.onResume()
        // 每日登录奖励
        OrderManager.addCoins(5)
        // 刷新菜单数据
        loadFoods()
    }
}

// iOS风格Food Adapter - 两列网格
class FoodAdapterIOS(
    private val onAddClick: (Food) -> Unit
) : RecyclerView.Adapter<FoodAdapterIOS.FoodViewHolder>() {
    
    private var foods: List<Food> = listOf()
    
    fun updateList(newList: List<Food>) {
        foods = newList
        notifyDataSetChanged()
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FoodViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_food_ios_grid, parent, false)
        return FoodViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: FoodViewHolder, position: Int) {
        holder.bind(foods[position], onAddClick)
    }
    
    override fun getItemCount() = foods.size
    
    class FoodViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvEmoji: TextView = itemView.findViewById(R.id.tvEmoji)
        private val tvName: TextView = itemView.findViewById(R.id.tvName)
        private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        private val btnAdd: ImageButton = itemView.findViewById(R.id.btnAdd)
        private val iconBg: View = itemView.findViewById(R.id.iconBg)
        
        fun bind(food: Food, onAddClick: (Food) -> Unit) {
            tvEmoji.text = food.emoji
            tvName.text = food.name
            tvCategory.text = food.category.title
            tvPrice.text = "${food.price}"
            
            // 设置图标背景色
            val context = itemView.context
            val bgColor = ContextCompat.getColor(context, food.category.colorRes)
            (iconBg.background as? android.graphics.drawable.GradientDrawable)?.setColor(bgColor)
            
            btnAdd.setOnClickListener { onAddClick(food) }
        }
    }
}
