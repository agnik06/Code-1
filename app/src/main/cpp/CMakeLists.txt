cmake_minimum_required(VERSION 3.22.1)

project("objecttracker")

add_library(
        native-lib
        SHARED
        native-lib.cpp
        detector.cpp
)

find_library(
        log-lib
        log
)

# OpenCV
set(OpenCV_DIR
        ${CMAKE_SOURCE_DIR}/third_party/opencv/sdk/native/jni)

find_package(OpenCV REQUIRED)

include_directories(
        ${OpenCV_INCLUDE_DIRS}
)

# ONNX headers
include_directories(
        ${CMAKE_SOURCE_DIR}/third_party/onnxruntime/include
)

# Import ONNX runtime library
add_library(
        onnxruntime
        SHARED
        IMPORTED
)

set_target_properties(
        onnxruntime
        PROPERTIES IMPORTED_LOCATION
        ${CMAKE_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libonnxruntime.so
)

# Link everything
target_link_libraries(
        native-lib
        ${log-lib}
        ${OpenCV_LIBS}
        onnxruntime
)