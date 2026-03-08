package com.example.objecttracker

class NativeBridge {

    init {
        System.loadLibrary("native-lib")
    }

    external fun initModel(
        modelPath: String
    )

    external fun processFrame(
        frame: ByteArray,
        width: Int,
        height: Int
    ): Array<FloatArray>

}

