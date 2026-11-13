package com.collectiv.template.domains.example.presentation

import com.collectiv.template.common.error.ApiExceptionHandler
import com.collectiv.template.domains.example.application.CreateExample
import com.collectiv.template.domains.example.application.GetExample
import com.collectiv.template.domains.example.domain.Example
import com.collectiv.template.domains.example.domain.ExampleId
import com.collectiv.template.domains.example.domain.ExampleNotFound
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.time.Instant

class ExampleControllerTest {
    @Test
    fun `creates example`() {
        val create = mock<CreateExample>()
        val get = mock<GetExample>()
        whenever(create.execute(any())).thenReturn(Example(ExampleId.random(), "first", Instant.EPOCH))
        val mvc = MockMvcBuilders.standaloneSetup(ExampleController(create, get)).setControllerAdvice(ApiExceptionHandler()).build()

        mvc.post("/api/v1/examples") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name":"first"}"""
        }.andExpect { status { isCreated() }; jsonPath("$.name") { value("first") } }
    }

    @Test
    fun `maps not found to stable error`() {
        val get = mock<GetExample>()
        whenever(get.execute(any())).thenThrow(ExampleNotFound(ExampleId.random()))
        val mvc = MockMvcBuilders.standaloneSetup(ExampleController(mock(), get)).setControllerAdvice(ApiExceptionHandler()).build()
        mvc.get("/api/v1/examples/${ExampleId.random().value}") { requestAttr("request_id", "request-1") }
            .andExpect { status { isNotFound() }; jsonPath("$.code") { value("RESOURCE_NOT_FOUND") } }
    }
}
