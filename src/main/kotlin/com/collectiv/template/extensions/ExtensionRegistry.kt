package com.collectiv.template.extensions

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.beans.factory.SmartInitializingSingleton

@ConfigurationProperties("features")
data class FeatureProperties(
    val jwt: Boolean = false,
    val redis: Boolean = false,
    val kafka: Boolean = false,
    val grpc: Boolean = false,
    val cloudProvider: String = "none",
)

data class AdapterRegistry(
    val jwt: Boolean = false,
    val redis: Boolean = false,
    val kafka: Boolean = false,
    val grpc: Boolean = false,
    val aws: Boolean = false,
    val gcp: Boolean = false,
)

object ExtensionValidator {
    fun validate(features: FeatureProperties, adapters: AdapterRegistry) {
        val enabled = mapOf(
            "jwt" to (features.jwt to adapters.jwt),
            "redis" to (features.redis to adapters.redis),
            "kafka" to (features.kafka to adapters.kafka),
            "grpc" to (features.grpc to adapters.grpc),
            "aws" to ((features.cloudProvider == "aws") to adapters.aws),
            "gcp" to ((features.cloudProvider == "gcp") to adapters.gcp),
        )
        enabled.forEach { (name, state) ->
            if (state.first && !state.second) error("feature $name is enabled but no adapter is registered")
        }
    }
}

@Configuration
class ExtensionConfiguration {
    @Bean fun adapterRegistry() = AdapterRegistry()
    @Bean fun validateExtensions(features: FeatureProperties, adapters: AdapterRegistry) =
        SmartInitializingSingleton { ExtensionValidator.validate(features, adapters) }
}
