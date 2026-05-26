package com.example.pagingserver.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PanoramaModel(
    @SerialName("headline_model")
    val headlineModel: Map<String, Chain>,

    @SerialName("body_model")
    val bodyModel: Map<String, Chain>,

    @SerialName("headline_start")
    val headlineStart: StartModel,

    @SerialName("body_start")
    val bodyStart: StartModel
)

@Serializable
data class Chain(
    val tokens: List<String>,
    val weights: List<Double>
)

@Serializable
data class StartModel(
    val pairs: List<String>,
    val weights: List<Double>
)