package com.suvo.playtube.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidListItemContainer
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Mic icon button using Android's built-in speech dialog (RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
 * via an ActivityResultLauncher. Uses ONLY the shared LiquidIconButton.
 */
@Composable
fun VoiceSearchMicButton(
    onSpeechResult: (String) -> Unit,
    onVoiceError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDynamicPalette.current

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull { it.isNotBlank() }?.trim()
            if (!spoken.isNullOrEmpty()) {
                onSpeechResult(spoken)
            } else {
                onVoiceError("Could not recognize speech. Please try again.")
            }
        } else if (result.resultCode != Activity.RESULT_CANCELED) {
            onVoiceError("Voice search failed. Please try again.")
        }
    }

    LiquidIconButton(
        onClick = {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            try {
                speechLauncher.launch(intent)
            } catch (_: ActivityNotFoundException) {
                onVoiceError("Voice search is not available on this device.")
            } catch (_: Exception) {
                onVoiceError("Could not start voice search.")
            }
        },
        size = 34.dp,
        useLiveBackdrop = true,
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = "Voice search",
            tint = palette.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Short auto-dismissing English feedback pill shown when voice search is unavailable or fails.
 */
@Composable
fun VoiceSearchErrorBanner(
    message: String?,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(message) {
        if (message != null) {
            delay(3500L)
            onClear()
        }
    }

    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(150)),
        modifier = modifier
    ) {
        LiquidListItemContainer(
            cornerRadius = 16.dp,
            elevated = true,
            onClick = onClear,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}
