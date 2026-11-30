package com.minigpt.app

/** JNI bridge implemented in native-lib.cpp using llama.cpp. */
object NativeLlama {
    init { System.loadLibrary("minigpt") }
    external fun loadModel(modelPath: String, contextSize: Int): Boolean
    external fun generate(prompt: String, maxTokens: Int, temperature: Float): String
    external fun unloadModel()
}
