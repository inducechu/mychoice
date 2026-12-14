package com.induce.questionsservice.config.openapi

/** Один сквозной пример. В разных ответах показаны разные моменты жизни вопроса. */
internal object QuestionExamples {
    const val QUESTION_ID = "c129af7a-57c4-4583-a072-7c4104091651"
    private const val ANSWER_ID = "a340af60-54ab-4840-9c70-847cf42d12f0"
    private const val TEXT = "Есть ли лабораторные работы по программированию на первом курсе?"
    private const val ANSWER = "Да, в первом семестре у нашей группы была одна лабораторная работа в неделю."
    private const val CATEGORY = """{"id":2,"code":"STUDIES","name":"Учебный процесс"}"""
    private const val QUESTION_FIELDS = """
        "id":"$QUESTION_ID","universityId":1,"facultyId":3,
        "text":"$TEXT","createdAt":"2026-12-14T09:00:00Z"
    """
    private const val ANSWER_FIELDS = """
        "id":"$ANSWER_ID","text":"$ANSWER","createdAt":"2026-12-14T10:15:00Z"
    """
    private const val PAGE = """"page":0,"size":10,"totalElements":1,"totalPages":1"""

    const val QUESTION_BODY = """{"universityId":1,"facultyId":3,"text":"$TEXT"}"""
    const val ANSWER_BODY = """{"text":"$ANSWER"}"""

    const val PENDING = """{
        $QUESTION_FIELDS,"status":"PENDING","category":null,
        "closedAt":null,"rejection":null,"approvedAnswerCount":0
    }"""
    const val OPEN = """{
        $QUESTION_FIELDS,"status":"OPEN","category":$CATEGORY,
        "closedAt":null,"rejection":null,"approvedAnswerCount":1
    }"""
    const val CLOSED = """{
        $QUESTION_FIELDS,"status":"CLOSED","category":$CATEGORY,
        "closedAt":"2026-12-14T13:00:00Z","rejection":null,"approvedAnswerCount":1
    }"""
    const val REJECTED = """{
        "id":"dec379ba-1a0b-4084-b61a-23a874ceb1d6","universityId":1,"facultyId":3,
        "text":"Где можно продать старый велосипед?","createdAt":"2026-12-14T14:00:00Z",
        "status":"REJECTED","category":null,"closedAt":null,"approvedAnswerCount":0,
        "rejection":{"reasonCode":"OFF_TOPIC","comment":"Вопрос не относится к учёбе или поступлению."}
    }"""
    const val PENDING_ANSWER = """{
        $ANSWER_FIELDS,"questionId":"$QUESTION_ID","status":"PENDING","rejection":null
    }"""
    const val FACULTY = """{$QUESTION_FIELDS,"category":$CATEGORY,"myAnswer":null}"""
    const val WITH_MY_ANSWER = """{$QUESTION_FIELDS,"category":$CATEGORY,"myAnswer":$PENDING_ANSWER}"""

    const val FEED = """{"content":[$FACULTY],$PAGE}"""
    const val EMPTY_PAGE = """{"content":[],"page":0,"size":10,"totalElements":0,"totalPages":0}"""
    const val MY_QUESTIONS = """{"content":[$CLOSED],$PAGE}"""
    const val MY_ANSWERS = """{
        "content":[{
            $ANSWER_FIELDS,"questionId":"$QUESTION_ID","status":"APPROVED","rejection":null,
            "question":{"id":"$QUESTION_ID","text":"$TEXT","status":"CLOSED"}
        }],$PAGE
    }"""
    const val STUDENT_ANSWERS = """{
        "content":[{
            $ANSWER_FIELDS,
            "respondent":{"role":"STUDENT","course":2,"directionName":"Программная инженерия"}
        }],$PAGE
    }"""
    const val TEACHER_ANSWERS = """{
        "content":[{
            "id":"2d58cd20-c1fe-433d-b000-ebf0e2b83ef3",
            "text":"Да, занятия проходят в компьютерном классе.","createdAt":"2026-12-14T11:00:00Z",
            "respondent":{"role":"TEACHER","course":null,"directionName":null}
        }],$PAGE
    }"""
}
