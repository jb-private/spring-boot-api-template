package com.collectiv.template.common.error

import com.collectiv.template.domains.example.domain.ExampleNotFound
import com.collectiv.template.domains.example.domain.InvalidExampleName
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice

data class ErrorResponse(val code: String, val message: String, val requestId: String?)

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(ExampleNotFound::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun notFound(request: HttpServletRequest) = ErrorResponse("RESOURCE_NOT_FOUND", "리소스를 찾을 수 없습니다.", request.getAttribute("request_id") as? String)

    @ExceptionHandler(InvalidExampleName::class, MethodArgumentNotValidException::class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    fun invalid(request: HttpServletRequest) = ErrorResponse("INVALID_REQUEST", "요청이 올바르지 않습니다.", request.getAttribute("request_id") as? String)

    @ExceptionHandler(Exception::class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    fun internal(request: HttpServletRequest) = ErrorResponse("INTERNAL_ERROR", "서버 오류가 발생했습니다.", request.getAttribute("request_id") as? String)
}
