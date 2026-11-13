package com.collectiv.template

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest(properties = ["spring.datasource.url=jdbc:h2:mem:test;MODE=PostgreSQL", "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password="])
class ApplicationContextTest {
    @Test fun contextLoads() = Unit
}
