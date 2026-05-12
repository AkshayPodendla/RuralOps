package com.example.ro.ml

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.max

class WasteClassifier(
    context: Context,
    modelFileName: String = MODEL_FILE_NAME,
    labelsFileName: String = LABELS_FILE_NAME
) : AutoCloseable {

    private val appContext = context.applicationContext
    private val interpreter = Interpreter(loadModel(modelFileName))
    private val labels = loadLabels(labelsFileName)

    private val inputTensor = interpreter.getInputTensor(0)
    private val inputShape = inputTensor.shape()
    private val inputDataType = inputTensor.dataType()
    private val inputHeight = inputShape[1]
    private val inputWidth = inputShape[2]
    private val inputChannels = inputShape[3]

    private val outputTensor = interpreter.getOutputTensor(0)
    private val outputShape = outputTensor.shape()
    private val outputDataType = outputTensor.dataType()
    private val outputClassCount = outputShape.last()

    fun classify(bitmap: Bitmap): WastePrediction {
        require(inputChannels == 3) {
            "Expected a 3-channel image model, but model input shape is ${inputShape.contentToString()}"
        }

        val input = bitmap.toModelInput()
        val scores = FloatArray(outputClassCount)

        when (outputDataType) {
            DataType.FLOAT32 -> {
                val output = Array(1) { FloatArray(outputClassCount) }
                interpreter.run(input, output)
                output[0].copyInto(scores)
            }
            DataType.UINT8 -> {
                val output = Array(1) { ByteArray(outputClassCount) }
                interpreter.run(input, output)
                output[0].forEachIndexed { index, value ->
                    scores[index] = (value.toInt() and 0xFF) / 255f
                }
            }
            else -> error("Unsupported model output type: $outputDataType")
        }

        val bestIndex = scores.indices.maxByOrNull { scores[it] } ?: 0
        val label = labels.getOrNull(bestIndex) ?: "class_$bestIndex"
        return WastePrediction(label = label, confidence = scores[bestIndex])
    }

    private fun Bitmap.toModelInput(): ByteBuffer {
        val resized = Bitmap.createScaledBitmap(this, inputWidth, inputHeight, true)
        val bytesPerChannel = when (inputDataType) {
            DataType.FLOAT32 -> 4
            DataType.UINT8 -> 1
            else -> error("Unsupported model input type: $inputDataType")
        }
        val buffer = ByteBuffer.allocateDirect(1 * inputWidth * inputHeight * inputChannels * bytesPerChannel)
            .order(ByteOrder.nativeOrder())

        val pixels = IntArray(inputWidth * inputHeight)
        resized.getPixels(pixels, 0, inputWidth, 0, 0, inputWidth, inputHeight)

        for (pixel in pixels) {
            val red = (pixel shr 16) and 0xFF
            val green = (pixel shr 8) and 0xFF
            val blue = pixel and 0xFF

            when (inputDataType) {
                DataType.FLOAT32 -> {
                    buffer.putFloat(red / 255f)
                    buffer.putFloat(green / 255f)
                    buffer.putFloat(blue / 255f)
                }
                DataType.UINT8 -> {
                    buffer.put(red.toByte())
                    buffer.put(green.toByte())
                    buffer.put(blue.toByte())
                }
                else -> Unit
            }
        }

        buffer.rewind()
        return buffer
    }

    private fun loadModel(modelFileName: String): MappedByteBuffer {
        val descriptor = appContext.assets.openFd(modelFileName)
        FileInputStream(descriptor.fileDescriptor).use { input ->
            return input.channel.map(
                FileChannel.MapMode.READ_ONLY,
                descriptor.startOffset,
                descriptor.declaredLength
            )
        }
    }

    private fun loadLabels(labelsFileName: String): List<String> {
        return runCatching {
            appContext.assets.open(labelsFileName).bufferedReader().useLines { lines ->
                lines.map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toList()
            }
        }.getOrElse {
            DEFAULT_LABELS
        }
    }

    override fun close() {
        interpreter.close()
    }

    companion object {
        const val MODEL_FILE_NAME = "waste_classifier.tflite"
        const val LABELS_FILE_NAME = "waste_labels.txt"

        private val DEFAULT_LABELS = listOf(
            "plastic",
            "paper",
            "metal",
            "glass",
            "organic",
            "mixed",
            "dirty",
            "cardboard",
            "wood",
            "textile",
            "rubber"
        )
    }
}

data class WastePrediction(
    val label: String,
    val confidence: Float
)
