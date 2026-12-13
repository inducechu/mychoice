package com.induce.questionsservice.interceptor

import com.induce.questionsservice.exception.ApiFailure
import com.induce.questionsservice.util.uuid
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Component
import org.springframework.web.method.HandlerMethod
import org.springframework.web.servlet.HandlerInterceptor

@Component
class QuestionAccessInterceptor : HandlerInterceptor {
    private val roles = setOf("ABITURIENT", "STUDENT", "TEACHER", "ADMIN", "MODERATOR")

    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        response.setHeader("Cache-Control", "no-store")
        val role = request.getHeader("X-Auth-User-Role")
        val id = request.getHeader("X-Auth-User-Id") ?: throw ApiFailure.FORBIDDEN.exception()
        if (role !in roles) throw ApiFailure.FORBIDDEN.exception()
        if (role != "ABITURIENT" && (handler !is HandlerMethod || !handler.hasMethodAnnotation(AllRoles::class.java))) {
            throw ApiFailure.FORBIDDEN.exception()
        }
        try {
            request.setAttribute("actorId", uuid(id))
        } catch (_: IllegalArgumentException) {
            throw ApiFailure.FORBIDDEN.exception()
        }
        return true
    }
}
