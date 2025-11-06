package com.example.sharemate.util

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.sharemate.data.entity.SpaceEntity

object SpaceManager {
    var currentSpace by mutableStateOf<SpaceEntity?>(null)
}