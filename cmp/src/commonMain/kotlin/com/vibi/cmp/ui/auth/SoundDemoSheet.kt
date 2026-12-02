package com.vibi.cmp.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vibi.cmp.platform.PreviewOutcome
import com.vibi.cmp.platform.PreviewRange
import com.vibi.cmp.platform.rememberAudioPreviewer
import com.vibi.cmp.ui.timeline.sounddeck.ABPreviewBar
import com.vibi.shared.ui.timeline.PreviewMode
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.MissingResourceException
import vibi.cmp.generated.resources.Res

private const val DEMO_DURATION_MS = 10_000L
private enum class DemoPlayback { PLAYING, PAUSED, FINISHED, FAILED }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalResourceApi::class)
@Composable
internal fun SoundDemoSheet(onDismiss: () -> Unit, onEditVideo: () -> Unit) {
    val player = rememberAudioPreviewer()
    var mode by remember { mutableStateOf(PreviewMode.ORIGINAL) }
    var playback by remember { mutableStateOf(DemoPlayback.PAUSED) }
    var pausedAt by remember { mutableLongStateOf(0L) }
    val position = when (playback) {
        DemoPlayback.PLAYING -> player.progressMs.value
        DemoPlayback.FINISHED -> DEMO_DURATION_MS
        else -> pausedAt
    }

    fun play(fromMs: Long) {
        val file = if (mode == PreviewMode.ORIGINAL) "demo-original.wav" else "demo-melody.wav"
        val startMs = fromMs.coerceIn(0L, DEMO_DURATION_MS - 1)
        pausedAt = startMs
        val uri = try {
            Res.getUri("files/$file")
        } catch (_: MissingResourceException) {
            player.stop()
            playback = DemoPlayback.FAILED
            return
        }
        playback = DemoPlayback.PLAYING
        player.play(uri, range = PreviewRange(startMs, DEMO_DURATION_MS)) { outcome ->
            playback = when (outcome) {
                PreviewOutcome.FINISHED -> DemoPlayback.FINISHED
                PreviewOutcome.FAILED -> DemoPlayback.FAILED
            }
        }
    }

    fun pause() {
        if (playback == DemoPlayback.PLAYING) {
            pausedAt = player.progressMs.value
            playback = DemoPlayback.PAUSED
            player.stop()
        }
    }

    LaunchedEffect(Unit) { play(0L) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) pause()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("배경음이 사라지면", style = MaterialTheme.typography.headlineSmall)
            Text("직접 합성한 10초 예시예요. ‘원본 소리’에는 선율과 잡음이, ‘편집한 소리’에는 같은 선율만 들어 있어요.")
            ABPreviewBar(mode, onToggle = {
                mode = if (mode == PreviewMode.ORIGINAL) PreviewMode.MIX else PreviewMode.ORIGINAL
                when (playback) {
                    DemoPlayback.PLAYING -> play(player.progressMs.value)
                    DemoPlayback.FINISHED -> play(0L)
                    DemoPlayback.FAILED -> playback = DemoPlayback.PAUSED
                    DemoPlayback.PAUSED -> Unit
                }
            })
            LinearProgressIndicator(
                progress = { (position.toFloat() / DEMO_DURATION_MS).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text("${position / 1000}초 / 10초", style = MaterialTheme.typography.labelMedium)
            if (playback == DemoPlayback.FAILED) {
                Text("예시 소리를 재생하지 못했어요.", color = MaterialTheme.colorScheme.error)
            }
            OutlinedButton(
                onClick = {
                    when (playback) {
                        DemoPlayback.PLAYING -> pause()
                        DemoPlayback.FINISHED -> play(0L)
                        else -> play(pausedAt)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(when (playback) {
                    DemoPlayback.PLAYING -> "일시정지"
                    DemoPlayback.PAUSED -> "이어서 듣기"
                    DemoPlayback.FINISHED -> "다시 듣기"
                    DemoPlayback.FAILED -> "다시 시도"
                })
            }
            Button(onClick = onEditVideo, modifier = Modifier.fillMaxWidth()) {
                Text("내 영상 편집하기 · 로그인")
            }
        }
    }
}
