#pragma once

#include <cstdint>

namespace gwt_android {

struct RemoveParams {
    int image_width;
    int image_height;
    std::uint8_t* pixels_rgba;
    int stride_bytes;
};

void remove_watermark_argb8888(
        const RemoveParams& params,
        const std::uint8_t* alpha48_u8,
        const std::uint8_t* alpha96_u8
);

}  // namespace gwt_android
