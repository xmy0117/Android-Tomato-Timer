package com.example.tomatofocus.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.tomatofocus.App
import com.example.tomatofocus.MainActivity
import com.example.tomatofocus.R
import com.example.tomatofocus.data.Store

/** 学习闹钟到点广播：发通知 + 安排次日闹钟 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, -1L)
        val item = Store.findAlarm(id) ?: return

        val open = PendingIntent.getActivity(
            context, 1, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = item.label.ifBlank { "学习闹钟" }
        val notif = NotificationCompat.Builder(context, App.CH_ALARM)
            .setSmallIcon(R.drawable.ic_notif_tomato)
            .setContentTitle("⏰ $title")
            .setContentText("该开始专注啦，来一个番茄吧！")
            .setAutoCancel(true)
            .setContentIntent(open)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
        context.getSystemService(NotificationManager::class.java)?.notify(id.toInt(), notif)

        // 每日重复：安排明天的闹钟
        if (item.enabled) AlarmScheduler.schedule(context, item)
    }

    companion object {
        const val EXTRA_ID = "alarm_id"
    }
}
