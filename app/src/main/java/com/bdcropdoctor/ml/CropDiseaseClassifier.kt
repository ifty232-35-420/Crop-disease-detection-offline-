package com.bdcropdoctor.ml

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.Tensor
import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp
import kotlin.math.roundToInt

class CropDiseaseClassifier(
    private val context: Context,
    private val modelFile: String = "crop_disease_model.tflite",
    private val labelsFile: String = "labels.txt",
    private val defaultSize: Int = 160,
    private val extraModelFile: String? = null,
    private val extraWeight: Float = 0.5f
) : Closeable {

    private var interpreter: Interpreter? = null
    private var extraInterpreter: Interpreter? = null
    private var labels: List<String> = emptyList()
    private var inputWidth = defaultSize
    private var inputHeight = defaultSize
    private var inputDataType = DataType.FLOAT32
    private var inputScale = 1f
    private var inputZeroPoint = 0
    private var inputBuffer: ByteBuffer? = null
    private var pixelBuffer: IntArray? = null

    val isReady: Boolean
        get() = interpreter != null && labels.isNotEmpty()

    init {
        runCatching {
            val engine = buildInterpreter(modelFile)
            val inputTensor = engine.getInputTensor(0)
            val shape = inputTensor.shape()
            if (shape.size >= 4) {
                inputHeight = shape[1]
                inputWidth = shape[2]
            }
            inputDataType = inputTensor.dataType()
            val quantization = inputTensor.quantizationParams()
            inputScale = quantization.scale.takeIf { it > 0f } ?: 1f
            inputZeroPoint = quantization.zeroPoint
            val labelList = context.assets.open(labelsFile).bufferedReader().use { reader ->
                reader.readLines().map { it.trim() }.filter { it.isNotEmpty() }
            }
            interpreter = engine
            labels = labelList
            if (extraModelFile != null) {
                extraInterpreter = runCatching { buildInterpreter(extraModelFile!!) }.getOrNull()
            }
        }.onFailure {
            interpreter?.close()
            interpreter = null
            labels = emptyList()
        }
    }

    fun classify(bitmap: Bitmap, topK: Int = 5): List<Prediction> {
        val engine = interpreter ?: return emptyList()
        if (labels.isEmpty()) return emptyList()

        val outputTensor = engine.getOutputTensor(0)
        val classCount = outputTensor.shape().lastOrNull() ?: return emptyList()
        if (classCount <= 0) return emptyList()

        val views = buildViews(bitmap)
        val engines = listOfNotNull(engine, extraInterpreter)
        val accumulated = FloatArray(classCount)
        var used = 0
        for (view in views) {
            for ((index, model) in engines.withIndex()) {
                val raw = runInference(model, outputTensor, classCount, view) ?: continue
                val scores = if (needsSoftmax(raw)) softmax(raw) else raw
                val weight = when {
                    engines.size == 1 -> 1f
                    index == 0 -> 1f - extraWeight
                    else -> extraWeight
                }
                for (i in scores.indices) accumulated[i] += scores[i] * weight
            }
            used++
        }
        if (used == 0) return emptyList()
        for (i in accumulated.indices) accumulated[i] /= used.toFloat()

        return accumulated
            .mapIndexed { index, score ->
                Prediction(labels.getOrElse(index) { "class_$index" }, score)
            }
            .sortedByDescending { it.confidence }
            .take(topK)
    }

    private fun runInference(
        engine: Interpreter,
        outputTensor: Tensor,
        classCount: Int,
        bitmap: Bitmap
    ): FloatArray? {
        val input = preprocess(bitmap)
        return when (outputTensor.dataType()) {
            DataType.FLOAT32 -> {
                val output = Array(1) { FloatArray(classCount) }
                runCatching { engine.run(input, output) }.getOrElse { return null }
                output[0]
            }
            DataType.UINT8, DataType.INT8 -> {
                val output = Array(1) { ByteArray(classCount) }
                runCatching { engine.run(input, output) }.getOrElse { return null }
                dequantize(
                    output[0],
                    outputTensor.quantizationParams(),
                    outputTensor.dataType() == DataType.INT8
                )
            }
            else -> null
        }
    }

    private fun buildViews(bitmap: Bitmap): List<Bitmap> {
        val views = ArrayList<Bitmap>(5)
        views.add(bitmap)
        // Center crop handles photos where the leaf is small in frame.
        val crop = centerCrop(bitmap, 0.82f)
        if (crop !== bitmap) views.add(crop)
        // Horizontal flip gives cheap robustness to orientation.
        val flipped = flipHorizontal(bitmap)
        views.add(flipped)
        // Tight crop for distant/whole-plant shots.
        val tight = centerCrop(bitmap, 0.68f)
        if (tight !== bitmap && tight !== crop) views.add(tight)
        return views
    }

    private fun centerCrop(bitmap: Bitmap, fraction: Float): Bitmap {
        val f = fraction.coerceIn(0.4f, 1f)
        if (f >= 0.999f) return bitmap
        val cropW = (bitmap.width * f).toInt().coerceAtLeast(1)
        val cropH = (bitmap.height * f).toInt().coerceAtLeast(1)
        val left = ((bitmap.width - cropW) / 2).coerceAtLeast(0)
        val top = ((bitmap.height - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(bitmap, left, top, cropW, cropH)
    }

    private fun flipHorizontal(bitmap: Bitmap): Bitmap {
        val matrix = android.graphics.Matrix().apply { preScale(-1f, 1f) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun preprocess(bitmap: Bitmap): ByteBuffer {
        val bytesPerChannel = if (inputDataType == DataType.FLOAT32) 4 else 1
        val required = inputWidth * inputHeight * 3 * bytesPerChannel
        val buffer = inputBuffer?.takeIf { it.capacity() == required }
            ?: ByteBuffer.allocateDirect(required)
                .order(ByteOrder.nativeOrder())
                .also { inputBuffer = it }
        buffer.clear()
        val pixels = pixelBuffer?.takeIf { it.size == inputWidth * inputHeight }
            ?: IntArray(inputWidth * inputHeight).also { pixelBuffer = it }
        val scaled = if (bitmap.width == inputWidth && bitmap.height == inputHeight) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(bitmap, inputWidth, inputHeight, true)
        }
        scaled.getPixels(pixels, 0, inputWidth, 0, 0, inputWidth, inputHeight)
        for (pixel in pixels) {
            val red = (pixel shr 16) and 0xFF
            val green = (pixel shr 8) and 0xFF
            val blue = pixel and 0xFF
            when (inputDataType) {
                DataType.FLOAT32 -> {
                    buffer.putFloat(red.toFloat())
                    buffer.putFloat(green.toFloat())
                    buffer.putFloat(blue.toFloat())
                }
                DataType.UINT8 -> {
                    buffer.put(red.toByte())
                    buffer.put(green.toByte())
                    buffer.put(blue.toByte())
                }
                DataType.INT8 -> {
                    buffer.put(quantize(red))
                    buffer.put(quantize(green))
                    buffer.put(quantize(blue))
                }
                else -> return buffer
            }
        }
        buffer.rewind()
        if (scaled !== bitmap) scaled.recycle()
        return buffer
    }

    private fun quantize(value: Int): Byte {
        val quantized = (value / inputScale + inputZeroPoint).roundToInt().coerceIn(-128, 127)
        return quantized.toByte()
    }

    private fun dequantize(
        values: ByteArray,
        params: Tensor.QuantizationParams,
        signed: Boolean
    ): FloatArray {
        val scale = params.scale.takeIf { it > 0f } ?: 1f
        val zeroPoint = params.zeroPoint
        return FloatArray(values.size) { index ->
            val raw = if (signed) values[index].toInt() else values[index].toInt() and 0xFF
            (raw - zeroPoint) * scale
        }
    }

    private fun needsSoftmax(values: FloatArray): Boolean {
        if (values.isEmpty()) return false
        var sum = 0f
        var negative = false
        for (value in values) {
            if (value < 0f) negative = true
            sum += value
        }
        return negative || sum < 0.99f || sum > 1.01f
    }

    private fun softmax(values: FloatArray): FloatArray {
        val max = values.maxOrNull() ?: 0f
        val exps = FloatArray(values.size) { exp((values[it] - max).toDouble()).toFloat() }
        val sum = exps.sum()
        return if (sum <= 0f) FloatArray(values.size) else FloatArray(values.size) { exps[it] / sum }
    }

    private fun buildInterpreter(file: String): Interpreter {
        val modelBytes = context.assets.open(file).use { it.readBytes() }
        val modelBuffer = ByteBuffer.allocateDirect(modelBytes.size)
            .order(ByteOrder.nativeOrder())
            .apply {
                put(modelBytes)
                rewind()
            }
        return Interpreter(
            modelBuffer,
            Interpreter.Options().apply { setNumThreads(workerThreads()) }
        )
    }

    private fun workerThreads(): Int {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val limit = if (manager?.isLowRamDevice == true) 2 else 4
        return Runtime.getRuntime().availableProcessors().coerceIn(1, limit)
    }

    override fun close() {
        interpreter?.close()
        interpreter = null
        extraInterpreter?.close()
        extraInterpreter = null
        inputBuffer = null
        pixelBuffer = null
    }
}
