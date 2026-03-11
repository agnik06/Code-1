#include <jni.h>
#include <vector>
#include <opencv2/opencv.hpp>
#include <Eigen/Dense>
#include <android/log.h>
#include "detector.h"
#include "OCSort.hpp"
using namespace std;






#define LOG_TAG "TrackerDump"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

Detector detector;
static ocsort::OCSort tracker(0.3f, 60, 1, 0.6f, 5, "iou", 0.2f, true);

extern "C"
JNIEXPORT jobjectArray JNICALL
Java_com_example_objecttracker_NativeBridge_processFrame(
        JNIEnv* env,
        jobject,
        jbyteArray frame,
        jint width,
        jint height)
{
    jbyte* frameData = env->GetByteArrayElements(frame, nullptr);



//    cv::Mat image(height, width, CV_8UC3, frameData);
//    cv::Mat rgbImage;
//    cv::cvtColor(image, rgbImage, cv::COLOR_BGR2RGB);

//    cv::Mat image(height, width, CV_8UC4, frameData);
//    cv::Mat rgbImage;
//    cv::cvtColor(image, rgbImage, cv::COLOR_RGBA2RGB);

//    std::vector<Detection> detections = detector.detect(rgbImage);

    cv::Mat image(height, width, CV_8UC3, frameData);

    std::vector<Detection> detections = detector.detect(image);

    int detCount = 0;
    for (const auto& d : detections) {
        if (d.classId == 0) detCount++;
    }

    if (detCount == 0)
    {
        env->ReleaseByteArrayElements(frame, frameData, JNI_ABORT);
        return env->NewObjectArray(0, env->FindClass("[F"), nullptr);
    }

    Eigen::Matrix<float, Eigen::Dynamic, 5> det_matrix(detCount, 5);
    int rowIdx = 0;
    for (const auto& d : detections)
    {
        if (d.classId == 0) {
            det_matrix.row(rowIdx) << d.x1, d.y1, d.x2, d.y2, d.confidence;
            rowIdx++;
        }
    }

    Eigen::Matrix<float, 2, 1> img_info;
    img_info << height, width;

    std::vector<Eigen::RowVectorXf> tracks = tracker.update(det_matrix, img_info, img_info);

    int numBoxes = static_cast<int>(tracks.size());
    jclass floatArrayClass = env->FindClass("[F");
    jobjectArray arr = env->NewObjectArray(numBoxes, floatArrayClass, nullptr);

    for (int i = 0; i < numBoxes; i++)
    {
        jfloatArray box = env->NewFloatArray(5);

        float x1 = std::max(0.0f, tracks[i](0));
        float y1 = std::max(0.0f, tracks[i](1));
        float x2 = std::min((float)width, tracks[i](2));
        float y2 = std::min((float)height, tracks[i](3));

        // Ensure x2 > x1 and y2 > y1
        if (x2 <= x1) x2 = x1 + 1;
        if (y2 <= y1) y2 = y1 + 1;


        float values[5] = {
                tracks[i](0),  //x1
                tracks[i](1),  //y1
                tracks[i](2),  //x2
                tracks[i](3),  //y2 from tracker
                tracks[i](4)
        };

        LOGI("Track ID: %f, BBox: [%f, %f, %f, %f]", values[4], values[0], values[1], values[2], values[3]);



        env->SetFloatArrayRegion(box, 0, 5, values);
        env->SetObjectArrayElement(arr, i, box);
        env->DeleteLocalRef(box);
    }

    env->ReleaseByteArrayElements(frame, frameData, JNI_ABORT);

    return arr;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_example_objecttracker_NativeBridge_initModel(
        JNIEnv* env,
        jobject,
        jstring modelPath)
{
    const char* path = env->GetStringUTFChars(modelPath, nullptr);
    detector.load(path);




    env->ReleaseStringUTFChars(modelPath, path);
}







//#include <jni.h>
//#include <vector>
//#include <opencv2/opencv.hpp>
//#include <Eigen/Dense>
//#include "detector.h"
//#include "OCSort.hpp"
//
//Detector detector;
//static ocsort::OCSort tracker(0.6f,60,1,0.6f,5,"iou",0.2f,true);
//
//extern "C"
//JNIEXPORT jobjectArray JNICALL
//Java_com_example_objecttracker_NativeBridge_processFrame(
//        JNIEnv* env,
//        jobject,
//        jbyteArray frame,
//        jint width,
//        jint height)
//{
//    // Convert Java byte array to C++ pointer
//    jbyte* frameData = env->GetByteArrayElements(frame, 0);
//
//    // Create OpenCV image
//    cv::Mat image(height, width, CV_8UC3, frameData);
//
//    // Run detector
//    std::vector<Detection> detections = detector.detect(image);
//
//    // Convert detections → Eigen matrix for OC-SORT
//    std::vector<std::vector<float>> dets;
//
//    for (auto &d : detections)
//    {
//        if (d.classId != 0)   // track only persons
//            continue;
//
//        dets.push_back({
//                               d.x1,
//                               d.y1,
//                               d.x2,
//                               d.y2,
//                               d.confidence
//                       });
//    }
//
//    int detCount = dets.size();
//
//    Eigen::Matrix<float, Eigen::Dynamic, Eigen::Dynamic> det_matrix(detCount, 5);
//
//    for (int i = 0; i < detCount; i++)
//    {
//        for (int j = 0; j < 5; j++)
//        {
//            det_matrix(i, j) = dets[i][j];
//        }
//    }
//
//    Eigen::Matrix<float,2,1> img_info;
//    img_info << height, width;
//
//    Eigen::Matrix<float,2,1> img_size;
//    img_size << height, width;
//
//    // Run tracker
//    auto tracks = tracker.update(det_matrix, img_info, img_size);
//
//    int numBoxes = tracks.size();
//
//    // Create Java array
//    jobjectArray arr =
//            env->NewObjectArray(
//                    numBoxes,
//                    env->FindClass("[F"),
//                    0
//            );
//
//    for(int i = 0; i < numBoxes; i++)
//    {
//        jfloatArray box = env->NewFloatArray(5);
//
//        float values[5] = {
//                tracks,
//                tracks,
//                tracks,
//                tracks,
//                tracks
//        };
//
//
//        env->SetFloatArrayRegion(box, 0, 5, values);
//        env->SetObjectArrayElement(arr, i, box);
//    }
//
//    env->ReleaseByteArrayElements(frame, frameData, 0);
//
//    return arr;
//}
//
//extern "C"
//JNIEXPORT void JNICALL
//Java_com_example_objecttracker_NativeBridge_initModel(
//        JNIEnv* env,
//        jobject,
//        jstring modelPath)
//{
//    const char* path = env->GetStringUTFChars(modelPath, 0);
//
//    detector.load(path);
//
//    env->ReleaseStringUTFChars(modelPath, path);
//}


//#include <jni.h>
//#include <vector>
//#include <opencv2/opencv.hpp>
//#include "detector.h"
//
//Detector detector;
//
//extern "C"
//JNIEXPORT jobjectArray JNICALL
//Java_com_example_objecttracker_NativeBridge_processFrame(
//        JNIEnv* env,
//        jobject,
//        jbyteArray frame,
//        jint width,
//        jint height)
//{
//
//    // Convert Java byte array to C++ pointer
//    jbyte* frameData = env->GetByteArrayElements(frame, 0);
//
//    // Create OpenCV image from the frame buffer
//    cv::Mat image(height, width, CV_8UC3, frameData);
//
//    // Run detector
//    std::vector<Detection> detections = detector.detect(image);
//
//
//    for (auto &d : detections)
//    {
//        // optional: only track persons
//        if (d.classId != 0)
//            continue;
//
//        dets.push_back({
//                               d.x1,
//                               d.y1,
//                               d.x2,
//                               d.y2,
//                               d.confidence
//                       });
//    }
//
//
//    int numBoxes = detections.size();
//
//    // Create Java array to return results
//    jobjectArray arr =
//            env->NewObjectArray(
//                    numBoxes,
//                    env->FindClass("[F"),
//                    0
//            );
//
//    for(int i = 0; i < numBoxes; i++)
//    {
//
//        jfloatArray box = env->NewFloatArray(5);
//
//        float values[5] = {
//                detections[i].x1,
//                detections[i].y1,
//                detections[i].x2,
//                detections[i].y2,
//                (float)detections[i].confidence
//        };
//
//        env->SetFloatArrayRegion(box, 0, 5, values);
//
//        env->SetObjectArrayElement(arr, i, box);
//    }
//
//    // Release JNI memory
//    env->ReleaseByteArrayElements(frame, frameData, 0);
//
//    return arr;
//}
//
//extern "C"
//JNIEXPORT void JNICALL
//Java_com_example_objecttracker_NativeBridge_initModel(
//        JNIEnv* env,
//        jobject,
//        jstring modelPath)
//{
//
//    const char* path = env->GetStringUTFChars(modelPath, 0);
//
//    detector.load(path);
//
//    env->ReleaseStringUTFChars(modelPath, path);
//}

//#include <jni.h>
//#include <vector>
//#include <opencv2/opencv.hpp>
//#include "detector.h"
//
//Detector detector;
//
//extern "C"
//JNIEXPORT jobjectArray JNICALL
//Java_com_example_objecttracker_NativeBridge_processFrame(
//        JNIEnv* env,
//        jobject,
//        jbyteArray frame,
//        jint width,
//        jint height)
//{
//
//    jbyte* frameData = env->GetByteArrayElements(frame, NULL);
//
//    // Create OpenCV image
//    cv::Mat image(height, width, CV_8UC3, frameData);
//
//    // Run detector
//    std::vector<Detection> detections = detector.detect(image);
//
//    int numBoxes = detections.size();
//
//    jclass floatArrayClass = env->FindClass("[F");
//
//    jobjectArray arr =
//            env->NewObjectArray(numBoxes, floatArrayClass, NULL);
//
//    for (int i = 0; i < numBoxes; i++)
//    {
//
//        jfloatArray box = env->NewFloatArray(5);
//
//        float values[5] =
//                {
//                        detections[i].x1,
//                        detections[i].y1,
//                        detections[i].x2,
//                        detections[i].y2,
//                        (float)detections[i].classId
//                };
//
//        env->SetFloatArrayRegion(box, 0, 5, values);
//
//        env->SetObjectArrayElement(arr, i, box);
//
//        env->DeleteLocalRef(box);
//    }
//
//    env->ReleaseByteArrayElements(frame, frameData, JNI_ABORT);
//
//    return arr;
//}
//
//extern "C"
//JNIEXPORT void JNICALL
//Java_com_example_objecttracker_NativeBridge_initModel(
//        JNIEnv* env,
//        jobject,
//        jstring modelPath)
//{
//
//    const char* path = env->GetStringUTFChars(modelPath, 0);
//
//    detector.load(path);
//
//    env->ReleaseStringUTFChars(modelPath, path);
//}