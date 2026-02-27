package com.example.rainbow_menu

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import java.text.SimpleDateFormat
import java.util.*

// 统一的订单管理器
object OrderManager {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    
    // 当前选中的日期，默认今天
    private var _currentDate: String = dateFormat.format(Date())
    
    // 当前日期变更通知
    private val _currentDateLiveData = MutableLiveData<String>(_currentDate)
    val currentDate: LiveData<String> = _currentDateLiveData
    
    // 今日订单数量（用于底部角标）
    private val _todayOrderCount = MutableLiveData(0)
    val todayOrderCount: LiveData<Int> = _todayOrderCount
    
    // 金币系统
    private val _coins = MutableLiveData(100)
    val coins: LiveData<Int> = _coins
    
    // 等级系统
    private val _level = MutableLiveData(1)
    val level: LiveData<Int> = _level
    
    // 设置金币和等级
    fun setCoinsAndLevel(coins: Int, level: Int) {
        _coins.value = coins
        _level.value = level
    }
    
    // 设置当前日期
    fun setCurrentDate(date: String) {
        _currentDate = date
        _currentDateLiveData.value = date
        updateTodayOrderCount()
    }
    
    // 获取当前日期
    fun getCurrentDate(): String = _currentDate
    
    // 获取今天的日期字符串
    fun getTodayString(): String = dateFormat.format(Date())
    
    // 添加食物到指定日期和时间段
    fun addToOrder(food: Food, date: String = _currentDate, mealTime: MealTime) {
        MealCalendarManager.addFoodToMeal(date, mealTime, food)
        if (date == getTodayString()) {
            updateTodayOrderCount()
        }
    }
    
    // 从指定日期和时间段移除食物
    fun removeFromOrder(date: String, mealTime: MealTime, foodIndex: Int) {
        MealCalendarManager.removeFoodFromMeal(date, mealTime, foodIndex)
        if (date == getTodayString()) {
            updateTodayOrderCount()
        }
    }
    
    // 获取指定日期的所有订单
    fun getDayOrders(date: String = _currentDate): List<MealOrder> {
        return MealCalendarManager.getDayOrders(date)
    }
    
    // 获取指定日期的订单总数
    fun getDayOrderCount(date: String = _currentDate): Int {
        return MealCalendarManager.getDayOrders(date).sumOf { it.foods.size }
    }
    
    // 获取指定日期的订单总价
    fun getDayTotalPrice(date: String = _currentDate): Int {
        return MealCalendarManager.getDayOrders(date).sumOf { it.getTotalPrice() }
    }
    
    // 获取今天特定时间段的订单
    fun getTodayMealOrder(mealTime: MealTime): MealOrder? {
        return MealCalendarManager.getMealOrder(getTodayString(), mealTime)
    }
    
    // 确认指定日期的所有订单
    fun confirmDayOrders(date: String = _currentDate): Boolean {
        val orders = MealCalendarManager.getDayOrders(date)
        val totalPrice = orders.sumOf { it.getTotalPrice() }
        val currentCoins = _coins.value ?: 0
        
        return if (currentCoins >= totalPrice && totalPrice > 0) {
            _coins.value = currentCoins - totalPrice
            // 确认所有未确认的订单
            orders.filter { !it.isConfirmed && it.foods.isNotEmpty() }.forEach { order ->
                MealCalendarManager.confirmMealOrder(date, order.mealTime)
            }
            // 升级逻辑
            val totalItems = orders.sumOf { it.foods.size }
            if (totalItems >= 3) {
                _level.value = (_level.value ?: 1) + 1
            }
            if (date == getTodayString()) {
                updateTodayOrderCount()
            }
            true
        } else {
            false
        }
    }
    
    // 清空指定日期的所有订单
    fun clearDayOrders(date: String = _currentDate) {
        MealCalendarManager.clearDayOrders(date)
        if (date == getTodayString()) {
            updateTodayOrderCount()
        }
    }
    
    // 检查某天是否有订单
    fun hasOrders(date: String): Boolean {
        return MealCalendarManager.hasOrders(date)
    }
    
    // 添加金币
    fun addCoins(amount: Int) {
        _coins.value = (_coins.value ?: 0) + amount
    }
    
    // 更新今日订单数量
    private fun updateTodayOrderCount() {
        _todayOrderCount.value = getDayOrderCount(getTodayString())
    }
    
    // 初始化
    init {
        updateTodayOrderCount()
    }
}
