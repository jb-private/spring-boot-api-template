package com.collectiv.template.extensions

import java.io.InputStream
import java.time.Duration

interface TokenProvider { fun issue(subject: String, claims: Map<String, Any>): String; fun verify(token: String): Map<String, Any> }
interface Cache { fun get(key: String): ByteArray?; fun set(key: String, value: ByteArray, ttl: Duration); fun delete(key: String) }
interface EventPublisher { fun publish(topic: String, payload: ByteArray) }
interface ObjectStorage { fun put(key: String, content: InputStream); fun signedUrl(key: String, ttl: Duration): String }
interface Metrics { fun increment(name: String, tags: Map<String, String>) }
