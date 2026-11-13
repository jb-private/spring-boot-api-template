package com.collectiv.template.domains.example.application

import com.collectiv.template.domains.example.domain.Example
import com.collectiv.template.domains.example.domain.ExampleId
import com.collectiv.template.domains.example.domain.ExampleNotFound
import com.collectiv.template.domains.example.domain.ExampleRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

data class CreateExampleCommand(val name: String)

@Service
class CreateExample(private val repository: ExampleRepository) {
    @Transactional
    fun execute(command: CreateExampleCommand): Example = repository.save(Example.create(command.name))
}

@Service
class GetExample(private val repository: ExampleRepository) {
    @Transactional(readOnly = true)
    fun execute(id: ExampleId): Example = repository.findById(id) ?: throw ExampleNotFound(id)
}
