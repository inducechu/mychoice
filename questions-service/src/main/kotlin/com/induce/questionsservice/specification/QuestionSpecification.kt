package com.induce.questionsservice.specification

import com.induce.questionsservice.model.Answer
import com.induce.questionsservice.model.FacultyKey
import com.induce.questionsservice.model.Question
import com.induce.questionsservice.model.QuestionCategory
import com.induce.questionsservice.model.enums.QuestionStatus
import java.util.UUID
import org.springframework.data.jpa.domain.Specification

object QuestionSpecification {
    fun feed(userId: UUID, faculties: Set<FacultyKey>, categoryId: Long?) =
        Specification<Question> { root, query, cb ->
            val select = requireNotNull(query)
            if (select.resultType == Question::class.java) root.fetch<Question, QuestionCategory>("category")

            val ownAnswer = select.subquery(UUID::class.java)
            val answer = ownAnswer.from(Answer::class.java)
            ownAnswer.select(answer.get("id")).where(
                cb.equal(answer.get<UUID>("questionId"), root.get<UUID>("id")),
                cb.equal(answer.get<UUID>("authorId"), userId)
            )

            val pairs = faculties.map { key ->
                cb.and(
                    cb.equal(root.get<Long>("universityId"), key.universityId),
                    cb.equal(root.get<Long>("facultyId"), key.facultyId)
                )
            }
            cb.and(
                cb.equal(root.get<QuestionStatus>("status"), QuestionStatus.OPEN),
                cb.or(*pairs.toTypedArray()),
                cb.not(cb.exists(ownAnswer)),
                if (categoryId == null) cb.conjunction()
                else cb.equal(root.get<QuestionCategory>("category").get<Long>("id"), categoryId)
            )
        }
}
