package com.induce.universityservice.dto

import com.induce.universityservice.model.Relevance
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class AddDirectionProfessionRequest(

    @field:NotBlank(message = "Profession name must not be blank")
    @field:Size(max = 255, message = "Profession name must be <= 255 characters")
    val name: String,

    @field:Size(max = 2000, message = "Description must be <= 2000 characters")
    val description: String?,

    val relevance: Relevance
)
