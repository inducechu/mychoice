package com.induce.questionsservice.interceptor

import com.induce.common.model.Role

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class AllowedRoles(vararg val value: Role)
