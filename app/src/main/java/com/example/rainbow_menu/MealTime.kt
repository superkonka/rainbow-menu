package com.example.rainbow_menu

import java.util.*

enum class MealTime(
    val id: String,
    val displayName: String,
    val emoji: String,
    val startHour: Int,
    val endHour: Int,
    val colorRes: Int
) {
    BREAKFAST(
        "breakfast",
        "早餐",
        "🌅",
        6, 9,
        R.color.meal_breakfast
    ),
    LUNCH(
        "lunch",
        "午餐",
        "☀️",
        11, 14,
        R.color.meal_lunch
    ),
    DINNER(
        "dinner",
        "晚餐",
        "🌙",
        17, 21,
        R.color.meal_dinner
    );
    
    companion object {
        fun getCurrent(): MealTime {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            return when {
                hour in 6 until 11 -> BREAKFAST
                hour in 11 until 17 -> LUNCH
                else -> DINNER
            }
        }
        
        fun getAll(): List<MealTime> = values().toList()
    }
}

data class MealOrder(
    val id: String = UUID.randomUUID().toString(),
    val date: String,
    val mealTime: MealTime,
    val foods: MutableList<Food> = mutableListOf(),
    var isConfirmed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun getTotalPrice(): Int = foods.sumOf { it.price }
    
    fun getStatusText(): String {
        return if (isConfirmed) "✅ 已完成" else "📝 待确认"
    }
}

// 按日期存储订单的管理器
object MealCalendarManager {
    private val orders = mutableMapOf<String, MutableList<MealOrder>>()
    
    fun getDayOrders(date: String): List<MealOrder> {
        return orders[date] ?: createEmptyDayOrders(date).also {
            orders[date] = it
        }
    }
    
    fun getMealOrder(date: String, mealTime: MealTime): MealOrder? {
        return getDayOrders(date).find { it.mealTime == mealTime }
    }
    
    fun addFoodToMeal(date: String, mealTime: MealTime, food: Food) {
        val dayOrders = orders.getOrPut(date) { createEmptyDayOrders(date) }
        val mealOrder = dayOrders.find { it.mealTime == mealTime }
            ?: MealOrder(date = date, mealTime = mealTime).also { dayOrders.add(it) }
        mealOrder.foods.add(food)
    }
    
    fun confirmMealOrder(date: String, mealTime: MealTime) {
        getDayOrders(date).find { it.mealTime == mealTime }?.isConfirmed = true
    }
    
    fun removeFoodFromMeal(date: String, mealTime: MealTime, foodIndex: Int) {
        getDayOrders(date).find { it.mealTime == mealTime }?.foods?.removeAt(foodIndex)
    }
    
    fun clearDayOrders(date: String) {
        orders[date]?.forEach { it.foods.clear() }
    }
    
    fun hasOrders(date: String): Boolean {
        return getDayOrders(date).any { it.foods.isNotEmpty() }
    }
    
    private fun createEmptyDayOrders(date: String): MutableList<MealOrder> {
        return MealTime.values().map { mealTime ->
            MealOrder(date = date, mealTime = mealTime)
        }.toMutableList()
    }
}
