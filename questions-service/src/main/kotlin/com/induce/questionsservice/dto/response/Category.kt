package com.induce.questionsservice.dto.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Категория из справочника вопросов. Для фильтрации используйте id.")
data class Category(
    @field:Schema(description = "ID категории для фильтра categoryId.", example = "2", minimum = "1")
    val id: Long,

    @field:Schema(description = "Код категории. Список может расширяться.", example = "STUDIES")
    val code: String,

    @field:Schema(description = "Отображаемое название категории.", example = "Учебный процесс")
    val name: String
)
