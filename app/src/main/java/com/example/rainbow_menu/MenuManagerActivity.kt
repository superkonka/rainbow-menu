package com.example.rainbow_menu

import android.app.Dialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MenuManagerActivity : AppCompatActivity() {
    
    private lateinit var categoryContainer: LinearLayout
    private lateinit var foodRecyclerView: RecyclerView
    private lateinit var tvFoodCount: TextView
    private lateinit var etSearch: EditText
    private lateinit var btnClearSearch: ImageButton
    private var selectedCategory: Category? = null
    private var allFoods: List<Food> = listOf()
    private var filteredFoods: List<Food> = listOf()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu_manager)
        
        FoodData.initDefaultData()
        allFoods = FoodData.breakfastFoods + FoodData.dinnerFoods
        filteredFoods = allFoods
        
        initViews()
        setupCategoryList()
        setupFoodList()
        
        // 检查是否需要激活搜索
        if (intent.getBooleanExtra("activate_search", false)) {
            etSearch.requestFocus()
            val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.showSoftInput(etSearch, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
        }
    }
    
    private fun initViews() {
        categoryContainer = findViewById(R.id.categoryContainer)
        foodRecyclerView = findViewById(R.id.foodRecyclerView)
        tvFoodCount = findViewById(R.id.tvFoodCount)
        etSearch = findViewById(R.id.etSearch)
        btnClearSearch = findViewById(R.id.btnClearSearch)
        
        findViewById<TextView>(R.id.tvBack).setOnClickListener { finish() }
        
        // 添加菜品按钮
        findViewById<Button>(R.id.btnAddFood).setOnClickListener {
            showFoodEditDialog(null)
        }
        
        // 搜索功能
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                performSearch(s.toString())
                btnClearSearch.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        
        btnClearSearch.setOnClickListener {
            etSearch.text.clear()
            performSearch("")
        }
        
        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch(etSearch.text.toString())
                true
            } else {
                false
            }
        }
    }
    
    private fun performSearch(query: String) {
        filteredFoods = if (query.isEmpty()) {
            if (selectedCategory == null) allFoods
            else allFoods.filter { it.category == selectedCategory }
        } else {
            val searchLower = query.lowercase()
            allFoods.filter { food ->
                (selectedCategory == null || food.category == selectedCategory) &&
                (food.name.lowercase().contains(searchLower) ||
                 food.category.title.lowercase().contains(searchLower))
            }
        }
        setupFoodList()
    }
    
    private fun setupCategoryList() {
        categoryContainer.removeAllViews()
        
        // 添加"全部"选项
        addCategoryChip(null, "全部", true)
        
        // 添加所有分类
        Category.values().forEach { category ->
            addCategoryChip(category, "${category.emoji} ${category.title}", false)
        }
    }
    
    private fun addCategoryChip(category: Category?, text: String, isSelected: Boolean) {
        val chip = CardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                40.dpToPx()
            ).apply {
                setMargins(8.dpToPx(), 0, 8.dpToPx(), 0)
            }
            radius = 20.dpToPx().toFloat()
            cardElevation = 0f
            
            val textView = TextView(this@MenuManagerActivity).apply {
                this.text = text
                textSize = 14f
                setPadding(24.dpToPx(), 0, 24.dpToPx(), 0)
                gravity = android.view.Gravity.CENTER
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            addView(textView)
            
            updateChipStyle(this, textView, isSelected)
            
            setOnClickListener {
                selectedCategory = category
                setupCategoryList() // 刷新选中状态
                performSearch(etSearch.text.toString())
            }
            
            tag = category
        }
        
        categoryContainer.addView(chip)
    }
    
    private fun updateChipStyle(chip: CardView, textView: TextView, isSelected: Boolean) {
        if (isSelected) {
            chip.setCardBackgroundColor(ContextCompat.getColor(this, R.color.purple_accent))
            textView.setTextColor(ContextCompat.getColor(this, R.color.white))
        } else {
            chip.setCardBackgroundColor(ContextCompat.getColor(this, R.color.purple_soft))
            textView.setTextColor(ContextCompat.getColor(this, R.color.purple_dark))
        }
    }
    
    private fun setupFoodList() {
        tvFoodCount.text = "共 ${filteredFoods.size} 道菜"
        
        foodRecyclerView.layoutManager = GridLayoutManager(this, 2)
        foodRecyclerView.adapter = FoodManageAdapter(filteredFoods.toMutableList(),
            onEditClick = { food ->
                showFoodEditDialog(food)
            },
            onDeleteClick = { food ->
                showDeleteConfirmDialog(food)
            }
        )
    }
    
    private fun showFoodEditDialog(food: Food?) {
        val dialog = Dialog(this, R.style.FullWidthDialog)
        val view = layoutInflater.inflate(R.layout.dialog_edit_food, null)
        
        val isEdit = food != null
        view.findViewById<TextView>(R.id.tvDialogTitle).text = if (isEdit) "编辑菜品" else "添加菜品"
        
        val etName = view.findViewById<EditText>(R.id.etName)
        val etEmoji = view.findViewById<EditText>(R.id.etEmoji)
        val etPrice = view.findViewById<EditText>(R.id.etPrice)
        val etNote = view.findViewById<EditText>(R.id.etNote)
        val switchLimited = view.findViewById<Switch>(R.id.switchLimited)
        val categorySpinner = view.findViewById<Spinner>(R.id.categorySpinner)
        val tvDuplicateHint = view.findViewById<TextView>(R.id.tvDuplicateHint)
        
        // 设置分类选项
        val categories = Category.values().toList()
        val categoryAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, 
            categories.map { "${it.emoji} ${it.title}" })
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        categorySpinner.adapter = categoryAdapter
        
        // 如果是编辑，填充数据
        if (isEdit) {
            etName.setText(food!!.name)
            etEmoji.setText(food.emoji)
            etPrice.setText(food.price.toString())
            etNote.setText(food.note)
            switchLimited.isChecked = food.isLimited
            categorySpinner.setSelection(categories.indexOf(food.category))
            etName.isEnabled = false // 编辑时不能修改名称
            tvDuplicateHint.visibility = View.GONE
        } else {
            etPrice.setText("10")
            categorySpinner.setSelection(0)
            
            // 新增：实时检测菜品名称重复
            etName.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    checkDuplicate(s.toString(), tvDuplicateHint, etName)
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        
        view.findViewById<Button>(R.id.btnSave).setOnClickListener {
            val name = etName.text.toString().trim()
            val emoji = etEmoji.text.toString().trim()
            val price = etPrice.text.toString().toIntOrNull() ?: 10
            val note = etNote.text.toString().trim()
            val isLimited = switchLimited.isChecked
            val category = categories[categorySpinner.selectedItemPosition]
            
            if (name.isEmpty()) {
                etName.error = "请输入菜品名称"
                return@setOnClickListener
            }
            if (emoji.isEmpty()) {
                etEmoji.error = "请输入表情符号"
                return@setOnClickListener
            }
            
            // 检查重复（新增模式）
            if (!isEdit && isFoodNameExists(name)) {
                etName.error = "该菜品名称已存在"
                return@setOnClickListener
            }
            
            if (isEdit) {
                FoodData.updateFood(food!!.id, name, emoji, category, price, isLimited, note)
                Toast.makeText(this, "修改成功", Toast.LENGTH_SHORT).show()
            } else {
                FoodData.addFood(name, emoji, category, price, isLimited, note)
                Toast.makeText(this, "添加成功", Toast.LENGTH_SHORT).show()
            }
            
            // 保存数据
            DataPersistence.saveMenuData()
            
            // 刷新列表
            allFoods = FoodData.breakfastFoods + FoodData.dinnerFoods
            performSearch(etSearch.text.toString())
            dialog.dismiss()
        }
        
        view.findViewById<Button>(R.id.btnCancel).setOnClickListener { dialog.dismiss() }
        
        dialog.setContentView(view)
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }
    
    // 检查菜品名称是否已存在
    private fun isFoodNameExists(name: String): Boolean {
        return allFoods.any { it.name == name }
    }
    
    // 检查重复并更新UI提示
    private fun checkDuplicate(name: String, hintView: TextView, editText: EditText) {
        if (name.isEmpty()) {
            hintView.visibility = View.GONE
            editText.setBackgroundResource(R.drawable.input_bg)
            return
        }
        
        val exists = isFoodNameExists(name)
        if (exists) {
            hintView.text = "❌ 该菜品名称已存在"
            hintView.setTextColor(ContextCompat.getColor(this, R.color.ios_red))
            hintView.visibility = View.VISIBLE
            editText.setBackgroundResource(R.drawable.input_bg_error)
        } else {
            hintView.text = "✓ 菜品名称可用"
            hintView.setTextColor(ContextCompat.getColor(this, R.color.ios_green))
            hintView.visibility = View.VISIBLE
            editText.setBackgroundResource(R.drawable.input_bg_success)
        }
    }
    
    private fun showDeleteConfirmDialog(food: Food) {
        AlertDialog.Builder(this, R.style.iOSAlertDialog)
            .setTitle("确认删除")
            .setMessage("确定要删除「${food.name}」吗？")
            .setPositiveButton("删除") { _, _ ->
                FoodData.deleteFood(food.id)
                DataPersistence.saveMenuData()
                allFoods = FoodData.breakfastFoods + FoodData.dinnerFoods
                performSearch(etSearch.text.toString())
                Toast.makeText(this, "删除成功", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }
    
    private fun Int.dpToPx(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
    
    // 菜品管理适配器
    class FoodManageAdapter(
        private val foods: MutableList<Food>,
        private val onEditClick: (Food) -> Unit,
        private val onDeleteClick: (Food) -> Unit
    ) : RecyclerView.Adapter<FoodManageAdapter.FoodViewHolder>() {
        
        fun updateData(newFoods: List<Food>) {
            foods.clear()
            foods.addAll(newFoods)
            notifyDataSetChanged()
        }
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FoodViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_manage_food, parent, false)
            return FoodViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: FoodViewHolder, position: Int) {
            holder.bind(foods[position], onEditClick, onDeleteClick)
        }
        
        override fun getItemCount() = foods.size
        
        class FoodViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvEmoji: TextView = itemView.findViewById(R.id.tvEmoji)
            private val tvName: TextView = itemView.findViewById(R.id.tvName)
            private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
            private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
            private val tvLimited: TextView = itemView.findViewById(R.id.tvLimited)
            private val btnEdit: ImageButton = itemView.findViewById(R.id.btnEdit)
            private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)
            
            fun bind(food: Food, onEdit: (Food) -> Unit, onDelete: (Food) -> Unit) {
                tvEmoji.text = food.emoji
                tvName.text = food.name
                tvCategory.text = "${food.category.emoji} ${food.category.title}"
                tvPrice.text = "${food.price}金币"
                
                if (food.isLimited) {
                    tvLimited.visibility = View.VISIBLE
                    tvLimited.text = "⭐限定"
                } else {
                    tvLimited.visibility = View.GONE
                }
                
                btnEdit.setOnClickListener { onEdit(food) }
                btnDelete.setOnClickListener { onDelete(food) }
            }
        }
    }
}
