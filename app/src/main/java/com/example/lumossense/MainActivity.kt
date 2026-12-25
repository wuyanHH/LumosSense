package com.example.lumossense

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.lumossense.ui.screens.MainScreen
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.LumosSenseTheme
import com.example.lumossense.viewmodel.FlashlightMode
import com.example.lumossense.viewmodel.FlashlightViewModel

/**
 * 趣味手电筒主窗口宿主 Activity
 *
 * 核心机制：
 * 1. 使用 [enableEdgeToEdge] 强制深色透明系统栏样式，彻底解决浅色系统主题下状态栏图标变黑不可见问题；
 * 2. 零启动权限打扰：Android 6+ 闪光灯控制无需 CAMERA 权限，麦克风权限推迟至切入风能模式且点亮时按需申请；
 * 3. 前后台生命周期 ([onStart]/[onStop]) 与手电硬件、传感器安全托管；
 * 4. 按压手电模式下的物理按键硬拦截：统一“按住保持、松手衰减”手感并屏蔽系统音量条。
 */
class MainActivity : ComponentActivity() {

    private val viewModel: FlashlightViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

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

    override fun onStart() {
        super.onStart()
        viewModel.onAppResume()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppPause()
    }

    /**
     * 按压手电筒模式：按下物理音量键即刻点亮一次，随后进入保持与慢衰减曲线；
     * 过滤长按产生的重复按键事件 (repeatCount > 0)，防止长按一直续充高亮，同时屏蔽系统音量条。
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val currentState = viewModel.uiState.value
        if (currentState.selectedMode == FlashlightMode.PRESS) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                if ((event?.repeatCount ?: 0) == 0) {
                    viewModel.triggerPress()
                }
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        val currentState = viewModel.uiState.value
        if (currentState.selectedMode == FlashlightMode.PRESS) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                return true
            }
        }
        return super.onKeyUp(keyCode, event)
    }
}
