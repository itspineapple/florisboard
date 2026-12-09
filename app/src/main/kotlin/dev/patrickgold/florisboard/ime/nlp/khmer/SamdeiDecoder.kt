/*
 * Ported to Kotlin from src/samdei_type/onnx_infer.py of https://github.com/Samdei-Labs/samdei-type
 * Copyright 2026 The Samdei Type Authors, licensed under the Apache License, Version 2.0.
 * Changed: rewritten in Kotlin for ONNX Runtime's Java API. See CREDITS.md at the project root.
 */

package dev.patrickgold.florisboard.ime.nlp.khmer

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min

/**
 * Romanized Khmer -> Khmer script with the int8 ONNX graphs of samdei/samdei-type-mini (v4.0).
 * Port of samdei_type/onnx_infer.py: same beam search and stopping rule, no word-LM rerank.
 * Pure JVM (no Android APIs), so it also runs in a desktop check.
 */
class SamdeiDecoder(encoderModel: ByteArray, decoderModel: ByteArray, vocabJson: String) : AutoCloseable {
    private val env = OrtEnvironment.getEnvironment().apply { setTelemetry(false) }
    private val enc: OrtSession
    private val dec: OrtSession
    private val srcIds: Map<String, Int>
    private val tgtChars: List<String>
    private val layers: Int
    private val heads: Int
    private val headDim: Int

    init {
        val opts = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(1)
            setInterOpNumThreads(1)
        }
        enc = env.createSession(encoderModel, opts)
        dec = env.createSession(decoderModel, opts)
        val meta = Json.parseToJsonElement(vocabJson).jsonObject
        fun vocab(key: String) = SPECIALS + meta[key]!!.jsonArray.map { it.jsonPrimitive.content }.filter { it !in SPECIALS }
        srcIds = vocab("src_vocab").withIndex().associate { (i, c) -> c to i }
        tgtChars = vocab("tgt_vocab")
        layers = meta["layers"]!!.jsonPrimitive.int
        heads = meta["heads"]!!.jsonPrimitive.int
        headDim = meta["head_dim"]!!.jsonPrimitive.int
    }

    private class Hyp(val seq: List<Int>, val score: Double)

    /** The n-best [(khmer, log probability)], ranked by log probability / length, best first. */
    fun beam(input: String, k: Int = 5, maxLen: Int = 200): List<Pair<String, Double>> {
        val chars = input.codePoints().limit(MAX_INPUT_CHARS.toLong()).toArray()
        val src = LongArray(chars.size + 1) { i ->
            if (i < chars.size) (srcIds[String(Character.toChars(chars[i]))] ?: UNK).toLong() else EOS.toLong()
        }
        val srcLen = src.size
        val crossRow = heads * srcLen * headDim
        // Cross-attention keys/values, repeated k times so every beam row has a copy.
        val cross: List<FloatArray> = OnnxTensor.createTensor(env, LongBuffer.wrap(src), longArrayOf(1, srcLen.toLong())).use { t ->
            enc.run(mapOf("src" to t)).use { res ->
                (0 until layers).flatMap { i -> listOf("xk$i", "xv$i") }.map { name ->
                    val one = (res.get(name).get() as OnnxTensor).floatBuffer
                    FloatArray(crossRow * k).also { out -> for (b in 0 until k) one.duplicate().get(out, b * crossRow, crossRow) }
                }
            }
        }
        var beams = listOf(Hyp(emptyList(), 0.0))
        var selfLen = 0
        var selfK = Array(layers) { FloatArray(0) }
        var selfV = Array(layers) { FloatArray(0) }
        val finished = mutableListOf<Triple<List<Int>, Double, Double>>() // seq, score, score / length
        for (pos in 0 until min(maxLen, 2 * srcLen + 10)) {
            val n = beams.size
            val tensors = mutableListOf<OnnxTensor>()
            fun floats(data: FloatArray, len: Int, t: Int) = OnnxTensor.createTensor(
                env, FloatBuffer.wrap(data, 0, len), longArrayOf(n.toLong(), heads.toLong(), t.toLong(), headDim.toLong()),
            ).also { tensors += it }
            val feeds = buildMap {
                put("tok", OnnxTensor.createTensor(env, LongBuffer.wrap(LongArray(n) { (beams[it].seq.lastOrNull() ?: BOS).toLong() }), longArrayOf(n.toLong())).also { tensors += it })
                put("pos", OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(pos.toLong())), longArrayOf(1)).also { tensors += it })
                for (i in 0 until layers) {
                    put("pk$i", floats(selfK[i], selfK[i].size, selfLen))
                    put("pv$i", floats(selfV[i], selfV[i].size, selfLen))
                    put("xk$i", floats(cross[2 * i], n * crossRow, srcLen))
                    put("xv$i", floats(cross[2 * i + 1], n * crossRow, srcLen))
                }
            }
            val keep = mutableListOf<Triple<Int, Int, Double>>() // beam row, token, score
            val newK: List<FloatArray>
            val newV: List<FloatArray>
            try {
                dec.run(feeds).use { res ->
                    @Suppress("UNCHECKED_CAST")
                    val logits = res.get("logits").get().value as Array<FloatArray>
                    val vocabSize = logits[0].size
                    val cand = DoubleArray(n * vocabSize)
                    for (b in 0 until n) {
                        val row = logits[b]
                        val max = row.max().toDouble()
                        val logSum = ln(row.sumOf { exp(it - max) }) + max
                        for (t in 0 until vocabSize) cand[b * vocabSize + t] = beams[b].score + row[t] - logSum
                    }
                    // Stable: equal scores keep index order, as np.argsort(kind="stable").
                    val top = cand.indices.sortedByDescending { cand[it] }.take(2 * k)
                    for (c in top) {
                        val b = c / vocabSize
                        val t = c % vocabSize
                        if (t == EOS) {
                            finished += Triple(beams[b].seq, cand[c], cand[c] / (beams[b].seq.size + 1))
                        } else if (keep.size < k) {
                            keep += Triple(b, t, cand[c])
                        }
                    }
                    fun gather(name: String): FloatArray {
                        val buf = (res.get(name).get() as OnnxTensor).floatBuffer
                        val rowLen = heads * (selfLen + 1) * headDim
                        val out = FloatArray(keep.size * rowLen)
                        keep.forEachIndexed { j, (b, _, _) ->
                            val row = buf.duplicate()
                            row.position(b * rowLen)
                            row.get(out, j * rowLen, rowLen)
                        }
                        return out
                    }
                    newK = (0 until layers).map { gather("k$it") }
                    newV = (0 until layers).map { gather("v$it") }
                }
            } finally {
                tensors.forEach { it.close() }
            }
            beams = keep.map { (b, t, s) -> Hyp(beams[b].seq + t, s) }
            selfK = newK.toTypedArray()
            selfV = newV.toTypedArray()
            selfLen++
            if (finished.size >= k && finished.map { it.second }.sortedDescending()[k - 1] >= beams.maxOf { it.score }) break
        }
        if (finished.isEmpty()) finished += Triple(beams[0].seq, beams[0].score, beams[0].score)
        return finished.sortedByDescending { it.third }.take(k).map { decode(it.first) to it.second }
    }

    private fun decode(ids: List<Int>) = buildString {
        for (i in ids) {
            if (i == EOS) break
            if (i >= SPECIALS.size) append(tgtChars[i])
        }
    }

    override fun close() {
        enc.close()
        dec.close()
    }

    companion object {
        private val SPECIALS = listOf("<pad>", "<s>", "</s>", "<unk>")
        private const val BOS = 1
        private const val EOS = 2
        private const val UNK = 3
        private const val MAX_INPUT_CHARS = 249
    }
}
