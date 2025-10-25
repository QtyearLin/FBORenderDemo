package com.example.cameravideofbo

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.os.Bundle
import android.util.Log
import android.view.View
import android.opengl.GLSurfaceView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.io.IOException

class MainActivity : AppCompatActivity() {
    private val TAG = "MainActivity"
    private val CAMERA_PERMISSION_REQUEST = 1001
    
    private lateinit var glSurfaceView: GLSurfaceView
    private lateinit var renderer: CameraRenderer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 初始化GLSurfaceView
        glSurfaceView = findViewById(R.id.gl_surface_view)
        
        // 请求相机权限
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) 
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, 
                    arrayOf(Manifest.permission.CAMERA), CAMERA_PERMISSION_REQUEST)
        } else {
            // 已获得权限，初始化渲染器
            initializeRenderer()
        }
        
        // 添加FloatingActionButton点击事件
        val fab: FloatingActionButton = findViewById(R.id.fab)
        fab.setOnClickListener {
            toggleRenderMode()
        }
        
        // 添加加载视频按钮点击事件
        findViewById<View>(R.id.btn_load_video).setOnClickListener {
            // 加载本地视频的逻辑可以在这里实现
        }
    }

    private fun initializeRenderer() {
        // 设置OpenGL ES版本
        glSurfaceView.setEGLContextClientVersion(2)
        
        // 初始化渲染器
        renderer = CameraRenderer(this, object : CameraRenderer.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture?) {
                // 当SurfaceTexture可用时，开始相机预览
                try {
                    renderer.startCameraPreview()
                } catch (e: IOException) {
                    Log.e(TAG, "Failed to start camera preview: ${e.message}")
                }
            }
        })
        
        glSurfaceView.setRenderer(renderer)
        
        // 设置为连续渲染模式以实现实时相机预览
        glSurfaceView.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // 获得权限，初始化渲染器
                initializeRenderer()
            } else {
                // 权限被拒绝，显示提示
                Log.e(TAG, "Camera permission denied")
            }
        }
    }
    
    // 添加渲染模式切换功能
    private fun toggleRenderMode() {
        if (glSurfaceView.renderMode == GLSurfaceView.RENDERMODE_CONTINUOUSLY) {
            glSurfaceView.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
        } else {
            glSurfaceView.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
        Log.d(TAG, "Render mode toggled to: ${if (glSurfaceView.renderMode == GLSurfaceView.RENDERMODE_CONTINUOUSLY) "CONTINUOUSLY" else "WHEN_DIRTY"}")
    }

    // 渲染器和相机预览生命周期管理

    override fun onPause() {
        super.onPause()
        if (::renderer.isInitialized) {
            renderer.stopCameraPreview()
        }
        glSurfaceView.onPause()
    }

    override fun onResume() {
        super.onResume()
        glSurfaceView.onResume()
        if (::renderer.isInitialized && ContextCompat.checkSelfPermission(this, 
                Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            try {
                renderer.startCameraPreview()
            } catch (e: IOException) {
                Log.e(TAG, "Failed to start camera preview on resume: ${e.message}")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::renderer.isInitialized) {
            renderer.stopCameraPreview()
            renderer.release()
        }
    }
}