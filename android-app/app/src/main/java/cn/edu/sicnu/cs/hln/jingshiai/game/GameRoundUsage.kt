package cn.edu.sicnu.cs.hln.jingshiai.game

import android.content.Context

/**
 * 本轮已抽过题目的本地记录。
 *
 * 简单、中等、困难共用同一份记录：某一档抽到的题，另外两档都不会再出现，
 * 直到 120 题全部抽完才自动开启新一轮。用 SharedPreferences 持久化，重启应用不丢。
 */
object GameRoundUsage {

    private const val PREF_NAME = "game_round_usage"
    private const val KEY_USED = "used_names"
    private const val SEPARATOR = "\n"

    /** 读取本轮已抽过的题目名 */
    fun usedNames(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USED, "")
            ?: ""
        return raw.split(SEPARATOR).filter { it.isNotBlank() }.toSet()
    }

    /** 写回本轮已抽过的题目名 */
    fun save(context: Context, names: Set<String>) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USED, names.joinToString(SEPARATOR))
            .apply()
    }

    /** 清空记录，下次从完整题库重新开始 */
    fun clear(context: Context) = save(context, emptySet())
}
