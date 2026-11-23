package com.example.tomatofocus.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** 开机后恢复所有已启用的学习闹钟 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            AlarmScheduler.rescheduleAll(context)
        }
    }
}
