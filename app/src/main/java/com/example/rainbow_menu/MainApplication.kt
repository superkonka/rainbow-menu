package com.example.rainbow_menu

import android.app.Application

class MainApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // 初始化数据持久化
        DataPersistence.init(this)
        
        // 初始化食物数据
        FoodData.initDefaultData()
        
        // 加载自定义食物
        val customFoods = DataPersistence.loadCustomFoods()
        customFoods.forEach { food ->
            if (food.category.isBreakfast) {
                FoodData.addFood(food.name, food.emoji, food.category, food.price, food.isLimited, food.note)
            } else {
                FoodData.addFood(food.name, food.emoji, food.category, food.price, food.isLimited, food.note)
            }
        }
    }
}
