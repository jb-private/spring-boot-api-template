package com.collectiv.template

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import org.junit.jupiter.api.Test

class ArchitectureTest {
    @Test
    fun `domain is framework independent`() {
        noClasses().that().resideInAPackage("..domains..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta.persistence..")
            .check(ClassFileImporter().importPackages("com.collectiv.template"))
    }
}
