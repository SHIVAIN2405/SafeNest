package com.example.safenest.ai

import android.content.Context
import android.util.Log
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.text.textclassifier.TextClassifier
import com.google.mediapipe.tasks.text.textclassifier.TextClassifierResult

/**
 * Alternative AI implementation using Google MediaPipe
 * 
 * MediaPipe Text Classifier includes pre-trained models for:
 * - Toxic content detection
 * - Sentiment analysis
 * - Topic classification
 * 
 * Use this as an alternative to TensorFlow Lite if you want
 * a ready-to-use model without training your own.
 */
class MediaPipeTextAnalyzer private constructor(private val context: Context) {

    private var textClassifier: TextClassifier? = null

    companion object {
        private const val TAG = "MediaPipeTextAnalyzer"
        private const val MODEL_FILE = "text_classifier.tflite" // MediaPipe model

        @Volatile
        private var instance: MediaPipeTextAnalyzer? = null

        fun getInstance(context: Context): MediaPipeTextAnalyzer {
            return instance ?: synchronized(this) {
                instance ?: MediaPipeTextAnalyzer(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }

    init {
        initializeClassifier()
    }

    /**
     * Initialize MediaPipe Text Classifier
     */
    private fun initializeClassifier() {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(MODEL_FILE)
                .build()

            val options = TextClassifier.TextClassifierOptions.builder()
                .setBaseOptions(baseOptions)
                .setScoreThreshold(0.0f)
                .build()

            textClassifier = TextClassifier.createFromOptions(context, options)
            Log.d(TAG, "✅ MediaPipe Text Classifier initialized")

        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to initialize MediaPipe classifier", e)
            Log.w(TAG, "To use MediaPipe: Add text_classifier.tflite to app/src/main/assets/")
            Log.w(TAG, "Download from: https://storage.googleapis.com/mediapipe-models/")
            textClassifier = null
        }
    }

    /**
     * Analyze text using MediaPipe
     * 
     * Returns categories with scores:
     * - "toxic": 0.0-1.0 (risky if > 0.5)
     * - "severe_toxic": 0.0-1.0
     * - "obscene": 0.0-1.0
     * - "threat": 0.0-1.0
     * - "insult": 0.0-1.0
     * - "identity_hate": 0.0-1.0
     */
    fun analyzeText(text: String): MediaPipeResult {
        if (textClassifier == null) {
            Log.w(TAG, "MediaPipe classifier not initialized")
            return MediaPipeResult(
                isSafe = true,
                toxicScore = 0f,
                categories = emptyMap(),
                error = "Classifier not initialized"
            )
        }

        return try {
            val result: TextClassifierResult = textClassifier!!.classify(text)
            
            // Extract classification results
            val categories = mutableMapOf<String, Float>()
            var maxScore = 0f

            result.classificationResult().classifications().forEach { classification ->
                classification.categories().forEach { category ->
                    val categoryName = category.categoryName()
                    val score = category.score()
                    categories[categoryName] = score

                    if (score > maxScore) {
                        maxScore = score
                    }
                }
            }

            // Determine if text is safe
            val toxicScore = categories["toxic"] ?: 0f
            val isSafe = toxicScore < 0.5f

            Log.d(TAG, "MediaPipe Analysis - Toxic Score: $toxicScore")
            Log.d(TAG, "Categories: $categories")

            MediaPipeResult(
                isSafe = isSafe,
                toxicScore = toxicScore,
                categories = categories,
                error = null
            )

        } catch (e: Exception) {
            Log.e(TAG, "Error during classification", e)
            MediaPipeResult(
                isSafe = true,
                toxicScore = 0f,
                categories = emptyMap(),
                error = e.message
            )
        }
    }

    /**
     * Batch analyze multiple messages
     */
    fun analyzeMessages(messages: List<String>): List<MediaPipeResult> {
        return messages.map { analyzeText(it) }
    }

    /**
     * Clean up resources
     */
    fun close() {
        textClassifier?.close()
        textClassifier = null
    }
}

/**
 * MediaPipe analysis result
 */
data class MediaPipeResult(
    val isSafe: Boolean,
    val toxicScore: Float,
    val categories: Map<String, Float>,
    val error: String?
)
