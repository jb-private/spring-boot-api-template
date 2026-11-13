package com.collectiv.template.common.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

@Component
class RequestIdFilter : OncePerRequestFilter() {
    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val requestId = request.getHeader("X-Request-ID") ?: UUID.randomUUID().toString()
        request.setAttribute("request_id", requestId)
        response.setHeader("X-Request-ID", requestId)
        chain.doFilter(request, response)
    }
}
