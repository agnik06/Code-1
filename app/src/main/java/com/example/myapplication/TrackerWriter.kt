package com.example.myapplication

import android.content.Context
import java.io.File
import java.io.FileWriter
import java.io.BufferedWriter

class TrackerWriter(context: Context) {

    private val file: File
    private val writer: BufferedWriter

    init {
        val dir = context.getExternalFilesDir(null)
        file = File(dir, "tracker_dump.txt")
        writer = BufferedWriter(FileWriter(file, false))
        println("Tracker file path:"+file.absolutePath)
    }

    fun writeTrack(
        frameId: Int,
        trackId: Int,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float
    ) {

        val width = x2 - x1
        val height = y2 - y1

        val line = "$frameId,$trackId,$x1,$y1,$width,$height,1,-1,-1\n"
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