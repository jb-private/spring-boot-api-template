package com.collectiv.template.domains.example.application

import com.collectiv.template.domains.example.domain.Example
import com.collectiv.template.domains.example.domain.ExampleId
import com.collectiv.template.domains.example.domain.ExampleNotFound
import com.collectiv.template.domains.example.domain.ExampleRepository
import com.collectiv.template.domains.example.domain.InvalidExampleName
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class ExampleUseCaseTest {
    private val repository = MemoryRepository()

    @Test
    fun `creates and gets an example`() {
        val created = CreateExample(repository).execute(CreateExampleCommand("  first  "))
        assertThat(created.name).isEqualTo("first")
        assertThat(GetExample(repository).execute(created.id)).isEqualTo(created)
    }

    @Test
    fun `rejects blank name`() {
        assertThatThrownBy { CreateExample(repository).execute(CreateExampleCommand("  ")) }
            .isInstanceOf(InvalidExampleName::class.java)
    }

    @Test
    fun `reports missing example`() {
        assertThatThrownBy { GetExample(repository).execute(ExampleId.random()) }
            .isInstanceOf(ExampleNotFound::class.java)
    }
}

private class MemoryRepository : ExampleRepository {
    private val items = mutableMapOf<ExampleId, Example>()
    override fun save(example: Example): Example = example.also { items[it.id] = it }
    override fun findById(id: ExampleId): Example? = items[id]
}
