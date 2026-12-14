package com.induce.questionsservice.config.openapi

import com.induce.questionsservice.exception.ApiFailure

/** Ошибки бизнес-операции. Общие ответы Gateway добавляются отдельно. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class ApiErrors(vararg val value: ApiFailure)
