package com.induce.questionsservice.dto.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Карточка зависит от роли. Абитуриент получает MyQuestion, отвечающий — FacultyQuestion.")
sealed interface QuestionCard
