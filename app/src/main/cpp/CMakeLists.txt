cmake_minimum_required(VERSION 3.22.1)
project(gemini_watermark)

add_library(
        gemini_watermark
        SHARED
        native-lib.cpp
        watermark_remover.cpp
)

find_library(log-lib log)
find_library(android-lib android)
find_library(jnigraphics-lib jnigraphics)

target_compile_features(gemini_watermark PRIVATE cxx_std_17)

target_link_libraries(
        gemini_watermark
        ${log-lib}
        ${android-lib}
        ${jnigraphics-lib}
)
