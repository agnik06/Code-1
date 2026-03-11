package com.example.myapplication

import android.content.Context
import java.io.File
import java.io.FileWriter
import java.io.BufferedWriter

class DetectionWriter(context: Context) {

    private val file: File
    private val writer: BufferedWriter

    init {
        val dir = context.getExternalFilesDir(null)
        file = File(dir, "detections.txt")
        writer = BufferedWriter(FileWriter(file, false))
    }

    fun writeDetection(
        frameId: Int,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        score: Float,
        classId: Int
    ) {
        val line = "$frameId,-1,$x,$y,$width,$height,$score,$classId,-1\n"
        writer.write(line)
    }

    fun close() {
        writer.flush()
        writer.close()
    }

    fun getFilePath(): String {
        return file.absolutePath
    }
}