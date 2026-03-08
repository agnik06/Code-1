#include <jni.h>
#include <vector>
#include <opencv2/opencv.hpp>
#include "detector.h"

Detector detector;

extern "C"
JNIEXPORT jobjectArray JNICALL
Java_com_example_objecttracker_NativeBridge_processFrame(
        JNIEnv* env,
        jobject,
        jbyteArray frame,
        jint width,
        jint height)
{

    // Convert Java byte array to C++ pointer
    jbyte* frameData = env->GetByteArrayElements(frame, 0);

    // Create OpenCV image from the frame buffer
    cv::Mat image(height, width, CV_8UC3, frameData);

    // Run detector
    std::vector<Detection> detections = detector.detect(image);

    int numBoxes = detections.size();

    // Create Java array to return results
    jobjectArray arr =
            env->NewObjectArray(
                    numBoxes,
                    env->FindClass("[F"),
                    0
            );

    for(int i = 0; i < numBoxes; i++)
    {

        jfloatArray box = env->NewFloatArray(5);

        float values[5] = {
                detections[i].x1,
                detections[i].y1,
                detections[i].x2,
                detections[i].y2,
                (float)detections[i].classId
        };

        env->SetFloatArrayRegion(box, 0, 5, values);

        env->SetObjectArrayElement(arr, i, box);
    }

    // Release JNI memory
    env->ReleaseByteArrayElements(frame, frameData, 0);

    return arr;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_example_objecttracker_NativeBridge_initModel(
        JNIEnv* env,
        jobject,
        jstring modelPath)
{

    const char* path = env->GetStringUTFChars(modelPath, 0);

    detector.load(path);

    env->ReleaseStringUTFChars(modelPath, path);
}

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