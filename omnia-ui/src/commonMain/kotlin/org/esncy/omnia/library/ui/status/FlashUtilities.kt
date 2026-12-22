package org.esncy.omnia.library.ui.status

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import org.esncy.omnia.library.ui.resources.common.Res
import org.esncy.omnia.library.ui.resources.common.touch_app_outlined
import org.jetbrains.compose.resources.DrawableResource

@Composable
internal fun rememberStatusFlashPulse(enabled: Boolean): Int {
    var flashPulse by remember { mutableIntStateOf(0) }

    LaunchedEffect(enabled) {
        flashPulse = 0
        if (enabled) {
            while (true) {
                delay(StatusDefaults.FlashHalfBeat)
                flashPulse = (flashPulse + 1) % 4
            }
        }
    }

    return flashPulse
}

@Composable
internal fun Status.rememberActiveIcon(
    flashPulse: Int,
    clickable: Boolean,
): DrawableResource {
    val frames = remember(icon, flashingIcon, clickable) {
        buildList {
            add(icon)
            flashingIcon?.let { add(it) }
            if (clickable) add(Res.drawable.touch_app_outlined)
        }
    }
    val phase = flashPulse % 4
    return remember(frames, phase) {
        when (frames.size) {
            2 -> if (phase < 2) frames[0] else frames[1]
            3 -> when (phase) {
                0, 1 -> frames[0]
                2 -> frames[1]
                else -> frames[2]
            }

            else -> frames.first()
        }
    }
}
