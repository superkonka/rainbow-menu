package com.example.rainbow_menu

import android.animation.*
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.*
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlin.random.Random

class RandomActivity : AppCompatActivity() {
    
    private lateinit var gameContainer: FrameLayout
    private lateinit var modeContainer: LinearLayout
    private lateinit var tvBack: TextView
    private lateinit var tvTitle: TextView
    
    private var currentMode: String = "wheel" // wheel, box, dice
    private var isSpinning = false
    private var allFoods = FoodData.breakfastFoods + FoodData.dinnerFoods
    
    // 转盘相关
    private var currentWheelFoods: MutableList<Food> = mutableListOf()
    private var selectedCategory: Category? = null
    private var wheelCategories: List<Category> = listOf()
    
    data class CategoryItem(
        val category: Category?,
        val name: String,
        val emoji: String,
        val isSelected: Boolean
    )
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_random)
        
        initViews()
        setupModeSelector()
        showWheelGame() // 默认显示转盘
    }
    
    private fun initViews() {
        gameContainer = findViewById(R.id.gameContainer)
        modeContainer = findViewById(R.id.modeContainer)
        tvBack = findViewById(R.id.tvBack)
        tvTitle = findViewById(R.id.tvTitle)
        
        tvBack.setOnClickListener { finish() }
    }
    
    private fun setupModeSelector() {
        val btnWheel = findViewById<CardView>(R.id.btnWheel)
        val btnBox = findViewById<CardView>(R.id.btnBox)
        val btnDice = findViewById<CardView>(R.id.btnDice)
        
        btnWheel.setOnClickListener {
            if (currentMode != "wheel") {
                currentMode = "wheel"
                updateModeButtons(btnWheel, btnBox, btnDice)
                animateTransition { showWheelGame() }
            }
        }
        
        btnBox.setOnClickListener {
            if (currentMode != "box") {
                currentMode = "box"
                updateModeButtons(btnBox, btnWheel, btnDice)
                animateTransition { showBoxGame() }
            }
        }
        
        btnDice.setOnClickListener {
            if (currentMode != "dice") {
                currentMode = "dice"
                updateModeButtons(btnDice, btnWheel, btnBox)
                animateTransition { showDiceGame() }
            }
        }
    }
    
    private fun updateModeButtons(selected: CardView, vararg others: CardView) {
        selected.setCardBackgroundColor(ContextCompat.getColor(this, R.color.purple_accent))
        (selected.getChildAt(0) as TextView).setTextColor(ContextCompat.getColor(this, R.color.white))
        
        others.forEach { card ->
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.purple_card))
            (card.getChildAt(0) as TextView).setTextColor(ContextCompat.getColor(this, R.color.purple_dark))
        }
    }
    
    private fun animateTransition(onComplete: () -> Unit) {
        gameContainer.animate()
            .alpha(0f)
            .scaleX(0.8f)
            .scaleY(0.8f)
            .setDuration(150)
            .withEndAction {
                onComplete()
                gameContainer.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(200)
                    .start()
            }
            .start()
    }
    
    // ==================== 幸运转盘游戏 ====================
    
    private fun showWheelGame() {
        gameContainer.removeAllViews()
        tvTitle.text = "🎯 幸运转盘"
        
        val wheelView = layoutInflater.inflate(R.layout.view_wheel_game_new, gameContainer, false)
        gameContainer.addView(wheelView)
        
        val luckyWheel = wheelView.findViewById<LuckyWheelView>(R.id.luckyWheel)
        val btnSpin = wheelView.findViewById<Button>(R.id.btnSpin)
        val btnSpinCenter = wheelView.findViewById<FrameLayout>(R.id.btnSpinCenter)
        val btnRefresh = wheelView.findViewById<FrameLayout>(R.id.btnRefresh)
        val categorySelector = wheelView.findViewById<LinearLayout>(R.id.categorySelector)
        val tvSelectedCategory = wheelView.findViewById<TextView>(R.id.tvSelectedCategory)
        val tvResult = wheelView.findViewById<TextView>(R.id.tvResult)
        
        // 获取所有分类
        wheelCategories = allFoods.map { it.category }.distinct()
        
        // 更新分类选择器显示
        fun updateCategoryDisplay() {
            val emoji = selectedCategory?.emoji ?: "🍽️"
            val name = selectedCategory?.title ?: "全部分类"
            tvSelectedCategory.text = "$emoji $name"
        }
        
        // 初始化或刷新转盘数据
        fun refreshWheelData(changedIndex: Int = -1) {
            val availableFoods = if (selectedCategory != null) {
                allFoods.filter { it.category == selectedCategory }
            } else {
                allFoods
            }
            
            if (currentWheelFoods.isEmpty()) {
                // 首次加载，随机8个
                currentWheelFoods = availableFoods.shuffled().take(8).toMutableList()
            } else if (changedIndex >= 0 && changedIndex < currentWheelFoods.size) {
                // 单独更换某个菜品
                val currentFood = currentWheelFoods[changedIndex]
                val otherFoods = availableFoods.filter { it !in currentWheelFoods || it == currentFood }.shuffled()
                if (otherFoods.isNotEmpty()) {
                    val newFood = otherFoods.first { it != currentFood }
                    currentWheelFoods[changedIndex] = newFood
                    
                    // 显示更换提示
                    Toast.makeText(this, "已更换为 ${newFood.emoji} ${newFood.name}", Toast.LENGTH_SHORT).show()
                }
            } else {
                // 全部刷新
                currentWheelFoods = availableFoods.shuffled().take(8).toMutableList()
            }
            
            // 设置转盘数据
            val wheelItems = currentWheelFoods.map { food ->
                LuckyWheelView.WheelItem(
                    emoji = food.emoji,
                    name = food.name.take(4),
                    color = ContextCompat.getColor(this, food.category.colorRes)
                )
            }
            luckyWheel.setItems(wheelItems)
        }
        
        // 初始加载
        refreshWheelData()
        updateCategoryDisplay()
        
        // 分类选择器点击
        categorySelector.setOnClickListener {
            showCategoryDialog { selectedItem ->
                selectedCategory = selectedItem.category
                updateCategoryDisplay()
                currentWheelFoods.clear() // 清空，让refresh重新加载
                refreshWheelData()
                tvResult.text = "点击开始，让转盘决定今天吃什么！"
            }
        }
        
        // 刷新按钮点击
        btnRefresh.setOnClickListener {
            // 旋转动画
            it.animate()
                .rotationBy(360f)
                .setDuration(500)
                .withEndAction {
                    refreshWheelData()
                    tvResult.text = "转盘已刷新，快来试试手气！"
                }
                .start()
        }
        
        // 长按某个菜品更换
        luckyWheel.onItemLongClickListener = { index ->
            refreshWheelData(index)
            true // 消费事件
        }
        
        // 转盘结束回调
        luckyWheel.onSpinEndListener = { selectedIndex ->
            isSpinning = false
            btnSpin.isEnabled = true
            btnSpinCenter.isEnabled = true
            btnRefresh.isEnabled = true
            categorySelector.isEnabled = true
            btnSpin.text = "🎯 再转一次"
            
            val selectedFood = currentWheelFoods[selectedIndex]
            tvResult.text = "🎉 今天吃 ${selectedFood.name}！"
            
            // 显示结果弹窗
            Handler(Looper.getMainLooper()).postDelayed({
                showResultDialog(selectedFood, "🎯 转盘选中了你最爱的")
            }, 500)
        }
        
        luckyWheel.onSpinStartListener = {
            isSpinning = true
            btnSpin.isEnabled = false
            btnSpinCenter.isEnabled = false
            btnRefresh.isEnabled = false
            categorySelector.isEnabled = false
            tvResult.text = "转盘转动中，祝你好运！🍀"
        }
        
        // 底部按钮点击
        btnSpin.setOnClickListener {
            if (!luckyWheel.isSpinning()) {
                luckyWheel.spin(4500)
            }
        }
        
        // 中心按钮点击 - 带按压效果
        btnSpinCenter.setOnClickListener {
            if (!luckyWheel.isSpinning()) {
                luckyWheel.pressEffect()
                Handler(Looper.getMainLooper()).postDelayed({
                    luckyWheel.spin(4500)
                }, 150)
            }
        }
    }
    
    /**
     * 显示分类选择弹窗
     */
    private fun showCategoryDialog(onCategorySelected: (CategoryItem) -> Unit) {
        val dialog = BottomSheetDialog(this, R.style.BottomSheetDialogTheme)
        val view = layoutInflater.inflate(R.layout.dialog_category_selector, null)
        
        val categoryRecyclerView = view.findViewById<RecyclerView>(R.id.categoryRecyclerView)
        
        // 计算每列宽度，自适应列数
        val displayMetrics = resources.displayMetrics
        val screenWidth = displayMetrics.widthPixels
        val itemWidth = (80 * displayMetrics.density).toInt()
        val spanCount = (screenWidth - 40) / itemWidth
        
        categoryRecyclerView.layoutManager = GridLayoutManager(this, maxOf(4, spanCount))
        
        // 准备分类数据（包含"全部"）
        val allCategories = mutableListOf<CategoryItem>()
        allCategories.add(CategoryItem(null, "全部", "🍽️", selectedCategory == null))
        wheelCategories.forEach { category ->
            allCategories.add(CategoryItem(category, category.title, category.emoji, category == selectedCategory))
        }
        
        val adapter = CategoryDialogAdapter(allCategories) { selectedItem ->
            onCategorySelected(selectedItem)
            dialog.dismiss()
        }
        
        categoryRecyclerView.adapter = adapter
        
        dialog.setContentView(view)
        dialog.show()
    }
    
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
            
            holder.itemLayout.setOnClickListener {
                onItemClick(item)
            }
        }
        
        override fun getItemCount() = items.size
    }
    
    // ==================== 盲盒游戏 ====================
    private fun showBoxGame() {
        gameContainer.removeAllViews()
        tvTitle.text = "🎁 神秘盲盒"
        
        val boxView = layoutInflater.inflate(R.layout.view_box_game, gameContainer, false)
        gameContainer.addView(boxView)
        
        val boxesContainer = boxView.findViewById<GridLayout>(R.id.boxesContainer)
        val tvHint = boxView.findViewById<TextView>(R.id.tvHint)
        
        tvHint.text = "点击盲盒，看看里面藏着什么惊喜！"
        
        // 创建6个盲盒
        val selectedFoods = allFoods.shuffled().take(6)
        boxesContainer.removeAllViews()
        
        selectedFoods.forEachIndexed { index, food ->
            val boxCard = createMysteryBox(index, food)
            boxesContainer.addView(boxCard)
        }
    }
    
    private fun createMysteryBox(index: Int, food: Food): CardView {
        return CardView(this).apply {
            layoutParams = GridLayout.LayoutParams().apply {
                width = 160
                height = 160
                setMargins(12, 12, 12, 12)
            }
            radius = 20f
            cardElevation = 8f
            setCardBackgroundColor(ContextCompat.getColor(this@RandomActivity, R.color.purple_accent))
            
            val emojiView = TextView(this@RandomActivity).apply {
                text = "🎁"
                textSize = 48f
                gravity = android.view.Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }
            addView(emojiView)
            
            var isOpened = false
            setOnClickListener {
                if (isOpened) return@setOnClickListener
                isOpened = true
                
                // 开启动画
                animate()
                    .scaleX(1.1f)
                    .scaleY(1.1f)
                    .setDuration(150)
                    .withEndAction {
                        // 抖动效果
                        val shake = ObjectAnimator.ofFloat(this, "rotation", 0f, -10f, 10f, -10f, 10f, 0f)
                        shake.duration = 400
                        shake.addListener(object : AnimatorListenerAdapter() {
                            override fun onAnimationEnd(animation: Animator) {
                                // 显示内容
                                setCardBackgroundColor(ContextCompat.getColor(this@RandomActivity, R.color.white))
                                emojiView.text = food.emoji
                                emojiView.textSize = 60f
                                
                                animate()
                                    .scaleX(1f)
                                    .scaleY(1f)
                                    .setDuration(200)
                                    .start()
                                
                                Handler(Looper.getMainLooper()).postDelayed({
                                    showResultDialog(food, "🎁 盲盒开出")
                                }, 500)
                            }
                        })
                        shake.start()
                    }
                    .start()
            }
        }
    }
    
    // ==================== 骰子游戏 ====================
    private fun showDiceGame() {
        gameContainer.removeAllViews()
        tvTitle.text = "🎲 美食骰子"
        
        val diceView = layoutInflater.inflate(R.layout.view_dice_game, gameContainer, false)
        gameContainer.addView(diceView)
        
        val dice1 = diceView.findViewById<TextView>(R.id.dice1)
        val dice2 = diceView.findViewById<TextView>(R.id.dice2)
        val dice3 = diceView.findViewById<TextView>(R.id.dice3)
        val btnRoll = diceView.findViewById<Button>(R.id.btnRoll)
        val tvResult = diceView.findViewById<TextView>(R.id.tvResult)
        val tvFoodResult = diceView.findViewById<TextView>(R.id.tvFoodResult)
        
        val foodPool = allFoods.shuffled().take(6)
        
        btnRoll.setOnClickListener {
            if (isSpinning) return@setOnClickListener
            isSpinning = true
            btnRoll.isEnabled = false
            tvResult.text = "骰子滚动中..."
            tvFoodResult.visibility = View.GONE
            
            // 骰子滚动动画
            val diceViews = listOf(dice1, dice2, dice3)
            val finalValues = mutableListOf<Int>()
            
            diceViews.forEachIndexed { index, dice ->
                val finalValue = Random.nextInt(1, 7)
                finalValues.add(finalValue)
                
                // 快速切换数字动画
                val handler = Handler(Looper.getMainLooper())
                var count = 0
                val runnable = object : Runnable {
                    override fun run() {
                        if (count < 20) {
                            dice.text = getDiceEmoji(Random.nextInt(1, 7))
                            count++
                            handler.postDelayed(this, 50)
                        } else {
                            dice.text = getDiceEmoji(finalValue)
                            // 弹跳效果
                            dice.animate()
                                .scaleX(1.3f)
                                .scaleY(1.3f)
                                .setDuration(150)
                                .withEndAction {
                                    dice.animate()
                                        .scaleX(1f)
                                        .scaleY(1f)
                                        .setDuration(150)
                                        .start()
                                }
                                .start()
                        }
                    }
                }
                handler.postDelayed(runnable, index * 200L)
            }
            
            // 显示结果
            Handler(Looper.getMainLooper()).postDelayed({
                val sum = finalValues.sum()
                val selectedIndex = (sum - 3) % foodPool.size
                val selectedFood = foodPool[selectedIndex]
                
                tvResult.text = "点数: ${finalValues.joinToString(" + ")} = $sum"
                tvFoodResult.apply {
                    text = "${selectedFood.emoji} ${selectedFood.name}"
                    visibility = View.VISIBLE
                    alpha = 0f
                    animate()
                        .alpha(1f)
                        .scaleX(1.1f)
                        .scaleY(1.1f)
                        .setDuration(300)
                        .withEndAction {
                            animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(200)
                                .start()
                            
                            Handler(Looper.getMainLooper()).postDelayed({
                                showResultDialog(selectedFood, "🎲 骰子选中")
                                isSpinning = false
                                btnRoll.isEnabled = true
                            }, 800)
                        }
                        .start()
                }
            }, 1500)
        }
    }
    
    private fun getDiceEmoji(value: Int): String {
        return when(value) {
            1 -> "⚀"
            2 -> "⚁"
            3 -> "⚂"
            4 -> "⚃"
            5 -> "⚄"
            6 -> "⚅"
            else -> "🎲"
        }
    }
    
    // ==================== 结果弹窗 ====================
    private fun showResultDialog(food: Food, titlePrefix: String) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_random_result, null)
        
        dialogView.findViewById<TextView>(R.id.tvResultTitle).text = titlePrefix
        dialogView.findViewById<TextView>(R.id.tvFoodEmoji).text = food.emoji
        dialogView.findViewById<TextView>(R.id.tvFoodName).text = food.name
        dialogView.findViewById<TextView>(R.id.tvFoodCategory).text = "${food.category.emoji} ${food.category.title}"
        
        val dialog = AlertDialog.Builder(this, R.style.iOSAlertDialog)
            .setView(dialogView)
            .setCancelable(false)
            .create()
        
        // 添加按钮点击
        dialogView.findViewById<Button>(R.id.btnAddToOrder).setOnClickListener {
            // 根据食物分类推荐时间段（只保留三餐）
            val recommendedMealTime = when {
                food.category.isBreakfast -> MealTime.BREAKFAST
                food.category == Category.MEAL || food.category == Category.STAPLE -> MealTime.LUNCH
                else -> MealTime.DINNER
            }
            OrderManager.addToOrder(food, OrderManager.getTodayString(), recommendedMealTime)
            Toast.makeText(this, "✅ 已添加到${recommendedMealTime.displayName}！", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }
        
        dialogView.findViewById<Button>(R.id.btnTryAgain).setOnClickListener {
            dialog.dismiss()
        }
        
        // 入场动画
        dialog.setOnShowListener {
            val content = dialog.window?.decorView?.findViewById<View>(android.R.id.content)
            content?.apply {
                alpha = 0f
                scaleX = 0.8f
                scaleY = 0.8f
                animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(300)
                    .setInterpolator(OvershootInterpolator())
                    .start()
            }
        }
        
        dialog.show()
    }
}
