"""垃圾分类题库（游戏模块，负责人：易鑫岚）。

共 120 道题，四类各 30 道，每类难度 1/2/3 各 10 道。
字段含义与 Android 端 `game/GarbageItem.kt` 保持一致：
- category: 0 可回收物 / 1 厨余垃圾 / 2 有害垃圾 / 3 其他垃圾
- level:    1 基础 / 2 中等 / 3 困难，用于按难度抽题
- image_key: 对应 drawable 里的 trash_<image_key>.png，Android 端自己映射成资源 id

以后扩充题库只改这一个文件，再执行 `python -m app.db.init_db` 同步进 MySQL。
"""

import random

CATEGORY_NAMES = {0: "可回收物", 1: "厨余垃圾", 2: "有害垃圾", 3: "其他垃圾"}

# 三档难度的抽题规则，与 Android GarbageMode 的 perType / maxLevel 对齐
MODE_RULES = {
    "EASY": {"per_type": 2, "max_level": 1, "total_count": 8},
    "NORMAL": {"per_type": 3, "max_level": 2, "total_count": 12},
    "HARD": {"per_type": 4, "max_level": 3, "total_count": 16},
}

GARBAGE_ITEMS = [
    # ==================== 可回收物（0），30 道 ====================
    # level 1
    {"id": 1, "name": "塑料矿泉水瓶", "emoji": "🧴", "category": 0, "level": 1, "image_key": "plastic_bottle"},
    {"id": 2, "name": "易拉罐", "emoji": "🥫", "category": 0, "level": 1, "image_key": "can"},
    {"id": 3, "name": "旧纸箱", "emoji": "📦", "category": 0, "level": 1, "image_key": "carton"},
    {"id": 41, "name": "玻璃饮料瓶", "emoji": "🍶", "category": 0, "level": 1, "image_key": "glass_jar"},
    {"id": 42, "name": "饮料纸盒", "emoji": "🧃", "category": 0, "level": 1, "image_key": "juice_carton"},
    {"id": 43, "name": "旧课本", "emoji": "📚", "category": 0, "level": 1, "image_key": "old_textbook"},
    {"id": 44, "name": "铁质罐头盒", "emoji": "🥫", "category": 0, "level": 1, "image_key": "metal_can"},
    {"id": 45, "name": "塑料瓶盖", "emoji": "🔘", "category": 0, "level": 1, "image_key": "bottle_cap"},
    {"id": 46, "name": "广告传单", "emoji": "📄", "category": 0, "level": 1, "image_key": "flyer"},
    {"id": 47, "name": "塑料购物袋", "emoji": "🛍️", "category": 0, "level": 1, "image_key": "shopping_bag"},
    # level 2
    {"id": 4, "name": "旧报纸", "emoji": "📰", "category": 0, "level": 2, "image_key": "newspaper"},
    {"id": 5, "name": "玻璃酒瓶", "emoji": "🍾", "category": 0, "level": 2, "image_key": "glass_bottle"},
    {"id": 6, "name": "旧衣服", "emoji": "👕", "category": 0, "level": 2, "image_key": "old_clothes"},
    {"id": 7, "name": "快递纸袋", "emoji": "🛍", "category": 0, "level": 2, "image_key": "paper_bag"},
    {"id": 48, "name": "旧键盘", "emoji": "⌨️", "category": 0, "level": 2, "image_key": "old_keyboard"},
    {"id": 49, "name": "旧杂志", "emoji": "📖", "category": 0, "level": 2, "image_key": "old_magazine"},
    {"id": 50, "name": "旧鞋子", "emoji": "👟", "category": 0, "level": 2, "image_key": "old_shoes"},
    {"id": 51, "name": "旧雨伞", "emoji": "☂️", "category": 0, "level": 2, "image_key": "old_umbrella"},
    {"id": 52, "name": "金属锅铲", "emoji": "🍳", "category": 0, "level": 2, "image_key": "metal_spatula"},
    {"id": 53, "name": "铝箔餐盒", "emoji": "🥡", "category": 0, "level": 2, "image_key": "foil_tray"},
    # level 3
    {"id": 8, "name": "废旧手机", "emoji": "📱", "category": 0, "level": 3, "image_key": "old_phone"},
    {"id": 9, "name": "塑料玩具", "emoji": "🧸", "category": 0, "level": 3, "image_key": "plastic_toy"},
    {"id": 10, "name": "铝制饭盒", "emoji": "🍱", "category": 0, "level": 3, "image_key": "aluminum_box"},
    {"id": 54, "name": "旧笔记本电脑", "emoji": "💻", "category": 0, "level": 3, "image_key": "old_laptop"},
    {"id": 55, "name": "旧平板电脑", "emoji": "📲", "category": 0, "level": 3, "image_key": "old_tablet"},
    {"id": 56, "name": "废旧电线", "emoji": "🔌", "category": 0, "level": 3, "image_key": "old_cable"},
    {"id": 57, "name": "旧台灯", "emoji": "💡", "category": 0, "level": 3, "image_key": "old_lamp"},
    {"id": 58, "name": "旧自行车", "emoji": "🚲", "category": 0, "level": 3, "image_key": "old_bicycle"},
    {"id": 59, "name": "碎玻璃片", "emoji": "🪟", "category": 0, "level": 3, "image_key": "broken_glass"},
    {"id": 60, "name": "旧行李箱", "emoji": "🧳", "category": 0, "level": 3, "image_key": "old_suitcase"},

    # ==================== 厨余垃圾（1），30 道 ====================
    # level 1
    {"id": 11, "name": "苹果核", "emoji": "🍎", "category": 1, "level": 1, "image_key": "apple_core"},
    {"id": 12, "name": "香蕉皮", "emoji": "🍌", "category": 1, "level": 1, "image_key": "banana_peel"},
    {"id": 13, "name": "菜叶", "emoji": "🥬", "category": 1, "level": 1, "image_key": "vegetable_leaf"},
    {"id": 61, "name": "葡萄皮", "emoji": "🍇", "category": 1, "level": 1, "image_key": "grape_peel"},
    {"id": 62, "name": "梨核", "emoji": "🍐", "category": 1, "level": 1, "image_key": "pear_core"},
    {"id": 63, "name": "玉米棒芯", "emoji": "🌽", "category": 1, "level": 1, "image_key": "corn_cob"},
    {"id": 64, "name": "土豆皮", "emoji": "🥔", "category": 1, "level": 1, "image_key": "potato_peel"},
    {"id": 65, "name": "烂番茄", "emoji": "🍅", "category": 1, "level": 1, "image_key": "rotten_tomato"},
    {"id": 66, "name": "生菜叶", "emoji": "🥗", "category": 1, "level": 1, "image_key": "lettuce"},
    {"id": 67, "name": "剩粥", "emoji": "🥣", "category": 1, "level": 1, "image_key": "leftover_porridge"},
    # level 2
    {"id": 14, "name": "剩饭剩菜", "emoji": "🍚", "category": 1, "level": 2, "image_key": "leftover_rice"},
    {"id": 15, "name": "鸡蛋壳", "emoji": "🥚", "category": 1, "level": 2, "image_key": "egg_shell"},
    {"id": 16, "name": "西瓜皮", "emoji": "🍉", "category": 1, "level": 2, "image_key": "watermelon_rind"},
    {"id": 17, "name": "橘子皮", "emoji": "🍊", "category": 1, "level": 2, "image_key": "orange_peel"},
    {"id": 68, "name": "苹果皮", "emoji": "🍏", "category": 1, "level": 2, "image_key": "apple_peel"},
    {"id": 69, "name": "虾壳", "emoji": "🦐", "category": 1, "level": 2, "image_key": "shrimp_shell"},
    {"id": 70, "name": "蟹壳", "emoji": "🦀", "category": 1, "level": 2, "image_key": "crab_shell"},
    {"id": 71, "name": "咖啡渣", "emoji": "☕", "category": 1, "level": 2, "image_key": "coffee_grounds"},
    {"id": 72, "name": "坚果壳", "emoji": "🌰", "category": 1, "level": 2, "image_key": "nut_shell"},
    {"id": 73, "name": "菠萝皮", "emoji": "🍍", "category": 1, "level": 2, "image_key": "pineapple_peel"},
    # level 3
    {"id": 18, "name": "鱼骨头", "emoji": "🐟", "category": 1, "level": 3, "image_key": "fish_bone"},
    {"id": 19, "name": "茶叶渣", "emoji": "🍵", "category": 1, "level": 3, "image_key": "tea_leaf"},
    {"id": 20, "name": "过期面包", "emoji": "🍞", "category": 1, "level": 3, "image_key": "stale_bread"},
    {"id": 74, "name": "榴莲壳", "emoji": "🥥", "category": 1, "level": 3, "image_key": "durian_shell"},
    {"id": 75, "name": "鸡骨头", "emoji": "🍗", "category": 1, "level": 3, "image_key": "chicken_bone"},
    {"id": 76, "name": "过期牛奶", "emoji": "🥛", "category": 1, "level": 3, "image_key": "expired_milk"},
    {"id": 77, "name": "剩汤", "emoji": "🍲", "category": 1, "level": 3, "image_key": "leftover_soup"},
    {"id": 78, "name": "发霉水果", "emoji": "🍑", "category": 1, "level": 3, "image_key": "moldy_fruit"},
    {"id": 79, "name": "中药渣", "emoji": "🌿", "category": 1, "level": 3, "image_key": "herbal_residue"},
    {"id": 80, "name": "剩面条", "emoji": "🍜", "category": 1, "level": 3, "image_key": "leftover_noodles"},

    # ==================== 有害垃圾（2），30 道 ====================
    # level 1
    {"id": 21, "name": "废旧电池", "emoji": "🔋", "category": 2, "level": 1, "image_key": "battery"},
    {"id": 22, "name": "过期药品", "emoji": "💊", "category": 2, "level": 1, "image_key": "medicine"},
    {"id": 81, "name": "废纽扣电池", "emoji": "🔋", "category": 2, "level": 1, "image_key": "button_battery"},
    {"id": 82, "name": "过期药膏", "emoji": "🧴", "category": 2, "level": 1, "image_key": "expired_ointment"},
    {"id": 83, "name": "破损灯泡", "emoji": "💡", "category": 2, "level": 1, "image_key": "broken_bulb"},
    {"id": 84, "name": "废墨盒", "emoji": "🖨", "category": 2, "level": 1, "image_key": "printer_cartridge"},
    {"id": 85, "name": "过期消毒液", "emoji": "🧴", "category": 2, "level": 1, "image_key": "expired_disinfectant"},
    {"id": 86, "name": "水银血压计", "emoji": "🩺", "category": 2, "level": 1, "image_key": "mercury_monitor"},
    {"id": 87, "name": "废农药瓶", "emoji": "🧪", "category": 2, "level": 1, "image_key": "pesticide_bottle"},
    {"id": 88, "name": "废电池盒", "emoji": "📦", "category": 2, "level": 1, "image_key": "battery_case"},
    # level 2
    {"id": 23, "name": "荧光灯管", "emoji": "💡", "category": 2, "level": 2, "image_key": "fluorescent_tube"},
    {"id": 24, "name": "水银温度计", "emoji": "🌡", "category": 2, "level": 2, "image_key": "thermometer"},
    {"id": 25, "name": "油漆桶", "emoji": "🪣", "category": 2, "level": 2, "image_key": "paint_bucket"},
    {"id": 26, "name": "杀虫剂", "emoji": "🧴", "category": 2, "level": 2, "image_key": "pesticide"},
    {"id": 89, "name": "杀虫喷雾", "emoji": "🧴", "category": 2, "level": 2, "image_key": "insect_spray"},
    {"id": 90, "name": "废机油", "emoji": "🛢", "category": 2, "level": 2, "image_key": "waste_oil"},
    {"id": 91, "name": "废油漆刷", "emoji": "🖌", "category": 2, "level": 2, "image_key": "paint_brush"},
    {"id": 92, "name": "废显影液", "emoji": "🧪", "category": 2, "level": 2, "image_key": "developer_fluid"},
    {"id": 93, "name": "过期消毒剂", "emoji": "🧴", "category": 2, "level": 2, "image_key": "expired_sanitizer"},
    {"id": 94, "name": "废药品包装", "emoji": "📦", "category": 2, "level": 2, "image_key": "medicine_pack"},
    # level 3
    {"id": 27, "name": "指甲油", "emoji": "💅", "category": 2, "level": 3, "image_key": "nail_polish"},
    {"id": 28, "name": "废针管", "emoji": "💉", "category": 2, "level": 3, "image_key": "syringe"},
    {"id": 29, "name": "过期化妆品", "emoji": "💄", "category": 2, "level": 3, "image_key": "cosmetics"},
    {"id": 30, "name": "废胶片", "emoji": "🎞", "category": 2, "level": 3, "image_key": "photo_film"},
    {"id": 95, "name": "废汽车蓄电池", "emoji": "🔋", "category": 2, "level": 3, "image_key": "old_car_battery"},
    {"id": 96, "name": "过期染发剂", "emoji": "🧴", "category": 2, "level": 3, "image_key": "hair_dye"},
    {"id": 97, "name": "废杀虫剂罐", "emoji": "🧴", "category": 2, "level": 3, "image_key": "pesticide_can"},
    {"id": 98, "name": "废化学试剂", "emoji": "⚗️", "category": 2, "level": 3, "image_key": "chemical_reagent"},
    {"id": 99, "name": "废X光片", "emoji": "🩻", "category": 2, "level": 3, "image_key": "xray_film"},
    {"id": 100, "name": "废荧光屏", "emoji": "🖥", "category": 2, "level": 3, "image_key": "old_monitor"},

    # ==================== 其他垃圾（3），30 道 ====================
    # level 1
    {"id": 31, "name": "用过的纸巾", "emoji": "🧻", "category": 3, "level": 1, "image_key": "tissue"},
    {"id": 32, "name": "陶瓷碎片", "emoji": "🏺", "category": 3, "level": 1, "image_key": "ceramic"},
    {"id": 33, "name": "烟头", "emoji": "🚬", "category": 3, "level": 1, "image_key": "cigarette_butt"},
    {"id": 101, "name": "一次性口罩", "emoji": "😷", "category": 3, "level": 1, "image_key": "used_mask"},
    {"id": 102, "name": "用过的茶包", "emoji": "🍵", "category": 3, "level": 1, "image_key": "used_tea_bag"},
    {"id": 103, "name": "果冻壳", "emoji": "🍮", "category": 3, "level": 1, "image_key": "jelly_cup"},
    {"id": 104, "name": "破花盆碎片", "emoji": "🪴", "category": 3, "level": 1, "image_key": "broken_pot"},
    {"id": 105, "name": "掉落的头发", "emoji": "💇", "category": 3, "level": 1, "image_key": "hair"},
    {"id": 106, "name": "宠物毛发", "emoji": "🐾", "category": 3, "level": 1, "image_key": "pet_hair"},
    {"id": 107, "name": "一次性尿不湿", "emoji": "👶", "category": 3, "level": 1, "image_key": "diaper"},
    # level 2
    {"id": 34, "name": "一次性餐具", "emoji": "🍽️", "category": 3, "level": 2, "image_key": "disposable_cutlery"},
    {"id": 35, "name": "大骨头", "emoji": "🦴", "category": 3, "level": 2, "image_key": "big_bone"},
    {"id": 36, "name": "创可贴", "emoji": "🩹", "category": 3, "level": 2, "image_key": "bandage"},
    {"id": 37, "name": "旧牙刷", "emoji": "🪥", "category": 3, "level": 2, "image_key": "toothbrush"},
    {"id": 108, "name": "一次性纸杯", "emoji": "🥤", "category": 3, "level": 2, "image_key": "paper_cup"},
    {"id": 109, "name": "塑料吸管", "emoji": "🧋", "category": 3, "level": 2, "image_key": "straw"},
    {"id": 110, "name": "保鲜膜", "emoji": "🧻", "category": 3, "level": 2, "image_key": "cling_film"},
    {"id": 111, "name": "湿巾", "emoji": "🧻", "category": 3, "level": 2, "image_key": "wet_wipe"},
    {"id": 112, "name": "一次性手套", "emoji": "🧤", "category": 3, "level": 2, "image_key": "disposable_gloves"},
    {"id": 113, "name": "破损陶瓷碗", "emoji": "🥣", "category": 3, "level": 2, "image_key": "broken_bowl"},
    # level 3
    {"id": 38, "name": "海绵", "emoji": "🧽", "category": 3, "level": 3, "image_key": "sponge"},
    {"id": 39, "name": "猫砂", "emoji": "🐱", "category": 3, "level": 3, "image_key": "cat_litter"},
    {"id": 40, "name": "脏抹布", "emoji": "🧽", "category": 3, "level": 3, "image_key": "dirty_cloth"},
    {"id": 114, "name": "宠物粪便", "emoji": "💩", "category": 3, "level": 3, "image_key": "pet_feces"},
    {"id": 115, "name": "干燥剂", "emoji": "🧂", "category": 3, "level": 3, "image_key": "desiccant"},
    {"id": 116, "name": "圆珠笔芯", "emoji": "🖊", "category": 3, "level": 3, "image_key": "pen_refill"},
    {"id": 117, "name": "橡皮筋", "emoji": "➰", "category": 3, "level": 3, "image_key": "rubber_band"},
    {"id": 118, "name": "破损球拍", "emoji": "🏸", "category": 3, "level": 3, "image_key": "broken_racket"},
    {"id": 119, "name": "烟灰残渣", "emoji": "🌫", "category": 3, "level": 3, "image_key": "ash_residue"},
    {"id": 120, "name": "碎瓷砖", "emoji": "🧱", "category": 3, "level": 3, "image_key": "broken_tile"},
]


def list_items(category: int | None = None, level: int | None = None) -> list[dict]:
    """按分类、难度筛选题库；参数为 None 时不筛选。"""
    items = GARBAGE_ITEMS
    if category is not None:
        items = [item for item in items if item["category"] == category]
    if level is not None:
        items = [item for item in items if item["level"] == level]
    return list(items)


def build_round(mode: str) -> list[dict]:
    """按难度模式随机抽一局题：四类各抽 per_type 条，再整体打乱。"""
    rule = MODE_RULES[mode]
    selected: list[dict] = []

    for category in CATEGORY_NAMES:
        same_type = [item for item in GARBAGE_ITEMS if item["category"] == category]
        candidates = [item for item in same_type if item["level"] <= rule["max_level"]]
        # 该难度下题目不够时回退到这一类全量，避免抽不满
        if len(candidates) < rule["per_type"]:
            candidates = same_type
        selected.extend(random.sample(candidates, rule["per_type"]))

    random.shuffle(selected)
    return selected
