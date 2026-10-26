package com.induce.universityservice.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.accept.ApiVersionResolver
import org.springframework.web.accept.PathApiVersionResolver
import org.springframework.web.method.HandlerTypePredicate
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

private const val SERVICE_PREFIX = "/api/university"

private val VERSIONED_PATH = Regex("^$SERVICE_PREFIX/v\\d+(/.*)?$")

@Configuration
class ApiVersionConfig : WebMvcConfigurer {

    override fun configurePathMatch(configurer: PathMatchConfigurer) {
        configurer.addPathPrefix(
            "$SERVICE_PREFIX/v{version:\\d+}",
            HandlerTypePredicate.forBasePackage("com.induce.universityservice")
        )
    }

     @Bean
    fun pathApiVersionResolver(): ApiVersionResolver =
        PathApiVersionResolver(2) { path -> VERSIONED_PATH.matches(path.pathWithinApplication().value()) }
}
