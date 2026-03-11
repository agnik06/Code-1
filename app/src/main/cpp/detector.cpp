#include "detector.h"

void Detector::load(const char* modelPath)
{
    env = new Ort::Env(ORT_LOGGING_LEVEL_WARNING, "yolo");

    Ort::SessionOptions sessionOptions;

    sessionOptions.SetIntraOpNumThreads(1);

    sessionOptions.SetGraphOptimizationLevel(
            GraphOptimizationLevel::ORT_ENABLE_EXTENDED
    );

    session = new Ort::Session(*env, modelPath, sessionOptions);

    Ort::AllocatorWithDefaultOptions allocator;

//    inputNames.push_back(session->GetInputName(0, allocator));
//    outputNames.push_back(session->GetOutputName(0, allocator));
//    auto input_name = session->GetInputNameAllocated(0, allocator);
//    auto output_name = session->GetOutputNameAllocated(0, allocator);
//
//
//    inputNames.push_back(input_name.get());
//    outputNames.push_back(output_name.get());

    auto input_name = session->GetInputNameAllocated(0, allocator);
    auto output_name = session->GetOutputNameAllocated(0, allocator);

    inputNames.push_back(strdup(input_name.get()));
    outputNames.push_back(strdup(output_name.get()));
}

float computeIoU(const Detection& a, const Detection& b)
{
    float x1 = std::max(a.x1, b.x1);
    float y1 = std::max(a.y1, b.y1);
    float x2 = std::min(a.x2, b.x2);
    float y2 = std::min(a.y2, b.y2);

    float interArea = std::max(0.0f, x2 - x1) *
                      std::max(0.0f, y2 - y1);

    float areaA = (a.x2 - a.x1) * (a.y2 - a.y1);
    float areaB = (b.x2 - b.x1) * (b.y2 - b.y1);

    float unionArea = areaA + areaB - interArea;

    return interArea / unionArea;
}

std::vector<Detection> applyNMS(
        std::vector<Detection>& detections,
        float iouThreshold)
{

    std::vector<Detection> result;

    std::sort(
            detections.begin(),
            detections.end(),
            [](Detection& a, Detection& b){
                return a.confidence > b.confidence;
            }
    );

    std::vector<bool> removed(detections.size(), false);

    for(size_t i = 0; i < detections.size(); i++)
    {
        if(removed[i])
            continue;

        result.push_back(detections[i]);

        for(size_t j = i + 1; j < detections.size(); j++)
        {
            if(removed[j])
                continue;

            float iou =
                    computeIoU(detections[i], detections[j]);

            if(iou > iouThreshold)
                removed[j] = true;
        }
    }

    return result;
}

std::vector<Detection> Detector::detect(cv::Mat& image)
{
    std::vector<Detection> detections;

    // Resize image to model input
    cv::Mat resized;
    cv::resize(image, resized, cv::Size(640, 640));

    float scaleX=(float)image.cols / 640.0f;
    float scaleY=(float)image.rows / 640.0f;

    // Normalize pixels
    resized.convertTo(resized, CV_32F, 1.0 / 255.0);

    // Convert HWC -> CHW
    std::vector<float> inputTensor(3 * 640 * 640);

    int index = 0;

    for (int c = 0; c < 3; c++) {
        for (int y = 0; y < 640; y++) {
            for (int x = 0; x < 640; x++) {
                inputTensor[index++] =
                        resized.at<cv::Vec3f>(y, x)[c];
            }
        }
    }

    // Tensor shape
    std::array<int64_t, 4> inputShape = {1, 3, 640, 640};

    // Create ONNX tensor
    Ort::MemoryInfo memoryInfo =
            Ort::MemoryInfo::CreateCpu(
                    OrtArenaAllocator,
                    OrtMemTypeDefault
            );

    Ort::Value inputTensorOrt =
            Ort::Value::CreateTensor<float>(
                    memoryInfo,
                    inputTensor.data(),
                    inputTensor.size(),
                    inputShape.data(),
                    inputShape.size()
            );

    // Run inference
    auto outputTensor =
            session->Run(
                    Ort::RunOptions{nullptr},
                    inputNames.data(),
                    &inputTensorOrt,
                    1,
                    outputNames.data(),
                    1
            );

    // Get output pointer
    float* output =
            outputTensor[0].GetTensorMutableData<float>();

    // Parse predictions
    for (int i = 0; i < 25200; i++)
    {
        float objectness = output[i * 85 + 4];

        if (objectness < 0.4)
            continue;

        float cx = output[i * 85 + 0];
        float cy = output[i * 85 + 1];
        float w  = output[i * 85 + 2];
        float h  = output[i * 85 + 3];

        float x1 = (cx - w / 2)*scaleX;
        float y1 = (cy - h / 2)*scaleY;
        float x2 = (cx + w / 2)*scaleX;
        float y2 = (cy + h / 2)*scaleY;

        float bestScore = 0;
        int classId = -1;

        for (int c = 5; c < 85; c++)
        {
            float score = output[i * 85 + c];

            if (score > bestScore)
            {
                bestScore = score;
                classId = c - 5;
            }
        }

        float confidence = objectness * bestScore;

        if (confidence < 0.4)
            continue;

        Detection det;

        det.x1 = x1;
        det.y1 = y1;
        det.x2 = x2;
        det.y2 = y2;

        det.confidence = confidence;
        det.classId = classId;

        detections.push_back(det);
    }

//    return detections;
    std::vector<Detection> finalDetections =
            applyNMS(detections, 0.45f);

    return finalDetections;

}