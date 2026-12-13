package com.induce.common.outbox.config

import org.springframework.context.annotation.Import

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@Import(OutboxConfiguration::class)
annotation class EnableMyChoiceOutbox
