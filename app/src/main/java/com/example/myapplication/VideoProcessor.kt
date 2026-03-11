package com.example.objecttracker

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.widget.ImageView
import com.example.myapplication.DetectionWriter
import com.example.myapplication.TrackerWriter

class VideoProcessor(
    private val context: Context,
    private val nativeBridge: NativeBridge,
    private val imageView: ImageView,
    private val trackerWriter: TrackerWriter
) {
    private var detectionWriter: DetectionWriter? = null
    private var frameIndex: Int = 0

//    fun process(uri: Uri) {
//
//        val retriever = MediaMetadataRetriever()
//
//        retriever.setDataSource(context, uri)
//
//        detectionWriter = DetectionWriter(context)
//        frameIndex = 0
//
//        val duration =
//            retriever.extractMetadata(
//                MediaMetadataRetriever.METADATA_KEY_DURATION
//            )!!.toLong()
//
//        var time = 0L
//
//        while (time < duration * 1000) {
//
//            val frame: Bitmap? =
//                retriever.getFrameAtTime(
//                    time,
//                    MediaMetadataRetriever.OPTION_CLOSEST
//                )
//
//            if (frame != null) {
//
//                frameIndex++
//
//                processFrame(frame)
//            }
//
//            // advance ~0.5 seconds
//            time += 500000
//        }
//        detectionWriter?.close()
//
//        retriever.release()
//    }

    fun process(uri: Uri) {



            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, uri)

            detectionWriter = DetectionWriter(context)
            frameIndex = 0

            val duration =
                retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_DURATION
                )!!.toLong()

            var time = 0L

            while (time < duration * 1000) {

                val frame: Bitmap? =
                    retriever.getFrameAtTime(
                        time,
                        MediaMetadataRetriever.OPTION_CLOSEST
                    )

                if (frame != null) {

                    frameIndex++
                    processFrame(frame)
                }

                time += 500000
            }

            detectionWriter?.close()
            trackerWriter.close()
            retriever.release()


    }

    private fun drawBoxes(
        bitmap: Bitmap,
        detections: Array<FloatArray>
    ): Bitmap {

        val mutableBitmap =
            bitmap.copy(Bitmap.Config.ARGB_8888, true)

        val canvas = Canvas(mutableBitmap)

        val paint = Paint()
        paint.color = Color.RED
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f

//        for (det in detections) {
//
//            val x1 = det[0]
//            val y1 = det[1]
//            val x2 = det[2]
//            val y2 = det[3]
//
//            canvas.drawRect(x1, y1, x2, y2, paint)
//        }

//        val scaleX = bitmap.width / 640f
//        val scaleY = bitmap.height / 640f

        for (det in detections) {

//            val x1 = det[0]
//            val y1 = det[1]
//            val x2 = det[2]
//            val y2 = det[3]



            // CLIP COORDINATES BEFORE DRAWING
            val x1 = maxOf(0f, det[0])
            val y1 = maxOf(0f, det[1])
            val x2 = minOf(bitmap.width.toFloat(), det[2])
            val y2 = minOf(bitmap.height.toFloat(), det[3])

            val clippedX2 = if (x2 <= x1) x1 + 1f else x2
            val clippedY2 = if (y2 <= y1) y1 + 1f else y2

            canvas.drawRect(x1, y1, clippedX2, clippedY2, paint)
        }

        return mutableBitmap
    }

    private fun processFrame(bitmap: Bitmap) {

        val frameWidth = bitmap.width
        val frameHeight = bitmap.height

        val pixels = IntArray(frameWidth * frameHeight)

        bitmap.getPixels(
            pixels,
            0,
            frameWidth,
            0,
            0,
            frameWidth,
            frameHeight
        )

        val buffer = ByteArray(frameWidth * frameHeight * 3)

        var idx = 0

        for (p in pixels) {

            buffer[idx++] =
                ((p shr 16) and 0xFF).toByte()  // R

            buffer[idx++] =
                ((p shr 8) and 0xFF).toByte()   // G

            buffer[idx++] =
                (p and 0xFF).toByte()           // B
        }

        val boxes =
            nativeBridge.processFrame(buffer, frameWidth, frameHeight)

//        for (det in boxes) {
//
//            val x1 = det[0]
//            val y1 = det[1]
//            val x2 = det[2]
//            val y2 = det[3]
//            val score = det[4]
//            val classId = det[5].toInt()
//
//            val boxWidth = x2 - x1
//            val boxHeight = y2 - y1
//
//            detectionWriter?.writeDetection(
//                frameIndex,
//                x1,
//                y1,
//                boxWidth,
//                boxHeight,
//                score,
//                classId
//            )
//        }

        for (det in boxes) {


            val x1 = maxOf(0f, det[0])
            val y1 = maxOf(0f, det[1])
            val x2 = minOf(frameWidth.toFloat(), det[2])
            val y2 = minOf(frameHeight.toFloat(), det[3])


            val clippedX2 = if (x2 <= x1) x1 + 1f else x2
            val clippedY2 = if (y2 <= y1) y1 + 1f else y2

//            val x1 = det[0]
//            val y1 = det[1]
//            val x2 = det[2]
//            val y2 = det[3]
            val trackId = det[4].toInt()

//            val boxWidth = x2 - x1
//            val boxHeight = y2 - y1

            val boxWidth = clippedX2 - x1
            val boxHeight = clippedY2 - y1



            detectionWriter?.writeDetection(
                frameIndex,
                x1,
                y1,
                boxWidth,
                boxHeight,
                1f,
                0
            )

            println("Writing Track:")

            trackerWriter.writeTrack(
                frameIndex,
                trackId,
                x1,
                y1,
                clippedX2,
                clippedY2

            )


        }

        val annotatedFrame =
            drawBoxes(bitmap, boxes)

        // update UI
        (context as Activity).runOnUiThread {

            imageView.setImageBitmap(annotatedFrame)
        }

        println("Detections: ${boxes.size}")
    }
}

//package com.example.objecttracker
//
//import android.app.Activity
//import android.content.Context
//import android.graphics.*
//import android.media.*
//import android.net.Uri
//import android.util.Size
//import android.view.Surface
//import android.widget.ImageView
//
//class VideoProcessor(
//    private val context: Context,
//    private val nativeBridge: NativeBridge,
//    private val imageView: ImageView
//) {
//
//
//    fun process(uri: Uri) {
//
//        val extractor = MediaExtractor()
//        extractor.setDataSource(context, uri, null)
//
//        var videoTrack = -1
//
//        for (i in 0 until extractor.trackCount) {
//
//            val format = extractor.getTrackFormat(i)
//            val mime = format.getString(MediaFormat.KEY_MIME)
//
//            if (mime!!.startsWith("video/")) {
//                videoTrack = i
//                break
//            }
//        }
//
//        extractor.selectTrack(videoTrack)
//
//        val format = extractor.getTrackFormat(videoTrack)
//        val mime = format.getString(MediaFormat.KEY_MIME)!!
//
//        val width = format.getInteger(MediaFormat.KEY_WIDTH)
//        val height = format.getInteger(MediaFormat.KEY_HEIGHT)
//
//        val imageReader =
//            ImageReader.newInstance(width, height,
//                ImageFormat.YUV_420_888, 2)
//
//        val codec = MediaCodec.createDecoderByType(mime)
//
//        codec.configure(format, imageReader.surface, null, 0)
//        codec.start()
//
//        val bufferInfo = MediaCodec.BufferInfo()
//
//        var isEOS = false
//
//        while (true) {
//
//            if (!isEOS) {
//
//                val inputBufferId = codec.dequeueInputBuffer(10000)
//
//                if (inputBufferId >= 0) {
//
//                    val inputBuffer = codec.getInputBuffer(inputBufferId)!!
//                    val sampleSize = extractor.readSampleData(inputBuffer, 0)
//
//                    if (sampleSize < 0) {
//
//                        codec.queueInputBuffer(
//                            inputBufferId,
//                            0,
//                            0,
//                            0,
//                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
//                        )
//
//                        isEOS = true
//                    } else {
//
//                        codec.queueInputBuffer(
//                            inputBufferId,
//                            0,
//                            sampleSize,
//                            extractor.sampleTime,
//                            0
//                        )
//
//                        extractor.advance()
//                    }
//                }
//            }
//
//            val outputBufferId =
//                codec.dequeueOutputBuffer(bufferInfo, 10000)
//
//            if (outputBufferId >= 0) {
//
//                codec.releaseOutputBuffer(outputBufferId, true)
//
////                val image = imageReader.acquireLatestImage()
////
////                if (image != null) {
////
////                    val bitmap = yuvToRgb(image)
////
////                    processFrame(bitmap)
////
////                    image.close()
////                }
//
//                val image = imageReader.acquireLatestImage()
//
//                if (image != null) {
//
//                    val bitmap = imageToBitmapSafe(image)
//
//                    image.close()
//
//                    processFrame(bitmap)
//                }
//            }
//
//            if (bufferInfo.flags and
//                MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
//                break
//            }
//        }
//
//        codec.stop()
//        codec.release()
//        extractor.release()
//    }
//
//    private fun processFrame(bitmap: Bitmap) {
//
//        val width = bitmap.width
//        val height = bitmap.height
//
//        val pixels = IntArray(width * height)
//        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
//
//        val buffer = ByteArray(width * height * 3)
//
//        var idx = 0
//
//        for (p in pixels) {
//
//            buffer[idx++] = ((p shr 16) and 0xFF).toByte()
//            buffer[idx++] = ((p shr 8) and 0xFF).toByte()
//            buffer[idx++] = (p and 0xFF).toByte()
//        }
//
//        val boxes =
//            nativeBridge.processFrame(buffer, width, height)
//
//        val annotated = drawBoxes(bitmap, boxes)
//
//        (context as Activity).runOnUiThread {
//            imageView.setImageBitmap(annotated)
//        }
//    }
//
//    private fun drawBoxes(
//        bitmap: Bitmap,
//        detections: Array<FloatArray>
//    ): Bitmap {
//
//        val mutable =
//            bitmap.copy(Bitmap.Config.ARGB_8888, true)
//
//        val canvas = Canvas(mutable)
//
//        val paint = Paint()
//        paint.color = Color.RED
//        paint.strokeWidth = 6f
//        paint.style = Paint.Style.STROKE
//
//        val scaleX = bitmap.width / 640f
//        val scaleY = bitmap.height / 640f
//
//        for (det in detections) {
//
//            val x1 = det[0] * scaleX
//            val y1 = det[1] * scaleY
//            val x2 = det[2] * scaleX
//            val y2 = det[3] * scaleY
//
//            canvas.drawRect(x1, y1, x2, y2, paint)
//        }
//
//        return mutable
//    }
//
////    private fun yuvToRgb(image: Image): Bitmap {
////
////        val yBuffer = image.planes[0].buffer
////        val uBuffer = image.planes[1].buffer
////        val vBuffer = image.planes[2].buffer
////
////        val ySize = yBuffer.remaining()
////        val uSize = uBuffer.remaining()
////        val vSize = vBuffer.remaining()
////
////        val nv21 = ByteArray(ySize + uSize + vSize)
////
////        yBuffer.get(nv21, 0, ySize)
////        vBuffer.get(nv21, ySize, vSize)
////        uBuffer.get(nv21, ySize + vSize, uSize)
////
////        val yuvImage =
////            YuvImage(nv21, ImageFormat.NV21,
////                image.width, image.height, null)
////
////        val out = java.io.ByteArrayOutputStream()
////
////        yuvImage.compressToJpeg(
////            Rect(0, 0, image.width, image.height),
////            100,
////            out
////        )
////
////        val bytes = out.toByteArray()
////
////        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
////    }
//
//
//    private fun imageToBitmapSafe(image: Image): Bitmap {
//
//        val width = image.width
//        val height = image.height
//
//        val yPlane = image.planes[0].buffer
//        val uPlane = image.planes[1].buffer
//        val vPlane = image.planes[2].buffer
//
//        val ySize = yPlane.remaining()
//        val uSize = uPlane.remaining()
//        val vSize = vPlane.remaining()
//
//        val nv21 = ByteArray(ySize + uSize + vSize)
//
//        yPlane.get(nv21, 0, ySize)
//        vPlane.get(nv21, ySize, vSize)
//        uPlane.get(nv21, ySize + vSize, uSize)
//
//        val yuvImage = YuvImage(
//            nv21,
//            ImageFormat.NV21,
//            width,
//            height,
//            null
//        )
//
//        val out = java.io.ByteArrayOutputStream()
//
//        yuvImage.compressToJpeg(
//            Rect(0, 0, width, height),
//            100,
//            out
//        )
//
//        val bytes = out.toByteArray()
//
//        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
//    }
//
//
//}

//package com.example.objecttracker
//
//import android.app.Activity
//import android.content.Context
//import android.graphics.*
//import android.media.*
//import android.net.Uri
//import android.os.Handler
//import android.os.Looper
//import android.widget.ImageView
//import java.nio.ByteBuffer
//
//class VideoProcessor(
//    private val context: Context,
//    private val nativeBridge: NativeBridge,
//    private val imageView: ImageView
//) {
//
//    fun process(uri: Uri) {
//
//        Thread {
//
//            val extractor = MediaExtractor()
//            extractor.setDataSource(context, uri, null)
//
//            var videoTrack = -1
//            var format: MediaFormat? = null
//
//            for (i in 0 until extractor.trackCount) {
//                val f = extractor.getTrackFormat(i)
//                val mime = f.getString(MediaFormat.KEY_MIME)
//
//                if (mime!!.startsWith("video/")) {
//                    videoTrack = i
//                    format = f
//                    break
//                }
//            }
//
//            if (videoTrack == -1) return@Thread
//
//            extractor.selectTrack(videoTrack)
//
//            val mime = format!!.getString(MediaFormat.KEY_MIME)!!
//
//            val width = format.getInteger(MediaFormat.KEY_WIDTH)
//            val height = format.getInteger(MediaFormat.KEY_HEIGHT)
//
//            val codec = MediaCodec.createDecoderByType(mime)
//
//            val imageReader =
//                ImageReader.newInstance(
//                    width,
//                    height,
//                    ImageFormat.YUV_420_888,
//                    2
//                )
//
//            codec.configure(format, imageReader.surface, null, 0)
//            codec.start()
//
//            val bufferInfo = MediaCodec.BufferInfo()
//
//            imageReader.setOnImageAvailableListener({
//
//                val image = it.acquireLatestImage() ?: return@setOnImageAvailableListener
//
//                val rgbBuffer = yuvToRgb(image)
//
//                val boxes =
//                    nativeBridge.processFrame(rgbBuffer, width, height)
//
//                val bitmap =
//                    Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
//
//                bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(rgbBuffer))
//
//                val annotated =
//                    drawBoxes(bitmap, boxes)
//
//                (context as Activity).runOnUiThread {
//
//                    imageView.setImageBitmap(annotated)
//                }
//
//                image.close()
//
//            }, Handler(Looper.getMainLooper()))
//
//            decodeLoop(codec, extractor, bufferInfo)
//
//            codec.stop()
//            codec.release()
//            extractor.release()
//
//        }.start()
//    }
//
//    private fun decodeLoop(
//        codec: MediaCodec,
//        extractor: MediaExtractor,
//        bufferInfo: MediaCodec.BufferInfo
//    ) {
//
//        var inputEOS = false
//        val TIMEOUT = 10000L
//
//        while (true) {
//
//            if (!inputEOS) {
//
//                val inputIndex = codec.dequeueInputBuffer(TIMEOUT)
//
//                if (inputIndex >= 0) {
//
//                    val buffer = codec.getInputBuffer(inputIndex)!!
//
//                    val sampleSize =
//                        extractor.readSampleData(buffer, 0)
//
//                    if (sampleSize < 0) {
//
//                        codec.queueInputBuffer(
//                            inputIndex,
//                            0,
//                            0,
//                            0,
//                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
//                        )
//
//                        inputEOS = true
//                    } else {
//
//                        codec.queueInputBuffer(
//                            inputIndex,
//                            0,
//                            sampleSize,
//                            extractor.sampleTime,
//                            0
//                        )
//
//                        extractor.advance()
//                    }
//                }
//            }
//
//            val outputIndex =
//                codec.dequeueOutputBuffer(bufferInfo, TIMEOUT)
//
//            if (outputIndex >= 0) {
//
//                codec.releaseOutputBuffer(outputIndex, true)
//
//                if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
//                    break
//                }
//            }
//        }
//    }
//
//    private fun drawBoxes(
//        bitmap: Bitmap,
//        detections: Array<FloatArray>
//    ): Bitmap {
//
//        val mutable =
//            bitmap.copy(Bitmap.Config.ARGB_8888, true)
//
//        val canvas = Canvas(mutable)
//
//        val paint = Paint().apply {
//
//            color = Color.RED
//            strokeWidth = 6f
//            style = Paint.Style.STROKE
//        }
//
//        val scaleX = bitmap.width / 640f
//        val scaleY = bitmap.height / 640f
//
//        for (det in detections) {
//
//            val x1 = det[0] * scaleX
//            val y1 = det[1] * scaleY
//            val x2 = det[2] * scaleX
//            val y2 = det[3] * scaleY
//
//            canvas.drawRect(x1, y1, x2, y2, paint)
//        }
//
//        return mutable
//    }
//
//    private fun yuvToRgb(image: Image): ByteArray {
//
//        val width = image.width
//        val height = image.height
//
//        val yBuffer = image.planes[0].buffer
//        val uBuffer = image.planes[1].buffer
//        val vBuffer = image.planes[2].buffer
//
//        val ySize = yBuffer.remaining()
//        val uSize = uBuffer.remaining()
//        val vSize = vBuffer.remaining()
//
//        val nv21 =
//            ByteArray(ySize + uSize + vSize)
//
//        yBuffer.get(nv21, 0, ySize)
//        vBuffer.get(nv21, ySize, vSize)
//        uBuffer.get(nv21, ySize + vSize, uSize)
//
//        val out = ByteArray(width * height * 4)
//
//        var yp = 0
//        var uvp = width * height
//
//        for (j in 0 until height) {
//
//            var u = 0
//            var v = 0
//
//            for (i in 0 until width) {
//
//                val y = (0xff and nv21[yp].toInt()) - 16
//
//                if (i % 2 == 0) {
//
//                    v = (0xff and nv21[uvp++].toInt()) - 128
//                    u = (0xff and nv21[uvp++].toInt()) - 128
//                }
//
//                var r = (1.164f * y + 1.596f * v).toInt()
//                var g = (1.164f * y - 0.813f * v - 0.391f * u).toInt()
//                var b = (1.164f * y + 2.018f * u).toInt()
//
//                r = r.coerceIn(0, 255)
//                g = g.coerceIn(0, 255)
//                b = b.coerceIn(0, 255)
//
//                val base = yp * 4
//
//                out[base] = r.toByte()
//                out[base + 1] = g.toByte()
//                out[base + 2] = b.toByte()
//                out[base + 3] = 255.toByte()
//
//                yp++
//            }
//        }
//
//        return out
//    }
//}


//package com.example.objecttracker
//
//import android.app.Activity
//import android.content.Context
//import android.media.*
//import android.net.Uri
//import android.os.Handler
//import android.os.Looper
//import android.widget.ImageView
//import android.graphics.*
//import java.nio.ByteBuffer
//
//class VideoProcessor(
//    private val context: Context,
//    private val nativeBridge: NativeBridge,
//    private val imageView: ImageView
//) {
//
//    fun process(uri: Uri) {
//
//        val extractor = MediaExtractor()
//        extractor.setDataSource(context, uri, null)
//
//        var videoTrack = -1
//        var format: MediaFormat? = null
//
//        for (i in 0 until extractor.trackCount) {
//
//            val f = extractor.getTrackFormat(i)
//            val mime = f.getString(MediaFormat.KEY_MIME)
//
//            if (mime!!.startsWith("video/")) {
//                videoTrack = i
//                format = f
//                break
//            }
//        }
//
//        extractor.selectTrack(videoTrack)
//
//        val mime = format!!.getString(MediaFormat.KEY_MIME)!!
//
//        val width = format.getInteger(MediaFormat.KEY_WIDTH)
//        val height = format.getInteger(MediaFormat.KEY_HEIGHT)
//
//        val imageReader =
//            ImageReader.newInstance(
//                width,
//                height,
//                ImageFormat.YUV_420_888,
//                2
//            )
//
//        val codec =
//            MediaCodec.createDecoderByType(mime)
//
//        codec.configure(format, imageReader.surface, null, 0)
//        codec.start()
//
//        val bufferInfo = MediaCodec.BufferInfo()
//
//        imageReader.setOnImageAvailableListener({
//
//            val image = it.acquireLatestImage() ?: return@setOnImageAvailableListener
//
//            val rgbBuffer = yuvToRgb(image)
//
//            val boxes =
//                nativeBridge.processFrame(rgbBuffer, width, height)
//
//            val bitmap =
//                Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
//
//            bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(rgbBuffer))
//
//            val annotated =
//                drawBoxes(bitmap, boxes)
//
//            (context as Activity).runOnUiThread {
//
//                imageView.setImageBitmap(annotated)
//            }
//
//            image.close()
//
//        }, Handler(Looper.getMainLooper()))
//
//        decodeLoop(codec, extractor, bufferInfo)
//    }
//
//    private fun decodeLoop(
//        codec: MediaCodec,
//        extractor: MediaExtractor,
//        bufferInfo: MediaCodec.BufferInfo
//    ) {
//
//        var inputEOS = false
//        val TIMEOUT = 10000L
//
//        while (true) {
//
//            if (!inputEOS) {
//
//                val inputIndex =
//                    codec.dequeueInputBuffer(TIMEOUT)
//
//                if (inputIndex >= 0) {
//
//                    val buffer =
//                        codec.getInputBuffer(inputIndex)!!
//
//                    val sampleSize =
//                        extractor.readSampleData(buffer, 0)
//
//                    if (sampleSize < 0) {
//
//                        codec.queueInputBuffer(
//                            inputIndex,
//                            0,
//                            0,
//                            0,
//                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
//                        )
//
//                        inputEOS = true
//                    }
//                    else {
//
//                        codec.queueInputBuffer(
//                            inputIndex,
//                            0,
//                            sampleSize,
//                            extractor.sampleTime,
//                            0
//                        )
//
//                        extractor.advance()
//                    }
//                }
//            }
//
//            val outputIndex =
//                codec.dequeueOutputBuffer(bufferInfo, TIMEOUT)
//
//            if (outputIndex >= 0) {
//
//                codec.releaseOutputBuffer(outputIndex, true)
//
//                if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0)
//                    break
//            }
//        }
//    }
//
//    private fun drawBoxes(
//        bitmap: Bitmap,
//        detections: Array<FloatArray>
//    ): Bitmap {
//
//        val mutable =
//            bitmap.copy(Bitmap.Config.ARGB_8888, true)
//
//        val canvas = Canvas(mutable)
//
//        val paint = Paint()
//
//        paint.color = Color.RED
//        paint.style = Paint.Style.STROKE
//        paint.strokeWidth = 6f
//
//        val scaleX = bitmap.width / 640f
//        val scaleY = bitmap.height / 640f
//
//        for (det in detections) {
//
//            val x1 = det[0] * scaleX
//            val y1 = det[1] * scaleY
//            val x2 = det[2] * scaleX
//            val y2 = det[3] * scaleY
//
//            canvas.drawRect(x1, y1, x2, y2, paint)
//        }
//
//        return mutable
//    }
//
////    private fun yuvToRgb(image: Image): ByteArray {
////
////        val yBuffer = image.planes[0].buffer
////        val uBuffer = image.planes[1].buffer
////        val vBuffer = image.planes[2].buffer
////
////        val ySize = yBuffer.remaining()
////        val uSize = uBuffer.remaining()
////        val vSize = vBuffer.remaining()
////
////        val nv21 = ByteArray(ySize + uSize + vSize)
////
////        yBuffer.get(nv21, 0, ySize)
////        vBuffer.get(nv21, ySize, vSize)
////        uBuffer.get(nv21, ySize + vSize, uSize)
////
////        return nv21
////    }
//
//    private fun yuvToRgb(image: Image): ByteArray {
//
//        val width = image.width
//        val height = image.height
//
//        val yPlane = image.planes[0]
//        val uPlane = image.planes[1]
//        val vPlane = image.planes[2]
//
//        val yBuffer = yPlane.buffer
//        val uBuffer = uPlane.buffer
//        val vBuffer = vPlane.buffer
//
//        val yRowStride = yPlane.rowStride
//        val uvRowStride = uPlane.rowStride
//        val uvPixelStride = uPlane.pixelStride
//
//        val rgb = ByteArray(width * height * 3)
//
//        var index = 0
//
//        for (j in 0 until height) {
//
//            val yRow = j * yRowStride
//            val uvRow = (j / 2) * uvRowStride
//
//            for (i in 0 until width) {
//
//                val y = yBuffer.get(yRow + i).toInt() and 0xff
//
//                val uvOffset = uvRow + (i / 2) * uvPixelStride
//
//                val u = uBuffer.get(uvOffset).toInt() and 0xff
//                val v = vBuffer.get(uvOffset).toInt() and 0xff
//
//                val yf = y - 16
//                val uf = u - 128
//                val vf = v - 128
//
//                var r = (1.164f * yf + 1.596f * vf).toInt()
//                var g = (1.164f * yf - 0.813f * vf - 0.391f * uf).toInt()
//                var b = (1.164f * yf + 2.018f * uf).toInt()
//
//                r = r.coerceIn(0, 255)
//                g = g.coerceIn(0, 255)
//                b = b.coerceIn(0, 255)
//
//                rgb[index++] = r.toByte()
//                rgb[index++] = g.toByte()
//                rgb[index++] = b.toByte()
//            }
//        }
//
//        return rgb
//    }
//}



