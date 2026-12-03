package com.vibi.cmp.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.vibi.shared.platform.resolveStoredUriToFileUrl
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioPlayerDelegateProtocol
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.Foundation.NSError
import platform.Foundation.NSURL
import platform.darwin.NSObject

/**
 * 미리듣기 player.
 *
 * Local file → AVAudioPlayer (synchronous prepareToPlay, deterministic).
 * Remote URL → background 다운로드 후 AVAudioPlayer (K/N AVPlayer streaming silent fail 우회).
 *
 * 자연 종료 감지: AVAudioPlayer delegate (audioPlayerDidFinishPlaying) 가 onComplete 호출.
 * stop() 은 delegate 를 먼저 떼서 finish 콜백 발화 막음.
 *
 * 구현 형태가 [IosAudioPreviewerHandle] 클래스로 분리된 이유: Composable 안의 익명 object
 * 안에 nested local function (예전 `startWithFile`) 을 두고 mutable state 를 캡처하면 K/N
 * LocalDeclarationsLowering 가 깨짐 (`No dispatch receiver parameter for FUN LOCAL_FUNCTION`).
 * StemMixer.ios.kt 와 동일하게 별도 class 로 분리하면 회피된다.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
@Composable
actual fun rememberAudioPreviewer(): AudioPreviewerHandle {
    val scope = rememberCoroutineScope()
    val handle = remember(scope) { IosAudioPreviewerHandle(scope) }
    DisposableEffect(handle) {
        onDispose { handle.dispose() }
    }
    return handle
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class IosAudioPreviewerHandle(
    private val scope: CoroutineScope,
) : AudioPreviewerHandle {
    private val progress: MutableLongState = mutableLongStateOf(0L)
    private val duration: MutableLongState = mutableLongStateOf(0L)
    override val progressMs: State<Long> get() = progress
    override val durationMs: State<Long> get() = duration

    private var delegateRef: NSObject? = null
    private var localPlayer: AVAudioPlayer? = null
    /** 마지막으로 만든 임시 파일 path (remote download 결과). 새 play 또는 dispose 시 삭제. */
    private var lastTempPath: String? = null
    /** 위치 polling job — play 마다 새로 시작, stop/finish 시 cancel. */
    private var pollJob: Job? = null

    private var playbackRange: PreviewRange? = null
    private var loadJob: Job? = null

    fun dispose() = stop()

    private fun deleteLastTemp() {
        lastTempPath?.let { deleteCachedAudio(it) }
        lastTempPath = null
    }

    private fun cancelPoll() {
        pollJob?.cancel()
        pollJob = null
    }

    override fun play(url: String, volume: Float, rate: Float, range: PreviewRange?, onComplete: (PreviewOutcome) -> Unit) {
        stop()
        playbackRange = range
        runCatching {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryPlayback, null)
            session.setActive(true, null)
        }
        val clampedVol = volume.coerceIn(0f, 1f)
        val clampedRate = rate.coerceIn(0.5f, 2.0f)

        val absoluteUrl = resolveAbsoluteAudioUrl(url)
        val isRemote = absoluteUrl.startsWith("http://") || absoluteUrl.startsWith("https://")

        if (!isRemote) {
            val fileUrl = resolveStoredUriToFileUrl(absoluteUrl) ?: run {
                onComplete(PreviewOutcome.FAILED)
                return
            }
            startWithFile(fileUrl, clampedVol, clampedRate, onComplete)
            return
        }

        loadJob = scope.launch {
            val tempPath = downloadAudioToCache(absoluteUrl, prefix = "preview") ?: run {
                onComplete(PreviewOutcome.FAILED)
                return@launch
            }
            // 새 임시 파일로 교체 — 이전 파일 삭제.
            deleteLastTemp()
            lastTempPath = tempPath
            startWithFile(NSURL.fileURLWithPath(tempPath), clampedVol, clampedRate, onComplete)
        }
    }

    private fun startWithFile(
        fileUrl: NSURL,
        clampedVol: Float,
        clampedRate: Float,
        onComplete: (PreviewOutcome) -> Unit,
    ) {
        val player = runCatching {
            AVAudioPlayer(contentsOfURL = fileUrl, error = null)
        }.getOrNull() ?: run {
            stop()
            onComplete(PreviewOutcome.FAILED)
            return
        }
        player.enableRate = true
        player.volume = clampedVol
        player.rate = clampedRate
        val delegate = object : NSObject(), AVAudioPlayerDelegateProtocol {
            override fun audioPlayerDidFinishPlaying(
                player: AVAudioPlayer,
                successfully: Boolean,
            ) {
                if (delegateRef !== this) return
                player.delegate = null
                delegateRef = null
                cancelPoll()
                progress.longValue = 0L
                if (!successfully) duration.longValue = 0L
                onComplete(if (successfully) PreviewOutcome.FINISHED else PreviewOutcome.FAILED)
            }

            override fun audioPlayerDecodeErrorDidOccur(player: AVAudioPlayer, error: NSError?) {
                if (delegateRef !== this) return
                stop()
                onComplete(PreviewOutcome.FAILED)
            }
        }
        delegateRef = delegate
        player.delegate = delegate
        player.prepareToPlay()
        val sourceDurationMs = (player.duration * 1000.0).toLong().coerceAtLeast(0L)
        val startMs = playbackRange?.startMs ?: 0L
        val endMs = playbackRange?.endMs?.coerceAtMost(sourceDurationMs) ?: sourceDurationMs
        if (playbackRange != null && startMs >= endMs) {
            stop()
            onComplete(PreviewOutcome.FAILED)
            return
        }
        duration.longValue = endMs
        player.currentTime = startMs / 1000.0
        progress.longValue = startMs
        localPlayer = player
        if (!player.play()) {
            stop()
            onComplete(PreviewOutcome.FAILED)
            return
        }
        // poll currentTime — UI playhead 갱신용. 50ms 해상도면 60fps 슬라이더 따라가기 충분.
        // currentTime 이 같은 ms 로 truncate 되는 tick 은 write 스킵 — MutableLongState 는 항상
        // 동일값에도 알림이 안 가지만, 명시적 가드로 의도가 명확하고 향후 State 종류 바꿔도 안전.
        pollJob = scope.launch {
            var lastWritten = -1L
            while (isActive) {
                val p = localPlayer ?: break
                val now = (p.currentTime * 1000.0).toLong().coerceAtLeast(0L)
                if (playbackRange != null && now >= endMs) {
                    stop()
                    onComplete(PreviewOutcome.FINISHED)
                    return@launch
                }
                if (now != lastWritten) {
                    progress.longValue = now
                    lastWritten = now
                }
                if (!p.playing) break
                val waitMs = if (playbackRange == null) 50L
                    else ((endMs - now) / clampedRate.toDouble()).toLong().coerceIn(1L, 50L)
                delay(waitMs)
            }
        }
    }

    override fun stop() {
        playbackRange = null
        loadJob?.cancel()
        loadJob = null
        cancelPoll()
        localPlayer?.let {
            it.delegate = null
            it.stop()
        }
        localPlayer = null
        delegateRef = null
        deleteLastTemp()
        progress.longValue = 0L
        duration.longValue = 0L
    }

    override fun seekTo(ms: Long) {
        val p = localPlayer ?: return
        val total = duration.longValue
        val target = if (total > 0L) ms.coerceIn(playbackRange?.startMs ?: 0L, total) else ms.coerceAtLeast(0L)
        p.currentTime = target / 1000.0
        progress.longValue = target
    }
}
