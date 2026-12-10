package com.example.finalgame

internal enum class CustomerMood {
    NORMAL, IMPATIENT, ANGRY, LEAVING, HAPPY;

    companion object {
        fun fromPatience(remainingMs: Long, limitMs: Long): CustomerMood = when {
            remainingMs <= 0 -> LEAVING
            remainingMs * 100 <= limitMs * 30 -> ANGRY
            remainingMs * 100 <= limitMs * 60 -> IMPATIENT
            else -> NORMAL
        }
    }
}

internal const val CUSTOMER_DEPARTURE_MS = 900L
internal const val CUSTOMER_DIALOGUE_COUNT = 3

internal data class CustomerDeparture(
    val customer: Customer,
    val mood: CustomerMood,
    val dialogueIndex: Int,
    val startedAtMs: Long,
    val ageMs: Long = 0L,
)
