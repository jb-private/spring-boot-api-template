package com.collectiv.template.domains.example.infrastructure.persistence

import com.collectiv.template.domains.example.domain.Example
import com.collectiv.template.domains.example.domain.ExampleId

fun Example.toEntity() = ExampleEntity(id.value, name, createdAt)
fun ExampleEntity.toDomain() = Example(ExampleId(id), name, createdAt)
