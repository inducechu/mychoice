package com.induce.universityservice.controller

import com.induce.universityservice.dto.AddDirectionProfessionRequest
import com.induce.universityservice.dto.ProfessionResponse
import com.induce.universityservice.service.ProfessionService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/directions", version = "1+")
@Tag(name = "Directions", description = "Операции с направлениями подготовки")
class DirectionController(
    private val professionService: ProfessionService
) {

    @PostMapping("/{id}/professions")
    @Operation(
        summary = "Добавить профессию направлению",
        description = "Привязывает профессию к направлению с актуальностью HIGH, MEDIUM или LOW. " +
                "Профессия ищется по названию без учёта регистра, новая создаётся. " +
                "Если профессия уже привязана, обновляются актуальность и дата обновления"
    )
    fun addProfession(
        @Parameter(description = "ID направления", example = "1")
        @PathVariable id: Long,

        @RequestBody @Valid request: AddDirectionProfessionRequest
    ): ProfessionResponse {
        return professionService.addToDirection(id, request)
    }
}
