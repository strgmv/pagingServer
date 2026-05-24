package com.example.pagingserver.data

import android.content.Context
import java.io.ObjectInputStream
import kotlin.math.pow
import kotlin.random.Random
import java.util.concurrent.atomic.AtomicReference
import kotlin.collections.get

/**
 * Менеджер генерации текста на основе trigram Markov модели Панорамы.
 *
 * Поддерживает:
 * - генерацию заголовков и тела статьи
 * - temperature control
 * - lazy loading модели из assets
 * - постобработку пунктуации и форматирования
 */
class PanoramaModelManagerGpt(
    private val context: Context,
    private val assetPath: String = "panorama_trigram_model.pkl"
) {

    /**
     * Кэш загруженной модели (ленивая инициализация).
     */
    private val modelRef = AtomicReference<PanoramaModel?>(null)

    /**
     * Генерирует заголовок заданной длины.
     *
     * @param length максимальное количество токенов
     * @param temperature степень случайности генерации:
     *  - 0.5–0.8 → более связный и предсказуемый текст
     *  - 1.0 → стандартное поведение
     *  - 1.2–1.5 → более хаотичная генерация
     *
     * @return сгенерированный заголовок
     */
    fun generateHeadline(length: Int, temperature: Double = 1.0): String {
        val model = getModel()
        return generate(
            model.headlineModel,
            model.headlineStart,
            length,
            temperature
        )
    }

    /**
     * Генерирует тело статьи заданной длины.
     *
     * @param length максимальное количество токенов
     * @param temperature степень случайности генерации
     *
     * @return сгенерированный текст статьи
     */
    fun generateBody(length: Int, temperature: Double = 1.0): String {
        val model = getModel()
        return generate(
            model.bodyModel,
            model.bodyStart,
            length,
            temperature
        )
    }

    /**
     * Загружает модель при первом обращении.
     * Использует кеширование для повторных вызовов.
     */
    private fun getModel(): PanoramaModel {
        return modelRef.get() ?: synchronized(this) {
            modelRef.get() ?: loadModel().also {
                modelRef.set(it)
            }
        }
    }

    /**
     * Загружает сериализованную модель из assets.
     *
     * @throws ClassCastException если структура модели не совпадает
     */
    private fun loadModel(): PanoramaModel {
        context.assets.open(assetPath).use { input ->
            ObjectInputStream(input).use { ois ->
                return ois.readObject() as PanoramaModel
            }
        }
    }

    /**
     * Основной алгоритм генерации текста.
     *
     * @param model trigram-модель (ключ → возможные переходы)
     * @param startModel распределение стартовых биграмм
     * @param maxLen максимальная длина генерации
     * @param temperature степень случайности выборки
     *
     * @return сгенерированная строка
     */
    private fun generate(
        model: Map<Pair<String, String>, Chain>,
        startModel: StartModel,
        maxLen: Int,
        temperature: Double
    ): String {

        var (a, b) = sampleStart(startModel)

        val result = StringBuilder()
        var paragraphCount = 0

        val minLen = maxLen / 2

        repeat(maxLen) {

            val key = a to b
            val entry = model[key] ?: return@repeat

            var tokens = entry.tokens
            var weights = entry.weights.toMutableList()

            // temperature scaling
            if (temperature != 1.0) {
                weights = weights.map { it.pow(1.0 / temperature) }.toMutableList()
            }

            val next = weightedPick(tokens, weights)

            // END handling
            if (next == "<END>") {
                if (result.length < minLen) return@repeat
                return@repeat
            }

            // PARAGRAPH handling
            if (next == "<PARAGRAPH>") {
                if (paragraphCount < 2) {
                    result.append("<PARAGRAPH>")
                    paragraphCount++
                }

                a = b
                b = next
                return@repeat
            } else {
                paragraphCount = 0
            }

            result.append(next).append(" ")

            a = b
            b = next
        }

        return postProcess(result.toString())
    }

    /**
     * Выбор стартовой биграммы на основе распределения обученных начал текстов.
     */
    private fun sampleStart(start: StartModel): Pair<String, String> {
        val idx = weightedIndex(start.weights)
        return start.pairs[idx]
    }

    /**
     * Выбор токена по вероятностям (weighted random).
     */
    private fun weightedPick(tokens: List<String>, weights: List<Double>): String {
        val idx = weightedIndex(weights)
        return tokens[idx]
    }

    /**
     * Возвращает индекс элемента с учетом весов.
     */
    private fun weightedIndex(weights: List<Double>): Int {
        val sum = weights.sum()
        var r = Random.nextDouble() * sum

        for (i in weights.indices) {
            r -= weights[i]
            if (r <= 0) return i
        }

        return weights.lastIndex
    }

    /**
     * Постобработка текста:
     * - убирает пробелы перед пунктуацией
     * - исправляет кавычки « »
     * - исправляет скобки ()
     * - удаляет лишние пробелы
     * - восстанавливает абзацы
     */
    private fun postProcess(text: String): String {

        var t = text

        // punctuation
        t = t.replace(Regex("\\s+([.,!?;:])"), "$1")

        // quotes « »
        t = t.replace("« ", "«")
        t = t.replace(" »", "»")

        // brackets
        t = t.replace("( ", "(")
        t = t.replace(" )", ")")

        // whitespace cleanup
        t = t.replace(Regex("\\s+"), " ")

        // restore paragraphs
        t = t.replace("<PARAGRAPH>", "\n\n")

        return t.trim()
    }
}