package com.example.cameravideofbo

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Surface
import java.io.IOException

class CameraManager(
    private val context: Context,
    private val surfaceTexture: SurfaceTexture
) {
    private val TAG = "CameraManager"

    // 相机相关属性
    private val cameraManager: android.hardware.camera2.CameraManager
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var backgroundThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null
    private var cameraPreviewSurface: Surface? = null

    // 相机ID
    private var cameraId: String = ""

    // 构造函数初始化
    init {
        this.cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as android.hardware.camera2.CameraManager
    }

    fun startCameraPreview() {
        try {
            Log.d(TAG, "Starting camera preview")
            
            // 启动后台线程
            startBackgroundThread()
            
            // 获取相机ID
            cameraId = getCameraId()
            
            // 打开相机
            openCamera(cameraId)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting camera preview: ${e.message}", e)
            throw IOException("Failed to start camera preview", e)
        }
    }

    // 获取相机ID（默认使用后置相机）
    private fun getCameraId(): String {
        try {
            val cameraIds = cameraManager.cameraIdList
            for (id in cameraIds) {
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                if (facing == CameraCharacteristics.LENS_FACING_BACK) {
                    return id
                }
            }
            // 如果没有后置相机，返回第一个相机ID
            if (cameraIds.isNotEmpty()) {
                return cameraIds[0]
            }
            throw IOException("No camera available")
        } catch (e: Exception) {
            Log.e(TAG, "Error getting camera ID: ${e.message}", e)
            throw IOException("Failed to get camera ID", e)
        }
    }

    // 打开相机
    private fun openCamera(cameraId: String) {
        try {
            Log.d(TAG, "Opening camera: $cameraId")
            
            // 检查相机权限
            if (context.checkSelfPermission(android.Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
                Log.e(TAG, "Camera permission not granted")
                throw IOException("Camera permission not granted")
            }
            
            // 配置SurfaceTexture
            surfaceTexture.setDefaultBufferSize(1280, 720) // 设置合适的预览尺寸
            cameraPreviewSurface = Surface(surfaceTexture)
            
            // 打开相机
            cameraManager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        Log.d(TAG, "Camera opened successfully")
                        cameraDevice = camera
                        // 创建相机预览会话
                        createCameraPreviewSession()
                    }
                    
                    override fun onDisconnected(camera: CameraDevice) {
                        Log.e(TAG, "Camera disconnected")
                        camera.close()
                        cameraDevice = null
                    }
                    
                    override fun onError(camera: CameraDevice, error: Int) {
                        Log.e(TAG, "Camera error: $error")
                        camera.close()
                        cameraDevice = null
                    }
                },
                backgroundHandler
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error opening camera: ${e.message}", e)
            throw IOException("Failed to open camera", e)
        }
    }

    // 创建相机预览会话
    private fun createCameraPreviewSession() {
        try {
            val localCamera = cameraDevice ?: run {
                Log.e(TAG, "Camera device is null when creating preview session")
                return
            }
            
            // 创建预览请求构建器
            val captureRequestBuilder = localCamera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
            
            // 设置SurfaceTexture作为相机输出目标
            captureRequestBuilder.addTarget(cameraPreviewSurface!!)
            
            // 创建预览请求
            val captureRequest = captureRequestBuilder.build()
            
            // 创建相机捕获会话
            val localSurface = cameraPreviewSurface
            if (localSurface != null) {
                localCamera.createCaptureSession(
                    listOf(localSurface),
                    object : CameraCaptureSession.StateCallback() {
                        override fun onConfigured(session: CameraCaptureSession) {
                            if (localCamera != cameraDevice) {
                                return
                            }
                            
                            try {
                                captureSession = session
                                // 设置预览请求
                                session.setRepeatingRequest(captureRequest, null, backgroundHandler)
                                Log.d(TAG, "Camera preview session configured successfully")
                            } catch (e: CameraAccessException) {
                                Log.e(TAG, "Error setting repeating request: ${e.message}", e)
                            }
                        }
                        
                        override fun onConfigureFailed(session: CameraCaptureSession) {
                            Log.e(TAG, "Failed to configure camera capture session")
                        }
                    },
                    backgroundHandler
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error creating camera preview session: ${e.message}", e)
        }
    }

    // 启动后台线程
    private fun startBackgroundThread() {
        backgroundThread = HandlerThread("CameraBackground")
        backgroundThread?.start()
        backgroundThread?.looper?.let {
            backgroundHandler = Handler(it)
        }
    }

    // 停止后台线程
    private fun stopBackgroundThread() {
        backgroundThread?.quitSafely()
        try {
            backgroundThread?.join()
            backgroundThread = null
            backgroundHandler = null
        } catch (e: InterruptedException) {
            Log.e(TAG, "Error joining background thread: ${e.message}", e)
        }
    }

    // 关闭相机
    private fun closeCamera() {
        try {
            // 停止相机预览
            captureSession?.stopRepeating()
            captureSession?.close()
            captureSession = null
            
            // 关闭相机设备
            cameraDevice?.close()
            cameraDevice = null
            
            // 释放Surface
            cameraPreviewSurface?.release()
            cameraPreviewSurface = null
            
            Log.d(TAG, "Camera closed successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error closing camera: ${e.message}", e)
        }
    }

    // 停止相机预览
    fun stopCameraPreview() {
        try {
            Log.d(TAG, "Stopping camera preview")
            closeCamera()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping camera preview: ${e.message}", e)
        }
    }

    // 释放资源
    fun release() {
        try {
            Log.d(TAG, "Releasing camera manager resources")
            
            // 停止相机预览
            closeCamera()
            
            // 停止后台线程
            stopBackgroundThread()
            
            Log.d(TAG, "Camera manager resources released successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing camera manager resources: ${e.message}", e)
        }
    }
}