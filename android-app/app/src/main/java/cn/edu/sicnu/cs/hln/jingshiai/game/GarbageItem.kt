package cn.edu.sicnu.cs.hln.jingshiai.game

import androidx.annotation.DrawableRes

/**
 * 垃圾类型常量。
 *
 * 0 = 可回收物，1 = 厨余垃圾，2 = 有害垃圾，3 = 其他垃圾。
 * 数值与后端题库 JSON 的 category 字段保持一致，后续接接口时直接复用。
 */
object GarbageType {

    const val RECYCLABLE = 0
    const val KITCHEN = 1
    const val HAZARDOUS = 2
    const val OTHER = 3

    /** 类型数值转中文名称，用于提示语与结算展示 */
    fun displayName(type: Int): String = when (type) {
        RECYCLABLE -> "可回收物"
        KITCHEN -> "厨余垃圾"
        HAZARDOUS -> "有害垃圾"
        OTHER -> "其他垃圾"
        else -> "未知分类"
    }
}

/**
 * 三档难度模式，按"简单 → 中等 → 困难"的顺序闯关解锁。
 *
 * @param perType       每类抽几题（四类各取这么多，总数 = perType × 4）
 * @param maxLevel      可抽到的最高难度等级：1 简单、2 中等、3 困难
 * @param maxWrong      本关允许答错的次数，超过即整局失败
 * @param levelPriority 抽题时优先取哪些等级：简单先出一级词，中等先出二级词，困难先出三级词；
 *                      该等级题不够时按列表顺序往后补，保证每局都能抽满
 *
 * 枚举声明顺序就是闯关顺序，[ordinal] 直接当作关卡序号用。
 */
enum class GarbageMode(
    val label: String,
    val desc: String,
    val perType: Int,
    val maxLevel: Int,
    val maxWrong: Int,
    val levelPriority: List<Int>
) {
    EASY("简单", "8 题", perType = 2, maxLevel = 1, maxWrong = 2, levelPriority = listOf(1, 2, 3)),
    NORMAL("中等", "12 题", perType = 3, maxLevel = 2, maxWrong = 2, levelPriority = listOf(2, 1, 3)),
    HARD("困难", "16 题", perType = 4, maxLevel = 3, maxWrong = 3, levelPriority = listOf(3, 2, 1));

    /** 一局总题数 */
    val totalCount: Int get() = perType * 4

    /** 下一关，已经是最后一关时返回 null */
    fun next(): GarbageMode? = values().getOrNull(ordinal + 1)
}

/**
 * 一张垃圾卡片的数据实体。
 *
 * @param name        垃圾名称，显示在卡片上
 * @param emoji       卡片图标，用系统 emoji 渲染，和垃圾桶图标风格统一
 * @param type        所属分类，取值见 [GarbageType]
 * @param level       难度等级：1 基础、2 中等、3 困难，用于按模式抽题
 * @param drawableRes 真实图片资源 id，0 表示没有图片、界面用 emoji
 * @param imageKey    图片标识，与 drawable 里 trash_<imageKey>.png 对应；
 *                    后端只下发字符串标识，Android 端再映射成 drawableRes
 */
data class GarbageItem(
    val name: String,
    val emoji: String,
    val type: Int,
    val level: Int = 1,
    @param:DrawableRes val drawableRes: Int = 0,
    val imageKey: String = ""
)

/**
 * 游戏数据源。
 *
 * 第一版用本地写死的数据跑通拖拽、计分、判断流程；
 * 后续改成后端接口时，只需要把 [buildRound] 里的数据来源换成网络请求的返回结果，
 * 上层 GameActivity 与 GameAdapter 无需改动。
 */
object GarbageRepository {

    /** 全部题库：四类各 30 条，共 120 条，与后端 MySQL 题库保持一致 */
    private val ALL_GARBAGE: List<GarbageItem> = listOf(
        // ==================== 可回收物 ====================
        GarbageItem("塑料矿泉水瓶", "🧴", GarbageType.RECYCLABLE, level = 1, imageKey = "plastic_bottle"),
        GarbageItem("易拉罐", "🥫", GarbageType.RECYCLABLE, level = 1, imageKey = "can"),
        GarbageItem("旧纸箱", "📦", GarbageType.RECYCLABLE, level = 1, imageKey = "carton"),
        GarbageItem("玻璃饮料瓶", "🍶", GarbageType.RECYCLABLE, level = 1, imageKey = "glass_jar"),
        GarbageItem("饮料纸盒", "🧃", GarbageType.RECYCLABLE, level = 1, imageKey = "juice_carton"),
        GarbageItem("旧课本", "📚", GarbageType.RECYCLABLE, level = 1, imageKey = "old_textbook"),
        GarbageItem("铁质罐头盒", "🥫", GarbageType.RECYCLABLE, level = 1, imageKey = "metal_can"),
        GarbageItem("塑料瓶盖", "🔘", GarbageType.RECYCLABLE, level = 1, imageKey = "bottle_cap"),
        GarbageItem("广告传单", "📄", GarbageType.RECYCLABLE, level = 1, imageKey = "flyer"),
        GarbageItem("塑料购物袋", "🛍️", GarbageType.RECYCLABLE, level = 1, imageKey = "shopping_bag"),
        GarbageItem("旧报纸", "📰", GarbageType.RECYCLABLE, level = 2, imageKey = "newspaper"),
        GarbageItem("玻璃酒瓶", "🍾", GarbageType.RECYCLABLE, level = 2, imageKey = "glass_bottle"),
        GarbageItem("旧衣服", "👕", GarbageType.RECYCLABLE, level = 2, imageKey = "old_clothes"),
        GarbageItem("快递纸袋", "🛍", GarbageType.RECYCLABLE, level = 2, imageKey = "paper_bag"),
        GarbageItem("旧键盘", "⌨️", GarbageType.RECYCLABLE, level = 2, imageKey = "old_keyboard"),
        GarbageItem("旧杂志", "📖", GarbageType.RECYCLABLE, level = 2, imageKey = "old_magazine"),
        GarbageItem("旧鞋子", "👟", GarbageType.RECYCLABLE, level = 2, imageKey = "old_shoes"),
        GarbageItem("旧雨伞", "☂️", GarbageType.RECYCLABLE, level = 2, imageKey = "old_umbrella"),
        GarbageItem("金属锅铲", "🍳", GarbageType.RECYCLABLE, level = 2, imageKey = "metal_spatula"),
        GarbageItem("铝箔餐盒", "🥡", GarbageType.RECYCLABLE, level = 2, imageKey = "foil_tray"),
        GarbageItem("废旧手机", "📱", GarbageType.RECYCLABLE, level = 3, imageKey = "old_phone"),
        GarbageItem("塑料玩具", "🧸", GarbageType.RECYCLABLE, level = 3, imageKey = "plastic_toy"),
        GarbageItem("铝制饭盒", "🍱", GarbageType.RECYCLABLE, level = 3, imageKey = "aluminum_box"),
        GarbageItem("旧笔记本电脑", "💻", GarbageType.RECYCLABLE, level = 3, imageKey = "old_laptop"),
        GarbageItem("旧平板电脑", "📲", GarbageType.RECYCLABLE, level = 3, imageKey = "old_tablet"),
        GarbageItem("废旧电线", "🔌", GarbageType.RECYCLABLE, level = 3, imageKey = "old_cable"),
        GarbageItem("旧台灯", "💡", GarbageType.RECYCLABLE, level = 3, imageKey = "old_lamp"),
        GarbageItem("旧自行车", "🚲", GarbageType.RECYCLABLE, level = 3, imageKey = "old_bicycle"),
        GarbageItem("碎玻璃片", "🪟", GarbageType.RECYCLABLE, level = 3, imageKey = "broken_glass"),
        GarbageItem("旧行李箱", "🧳", GarbageType.RECYCLABLE, level = 3, imageKey = "old_suitcase"),
        // ==================== 厨余垃圾 ====================
        GarbageItem("苹果核", "🍎", GarbageType.KITCHEN, level = 1, imageKey = "apple_core"),
        GarbageItem("香蕉皮", "🍌", GarbageType.KITCHEN, level = 1, imageKey = "banana_peel"),
        GarbageItem("菜叶", "🥬", GarbageType.KITCHEN, level = 1, imageKey = "vegetable_leaf"),
        GarbageItem("葡萄皮", "🍇", GarbageType.KITCHEN, level = 1, imageKey = "grape_peel"),
        GarbageItem("梨核", "🍐", GarbageType.KITCHEN, level = 1, imageKey = "pear_core"),
        GarbageItem("玉米棒芯", "🌽", GarbageType.KITCHEN, level = 1, imageKey = "corn_cob"),
        GarbageItem("土豆皮", "🥔", GarbageType.KITCHEN, level = 1, imageKey = "potato_peel"),
        GarbageItem("烂番茄", "🍅", GarbageType.KITCHEN, level = 1, imageKey = "rotten_tomato"),
        GarbageItem("生菜叶", "🥗", GarbageType.KITCHEN, level = 1, imageKey = "lettuce"),
        GarbageItem("剩粥", "🥣", GarbageType.KITCHEN, level = 1, imageKey = "leftover_porridge"),
        GarbageItem("剩饭剩菜", "🍚", GarbageType.KITCHEN, level = 2, imageKey = "leftover_rice"),
        GarbageItem("鸡蛋壳", "🥚", GarbageType.KITCHEN, level = 2, imageKey = "egg_shell"),
        GarbageItem("西瓜皮", "🍉", GarbageType.KITCHEN, level = 2, imageKey = "watermelon_rind"),
        GarbageItem("橘子皮", "🍊", GarbageType.KITCHEN, level = 2, imageKey = "orange_peel"),
        GarbageItem("苹果皮", "🍏", GarbageType.KITCHEN, level = 2, imageKey = "apple_peel"),
        GarbageItem("虾壳", "🦐", GarbageType.KITCHEN, level = 2, imageKey = "shrimp_shell"),
        GarbageItem("蟹壳", "🦀", GarbageType.KITCHEN, level = 2, imageKey = "crab_shell"),
        GarbageItem("咖啡渣", "☕", GarbageType.KITCHEN, level = 2, imageKey = "coffee_grounds"),
        GarbageItem("坚果壳", "🌰", GarbageType.KITCHEN, level = 2, imageKey = "nut_shell"),
        GarbageItem("菠萝皮", "🍍", GarbageType.KITCHEN, level = 2, imageKey = "pineapple_peel"),
        GarbageItem("鱼骨头", "🐟", GarbageType.KITCHEN, level = 3, imageKey = "fish_bone"),
        GarbageItem("茶叶渣", "🍵", GarbageType.KITCHEN, level = 3, imageKey = "tea_leaf"),
        GarbageItem("过期面包", "🍞", GarbageType.KITCHEN, level = 3, imageKey = "stale_bread"),
        GarbageItem("榴莲壳", "🥥", GarbageType.KITCHEN, level = 3, imageKey = "durian_shell"),
        GarbageItem("鸡骨头", "🍗", GarbageType.KITCHEN, level = 3, imageKey = "chicken_bone"),
        GarbageItem("过期牛奶", "🥛", GarbageType.KITCHEN, level = 3, imageKey = "expired_milk"),
        GarbageItem("剩汤", "🍲", GarbageType.KITCHEN, level = 3, imageKey = "leftover_soup"),
        GarbageItem("发霉水果", "🍑", GarbageType.KITCHEN, level = 3, imageKey = "moldy_fruit"),
        GarbageItem("中药渣", "🌿", GarbageType.KITCHEN, level = 3, imageKey = "herbal_residue"),
        GarbageItem("剩面条", "🍜", GarbageType.KITCHEN, level = 3, imageKey = "leftover_noodles"),
        // ==================== 有害垃圾 ====================
        GarbageItem("废旧电池", "🔋", GarbageType.HAZARDOUS, level = 1, imageKey = "battery"),
        GarbageItem("过期药品", "💊", GarbageType.HAZARDOUS, level = 1, imageKey = "medicine"),
        GarbageItem("废纽扣电池", "🔋", GarbageType.HAZARDOUS, level = 1, imageKey = "button_battery"),
        GarbageItem("过期药膏", "🧴", GarbageType.HAZARDOUS, level = 1, imageKey = "expired_ointment"),
        GarbageItem("破损灯泡", "💡", GarbageType.HAZARDOUS, level = 1, imageKey = "broken_bulb"),
        GarbageItem("废墨盒", "🖨", GarbageType.HAZARDOUS, level = 1, imageKey = "printer_cartridge"),
        GarbageItem("过期消毒液", "🧴", GarbageType.HAZARDOUS, level = 1, imageKey = "expired_disinfectant"),
        GarbageItem("水银血压计", "🩺", GarbageType.HAZARDOUS, level = 1, imageKey = "mercury_monitor"),
        GarbageItem("废农药瓶", "🧪", GarbageType.HAZARDOUS, level = 1, imageKey = "pesticide_bottle"),
        GarbageItem("废电池盒", "📦", GarbageType.HAZARDOUS, level = 1, imageKey = "battery_case"),
        GarbageItem("荧光灯管", "💡", GarbageType.HAZARDOUS, level = 2, imageKey = "fluorescent_tube"),
        GarbageItem("水银温度计", "🌡", GarbageType.HAZARDOUS, level = 2, imageKey = "thermometer"),
        GarbageItem("油漆桶", "🪣", GarbageType.HAZARDOUS, level = 2, imageKey = "paint_bucket"),
        GarbageItem("杀虫剂", "🧴", GarbageType.HAZARDOUS, level = 2, imageKey = "pesticide"),
        GarbageItem("杀虫喷雾", "🧴", GarbageType.HAZARDOUS, level = 2, imageKey = "insect_spray"),
        GarbageItem("废机油", "🛢", GarbageType.HAZARDOUS, level = 2, imageKey = "waste_oil"),
        GarbageItem("废油漆刷", "🖌", GarbageType.HAZARDOUS, level = 2, imageKey = "paint_brush"),
        GarbageItem("废显影液", "🧪", GarbageType.HAZARDOUS, level = 2, imageKey = "developer_fluid"),
        GarbageItem("过期消毒剂", "🧴", GarbageType.HAZARDOUS, level = 2, imageKey = "expired_sanitizer"),
        GarbageItem("废药品包装", "📦", GarbageType.HAZARDOUS, level = 2, imageKey = "medicine_pack"),
        GarbageItem("指甲油", "💅", GarbageType.HAZARDOUS, level = 3, imageKey = "nail_polish"),
        GarbageItem("废针管", "💉", GarbageType.HAZARDOUS, level = 3, imageKey = "syringe"),
        GarbageItem("过期化妆品", "💄", GarbageType.HAZARDOUS, level = 3, imageKey = "cosmetics"),
        GarbageItem("废胶片", "🎞", GarbageType.HAZARDOUS, level = 3, imageKey = "photo_film"),
        GarbageItem("废汽车蓄电池", "🔋", GarbageType.HAZARDOUS, level = 3, imageKey = "old_car_battery"),
        GarbageItem("过期染发剂", "🧴", GarbageType.HAZARDOUS, level = 3, imageKey = "hair_dye"),
        GarbageItem("废杀虫剂罐", "🧴", GarbageType.HAZARDOUS, level = 3, imageKey = "pesticide_can"),
        GarbageItem("废化学试剂", "⚗️", GarbageType.HAZARDOUS, level = 3, imageKey = "chemical_reagent"),
        GarbageItem("废X光片", "🩻", GarbageType.HAZARDOUS, level = 3, imageKey = "xray_film"),
        GarbageItem("废荧光屏", "🖥", GarbageType.HAZARDOUS, level = 3, imageKey = "old_monitor"),
        // ==================== 其他垃圾 ====================
        GarbageItem("用过的纸巾", "🧻", GarbageType.OTHER, level = 1, imageKey = "tissue"),
        GarbageItem("陶瓷碎片", "🏺", GarbageType.OTHER, level = 1, imageKey = "ceramic"),
        GarbageItem("烟头", "🚬", GarbageType.OTHER, level = 1, imageKey = "cigarette_butt"),
        GarbageItem("一次性口罩", "😷", GarbageType.OTHER, level = 1, imageKey = "used_mask"),
        GarbageItem("用过的茶包", "🍵", GarbageType.OTHER, level = 1, imageKey = "used_tea_bag"),
        GarbageItem("果冻壳", "🍮", GarbageType.OTHER, level = 1, imageKey = "jelly_cup"),
        GarbageItem("破花盆碎片", "🪴", GarbageType.OTHER, level = 1, imageKey = "broken_pot"),
        GarbageItem("掉落的头发", "💇", GarbageType.OTHER, level = 1, imageKey = "hair"),
        GarbageItem("宠物毛发", "🐾", GarbageType.OTHER, level = 1, imageKey = "pet_hair"),
        GarbageItem("一次性尿不湿", "👶", GarbageType.OTHER, level = 1, imageKey = "diaper"),
        GarbageItem("一次性餐具", "🍽️", GarbageType.OTHER, level = 2, imageKey = "disposable_cutlery"),
        GarbageItem("大骨头", "🦴", GarbageType.OTHER, level = 2, imageKey = "big_bone"),
        GarbageItem("创可贴", "🩹", GarbageType.OTHER, level = 2, imageKey = "bandage"),
        GarbageItem("旧牙刷", "🪥", GarbageType.OTHER, level = 2, imageKey = "toothbrush"),
        GarbageItem("一次性纸杯", "🥤", GarbageType.OTHER, level = 2, imageKey = "paper_cup"),
        GarbageItem("塑料吸管", "🧋", GarbageType.OTHER, level = 2, imageKey = "straw"),
        GarbageItem("保鲜膜", "🧻", GarbageType.OTHER, level = 2, imageKey = "cling_film"),
        GarbageItem("湿巾", "🧻", GarbageType.OTHER, level = 2, imageKey = "wet_wipe"),
        GarbageItem("一次性手套", "🧤", GarbageType.OTHER, level = 2, imageKey = "disposable_gloves"),
        GarbageItem("破损陶瓷碗", "🥣", GarbageType.OTHER, level = 2, imageKey = "broken_bowl"),
        GarbageItem("海绵", "🧽", GarbageType.OTHER, level = 3, imageKey = "sponge"),
        GarbageItem("猫砂", "🐱", GarbageType.OTHER, level = 3, imageKey = "cat_litter"),
        GarbageItem("脏抹布", "🧽", GarbageType.OTHER, level = 3, imageKey = "dirty_cloth"),
        GarbageItem("宠物粪便", "💩", GarbageType.OTHER, level = 3, imageKey = "pet_feces"),
        GarbageItem("干燥剂", "🧂", GarbageType.OTHER, level = 3, imageKey = "desiccant"),
        GarbageItem("圆珠笔芯", "🖊", GarbageType.OTHER, level = 3, imageKey = "pen_refill"),
        GarbageItem("橡皮筋", "➰", GarbageType.OTHER, level = 3, imageKey = "rubber_band"),
        GarbageItem("破损球拍", "🏸", GarbageType.OTHER, level = 3, imageKey = "broken_racket"),
        GarbageItem("烟灰残渣", "🌫", GarbageType.OTHER, level = 3, imageKey = "ash_residue"),
        GarbageItem("碎瓷砖", "🧱", GarbageType.OTHER, level = 3, imageKey = "broken_tile"),
    )

    /**
     * 按模式抽一局题目，并维护"本轮已抽过"的全局记录。
     *
     * 规则：简单、中等、困难共用同一份 120 题题库。抽题时按 [GarbageMode.levelPriority]
     * 优先取本档对应的等级（简单先出一级词、中等先出二级词、困难先出三级词），
     * 该等级不够时按顺序往后补，保证每局抽满 8 / 12 / 16 题；
     * 同一轮内抽过的题不论在哪一档抽到，其余两档都不会再出，
     * 剩余题数不够一局时自动开启新一轮。
     *
     * @param usedNames 本轮已经抽过的题目名
     * @param pool      抽题用的题库，默认本地 120 条，可传入后端下发的全量题库
     */
    fun buildRound(
        mode: GarbageMode,
        usedNames: Set<String> = emptySet(),
        pool: List<GarbageItem> = ALL_GARBAGE
    ): RoundResult {
        val base = pool.ifEmpty { ALL_GARBAGE }
        var remaining = base.filter { it.name !in usedNames }
        val reset = remaining.size < mode.totalCount
        if (reset) remaining = base

        val fallbackRank = mode.levelPriority.size
        val picked = remaining
            .shuffled()
            .sortedBy { item ->
                mode.levelPriority.indexOf(item.level).let { if (it >= 0) it else fallbackRank }
            }
            .take(mode.totalCount)
            .shuffled()

        val newUsed = if (reset) {
            picked.map { it.name }.toSet()
        } else {
            usedNames + picked.map { it.name }
        }
        return RoundResult(picked, newUsed, reset)
    }

    /** 全部题库，供网络层做全量池缓存与兜底 */
    val allItems: List<GarbageItem> get() = ALL_GARBAGE

    /** 题库总条数，便于后续做"题库扩充"提示或调试 */
    val totalQuestionCount: Int get() = ALL_GARBAGE.size
}

/** 一局抽题结果：本局题目、更新后的本轮已抽集合、是否已开启新一轮 */
data class RoundResult(
    val items: List<GarbageItem>,
    val usedNames: Set<String>,
    val reset: Boolean
)

/** 四类的数值列表，抽题时按类分组用 */
private fun GarbageType.all(): List<Int> = listOf(
    RECYCLABLE,
    KITCHEN,
    HAZARDOUS,
    OTHER
)
