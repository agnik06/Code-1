#pragma once

#include <vector>
#include <opencv2/opencv.hpp>
#include <onnxruntime_cxx_api.h>

struct Detection {

    float x1;
    float y1;
    float x2;
    float y2;

    float confidence;
    int classId;
};

class Detector {

public:

    void load(const char* modelPath);

    std::vector<Detection> detect(cv::Mat& image);

private:

    Ort::Env* env;
    Ort::Session* session;

    std::vector<const char*> inputNames;
    std::vector<const char*> outputNames;
};