#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include <thread>
#include <algorithm>
#include <cstdint>
#include <android/log.h>
#include "llama.h"

#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "MiniGPT", __VA_ARGS__)
static llama_model *g_model = nullptr;
static llama_context *g_ctx = nullptr;
static std::mutex g_mutex;

static std::vector<llama_token> tokenize(const llama_vocab *vocab, const std::string &text, bool add_special) {
    std::vector<llama_token> tokens(text.size() + 16);
    int n = llama_tokenize(vocab, text.c_str(), (int)text.size(), tokens.data(), (int)tokens.size(), add_special, true);
    if (n < 0) {
        tokens.resize(-n);
        n = llama_tokenize(vocab, text.c_str(), (int)text.size(), tokens.data(), (int)tokens.size(), add_special, true);
    }
    if (n < 0) return {};
    tokens.resize(n);
    return tokens;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_minigpt_app_NativeLlama_loadModel(JNIEnv *env, jobject, jstring path, jint contextSize) {
    std::lock_guard<std::mutex> lock(g_mutex);
    const char *p = env->GetStringUTFChars(path, nullptr);
    if (g_ctx) { llama_free(g_ctx); g_ctx = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
    llama_backend_init();
    llama_model_params mp = llama_model_default_params();
    mp.n_gpu_layers = 0; // CPU baseline; portable across Android phones.
    g_model = llama_model_load_from_file(p, mp);
    env->ReleaseStringUTFChars(path, p);
    if (!g_model) { LOGE("Could not load GGUF model"); return JNI_FALSE; }
    llama_context_params cp = llama_context_default_params();
    cp.n_ctx = (uint32_t)contextSize;
    // HONOR 200 Pro (Snapdragon 8s Gen 3, 12 GB RAM) starter profile.
    // Keep the context and worker count conservative to limit memory pressure
    // and sustained heat. Tune only after measuring on the target handset.
    cp.n_batch = 256;
    cp.n_ubatch = 128;
    cp.n_threads = 5;
    cp.n_threads_batch = 5;
    g_ctx = llama_init_from_model(g_model, cp);
    if (!g_ctx) { llama_model_free(g_model); g_model = nullptr; return JNI_FALSE; }
    return JNI_TRUE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_minigpt_app_NativeLlama_generate(JNIEnv *env, jobject, jstring prompt, jint maxTokens, jfloat temperature) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_model || !g_ctx) return env->NewStringUTF("Load a model first.");
    const char *raw = env->GetStringUTFChars(prompt, nullptr);
    std::string input(raw);
    env->ReleaseStringUTFChars(prompt, raw);

    const llama_vocab *vocab = llama_model_get_vocab(g_model);
    auto tokens = tokenize(vocab, input, true);
    if (tokens.empty()) return env->NewStringUTF("Could not tokenize prompt.");

    llama_memory_clear(llama_get_memory(g_ctx), true);
    llama_batch batch = llama_batch_init(256, 0, 1);
    int pos = 0;
    for (size_t offset = 0; offset < tokens.size(); offset += 256) {
        int count = (int)std::min<size_t>(256, tokens.size() - offset);
        batch.n_tokens = count;
        for (int i = 0; i < count; ++i) {
            batch.token[i] = tokens[offset + i];
            batch.pos[i] = pos++;
            batch.n_seq_id[i] = 1;
            batch.seq_id[i][0] = 0;
            batch.logits[i] = (i == count - 1);
        }
        if (llama_decode(g_ctx, batch) != 0) {
            llama_batch_free(batch);
            return env->NewStringUTF("Prompt evaluation failed. Try a shorter conversation.");
        }
    }

    llama_sampler *sampler = llama_sampler_chain_init(llama_sampler_chain_default_params());
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(temperature > 0 ? temperature : 0.7f));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
    std::string output;
    std::vector<char> piece(256);
    for (int i = 0; i < maxTokens; ++i) {
        llama_token token = llama_sampler_sample(sampler, g_ctx, -1);
        if (llama_vocab_is_eog(vocab, token)) break;
        int n = llama_token_to_piece(vocab, token, piece.data(), (int)piece.size(), 0, true);
        if (n > 0) output.append(piece.data(), n);
        batch.n_tokens = 1;
        batch.token[0] = token;
        batch.pos[0] = pos++;
        batch.n_seq_id[0] = 1;
        batch.seq_id[0][0] = 0;
        batch.logits[0] = true;
        if (llama_decode(g_ctx, batch) != 0) break;
    }
    llama_sampler_free(sampler);
    llama_batch_free(batch);
    return env->NewStringUTF(output.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_minigpt_app_NativeLlama_unloadModel(JNIEnv *, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (g_ctx) { llama_free(g_ctx); g_ctx = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
}
