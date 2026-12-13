package com.induce.questionsservice.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "question_categories")
class QuestionCategory(
    @Id val id: Long,
    val code: String,
    val name: String,
    @Column(name = "is_active") val active: Boolean,
    val sortOrder: Int
)
