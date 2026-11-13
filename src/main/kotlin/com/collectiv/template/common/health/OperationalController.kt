package com.collectiv.template.common.health

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class OperationalController {
    @GetMapping("/health", "/ready")
    fun status() = mapOf("status" to "UP")
}
