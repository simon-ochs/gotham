package com.aurox.gotham.presentation.spot

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.presentation.components.StreetSign
import com.aurox.gotham.presentation.theme.SignGreen
import com.aurox.gotham.presentation.theme.SignRed

/** Green until the day restrictions apply, then red. */
val SpotStatus.ink: Color
    get() = if (window != null && window.start.toLocalDate() <= now.toLocalDate()) SignRed else SignGreen

/** When restrictions next begin or end. Solid while they are under way. */
@Composable
fun SpotSign(status: SpotStatus) {
    val (lead, time) = SpotFormat.answerParts(status)
    val type = MaterialTheme.typography
    StreetSign(status.ink, Modifier.fillMaxWidth(), solid = status.underWay) {
        Text(lead, style = type.titleMedium)
        time?.let { Text(it, style = type.displayMedium) }
        SpotFormat.begins(status)?.let { Text(it, style = type.titleMedium) }
    }
}
