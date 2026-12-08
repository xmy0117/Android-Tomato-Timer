package com.example.tomatofocus.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 番茄钟核心引擎（单例）。
 * UI 通过 [state] 观察倒计时；前台服务保证后台运行；
 * 每完成一个会话通过 listener 通知（响铃 / 通知）。
 */
object PomodoroEngine {

    data class State(
        val type: SessionType = SessionType.FOCUS,
        val totalSec: Int = 25 * 60,
        val remainingSec: Int = 25 * 60,
        val running: Boolean = false,
        /** 本轮已完成（不含长休重置）的专注次数，用于判断长休息 */
        val focusDoneInCycle: Int = 0,
        /** 数据版本号：完成专注时 +1，用于驱动统计界面刷新 */
        val version: Int = 0
    ) {
        val progress: Float
            get() = if (totalSec <= 0) 1f else 1f - remainingSec.toFloat() / totalSec
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val listeners = mutableSetOf<(finished: SessionType, next: SessionType) -> Unit>()
    private var ticker: Job? = null

    init {
        prepare(SessionType.FOCUS)
    }

    fun minutesOf(type: SessionType): Int = when (type) {
        SessionType.FOCUS -> Store.focusMin
        SessionType.SHORT_BREAK -> Store.shortMin
        SessionType.LONG_BREAK -> Store.longMin
    }

    fun addListener(l: (SessionType, SessionType) -> Unit) { listeners.add(l) }
    fun removeListener(l: (SessionType, SessionType) -> Unit) { listeners.remove(l) }

    /** 切换到某个阶段并复位倒计时 */
    fun prepare(type: SessionType) {
        ticker?.cancel()
        val mins = minutesOf(type)
        _state.update {
            State(
                type = type, totalSec = mins * 60, remainingSec = mins * 60,
                running = false, focusDoneInCycle = it.focusDoneInCycle, version = it.version
            )
        }
    }

    fun start() {
        if (_state.value.running) return
        _state.update { it.copy(running = true) }
        ticker?.cancel()
        ticker = scope.launch {
            while (true) {
                delay(1000)
                val s = _state.value
                if (!s.running) break
                val rem = s.remainingSec - 1
                if (rem > 0) _state.update { it.copy(remainingSec = rem) }
                else { finishSession(); break }
            }
        }
    }

    fun pause() {
        ticker?.cancel()
        _state.update { it.copy(running = false) }
    }

    fun toggle() = if (_state.value.running) pause() else start()

    /** 放弃当前阶段：已专注的时长照常记录，但不计为一个完整番茄 */
    fun skip() {
        ticker?.cancel()
        recordPartialFocus()
        goToNext(_state.value.type, record = false)
    }

    /** 回到当前阶段起点：已专注的时长照常记录 */
    fun reset() {
        recordPartialFocus()
        prepare(_state.value.type)
    }

    /** 记录本轮已专注的整分钟数（不足 1 分钟不记） */
    private fun recordPartialFocus() {
        val s = _state.value
        if (s.type != SessionType.FOCUS) return
        val mins = (s.totalSec - s.remainingSec) / 60
        if (mins > 0) {
            Store.addFocusSession(mins)
            _state.update { it.copy(version = it.version + 1) }
        }
    }

    /** 退出登录时彻底停止：取消计时、复位到初始专注阶段并清空本轮计数 */
    fun stopAndReset() {
        ticker?.cancel()
        ticker = null
        val mins = minutesOf(SessionType.FOCUS)
        _state.update {
            State(
                type = SessionType.FOCUS,
                totalSec = mins * 60,
                remainingSec = mins * 60,
                running = false,
                focusDoneInCycle = 0,
                version = it.version
            )
        }
    }

    /** 时长设置变更后刷新未开始的倒计时 */
    fun applySettings() {
        if (!_state.value.running) prepare(_state.value.type)
    }

    private fun finishSession() {
        val cur = _state.value.type
        if (cur == SessionType.FOCUS) {
            Store.addFocusSession(minutesOf(cur))
            _state.update { it.copy(focusDoneInCycle = it.focusDoneInCycle + 1, version = it.version + 1) }
        }
        goToNext(cur, record = true)
    }

    private fun goToNext(from: SessionType, record: Boolean) {
        val done = _state.value.focusDoneInCycle
        val next = when {
            from == SessionType.FOCUS && record && done > 0 && done % 4 == 0 -> SessionType.LONG_BREAK
            from == SessionType.FOCUS -> SessionType.SHORT_BREAK
            else -> SessionType.FOCUS
        }
        val mins = minutesOf(next)
        _state.update {
            it.copy(type = next, totalSec = mins * 60, remainingSec = mins * 60, running = false)
        }
        listeners.forEach { l -> runCatching { l(from, next) } }
    }
}
