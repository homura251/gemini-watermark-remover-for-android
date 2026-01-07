#include "watermark_remover.h"

#include <algorithm>
#include <cmath>

namespace gwt_android {
namespace {

inline std::uint8_t clamp_u8(float v) {
    v = std::max(0.0f, std::min(255.0f, v));
    return static_cast<std::uint8_t>(v + 0.5f);
}

inline bool is_large(int w, int h) {
    // Upstream rule: 1024x1024 is Small; Large when BOTH > 1024.
    return w > 1024 && h > 1024;
}

}  // namespace

void remove_watermark_argb8888(
        const RemoveParams& params,
        const std::uint8_t* alpha48_u8,
        const std::uint8_t* alpha96_u8) {
    if (!params.pixels_rgba || !alpha48_u8 || !alpha96_u8) return;
    if (params.image_width <= 0 || params.image_height <= 0) return;

    const bool large = is_large(params.image_width, params.image_height);
    const int logo_size = large ? 96 : 48;
    const int margin = large ? 64 : 32;
    const std::uint8_t* alpha_map = large ? alpha96_u8 : alpha48_u8;
    const int alpha_stride = logo_size;

    const int x = params.image_width - margin - logo_size;
    const int y = params.image_height - margin - logo_size;

    int x1 = std::max(0, x);
    int y1 = std::max(0, y);
    int x2 = std::min(params.image_width, x + logo_size);
    int y2 = std::min(params.image_height, y + logo_size);
    if (x1 >= x2 || y1 >= y2) return;

    const float alpha_threshold = 0.002f;
    const float max_alpha = 0.99f;
    constexpr float logo_value = 255.0f;

    for (int row = y1; row < y2; ++row) {
        std::uint8_t* out_row = params.pixels_rgba + row * params.stride_bytes;

        const int a_row = row - y;
        const int a_row_offset = a_row * alpha_stride;

        for (int col = x1; col < x2; ++col) {
            const int a_col = col - x;
            const std::uint8_t alpha_u8 = alpha_map[a_row_offset + a_col];

            const float alpha = std::min(alpha_u8 / 255.0f, max_alpha);
            if (alpha < alpha_threshold) continue;

            const float one_minus_alpha = 1.0f - alpha;

            std::uint8_t* px = out_row + col * 4;
            const float r = static_cast<float>(px[0]);
            const float g = static_cast<float>(px[1]);
            const float b = static_cast<float>(px[2]);
            const std::uint8_t a = px[3];

            const float r0 = (r - alpha * logo_value) / one_minus_alpha;
            const float g0 = (g - alpha * logo_value) / one_minus_alpha;
            const float b0 = (b - alpha * logo_value) / one_minus_alpha;

            px[0] = clamp_u8(r0);
            px[1] = clamp_u8(g0);
            px[2] = clamp_u8(b0);
            px[3] = a;
        }
    }
}

}  // namespace gwt_android
