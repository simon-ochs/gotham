package com.aurox.gotham.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) = Button(
    onClick,
    modifier.heightIn(min = 56.dp),
    enabled,
    shape = MaterialTheme.shapes.medium,
    colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.onSurface,
        contentColor = MaterialTheme.colorScheme.surface
    )
) {
    ProvideTextStyle(LocalTextStyle.current.merge(MaterialTheme.typography.titleMedium)) { content() }
}

@Composable
fun SecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    color: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable RowScope.() -> Unit
) = OutlinedButton(
    onClick,
    modifier.heightIn(min = 56.dp),
    shape = MaterialTheme.shapes.medium,
    colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
) {
    ProvideTextStyle(LocalTextStyle.current.merge(MaterialTheme.typography.titleMedium)) { content() }
}
