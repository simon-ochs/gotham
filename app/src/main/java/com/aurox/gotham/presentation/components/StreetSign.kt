package com.aurox.gotham.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.aurox.gotham.presentation.theme.Paint

/** An enamel street sign: [ink] on white, or white on [ink] when [solid], with the inset border real signs have. */
@Composable
fun StreetSign(
    ink: Color,
    modifier: Modifier = Modifier,
    solid: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val text = if (solid) Paint else ink
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (solid) ink else Paint)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(5.dp)
            .border(2.dp, text, RoundedCornerShape(6.dp))
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides text) { content() }
    }
}
