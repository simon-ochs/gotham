package com.aurox.gotham.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aurox.gotham.presentation.theme.Asphalt
import com.aurox.gotham.presentation.theme.Curb
import com.aurox.gotham.presentation.theme.Envelope
import com.aurox.gotham.presentation.theme.Paint
import java.util.Locale

fun dollars(amount: Double): String = String.format(Locale.US, "$%,.2f", amount)

/** Colored like the envelope a ticket comes in, but only while money is owed. */
@Composable
fun AmountOwed(label: String, amount: Double, modifier: Modifier = Modifier) {
    val owed = amount > 0
    val ink = if (owed) Asphalt else Paint
    Column(
        modifier
            .fillMaxWidth()
            .background(if (owed) Envelope else Curb, MaterialTheme.shapes.small)
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = ink)
        Text(dollars(amount), style = MaterialTheme.typography.displayMedium, color = ink)
    }
}
