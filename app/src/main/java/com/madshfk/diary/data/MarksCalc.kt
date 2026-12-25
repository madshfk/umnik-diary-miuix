package com.madshfk.diary.data

import kotlin.math.ceil

fun markNumeric(mark: String): Double? =
    mark.trim().replace(',', '.').toDoubleOrNull()

fun isRiskMark(mark: String): Boolean {
    val t = mark.trim().lowercase()
    val n = markNumeric(mark)
    if (n != null) return n < 3.0
    if (t.isEmpty()) return false
    return t == "н" || t == "н/а" || t == "на" || t == "н.а" || t == "нб" ||
        t == "не был" || t == "не была" || t == "отсутствовал" || t.startsWith("н/")
}

fun effectiveWeights(marks: List<String>, weights: List<Double>): List<Double> =
    if (weights.size == marks.size) weights.map { if (it.isNaN() || it <= 0.0) 1.0 else it }
    else marks.map { 1.0 }

fun weightedAverage(marks: List<String>, weights: List<Double> = emptyList()): Double? {
    val ws = effectiveWeights(marks, weights)
    var sum = 0.0
    var weightSum = 0.0
    marks.forEachIndexed { index, mark ->
        val value = markNumeric(mark) ?: return@forEachIndexed
        val weight = ws.getOrElse(index) { 1.0 }
        sum += value * weight
        weightSum += weight
    }
    return if (weightSum > 0.0) sum / weightSum else null
}

fun weightedSum(marks: List<String>, weights: List<Double> = emptyList()): Pair<Double, Double> {
    val ws = effectiveWeights(marks, weights)
    var sum = 0.0
    var weightSum = 0.0
    marks.forEachIndexed { index, mark ->
        val value = markNumeric(mark) ?: return@forEachIndexed
        val weight = ws.getOrElse(index) { 1.0 }
        sum += value * weight
        weightSum += weight
    }
    return sum to weightSum
}

/**
 * Минимальное количество новых оценок [targetValue] (вес 1), чтобы средний балл
 * стал не ниже [threshold]. Возвращает 0, если уже достаточно, и null, если недостижимо.
 */
fun marksNeededFor(totalSum: Double, totalWeight: Double, targetValue: Double, threshold: Double): Int? {
    if (totalWeight <= 0.0) return null
    val deficit = threshold * totalWeight - totalSum
    if (deficit <= 0.0) return 0
    val perMark = targetValue - threshold
    if (perMark <= 0.0) return null
    return ceil(deficit / perMark).toInt().coerceAtLeast(0)
}

fun hasNonUnitWeights(weights: List<Double>): Boolean =
    weights.any { !it.isNaN() && it > 0.0 && kotlin.math.abs(it - 1.0) > 0.001 }
