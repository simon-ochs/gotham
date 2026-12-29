package com.aurox.gotham.presentation.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/** Padded more on top because Overpass sits high in its line. */
@Composable
fun LicensePlate(text: String, style: TextStyle = MaterialTheme.typography.labelMedium) {
    Text(
        text,
        Modifier
            .border(1.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall)
            .padding(start = 7.dp, top = 4.dp, end = 7.dp, bottom = 1.dp),
        style = style
    )
}
