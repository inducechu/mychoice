package com.induce.gatewayservice.security

import com.induce.common.model.Role
import com.induce.gatewayservice.config.SecurityConfigProps
import com.induce.gatewayservice.model.AccessRule
import org.junit.jupiter.api.Test
import org.springframework.boot.context.properties.bind.Binder
import org.springframework.boot.context.properties.source.ConfigurationPropertySources
import org.springframework.boot.env.YamlPropertySourceLoader
import org.springframework.core.io.ClassPathResource
import org.springframework.http.HttpMethod
import org.springframework.http.server.PathContainer
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContentAccessPolicyTest {
    private val policy = run {
        val loader = YamlPropertySourceLoader()
        val sources = listOf("access-rules.yaml", "open-endpoints.yaml").flatMap {
            loader.load(it, ClassPathResource(it))
        }
        val props = Binder(ConfigurationPropertySources.from(sources))
            .bind("app.security", SecurityConfigProps::class.java).get()
        AccessPolicy(props)
    }

    private val id = "dd66d7a4-e85a-4015-9787-bf23fdc62a57"
    private val questions = "/api/questions/v1"
    private val requests = "/api/moderation/v1/requests"

    private fun roles(method: HttpMethod, uri: String, allowed: Set<Role>) {
        val path = PathContainer.parsePath(uri)
        assertFalse(policy.isOpen(path), uri)
        for (role in Role.entries) {
            assertEquals(role in allowed, policy.isAllowed(path, method, role), "$method $uri $role")
        }
    }

    @Test
    fun questionMethodsUseTheConfiguredRoles() {
        val applicant = setOf(Role.ABITURIENT)
        val respondents = setOf(Role.STUDENT, Role.TEACHER)
        roles(HttpMethod.POST, questions, applicant)
        roles(HttpMethod.GET, "$questions/my", applicant)
        roles(HttpMethod.GET, "$questions/my/limits", applicant)
        roles(HttpMethod.GET, "$questions/feed", respondents)
        roles(HttpMethod.GET, "$questions/answers/my", respondents)
        roles(HttpMethod.GET, "$questions/categories", Role.entries.toSet())
        roles(HttpMethod.GET, "$questions/$id", applicant + respondents)
        roles(HttpMethod.GET, "$questions/$id/answers", applicant)
        roles(HttpMethod.POST, "$questions/$id/answers", respondents)
        roles(HttpMethod.POST, "$questions/$id/close", applicant)
    }

    @Test
    fun moderationIsRestrictedToModeratorsAndAdmins() {
        val reviewers = setOf(Role.MODERATOR, Role.ADMIN)
        roles(HttpMethod.GET, requests, reviewers)
        roles(HttpMethod.GET, "$requests/$id", reviewers)
        roles(HttpMethod.POST, "$requests/$id/decision", reviewers)
    }

    @Test
    fun defaultAuthenticatedAccessDoesNotExposeUnlistedContentEndpoints() {
        roles(HttpMethod.GET, questions, emptySet())
        roles(HttpMethod.GET, "$questions/unknown", emptySet())
        roles(HttpMethod.GET, "$questions/my/answers", emptySet())
        roles(HttpMethod.POST, "$questions/categories", emptySet())
        roles(HttpMethod.DELETE, "$questions/$id", emptySet())
        roles(HttpMethod.POST, requests, emptySet())
        roles(HttpMethod.GET, "$requests/$id/decision", emptySet())
        roles(HttpMethod.GET, "/api/moderation/v1/other", emptySet())
        roles(HttpMethod.GET, "/api/users/v1/me", Role.entries.toSet())
    }

    @Test
    fun openApiIsPublicAndLegacyReviewDocsAreRemoved() {
        for (service in listOf("questions", "moderation")) {
            assertTrue(policy.isOpen(PathContainer.parsePath("/api/$service/v3/api-docs")))
            assertFalse(policy.isOpen(PathContainer.parsePath("/api/$service/v1")))
        }
        assertFalse(policy.isOpen(PathContainer.parsePath("/api/review/v3/api-docs")))
    }

    @Test
    fun conflictingDenyAndRoleListIsRejectedAtStartup() {
        val invalid = AccessRule().apply {
            path = "/api/questions/**"
            roles = setOf(Role.ADMIN)
            deny = true
        }
        assertFailsWith<IllegalArgumentException> {
            AccessPolicy(SecurityConfigProps().apply { rules = listOf(invalid) })
        }
    }
}
