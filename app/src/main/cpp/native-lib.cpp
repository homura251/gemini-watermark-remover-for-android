#include <jni.h>
#include <android/bitmap.h>

#include <array>
#include <cstdint>
#include <vector>

#include "watermark_remover.h"

namespace {

constexpr int kAlpha48Size = 48 * 48;
constexpr int kAlpha96Size = 96 * 96;

std::array<std::uint8_t, kAlpha48Size> g_alpha48{};
std::array<std::uint8_t, kAlpha96Size> g_alpha96{};
bool g_alpha_loaded = false;

void throw_illegal_state(JNIEnv* env, const char* msg) {
    jclass ex = env->FindClass("java/lang/IllegalStateException");
    if (ex) env->ThrowNew(ex, msg);
}

void throw_illegal_argument(JNIEnv* env, const char* msg) {
    jclass ex = env->FindClass("java/lang/IllegalArgumentException");
    if (ex) env->ThrowNew(ex, msg);
}

}  // namespace

extern "C" JNIEXPORT void JNICALL
Java_com_homura_geminiwatermarkremover_NativeLib_initAlphaMaps(
        JNIEnv* env,
        jobject /*thiz*/,
        jbyteArray alpha48,
        jbyteArray alpha96) {
    if (!alpha48 || !alpha96) {
        throw_illegal_argument(env, "alpha maps are null");
        return;
    }

    const jsize len48 = env->GetArrayLength(alpha48);
    const jsize len96 = env->GetArrayLength(alpha96);
    if (len48 != kAlpha48Size || len96 != kAlpha96Size) {
        throw_illegal_argument(env, "alpha map size mismatch");
        return;
    }

    env->GetByteArrayRegion(alpha48, 0, len48, reinterpret_cast<jbyte*>(g_alpha48.data()));
    env->GetByteArrayRegion(alpha96, 0, len96, reinterpret_cast<jbyte*>(g_alpha96.data()));
    g_alpha_loaded = true;
}

extern "C" JNIEXPORT void JNICALL
Java_com_homura_geminiwatermarkremover_NativeLib_removeWatermark(
        JNIEnv* env,
        jobject /*thiz*/,
        jobject bitmap) {
    if (!g_alpha_loaded) {
        throw_illegal_state(env, "alpha maps not initialized");
        return;
    }

    if (!bitmap) {
        throw_illegal_argument(env, "bitmap is null");
        return;
    }

    AndroidBitmapInfo info;
    if (AndroidBitmap_getInfo(env, bitmap, &info) != ANDROID_BITMAP_RESULT_SUCCESS) {
        throw_illegal_argument(env, "AndroidBitmap_getInfo failed");
        return;
    }

    if (info.format != ANDROID_BITMAP_FORMAT_RGBA_8888) {
        throw_illegal_argument(env, "bitmap format must be ARGB_8888");
        return;
    }

    void* pixels = nullptr;
    if (AndroidBitmap_lockPixels(env, bitmap, &pixels) != ANDROID_BITMAP_RESULT_SUCCESS || !pixels) {
        throw_illegal_argument(env, "AndroidBitmap_lockPixels failed");
        return;
    }

    gwt_android::RemoveParams params{
            .image_width = static_cast<int>(info.width),
            .image_height = static_cast<int>(info.height),
            .pixels_rgba = reinterpret_cast<std::uint8_t*>(pixels),
            .stride_bytes = static_cast<int>(info.stride),
    };

    gwt_android::remove_watermark_argb8888(params, g_alpha48.data(), g_alpha96.data());
    AndroidBitmap_unlockPixels(env, bitmap);
}
