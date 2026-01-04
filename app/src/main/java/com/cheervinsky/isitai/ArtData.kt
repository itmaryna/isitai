package com.cheervinsky.isitai

import kotlinx.serialization.Serializable

@Serializable
data class ArtListResponse(
    val version: Int,
    val releaseTag: String? = null,
    val updatedAt: String,
    val baseReleaseUrl: String? = null,
    val items: List<ArtItem>
)

@Serializable
data class ArtItem(
    val id: String,
    val level: Int? = null,
    val artName: String,
    val author: String,
    val description: String? = null,
    val curiousFact: String? = null,
    val artLink: String,
    val aiLink: String
)

