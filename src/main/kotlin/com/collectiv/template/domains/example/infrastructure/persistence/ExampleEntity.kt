package com.collectiv.template.domains.example.infrastructure.persistence

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "examples")
class ExampleEntity(
    @Id val id: UUID,
    @Column(nullable = false, length = 200) val name: String,
    @Column(name = "created_at", nullable = false) val createdAt: Instant,
)
