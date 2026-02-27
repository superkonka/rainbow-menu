package com.example.rainbow_menu

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class Food(
    val id: Int,
    var name: String,
    var emoji: String,
    var category: Category,
    var price: Int = 10,
    var isLimited: Boolean = false,
    var note: String = ""
)

enum class Category(
    val id: String,
    val title: String,
    val emoji: String,
    val colorRes: Int,
    val isBreakfast: Boolean
) {
    // 早餐分类
    PORRIDGE("porridge", "粥类", "🥣", R.color.cat_porridge, true),
    NOODLES("noodles", "汤面", "🍜", R.color.cat_noodles, true),
    EGGS("eggs", "蛋类", "🥚", R.color.cat_eggs, true),
    STEAMED("steamed", "包点", "🥟", R.color.cat_steamed, true),
    BAKERY("bakery", "烘焙", "🍞", R.color.cat_bakery, true),
    OTHER("other", "其他", "🥪", R.color.cat_other, true),
    DRINK("drink", "饮品", "🥤", R.color.cat_drink, true),
    
    // 午晚餐分类
    MEAT("meat", "小炒", "🍖", R.color.cat_meat, false),
    VEGGIE("veggie", "蔬菜", "🥬", R.color.cat_veggie, false),
    STEAMED_DISH("steamed_dish", "蒸菜", "🍲", R.color.cat_steamed_dish, false),
    STEWED("stewed", "炖品", "🍯", R.color.cat_stewed, false),
    MEAL("meal", "简餐", "🍱", R.color.cat_meal, false),
    STAPLE("staple", "主食", "🍚", R.color.cat_staple, false),
    COLD("cold", "凉拌", "🥗", R.color.cat_cold, false),
    SOUP("soup", "汤类", "🍲", R.color.cat_soup, false);
    
    companion object {
        fun fromId(id: String): Category? = values().find { it.id == id }
        fun getBreakfastCategories(): List<Category> = values().filter { it.isBreakfast }
        fun getDinnerCategories(): List<Category> = values().filter { !it.isBreakfast }
    }
}

// 数据管理器
object FoodData {
    private var _breakfastFoods = mutableListOf<Food>()
    private var _dinnerFoods = mutableListOf<Food>()
    private var nextId = 1000
    
    val breakfastFoods: List<Food> get() = _breakfastFoods.toList()
    val dinnerFoods: List<Food> get() = _dinnerFoods.toList()
    
    // 初始化默认数据
    fun initDefaultData() {
        if (_breakfastFoods.isEmpty()) {
            _breakfastFoods.addAll(getDefaultBreakfastFoods())
        }
        if (_dinnerFoods.isEmpty()) {
            _dinnerFoods.addAll(getDefaultDinnerFoods())
        }
        
        // 加载自定义食物
        loadCustomFoods()
    }
    
    // 加载自定义食物
    private fun loadCustomFoods() {
        // 这里可以从持久化存储加载，暂时跳过
        // 实际应该在Application初始化时调用DataPersistence.loadCustomFoods()
    }
    
    // 添加食物
    fun addFood(name: String, emoji: String, category: Category, price: Int = 10, 
                isLimited: Boolean = false, note: String = ""): Food {
        val food = Food(nextId++, name, emoji, category, price, isLimited, note)
        if (category.isBreakfast) {
            _breakfastFoods.add(food)
        } else {
            _dinnerFoods.add(food)
        }
        return food
    }
    
    // 更新食物
    fun updateFood(foodId: Int, name: String, emoji: String, category: Category, 
                   price: Int, isLimited: Boolean, note: String): Boolean {
        val food = findFoodById(foodId) ?: return false
        
        // 如果分类变化了，需要移动到对应的列表
        val oldCategory = food.category
        if (oldCategory.isBreakfast != category.isBreakfast) {
            // 从旧列表移除
            if (oldCategory.isBreakfast) {
                _breakfastFoods.remove(food)
            } else {
                _dinnerFoods.remove(food)
            }
            // 添加到新列表
            food.name = name
            food.emoji = emoji
            food.category = category
            food.price = price
            food.isLimited = isLimited
            food.note = note
            if (category.isBreakfast) {
                _breakfastFoods.add(food)
            } else {
                _dinnerFoods.add(food)
            }
        } else {
            food.name = name
            food.emoji = emoji
            food.category = category
            food.price = price
            food.isLimited = isLimited
            food.note = note
        }
        return true
    }
    
    // 删除食物
    fun deleteFood(foodId: Int): Boolean {
        _breakfastFoods.removeAll { it.id == foodId }
        _dinnerFoods.removeAll { it.id == foodId }
        return true
    }
    
    // 根据ID查找食物
    fun findFoodById(id: Int): Food? {
        return _breakfastFoods.find { it.id == id } ?: _dinnerFoods.find { it.id == id }
    }
    
    // 获取某个分类下的所有食物
    fun getFoodsByCategory(category: Category): List<Food> {
        return if (category.isBreakfast) {
            _breakfastFoods.filter { it.category == category }
        } else {
            _dinnerFoods.filter { it.category == category }
        }
    }
    
    // 获取默认早餐数据
    private fun getDefaultBreakfastFoods(): List<Food> {
        return listOf(
            // 粥类
            Food(1, "花生排骨粥", "🥜", Category.PORRIDGE),
            Food(2, "皮蛋瘦肉粥", "🥚", Category.PORRIDGE),
            Food(3, "海鲜粥", "🦐", Category.PORRIDGE, isLimited = true, note = "每周限一次"),
            Food(4, "小米红枣粥", "🫘", Category.PORRIDGE),
            Food(5, "白粥", "🍚", Category.PORRIDGE),
            Food(6, "番薯粥", "🍠", Category.PORRIDGE),
            Food(101, "南瓜小米粥", "🎃", Category.PORRIDGE),
            Food(102, "皮蛋粥", "🥚", Category.PORRIDGE),
            
            // 汤面
            Food(7, "番茄鸡蛋面", "🍅", Category.NOODLES),
            Food(8, "番茄肉酱面", "🍝", Category.NOODLES),
            Food(9, "潮汕瘦肉汤面", "🍜", Category.NOODLES),
            Food(10, "阳春面", "🍜", Category.NOODLES),
            Food(11, "牛肉丸面", "🍡", Category.NOODLES),
            Food(103, "云吞面", "🥟", Category.NOODLES),
            Food(104, "排骨面", "🍖", Category.NOODLES),
            Food(105, "拌面", "🍜", Category.NOODLES),
            Food(106, "馄饨", "🥟", Category.NOODLES),
            
            // 蛋类
            Food(107, "煎蛋", "🍳", Category.EGGS),
            Food(108, "水煮蛋", "🥚", Category.EGGS),
            Food(109, "茶叶蛋", "🥚", Category.EGGS),
            Food(110, "荷包蛋", "🍳", Category.EGGS),
            Food(111, "蛋羹", "🥣", Category.EGGS),
            Food(112, "培根煎蛋", "🥓", Category.EGGS),
            
            // 包点
            Food(113, "肉包子", "🥟", Category.STEAMED),
            Food(114, "菜包子", "🥬", Category.STEAMED),
            Food(115, "馒头", "⚪", Category.STEAMED),
            Food(116, "花卷", "🌀", Category.STEAMED),
            Food(117, "烧麦", "🥟", Category.STEAMED),
            Food(118, "小笼包", "🥟", Category.STEAMED),
            Food(119, "叉烧包", "🥟", Category.STEAMED),
            Food(120, "奶黄包", "🟡", Category.STEAMED),
            
            // 烘焙
            Food(12, "吐司配果酱", "🍞", Category.BAKERY),
            Food(13, "花生酱吐司", "🥜", Category.BAKERY),
            Food(121, "牛角包", "🥐", Category.BAKERY),
            Food(122, "蛋挞", "🥧", Category.BAKERY),
            Food(123, "华夫饼", "🧇", Category.BAKERY),
            Food(124, "小蛋糕", "🧁", Category.BAKERY),
            
            // 其他
            Food(14, "煎饼", "🥞", Category.OTHER),
            Food(15, "牛奶麦片", "🥛", Category.OTHER),
            Food(16, "花生酱香蕉吐司", "🍌", Category.OTHER),
            Food(125, "玉米", "🌽", Category.OTHER),
            Food(126, "红薯", "🍠", Category.OTHER),
            Food(127, "紫薯", "🟣", Category.OTHER),
            
            // 饮品
            Food(17, "水果奶昔", "🥤", Category.DRINK),
            Food(18, "芋泥牛奶", "🥛", Category.DRINK),
            Food(19, "脏脏蓝莓牛乳", "🫐", Category.DRINK),
            Food(20, "水果酸奶", "🥛", Category.DRINK),
            Food(21, "雪梨银耳红枣冰糖水", "🍐", Category.DRINK),
            Food(22, "金桔柠檬蜜水", "🍋", Category.DRINK),
            Food(128, "豆浆", "🥛", Category.DRINK),
            Food(129, "牛奶", "🥛", Category.DRINK),
            Food(130, "鲜榨橙汁", "🍊", Category.DRINK),
            Food(131, "蜂蜜水", "🍯", Category.DRINK)
        )
    }
    
    // 获取默认午晚餐数据
    private fun getDefaultDinnerFoods(): List<Food> {
        return listOf(
            // 小炒
            Food(23, "土豆焖鸡", "🥔", Category.MEAT),
            Food(24, "豆豉蒸排骨", "🍖", Category.MEAT),
            Food(25, "酱排骨", "🍖", Category.MEAT),
            Food(26, "酸甜猪排", "🥩", Category.MEAT),
            Food(27, "芥兰炒牛肉", "🥩", Category.MEAT),
            Food(30, "手撕鸡", "🍗", Category.MEAT),
            Food(31, "鸡蛋肉末羹", "🥚", Category.MEAT),
            Food(32, "麻婆豆腐", "🌶️", Category.MEAT, note = "微辣"),
            Food(36, "小炒肉", "🥓", Category.MEAT),
            Food(37, "土豆炒牛肉", "🥔", Category.MEAT),
            Food(201, "青椒炒肉", "🫑", Category.MEAT),
            Food(202, "宫保鸡丁", "🥜", Category.MEAT),
            Food(203, "糖醋里脊", "🥩", Category.MEAT),
            Food(204, "回锅肉", "🥓", Category.MEAT),
            
            // 蔬菜
            Food(41, "炒上海青", "🥬", Category.VEGGIE),
            Food(42, "炒白菜", "🥬", Category.VEGGIE),
            Food(43, "蒜蓉娃娃菜", "🧄", Category.VEGGIE),
            Food(44, "番薯叶", "🍃", Category.VEGGIE),
            Food(45, "油麦菜", "🥬", Category.VEGGIE),
            Food(46, "手撕包菜", "🥗", Category.VEGGIE),
            Food(47, "炒西蓝花", "🥦", Category.VEGGIE),
            Food(48, "蚝油菜心", "🥬", Category.VEGGIE),
            Food(205, "清炒芦笋", "🌿", Category.VEGGIE),
            Food(206, "蒜蓉秋葵", "🟢", Category.VEGGIE),
            Food(207, "干煸四季豆", "🫛", Category.VEGGIE),
            Food(208, "醋溜土豆丝", "🥔", Category.VEGGIE),
            
            // 蒸菜
            Food(28, "清蒸鱼", "🐟", Category.STEAMED_DISH),
            Food(29, "清蒸鲈鱼", "🐟", Category.STEAMED_DISH),
            Food(209, "蒸水蛋", "🥚", Category.STEAMED_DISH),
            Food(210, "蒸南瓜", "🎃", Category.STEAMED_DISH),
            Food(211, "蒜蓉粉丝蒸扇贝", "🐚", Category.STEAMED_DISH),
            Food(212, "蒸蛋饺", "🥟", Category.STEAMED_DISH),
            
            // 炖品
            Food(33, "黑松露焖鸡", "🍄", Category.STEWED),
            Food(38, "虫草花滑鸡", "🌸", Category.STEWED),
            Food(213, "红烧肉", "🥩", Category.STEWED),
            Food(214, "东坡肉", "🥩", Category.STEWED),
            Food(215, "可乐鸡翅", "🍗", Category.STEWED),
            Food(216, "黄焖鸡", "🍗", Category.STEWED),
            
            // 简餐
            Food(52, "咖喱肥牛饭", "🍛", Category.MEAL),
            Food(53, "照烧鸡扒饭", "🍗", Category.MEAL),
            Food(54, "番茄肉酱饭", "🍅", Category.MEAL),
            Food(55, "咖喱土豆鸡饭", "🍛", Category.MEAL),
            Food(56, "寿喜锅", "🍲", Category.MEAL),
            Food(57, "紫菜饭团", "🍙", Category.MEAL),
            Food(58, "卤肉饭", "🍚", Category.MEAL),
            Food(60, "扬州炒饭", "🍚", Category.MEAL),
            Food(217, "蛋包饭", "🍳", Category.MEAL),
            Food(218, "牛肉盖饭", "🥩", Category.MEAL),
            Food(219, "亲子丼", "🍗", Category.MEAL),
            Food(220, "石锅拌饭", "🍲", Category.MEAL),
            
            // 主食
            Food(61, "青菜鸡蛋肉炒饭", "🍚", Category.STAPLE),
            Food(62, "炒面", "🍜", Category.STAPLE),
            Food(63, "榨菜肉丝面", "🍜", Category.STAPLE),
            Food(64, "腊肠鸡蛋饭", "🍳", Category.STAPLE),
            Food(221, "白米饭", "🍚", Category.STAPLE),
            Food(222, "糙米饭", "🍚", Category.STAPLE),
            Food(223, "小米粥", "🥣", Category.STAPLE),
            Food(224, "红薯饭", "🍠", Category.STAPLE),
            
            // 凉拌
            Food(225, "凉拌黄瓜", "🥒", Category.COLD),
            Food(226, "凉拌木耳", "🍄", Category.COLD),
            Food(227, "拍黄瓜", "🥒", Category.COLD),
            Food(228, "凉拌海带丝", "🌿", Category.COLD),
            
            // 汤类
            Food(65, "虫草花炖排骨", "🍖", Category.SOUP),
            Food(66, "五指毛桃炖鸡", "🍗", Category.SOUP),
            Food(67, "客家炖土猪肉汤", "🥩", Category.SOUP),
            Food(68, "菌菇鸡汤", "🍄", Category.SOUP),
            Food(69, "四神汤", "🍲", Category.SOUP),
            Food(70, "无花果瘦肉汤", "🥩", Category.SOUP),
            Food(71, "鲫鱼豆腐汤", "🐟", Category.SOUP),
            Food(72, "老鸭汤", "🦆", Category.SOUP),
            Food(73, "百合炖雪梨", "🍐", Category.SOUP),
            Food(229, "玉米排骨汤", "🌽", Category.SOUP),
            Food(230, "莲藕排骨汤", "🪷", Category.SOUP),
            Food(231, "番茄蛋花汤", "🍅", Category.SOUP)
        )
    }
}
