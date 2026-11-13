package com.collectiv.template.extensions

import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class ExtensionValidatorTest {
    @Test
    fun `enabled extension requires adapter`() {
        val features = FeatureProperties(redis = true)
        assertThatThrownBy { ExtensionValidator.validate(features, AdapterRegistry()) }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("redis")
    }
}
