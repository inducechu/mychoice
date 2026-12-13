package com.induce.moderationservice.interceptor

import com.induce.moderationservice.exception.ApiFailure
import com.induce.moderationservice.util.uuid
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Component
import org.springframework.web.servlet.HandlerInterceptor

@Component
class ModeratorInterceptor : HandlerInterceptor {
    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        response.setHeader("Cache-Control", "no-store")
        val role = request.getHeader("X-Auth-User-Role")
        val id = request.getHeader("X-Auth-User-Id")
        if (role != "ADMIN" && role != "MODERATOR" || id == null) throw ApiFailure.FORBIDDEN.exception()
        val moderatorId = try {
            uuid(id)
        } catch (_: IllegalArgumentException) {
            throw ApiFailure.FORBIDDEN.exception()
        }
        request.setAttribute("moderatorId", moderatorId)
        return true
    }
}
