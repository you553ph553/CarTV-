package com.example.car.input

/**
 * Politique de sécurité et d'optimisation anti-distraction pour Android Auto.
 *
 * Centralise les limites imposées par [androidx.car.app.constraints.ConstraintManager]
 * et par l'état de conduite (`CarUxRestrictions` côté véhicule / hôte Android Auto) :
 * - plafonne le nombre d'éléments de liste affichables en mouvement ;
 * - bloque la saisie clavier libre en conduite ;
 * - raccourcit les libellés pour une lecture rapide à la molette rotative.
 */
object CarRestrictionPolicy {

    /** Plafond de lignes standard recommandé sur Android Auto en conduite. */
    const val DEFAULT_DRIVING_LIST_LIMIT = 6

    /** Plafond confortable à l'arrêt (respectant les contraintes de l'hôte). */
    const val DEFAULT_PARKED_LIST_LIMIT = 12

    /** Longueur maximale conseillée d'un libellé de ligne ou de bouton rotatif. */
    const val MAX_ROTARY_LABEL_LENGTH = 28

    /**
     * État courant des restrictions UX fournies par l'hôte Android Auto.
     */
    data class UxState(
        val isDriving: Boolean = false,
        val hostListLimit: Int = DEFAULT_DRIVING_LIST_LIMIT,
        val keyboardRestricted: Boolean = false
    )

    /**
     * Calcule le nombre maximal d'éléments de liste autorisés sans risquer de rejet
     * `IllegalArgumentException` par l'hôte Car App Library.
     */
    fun effectiveListLimit(state: UxState): Int {
        val hostBound = state.hostListLimit.coerceAtLeast(1)
        val policyBound = if (state.isDriving) DEFAULT_DRIVING_LIST_LIMIT else DEFAULT_PARKED_LIST_LIMIT
        return minOf(hostBound, policyBound)
    }

    /** Retourne uniquement le sous-ensemble sûr de la liste selon [state]. */
    fun <T> clampItems(items: List<T>, state: UxState): List<T> {
        val limit = effectiveListLimit(state)
        return if (items.size <= limit) items else items.subList(0, limit)
    }

    /** Indique si la recherche au clavier est autorisée à cet instant. */
    fun canShowKeyboard(state: UxState): Boolean {
        return !state.isDriving && !state.keyboardRestricted
    }

    /**
     * Normalise un libellé destiné à un `Row` ou un `Action` afin d'éviter la troncature
     * imprévisible sur les petits écrans OEM et d'assurer un balayage rapide à la molette.
     */
    fun formatRotaryLabel(raw: String, maxLength: Int = MAX_ROTARY_LABEL_LENGTH): String {
        val cleaned = raw
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return "—"
        if (cleaned.length <= maxLength || maxLength <= 1) return cleaned.take(maxLength)
        return cleaned.take(maxLength - 1).trimEnd() + "…"
    }
}
