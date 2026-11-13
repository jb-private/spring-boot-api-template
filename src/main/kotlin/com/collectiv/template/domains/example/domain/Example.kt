package com.collectiv.template.domains.example.domain

import java.time.Instant
import java.util.UUID

@JvmInline
value class ExampleId(val value: UUID) {
    companion object { fun random() = ExampleId(UUID.randomUUID()) }
}

data class Example(val id: ExampleId, val name: String, val createdAt: Instant) {
    companion object {
        fun create(name: String): Example {
            val normalized = name.trim()
            if (normalized.isEmpty()) throw InvalidExampleName()
            return Example(ExampleId.random(), normalized, Instant.now())
        }
    }
}

class InvalidExampleName : RuntimeException("name is required")
class ExampleNotFound(id: ExampleId) : RuntimeException("example ${id.value} not found")
