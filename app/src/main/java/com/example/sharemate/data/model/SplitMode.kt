package com.example.sharemate.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Percent
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Split mode determines how an expense is divided among group members.
 * Persisted via [com.example.sharemate.util.PreferencesManager].
 */
enum class SplitMode(
    val label: String,
    val description: String,
    val icon: ImageVector
) {
    EQUAL(
        label       = "Split Equally",
        description = "Divide total cost evenly among all members",
        icon        = Icons.Default.Balance
    ),
    PERCENTAGE(
        label       = "Split by Percentage",
        description = "Each member pays a custom % of the bill",
        icon        = Icons.Default.Percent
    ),
    EXACT(
        label       = "Split by Exact Amount",
        description = "Manually enter what each person owes",
        icon        = Icons.Default.Calculate
    )
}
