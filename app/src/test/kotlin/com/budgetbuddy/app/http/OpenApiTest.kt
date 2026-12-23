package com.budgetbuddy.app.http

import kotlin.test.assertEquals
import kotlinx.serialization.json.jsonObject

import io.ktor.server.application.pluginOrNull
import io.ktor.server.routing.HttpMethodRouteSelector
import io.ktor.server.routing.RoutingNode
import io.ktor.server.routing.RoutingRoot
import io.ktor.server.routing.getAllRoutes
import org.junit.jupiter.api.Test

import com.budgetbuddy.app.ApiTest

class OpenApiTest : ApiTest() {
    @Test
    fun `documents every endpoint and nothing else`() =
        api {
            startApplication()
            val served =
                application
                    .pluginOrNull(RoutingRoot)!!
                    .getAllRoutes()
                    .mapNotNull { route ->
                        val method = ((route as RoutingNode).selector as? HttpMethodRouteSelector)?.method?.value
                        val path =
                            Regex(
                                "/[^/()]+",
                            ).findAll(route.parent.toString().replace(Regex("/\\([^)]*\\)"), "")).joinToString("") {
                                it.value
                            }
                        if (method != null && path.startsWith("/api")) "$method $path" else null
                    }.toSortedSet()
            val documented =
                openApi
                    .getValue("paths")
                    .jsonObject
                    .flatMap { (path, methods) -> methods.jsonObject.keys.map { "${it.uppercase()} $path" } }
                    .toSortedSet()
            assertEquals(served, documented)
        }

    @Test
    fun `every referred schema exists`() {
        val schemas =
            openApi
                .getValue("components")
                .jsonObject
                .getValue("schemas")
                .jsonObject.keys
        val referred =
            Regex(
                "#/components/schemas/(\\w+)",
            ).findAll(openApi.toString()).map { it.groupValues[1] }.toSet()
        assertEquals(schemas, referred)
    }
}
