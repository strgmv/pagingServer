package com.example.pagingserver.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.DataInputStream
import kotlin.math.pow
import kotlin.random.Random

private const val END_PENALTY = 0.25f

/**
 * Менеджер trigram моделей ИА Панорама.
 *
 * Поддерживает:
 * - headline model
 * - body model
 * - trigram generation
 * - bigram fallback
 * - temperature
 * - paragraph formatting
 *
 * Файлы должны лежать в assets:
 *
 * headline_model.bin
 * headline_vocab.json
 * headline_meta.json
 *
 * body_model.bin
 * body_vocab.json
 * body_meta.json
 */
class PanoramaModelManagerGpt(
    private val context: Context
) {

    // ------------------------------------------------
    // PUBLIC API
    // ------------------------------------------------

    /**
     * Генерирует заголовок.
     *
     * @param length Максимальное число токенов.
     * @param temperature Креативность.
     */
    fun generateHeadline(
        length: Int = 24,
        temperature: Float = 0.8f
    ): String {

        return headlineModel.generate(
            length = length,
            temperature = temperature
        )
    }

    /**
     * Генерирует текст статьи.
     *
     * @param length Максимальное число токенов.
     * @param temperature Креативность.
     */
    fun generateBody(
        length: Int = 300,
        temperature: Float = 0.9f
    ): String {

        return bodyModel.generate(
            length = length,
            temperature = temperature
        )
    }

    // ------------------------------------------------
    // LAZY MODELS
    // ------------------------------------------------

    private val headlineModel by lazy {
        loadModel("headline")
    }

    private val bodyModel by lazy {
        loadModel("body")
    }

    // ------------------------------------------------
    // LOAD MODEL
    // ------------------------------------------------

    private fun loadModel(
        prefix: String
    ): NGramModel {

        val vocab = loadVocab(
            "${prefix}_vocab.json"
        )

        val meta = loadMeta(
            "${prefix}_meta.json"
        )

        val trigrams =
            HashMap<Long, List<WeightedToken>>()

        val bigrams =
            HashMap<Int, List<WeightedToken>>()

        context.assets.open(
            "${prefix}_model.bin"
        ).use { raw ->

            val input = DataInputStream(
                BufferedInputStream(raw)
            )

            // ----------------------------------------
            // TRIGRAMS
            // ----------------------------------------

            val trigramCount =
                input.readIntLE()

            repeat(trigramCount) {

                val key = input.readLongLE()

                val count = input.readIntLE()

                val values =
                    ArrayList<WeightedToken>(count)

                repeat(count) {

                    val token =
                        input.readIntLE()

                    val weight =
                        input.readFloatLE()

                    values += WeightedToken(
                        token,
                        weight
                    )
                }

                trigrams[key] = values
            }

            // ----------------------------------------
            // BIGRAMS
            // ----------------------------------------

            val bigramCount =
                input.readIntLE()

            repeat(bigramCount) {

                val key =
                    input.readIntLE()

                val count =
                    input.readIntLE()

                val values =
                    ArrayList<WeightedToken>(count)

                repeat(count) {

                    val token =
                        input.readIntLE()

                    val weight =
                        input.readFloatLE()

                    values += WeightedToken(
                        token,
                        weight
                    )
                }

                bigrams[key] = values
            }
        }

        return NGramModel(
            idToToken = vocab,
            trigrams = trigrams,
            bigrams = bigrams,
            startId = meta.startId,
            endId = meta.endId
        )
    }

    // ------------------------------------------------
    // LOAD JSON
    // ------------------------------------------------

    private fun loadVocab(
        file: String
    ): Map<Int, String> {

        val text = context.assets
            .open(file)
            .bufferedReader()
            .use { it.readText() }

        val raw = Json.decodeFromString<
                Map<String, String>
                >(text)

        return raw.mapKeys {
            it.key.toInt()
        }
    }

    private fun loadMeta(
        file: String
    ): Meta {

        val text = context.assets
            .open(file)
            .bufferedReader()
            .use { it.readText() }

        return Json.decodeFromString(text)
    }

    // ------------------------------------------------
    // MODEL
    // ------------------------------------------------

    private class NGramModel(
        private val idToToken: Map<Int, String>,
        private val trigrams: Map<Long, List<WeightedToken>>,
        private val bigrams: Map<Int, List<WeightedToken>>,
        private val startId: Int,
        private val endId: Int
    ) {

        fun generate(
            length: Int,
            temperature: Float
        ): String {

            val result =
                ArrayList<Int>(length)

            var a = startId

            val startValues =
                bigrams[a]
                    ?: return ""

            var b = weightedChoice(
                startValues,
                temperature
            )

            result += b

            while (result.size < length) {

                val key =
                    packKey(a, b)

                var values =
                    trigrams[key]

                // fallback

                if (values == null) {
                    values = bigrams[b]
                }

                if (values == null) {
                    break
                }

                val next =
                    weightedChoice(
                        values,
                        temperature
                    )

                if (next == endId) {
                    break
                }

                result += next

                a = b
                b = next
            }

            return decode(result)
        }

        // --------------------------------------------
        // DECODE
        // --------------------------------------------

        private fun decode(
            ids: List<Int>
        ): String {

            val noSpaceBefore = setOf(
                ".", ",", "!", "?",
                ";", ":", "»", ")"
            )

            val noSpaceAfter = setOf(
                "«", "("
            )

            val builder = StringBuilder()

            for (id in ids) {

                val token =
                    idToToken[id]
                        ?: continue

                if (token == "<PAR>") {

                    builder.append("\n\n")

                    continue
                }

                if (builder.isEmpty()) {

                    builder.append(token)

                    continue
                }

                if (token in noSpaceBefore) {

                    builder.append(token)

                    continue
                }

                val last =
                    builder.last()

                if (
                    last == '«' ||
                    last == '('
                ) {

                    builder.append(token)

                    continue
                }

                builder
                    .append(' ')
                    .append(token)
            }

            return builder.toString()
        }

        // --------------------------------------------
        // SAMPLING
        // --------------------------------------------

        private fun weightedChoice(
            values: List<WeightedToken>,
            temperature: Float
        ): Int {

            val adjusted =
                FloatArray(values.size)

            var total = 0f

            for (i in values.indices) {

                var w =
                    values[i]
                        .weight
                        .pow(1f / temperature)


                if (values[i].token == endId) {
                    w *= END_PENALTY
                }

                adjusted[i] = w

                total += w
            }

            var r =
                Random.nextFloat() * total

            for (i in values.indices) {

                r -= adjusted[i]

                if (r <= 0f) {
                    return values[i].token
                }
            }

            return values.last().token
        }

        private fun packKey(
            a: Int,
            b: Int
        ): Long {

            return (
                    (a.toLong() shl 32)
                            or
                            (b.toLong() and 0xffffffffL)
                    )
        }
    }

    // ------------------------------------------------
    // DATA
    // ------------------------------------------------

    @Serializable
    private data class Meta(
        val trigram_offset: Long,
        val bigram_offset: Long,
        val vocab_size: Int,
        val start_id: Int,
        val end_id: Int,
        val max_next: Int
    ) {
        val startId get() = start_id
        val endId get() = end_id
    }

    private data class WeightedToken(
        val token: Int,
        val weight: Float
    )

    // ------------------------------------------------
    // LITTLE ENDIAN HELPERS
    // ------------------------------------------------

    private fun DataInputStream
            .readIntLE(): Int {

        return Integer.reverseBytes(
            readInt()
        )
    }

    private fun DataInputStream
            .readLongLE(): Long {

        return java.lang.Long.reverseBytes(
            readLong()
        )
    }

    private fun DataInputStream
            .readFloatLE(): Float {

        return Float.fromBits(
            readIntLE()
        )
    }
}