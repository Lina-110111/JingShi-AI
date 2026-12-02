package cn.edu.sicnu.cs.hln.jingshiai.data.local

// 一条垃圾分类知识：标题 + 所属类别 + 分类说明 + 正确投放建议
data class KnowledgeItem(
    val id: Int,
    val category: String,
    val title: String,
    val content: String,
    val advice: String
)

// 本地预置的分类知识，四类各 6 条，不依赖后端
object KnowledgeData {

    // 首页轮播使用的四条知识
    val featuredIds: List<Int> = listOf(1, 7, 13, 19)

    val items: List<KnowledgeItem> = listOf(
        // ===== 厨余垃圾 =====
        KnowledgeItem(
            id = 1,
            category = "厨余垃圾",
            title = "果皮、菜叶为什么属于厨余垃圾？",
            content = "果皮、菜叶等容易腐烂的生物质废弃物，属于厨余垃圾。投放前应沥干水分。",
            advice = "沥干水分后投入厨余垃圾收集容器，装垃圾的塑料袋不要一起投入。"
        ),
        KnowledgeItem(
            id = 2,
            category = "厨余垃圾",
            title = "剩菜剩饭怎么投放？",
            content = "剩菜剩饭属于易腐烂的厨余垃圾，混入其他垃圾会增加处理负担。",
            advice = "先沥干汤汁，去除包装盒、牙签等杂物后再投入厨余垃圾收集容器。"
        ),
        KnowledgeItem(
            id = 3,
            category = "厨余垃圾",
            title = "蛋壳属于厨余垃圾吗？",
            content = "蛋壳主要成分是碳酸钙，但通常随厨余一起处理，属于厨余垃圾。",
            advice = "直接投入厨余垃圾收集容器，无需单独处理。"
        ),
        KnowledgeItem(
            id = 4,
            category = "厨余垃圾",
            title = "茶叶渣、咖啡渣如何投放？",
            content = "茶叶渣和咖啡渣属于易腐烂的生物质废弃物，归为厨余垃圾。",
            advice = "沥干水分后投入厨余垃圾收集容器，茶包外袋若为塑料材质应取出。"
        ),
        KnowledgeItem(
            id = 5,
            category = "厨余垃圾",
            title = "鱼骨、小骨头属于哪一类？",
            content = "鱼骨、鸡骨等细小骨头容易腐烂，属于厨余垃圾；大块猪牛骨质地坚硬，通常归为其他垃圾。",
            advice = "小鱼骨直接投放厨余垃圾；大骨头按当地要求投入其他垃圾。"
        ),
        KnowledgeItem(
            id = 6,
            category = "厨余垃圾",
            title = "过期的水果蔬菜怎么处理？",
            content = "腐烂的水果蔬菜属于厨余垃圾，但外包装不能一起投放。",
            advice = "去除塑料袋、网套、标签等包装后，投入厨余垃圾收集容器。"
        ),

        // ===== 可回收物 =====
        KnowledgeItem(
            id = 7,
            category = "可回收物",
            title = "塑料瓶回收前为什么建议清空内容物？",
            content = "塑料瓶属于可回收物，回收前建议倒空残留液体，适当清洁并压扁，方便回收利用。",
            advice = "倒空液体、简单冲洗后压扁，投入可回收物收集容器；瓶盖可一起投放。"
        ),
        KnowledgeItem(
            id = 8,
            category = "可回收物",
            title = "快递纸箱需要撕掉胶带吗？",
            content = "纸箱属于可回收物，但胶带、快递单会影响纸浆回收质量。",
            advice = "撕掉胶带和面单，压扁后投入可回收物收集容器。"
        ),
        KnowledgeItem(
            id = 9,
            category = "可回收物",
            title = "易拉罐和金属罐如何回收？",
            content = "铝罐、铁罐属于可回收物，回收价值较高。",
            advice = "倒空内容物、简单冲洗后压扁，投入可回收物收集容器。"
        ),
        KnowledgeItem(
            id = 10,
            category = "可回收物",
            title = "玻璃瓶可以回收吗？",
            content = "完整的玻璃瓶属于可回收物，但破碎玻璃容易伤人，需单独处理。",
            advice = "完整玻璃瓶投入可回收物容器；破碎玻璃请包裹后按当地要求投放。"
        ),
        KnowledgeItem(
            id = 11,
            category = "可回收物",
            title = "旧报纸、旧书本属于可回收物",
            content = "干净的纸张和纸制品属于可回收物，可重新造纸。",
            advice = "保持干燥、捆扎整齐后投入可回收物收集容器；被油污污染的纸张归为其他垃圾。"
        ),
        KnowledgeItem(
            id = 12,
            category = "可回收物",
            title = "旧衣物应该投到哪里？",
            content = "旧衣物属于可回收物，可通过回收箱或专门渠道再利用。",
            advice = "清洗干净后投入旧衣物回收箱或可回收物收集容器。"
        ),

        // ===== 有害垃圾 =====
        KnowledgeItem(
            id = 13,
            category = "有害垃圾",
            title = "废旧电池为什么不能随意丢弃？",
            content = "废旧电池可能含有有害物质，应按照当地垃圾分类要求投放至有害垃圾收集容器。",
            advice = "保持电池完整，投入有害垃圾收集容器；不要投入厨余或其他垃圾。"
        ),
        KnowledgeItem(
            id = 14,
            category = "有害垃圾",
            title = "过期药品如何处理？",
            content = "过期药品属于有害垃圾，随意丢弃可能污染环境。",
            advice = "连同包装一起投入有害垃圾收集容器，不要拆散混入生活垃圾。"
        ),
        KnowledgeItem(
            id = 15,
            category = "有害垃圾",
            title = "废灯管为什么不能直接扔？",
            content = "荧光灯管含有微量有害物质，破碎后可能造成污染。",
            advice = "轻拿轻放，避免破碎，投入有害垃圾收集容器或交由回收点处理。"
        ),
        KnowledgeItem(
            id = 16,
            category = "有害垃圾",
            title = "废油漆桶属于有害垃圾",
            content = "残留油漆的桶含有有害化学物质，不能作为可回收物处理。",
            advice = "密封后投入有害垃圾收集容器，不要清洗后当普通塑料桶回收。"
        ),
        KnowledgeItem(
            id = 17,
            category = "有害垃圾",
            title = "杀虫剂、消毒剂空罐怎么投放？",
            content = "这类容器可能残留有害化学物质，属于有害垃圾。",
            advice = "用完并确认无残留后，投入有害垃圾收集容器，不要投入可回收物。"
        ),
        KnowledgeItem(
            id = 18,
            category = "有害垃圾",
            title = "水银温度计破损后怎么办？",
            content = "水银属于有害物质，破损温度计需要谨慎处理。",
            advice = "不要用手直接接触，密封收集后投入有害垃圾收集容器或联系专业回收点。"
        ),

        // ===== 其他垃圾 =====
        KnowledgeItem(
            id = 19,
            category = "其他垃圾",
            title = "使用过的卫生纸为什么属于其他垃圾？",
            content = "使用过的卫生纸纤维较短且容易被污染，通常不具备回收利用条件，应投放至其他垃圾收集容器。",
            advice = "直接投入其他垃圾收集容器，不要投入可回收物或冲入马桶。"
        ),
        KnowledgeItem(
            id = 20,
            category = "其他垃圾",
            title = "陶瓷碎片属于哪一类？",
            content = "陶瓷制品难以回收，破碎后还容易伤人，属于其他垃圾。",
            advice = "用纸或硬盒包裹并标注后投入其他垃圾收集容器。"
        ),
        KnowledgeItem(
            id = 21,
            category = "其他垃圾",
            title = "一次性餐具怎么投放？",
            content = "被油污污染的一次性餐具不具备回收价值，属于其他垃圾。",
            advice = "沥干残渣后投入其他垃圾收集容器，不要混入可回收物。"
        ),
        KnowledgeItem(
            id = 22,
            category = "其他垃圾",
            title = "烟头属于其他垃圾",
            content = "烟头难以回收，且可能带有污染残留，属于其他垃圾。",
            advice = "确认完全熄灭后投入其他垃圾收集容器，避免引发火灾。"
        ),
        KnowledgeItem(
            id = 23,
            category = "其他垃圾",
            title = "大骨头为什么不算厨余垃圾？",
            content = "猪牛大骨质地坚硬，难以在厨余处理环节降解，通常归为其他垃圾。",
            advice = "投入其他垃圾收集容器，小骨头可按当地规则投入厨余垃圾。"
        ),
        KnowledgeItem(
            id = 24,
            category = "其他垃圾",
            title = "猫砂、宠物粪便怎么处理？",
            content = "猫砂和宠物粪便不适合进入厨余处理系统，通常归为其他垃圾。",
            advice = "装袋密封后投入其他垃圾收集容器。"
        )
    )

    // 四种垃圾类别，顺序固定
    val categories: List<String> = listOf("厨余垃圾", "可回收物", "有害垃圾", "其他垃圾")

    // 首页轮播的四条知识
    val featuredItems: List<KnowledgeItem> = featuredIds.mapNotNull { id -> items.firstOrNull { it.id == id } }

    fun byId(id: Int): KnowledgeItem? = items.firstOrNull { it.id == id }

    fun byCategory(category: String): List<KnowledgeItem> = items.filter { it.category == category }
}
