package com.suvo.playtube.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SleepTimerState(
    val active: Boolean = false,
    val remainingSeconds: Long = 0L,
    val stopAtEndOfVideo: Boolean = false
)

class SleepTimerManager(
    private val scope: CoroutineScope,
    private val onFadeVolume: (Float) -> Unit,
    private val onTimerElapsed: () -> Unit
) {
    private var timerJob: Job? = null
    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    fun startMinutes(minutes: Int) {
        cancel()
        val totalSeconds = minutes * 60L
        _state.value = SleepTimerState(active = true, remainingSeconds = totalSeconds)
        timerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0L) {
                delay(1000L)
                remaining -= 1L
                _state.value = _state.value.copy(remainingSeconds = remaining)
                if (remaining in 1L..3L) {
                    onFadeVolume(remaining / 3f)
                }
            }
            onTimerElapsed()
            onFadeVolume(1f)
            _state.value = SleepTimerState()
        }
    }

    fun enableEndOfVideo() {
        cancel()
        _state.value = SleepTimerState(active = true, stopAtEndOfVideo = true)
    }

    fun onVideoEnded(): Boolean {
        if (_state.value.active && _state.value.stopAtEndOfVideo) {
            onTimerElapsed()
            _state.value = SleepTimerState()
            return true
        }
        return false
    }

    fun cancel() {
        timerJob?.cancel()
        timerJob = null
        onFadeVolume(1f)
        _state.value = SleepTimerState()
    }
}
