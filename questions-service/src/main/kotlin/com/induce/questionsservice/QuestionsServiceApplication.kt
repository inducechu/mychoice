package com.induce.questionsservice

import com.induce.common.outbox.config.EnableMyChoiceOutbox
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableMyChoiceOutbox
class QuestionsServiceApplication

fun main(args: Array<String>) {
    runApplication<QuestionsServiceApplication>(*args)
}
