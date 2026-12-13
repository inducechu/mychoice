package com.induce.moderationservice.config

import com.induce.moderationservice.interceptor.ModeratorInterceptor
import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Configuration(proxyBeanMethods = false)
class WebMvcConfig(private val moderator: ModeratorInterceptor) : WebMvcConfigurer {
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(moderator).addPathPatterns("/api/moderation/v1/requests/**")
    }
}
