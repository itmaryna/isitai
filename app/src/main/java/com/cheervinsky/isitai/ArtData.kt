package com.cheervinsky.isitai

import kotlinx.serialization.Serializable

@Serializable
data class ArtListResponse(
    val version: Int,
    val updatedAt: String,
    val items: List<ArtItem>
)

@Serializable
data class ArtItem(
    val artName: String,
    val author: String,
    val artCuriousFact: String,
    val artLink: String,
    val aiLink: String,
    val comment: String? = null
)

