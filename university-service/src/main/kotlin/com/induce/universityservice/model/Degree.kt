package com.induce.universityservice.model

enum class Degree {
    BACHELOR,
    SPECIALIST,
    MASTER,
    PHD;

    companion object {
        private val BY_LEVEL = mapOf(
            "03" to BACHELOR,
            "04" to MASTER,
            "05" to SPECIALIST,
            "06" to PHD
        )

        fun fromDirectionCode(code: String): Degree? = BY_LEVEL[code.substringAfter('.').substringBefore('.')]
    }
}
