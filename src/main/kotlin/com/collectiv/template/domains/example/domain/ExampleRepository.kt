package com.collectiv.template.domains.example.domain

interface ExampleRepository {
    fun save(example: Example): Example
    fun findById(id: ExampleId): Example?
}
