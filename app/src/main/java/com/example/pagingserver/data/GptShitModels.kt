package com.example.pagingserver.data

data class PanoramaModel(
    val headlineModel: Map<Pair<String, String>, Chain>,
    val bodyModel: Map<Pair<String, String>, Chain>,
    val headlineStart: StartModel,
    val bodyStart: StartModel
)

data class Chain(
    val tokens: List<String>,
    val weights: List<Double>
)

data class StartModel(
    val pairs: List<Pair<String, String>>,
    val weights: List<Double>
)