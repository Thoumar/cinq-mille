package com.thoumar.cinqmille.domain

/** Les règles du 5000, identiques à lib/rules.ts. */
object Rules {
    /** Total à atteindre exactement pour gagner. */
    const val GOAL = 5000

    /** Score minimum d'un tour pour ouvrir son compteur, 500 inclus. */
    const val OPENING_THRESHOLD = 500
    const val SCORE_STEP = 50
    const val MAX_SCORE_INPUT = 99_999

    /** null si le score est saisissable, sinon la raison du refus. */
    fun rejection(raw: Int): String? = when {
        raw < 0 -> "score négatif impossible"
        raw > MAX_SCORE_INPUT -> "score trop grand"
        raw % SCORE_STEP != 0 -> "doit être un multiple de $SCORE_STEP"
        else -> null
    }
}
