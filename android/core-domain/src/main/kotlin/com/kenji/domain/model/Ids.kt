package com.kenji.domain.model

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class SubjectId(val code: String) {
    init {
        require(code.isNotBlank()) { "SubjectId must not be blank" }
    }
}

@Serializable
@JvmInline
value class ChapterId(val value: String) {
    init {
        require(value.isNotBlank()) { "ChapterId must not be blank" }
    }
}

@Serializable
@JvmInline
value class SessionId(val value: String) {
    init {
        require(value.isNotBlank()) { "SessionId must not be blank" }
    }
}

@Serializable
@JvmInline
value class ErrorEntryId(val value: String) {
    init {
        require(value.isNotBlank()) { "ErrorEntryId must not be blank" }
    }
}

@Serializable
@JvmInline
value class ClientMutationId(val value: String) {
    init {
        require(value.isNotBlank()) { "ClientMutationId must not be blank" }
    }
}

@Serializable
@JvmInline
value class DeadlineId(val value: String) {
    init {
        require(value.isNotBlank()) { "DeadlineId must not be blank" }
    }
}
