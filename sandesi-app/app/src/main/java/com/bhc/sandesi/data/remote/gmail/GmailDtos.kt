package com.bhc.sandesi.data.remote.gmail

import kotlinx.serialization.Serializable

/*
 * Data Transfer Objects (DTOs): shapes that mirror Gmail's JSON. They are only used inside
 * the data layer and converted to domain types, so a change in Gmail's JSON never leaks
 * into business code. Every field has a default because Gmail omits empty fields.
 */

@Serializable data class ProfileDto(val historyId: String)

@Serializable data class MessageRefDto(val id: String)

@Serializable
data class MessageListDto(val messages: List<MessageRefDto> = emptyList(), val nextPageToken: String? = null)

@Serializable data class MessageAddedDto(val message: MessageRefDto)

@Serializable data class HistoryRecordDto(val messagesAdded: List<MessageAddedDto> = emptyList())

@Serializable
data class HistoryDto(
    val history: List<HistoryRecordDto> = emptyList(),
    val historyId: String? = null,
    val nextPageToken: String? = null,
)

@Serializable data class HeaderDto(val name: String, val value: String)

@Serializable data class BodyDto(val data: String? = null)

@Serializable
data class PayloadDto(
    val mimeType: String = "",
    val headers: List<HeaderDto> = emptyList(),
    val body: BodyDto? = null,
    val parts: List<PayloadDto> = emptyList(),
)

@Serializable
data class MessageDto(
    val id: String,
    val internalDate: String? = null,
    val snippet: String? = null,
    val payload: PayloadDto? = null,
)
