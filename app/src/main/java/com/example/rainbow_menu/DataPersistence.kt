package com.example.rainbow_menu

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

object DataPersistence {
    private const val PREFS_NAME = "rainbow_menu_prefs"
    private const val KEY_FOODS = "foods"
    private const val KEY_ORDERS = "orders"
    private const val KEY_COINS = "coins"
    private const val KEY_LEVEL = "level"
    
    private lateinit var prefs: SharedPreferences
    
    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadData()
    }
    
    // 保存所有数据
    fun saveData() {
        val editor = prefs.edit()
        
        // 保存食物数据
        val foodsJson = JSONArray()
        (FoodData.breakfastFoods + FoodData.dinnerFoods).forEach { food ->
            val foodObj = JSONObject().apply {
                put("id", food.id)
                put("name", food.name)
                put("emoji", food.emoji)
                put("category", food.category.id)
                put("price", food.price)
                put("isLimited", food.isLimited)
                put("note", food.note)
            }
            foodsJson.put(foodObj)
        }
        editor.putString(KEY_FOODS, foodsJson.toString())
        
        // 保存订单数据
        val ordersJson = JSONArray()
        // 这里简化处理，实际应该遍历所有日期的订单
        editor.putString(KEY_ORDERS, ordersJson.toString())
        
        // 保存金币和等级
        editor.putInt(KEY_COINS, OrderManager.coins.value ?: 100)
        editor.putInt(KEY_LEVEL, OrderManager.level.value ?: 1)
        
        editor.apply()
    }
    
    // 加载数据
    private fun loadData() {
        // 加载金币和等级
        val coins = prefs.getInt(KEY_COINS, 100)
        val level = prefs.getInt(KEY_LEVEL, 1)
        OrderManager.setCoinsAndLevel(coins, level)
        
        // 加载自定义食物（如果有）
        val foodsJsonStr = prefs.getString(KEY_FOODS, null)
        if (foodsJsonStr != null) {
            try {
                val foodsJson = JSONArray(foodsJsonStr)
                // 这里可以恢复自定义添加的食物
                // 暂时使用默认数据
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    // 保存菜单数据
    fun saveMenuData() {
        val editor = prefs.edit()
        val foodsJson = JSONArray()
        
        // 只保存自定义添加的食物（ID >= 1000）
        val customFoods = (FoodData.breakfastFoods + FoodData.dinnerFoods).filter { it.id >= 1000 }
        
        customFoods.forEach { food ->
            val foodObj = JSONObject().apply {
                put("id", food.id)
                put("name", food.name)
                put("emoji", food.emoji)
                put("category", food.category.id)
                put("price", food.price)
                put("isLimited", food.isLimited)
                put("note", food.note)
            }
            foodsJson.put(foodObj)
        }
        
        editor.putString(KEY_FOODS, foodsJson.toString())
        editor.apply()
    }
    
    // 加载自定义菜单数据
    fun loadCustomFoods(): List<Food> {
        val foodsJsonStr = prefs.getString(KEY_FOODS, null) ?: return emptyList()
        
        val customFoods = mutableListOf<Food>()
        try {
            val foodsJson = JSONArray(foodsJsonStr)
            for (i in 0 until foodsJson.length()) {
                val foodObj = foodsJson.getJSONObject(i)
                val category = Category.fromId(foodObj.getString("category")) ?: continue
                
                val food = Food(
                    id = foodObj.getInt("id"),
                    name = foodObj.getString("name"),
                    emoji = foodObj.getString("emoji"),
                    category = category,
                    price = foodObj.getInt("price"),
                    isLimited = foodObj.getBoolean("isLimited"),
                    note = foodObj.getString("note")
                )
                customFoods.add(food)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        return customFoods
    }
}
