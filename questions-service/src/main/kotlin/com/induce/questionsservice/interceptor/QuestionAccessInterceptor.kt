package com.induce.questionsservice.interceptor

import com.induce.common.model.Role
import com.induce.questionsservice.exception.ApiFailure
import com.induce.questionsservice.util.uuid
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Component
import org.springframework.web.method.HandlerMethod
import org.springframework.web.servlet.HandlerInterceptor

@Component
class QuestionAccessInterceptor : HandlerInterceptor {
    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        response.setHeader("Cache-Control", "no-store")
        val role = Role.entries.find { it.name == request.getHeader("X-Auth-User-Role") }
            ?: throw ApiFailure.FORBIDDEN.exception()
        val id = request.getHeader("X-Auth-User-Id") ?: throw ApiFailure.FORBIDDEN.exception()
        if (handler !is HandlerMethod) throw ApiFailure.FORBIDDEN.exception()
        val allowed = handler.getMethodAnnotation(AllowedRoles::class.java)
        if (!handler.hasMethodAnnotation(AllRoles::class.java) && allowed?.value?.contains(role) != true) {
            throw ApiFailure.FORBIDDEN.exception()
        }
        try {
            request.setAttribute("actorId", uuid(id))
        } catch (_: IllegalArgumentException) {
            throw ApiFailure.FORBIDDEN.exception()
        }
        request.setAttribute("actorRole", role)
        return true
    }
}
