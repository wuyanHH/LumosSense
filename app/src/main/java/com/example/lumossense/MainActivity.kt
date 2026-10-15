package com.example.lumossense

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.lumossense.ui.screens.MainScreen
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.LumosSenseTheme
import com.example.lumossense.viewmodel.FlashlightMode
import com.example.lumossense.viewmodel.FlashlightViewModel

/**
 * 趣味手电筒主窗口宿主 Activity
 *
 * 核心机制：
 * 1. 沉浸式透明状态栏配置 ([WindowCompat.setDecorFitsSystemWindows])；
 * 2. 动态相机与麦克风运行时权限申请；
 * 3. 前后台生命周期 ([onStart]/[onStop]) 与手电硬件、传感器安全托管；
 * 4. 按压手电模式下的物理按键硬拦截：完整拦截音量 +/- 的 [onKeyDown] 与 [onKeyUp]，彻底屏蔽系统音量条弹出。
 */
class MainActivity : ComponentActivity() {


    private val viewModel: FlashlightViewModel by viewModels()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // Permissions handled smoothly in ViewModel
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        checkAndRequestPermissions()

        setContent {
            LumosSenseTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DarkBackground
                ) {
                    MainScreen(viewModel = viewModel)
                }
            }
        }
    }

    private fun checkAndRequestPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.CAMERA)
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.RECORD_AUDIO)
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppResume()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppPause()
    }

    /**
     * 按压手电筒模式：完整拦截 onKeyDown 与 onKeyUp
     * 彻底屏蔽系统音量调节条弹出与音量增减，转化为纯粹的按压手电控制
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val currentState = viewModel.uiState.value
        if (currentState.selectedMode == FlashlightMode.PRESS) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                viewModel.triggerPress()
                return true // 彻底吞掉按下事件，阻止系统改变音量
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        val currentState = viewModel.uiState.value
        if (currentState.selectedMode == FlashlightMode.PRESS) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                return true // 彻底吞掉松开事件，阻止弹出音量条
            }
        }
        return super.onKeyUp(keyCode, event)
    }
}

