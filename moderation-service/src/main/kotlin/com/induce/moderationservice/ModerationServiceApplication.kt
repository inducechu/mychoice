package com.induce.moderationservice

import com.induce.common.outbox.config.EnableMyChoiceOutbox
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableMyChoiceOutbox
class ModerationServiceApplication

fun main(args: Array<String>) {
    runApplication<ModerationServiceApplication>(*args)
}
