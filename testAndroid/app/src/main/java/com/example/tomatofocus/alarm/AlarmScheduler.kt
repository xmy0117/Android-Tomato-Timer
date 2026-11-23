package com.example.tomatofocus.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.tomatofocus.data.AlarmItem
import com.example.tomatofocus.data.Store

/** 用 AlarmManager 调度每日学习闹钟 */
object AlarmScheduler {

    private fun operation(context: Context, id: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context, id.toInt(),
            Intent(context, AlarmReceiver::class.java).putExtra(AlarmReceiver.EXTRA_ID, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** 下一次触发时间：今天该时刻若已过则顺延到明天 */
    fun nextTriggerAt(hour: Int, minute: Int, now: Long = System.currentTimeMillis()): Long {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = now
        cal.set(java.util.Calendar.HOUR_OF_DAY, hour)
        cal.set(java.util.Calendar.MINUTE, minute)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= now) cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    fun schedule(context: Context, item: AlarmItem) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val op = operation(context, item.id)
        am.cancel(op)
        if (!item.enabled) return
        val trigger = nextTriggerAt(item.hour, item.minute)
        val canExact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, op)
        } else {
            am.setWindow(AlarmManager.RTC_WAKEUP, trigger, 60_000L, op)
        }
    }

    fun cancel(context: Context, id: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(operation(context, id))
    }

    fun rescheduleAll(context: Context) {
        Store.alarms.filter { it.enabled }.forEach { schedule(context, it) }
    }
}
