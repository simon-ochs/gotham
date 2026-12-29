package com.aurox.gotham.presentation.spot

import com.aurox.gotham.domain.model.RiskLevel

const val RISK_TITLE = "How careful to be"

val RiskLevel.label: String
    get() = when (this) {
        RiskLevel.FIVE -> "Careful"
        RiskLevel.TEN -> "Balanced"
        RiskLevel.TWENTY -> "Relaxed"
    }

val RiskLevel.summary: String
    get() = when (this) {
        RiskLevel.FIVE -> "The longest window. It covers almost all past ticket times."
        RiskLevel.TEN -> "A shorter window. It covers most past ticket times."
        RiskLevel.TWENTY -> "The shortest window. Tickets outside it are more common."
    }

/** What [RiskLevel.percent] means, for anyone who wants the exact terms. */
val RiskLevel.finePrint: String
    get() = "Tickets start earlier on about 1 in ${100 / percent} ticketed days, and end later on about 1 in ${100 / percent}."
