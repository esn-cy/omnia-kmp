package org.esncy.omnia.library.ui.status

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.esncy.omnia.library.ui.resources.common.Res
import org.esncy.omnia.library.ui.resources.common.account_outlined
import org.esncy.omnia.library.ui.resources.common.home_outlined
import org.esncy.omnia.library.ui.resources.common.report_outlined
import org.esncy.omnia.library.ui.resources.common.settings_outlined
import org.esncy.omnia.library.ui.resources.common.warning_outlined
import org.esncy.omnia.library.ui.theme.statusColorScheme
import org.jetbrains.compose.resources.DrawableResource

internal enum class PreviewStatuses(
    override val label: String,
    override val icon: DrawableResource,
    override val value: String? = null,
    override val width: Int = 1,
    override val height: Int = 1,
    override val flashingIcon: DrawableResource? = null,
    override val isClickable: Boolean = false,
) : Status {
    // 1×1
    SmallStatic(
        label = "1×1 Static",
        icon = Res.drawable.account_outlined,
        value = "Online",
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.success
        override val iconColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.onSuccess
    },
    SmallClickable(
        label = "1×1 Click",
        icon = Res.drawable.home_outlined,
        value = "Available",
        isClickable = true,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.colorScheme.primary
        override val iconColor: Color
            @Composable get() = MaterialTheme.colorScheme.onPrimary
    },
    SmallFlashing(
        label = "1×1 Flash",
        icon = Res.drawable.settings_outlined,
        flashingIcon = Res.drawable.warning_outlined,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.warning
        override val iconColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.onWarning
    },
    SmallFlashingClickable(
        label = "1×1 Flash + Click",
        icon = Res.drawable.settings_outlined,
        flashingIcon = Res.drawable.warning_outlined,
        isClickable = true,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.warning
        override val iconColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.onWarning
    },

    // 1×2
    TallStatic(
        label = "1×2 Static",
        icon = Res.drawable.home_outlined,
        width = 1,
        height = 2,
    ),
    TallClickable(
        label = "1×2 Click",
        icon = Res.drawable.home_outlined,
        width = 1,
        height = 2,
        isClickable = true,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.colorScheme.primary
        override val iconColor: Color
            @Composable get() = MaterialTheme.colorScheme.onPrimary
    },
    TallFlashing(
        label = "1×2 Flash",
        icon = Res.drawable.account_outlined,
        width = 1,
        height = 2,
        flashingIcon = Res.drawable.warning_outlined,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.warning
        override val iconColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.onWarning
    },
    TallFlashingClickable(
        label = "1×2 Flash + Click",
        icon = Res.drawable.account_outlined,
        width = 1,
        height = 2,
        flashingIcon = Res.drawable.warning_outlined,
        isClickable = true,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.warning
        override val iconColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.onWarning
    },

    // 2×1
    WideStatic(
        label = "2×1 Static",
        icon = Res.drawable.account_outlined,
        width = 2,
        height = 1,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.success
        override val iconColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.onSuccess
    },
    WideClickable(
        label = "2×1 Click",
        icon = Res.drawable.home_outlined,
        width = 2,
        height = 1,
        isClickable = true,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.colorScheme.primary
        override val iconColor: Color
            @Composable get() = MaterialTheme.colorScheme.onPrimary
    },
    WideFlashing(
        label = "2×1 Flash",
        icon = Res.drawable.account_outlined,
        width = 2,
        height = 1,
        flashingIcon = Res.drawable.warning_outlined,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.warning
        override val iconColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.onWarning
    },
    WideFlashingClickable(
        label = "2×1 Flash + Click",
        icon = Res.drawable.settings_outlined,
        value = "Action Needed",
        width = 2,
        height = 1,
        flashingIcon = Res.drawable.warning_outlined,
        isClickable = true,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.warning
        override val iconColor: Color
            @Composable get() = MaterialTheme.statusColorScheme.onWarning
    },

    // 2×2
    LargeStatic(
        label = "2×2 Static",
        icon = Res.drawable.home_outlined,
        width = 2,
        height = 2,
    ),
    LargeClickable(
        label = "2×2 Click",
        icon = Res.drawable.home_outlined,
        width = 2,
        height = 2,
        isClickable = true,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.colorScheme.primary
        override val iconColor: Color
            @Composable get() = MaterialTheme.colorScheme.onPrimary
    },
    LargeFlashing(
        label = "2×2 Flash",
        icon = Res.drawable.settings_outlined,
        value = "Offline",
        width = 2,
        height = 2,
        flashingIcon = Res.drawable.report_outlined,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.colorScheme.error
        override val iconColor: Color
            @Composable get() = MaterialTheme.colorScheme.onError
    },
    LargeFlashingClickable(
        label = "2×2 Flash + Click",
        icon = Res.drawable.settings_outlined,
        width = 2,
        height = 2,
        flashingIcon = Res.drawable.report_outlined,
        isClickable = true,
    ) {
        override val containerColor: Color
            @Composable get() = MaterialTheme.colorScheme.error
        override val iconColor: Color
            @Composable get() = MaterialTheme.colorScheme.onError
    },
}
