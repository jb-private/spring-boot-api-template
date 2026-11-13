package com.collectiv.template.domains.example.infrastructure.persistence

import com.collectiv.template.domains.example.domain.Example
import com.collectiv.template.domains.example.domain.ExampleId
import com.collectiv.template.domains.example.domain.ExampleRepository
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

interface SpringDataExampleRepository : JpaRepository<ExampleEntity, UUID>

@Repository
class JpaExampleRepository(private val delegate: SpringDataExampleRepository) : ExampleRepository {
    override fun save(example: Example): Example = delegate.save(example.toEntity()).toDomain()
    override fun findById(id: ExampleId): Example? = delegate.findById(id.value).orElse(null)?.toDomain()
}
