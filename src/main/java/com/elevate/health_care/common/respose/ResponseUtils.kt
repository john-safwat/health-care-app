package com.elevate.health_care.common.respose

import com.fasterxml.jackson.annotation.JsonInclude
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

@JsonInclude(JsonInclude.Include.NON_NULL)
sealed class ResponseUtils<T> {

    abstract val code: Int
    abstract val status: HttpStatus
    abstract val message: String

    /** A successful response. `data` is null only for 204-style no-content successes. */
    data class Success<T>(
        override val code: Int,
        override val status: HttpStatus,
        override val message: String,
        val data: T? = null,
    ) : ResponseUtils<T>()

    /** A failed response. `errors` carries field/bean-validation messages when available. */
    data class Fail<T>(
        override val code: Int,
        override val status: HttpStatus,
        override val message: String,
        val errors: List<String>? = null,
    ) : ResponseUtils<T>()

    companion object {
        fun <T> success(
            data: T? = null,
            message: String = "Request completed successfully",
            status: HttpStatus = HttpStatus.OK,
        ): Success<T> = Success(
            code = status.value(),
            status = status,
            message = message,
            data = data,
        )

        fun <T> fail(
            status: HttpStatus = HttpStatus.BAD_REQUEST,
            message: String,
            errors: List<String>? = null,
        ): Fail<T> = Fail(
            code = status.value(),
            status = status,
            message = message,
            errors = errors,
        )
    }

    /** Convenience for controllers: returns the right HTTP status with this body. */
    fun toResponseEntity(): ResponseEntity<ResponseUtils<T>> =
        ResponseEntity.status(status).body(this)
}