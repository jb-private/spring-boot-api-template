package com.collectiv.template.domains.example.presentation

import com.collectiv.template.domains.example.application.CreateExample
import com.collectiv.template.domains.example.application.CreateExampleCommand
import com.collectiv.template.domains.example.application.GetExample
import com.collectiv.template.domains.example.domain.Example
import com.collectiv.template.domains.example.domain.ExampleId
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.util.UUID

data class CreateExampleRequest(@field:NotBlank @field:Size(max = 200) val name: String)
data class ExampleResponse(val id: UUID, val name: String, val createdAt: Instant) {
    companion object { fun from(example: Example) = ExampleResponse(example.id.value, example.name, example.createdAt) }
}

@RestController
@RequestMapping("/api/v1/examples")
class ExampleController(private val create: CreateExample, private val get: GetExample) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody body: CreateExampleRequest) = ExampleResponse.from(create.execute(CreateExampleCommand(body.name)))

    @GetMapping("/{id}")
    fun get(@PathVariable id: UUID) = ExampleResponse.from(get.execute(ExampleId(id)))
}
