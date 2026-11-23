package com.example.tomatofocus.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.tomatofocus.App
import com.example.tomatofocus.MainActivity
import com.example.tomatofocus.R
import com.example.tomatofocus.data.PomodoroEngine
import com.example.tomatofocus.data.SessionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** 前台服务：保持番茄倒计时在后台持续运行，并展示常驻通知 */
class TimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val finishListener: (SessionType, SessionType) -> Unit = { finished, _ ->
        notifyFinished(finished)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        PomodoroEngine.addListener(finishListener)
        scope.launch {
            PomodoroEngine.state.collect { s ->
                if (s.running) {
                    getNM().notify(TIMER_NOTIF_ID, buildNotification(s))
                } else {
                    stopSelf()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notif = buildNotification(PomodoroEngine.state.value)
        if (android.os.Build.VERSION.SDK_INT >= 34) {
            startForeground(TIMER_NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(TIMER_NOTIF_ID, notif)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        PomodoroEngine.removeListener(finishListener)
        scope.cancel()
        super.onDestroy()
    }

    private fun getNM() = getSystemService(android.app.NotificationManager::class.java)

    private fun contentIntent(): PendingIntent = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun buildNotification(s: PomodoroEngine.State): Notification =
        NotificationCompat.Builder(this, App.CH_TIMER)
            .setSmallIcon(R.drawable.ic_notif_tomato)
            .setContentTitle("${s.type.label}中 · 剩余 ${fmt(s.remainingSec)}")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(contentIntent())
            .build()

    private fun notifyFinished(type: SessionType) {
        val msg = when (type) {
            SessionType.FOCUS -> "专注完成！起来休息一下吧 🍵"
            SessionType.SHORT_BREAK, SessionType.LONG_BREAK -> "休息结束，开始新的番茄 🍅"
        }
        getNM().notify(
            FINISH_NOTIF_ID,
            NotificationCompat.Builder(this, App.CH_TIMER)
                .setSmallIcon(R.drawable.ic_notif_tomato)
                .setContentTitle("番茄专注")
                .setContentText(msg)
                .setAutoCancel(true)
                .setTimeoutAfter(15000)
                .setContentIntent(contentIntent())
                .build()
        )
    }

    companion object {
        private const val TIMER_NOTIF_ID = 100
        private const val FINISH_NOTIF_ID = 101

        fun fmt(sec: Int): String = "%02d:%02d".format(sec / 60, sec % 60)

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, TimerService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, TimerService::class.java))
        }
    }
}
