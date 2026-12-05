package ph.edu.comteq.recollect.model

enum class ReviewType(val label: String) {
    MULTIPLE_CHOICE("Multiple choice"),
    IDENTIFICATION("Identification"),
    FILL_IN_THE_BLANK("Fill in the blank"),
    ENUMERATION("Enumeration"),
    TRUE_OR_FALSE("True or false"),
    DEFINITION("Definition"),
    MIXED("Mixed")
}

// Mixed needs this many cards, so every question type has enough to work with
const val MIXED_MIN_CARDS = 4

enum class ReviewMode(
    val label: String,
    val description: String
) {
    NORMAL("Normal", "Go through every card at your own pace."),
    SURVIVAL("Survival", "You have 3 lives. Lose them all and the session ends."),
    TIME_TRIAL("Time Trial", "Answer each card before the timer runs out."),
    TIME_SURVIVAL("Time Trial + Survival", "Beat the timer and keep your 3 lives.")
}
