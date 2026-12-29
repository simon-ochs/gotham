package com.aurox.gotham.presentation.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.aurox.gotham.R
import com.aurox.gotham.presentation.components.PrimaryButton
import com.aurox.gotham.presentation.components.StreetSign
import com.aurox.gotham.presentation.theme.SignRed

@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit
) {
    val type = MaterialTheme.typography
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp)
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            StreetSign(
                ink = SignRed,
                modifier = Modifier
                    .padding(top = 24.dp)
                    .width(232.dp)
                    .heightIn(min = 300.dp)
                    .clearAndSetSemantics { }
            ) {
                Text("No\nparking", style = type.displayMedium)
                Spacer(Modifier.height(40.dp))
                Text("8:30 AM\nto 10 AM", style = type.headlineLarge)
                Text("Mon and Thu", Modifier.padding(top = 8.dp), style = type.titleLarge)
            }
            Text(
                stringResource(R.string.onboarding_title),
                Modifier.padding(top = 40.dp),
                style = type.headlineLarge
            )
            Text(
                stringResource(R.string.onboarding_description),
                Modifier.padding(top = 12.dp, bottom = 24.dp),
                style = type.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        PrimaryButton(onClick = onGetStarted) { Text(stringResource(R.string.onboarding_button)) }
    }
}
