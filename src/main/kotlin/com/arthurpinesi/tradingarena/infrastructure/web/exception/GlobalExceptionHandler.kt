package com.arthurpinesi.tradingarena.infrastructure.web.exception

import com.arthurpinesi.tradingarena.infrastructure.web.dto.ErrorResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleIllegalArgument(
        exception: IllegalArgumentException
    ): ResponseEntity<ErrorResponse> =
        ResponseEntity.badRequest().body(
            ErrorResponse(
                status = 400,
                message = exception.message
                    ?: "Invalid request"
            )
        )

    @ExceptionHandler(ResponseStatusException::class)
    fun handleResponseStatus(
        exception: ResponseStatusException
    ): ResponseEntity<ErrorResponse> =
        ResponseEntity
            .status(exception.statusCode)
            .body(
                ErrorResponse(
                    status = exception.statusCode.value(),
                    message = exception.reason
                        ?: "Request failed"
                )
            )

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleInvalidBody(
        exception: HttpMessageNotReadableException
    ): ResponseEntity<ErrorResponse> =
        ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(
                ErrorResponse(
                    status = 400,
                    message = "Invalid request body"
                )
            )
}