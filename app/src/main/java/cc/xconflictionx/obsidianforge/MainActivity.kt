package cc.xconflictionx.obsidianforge

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cc.xconflictionx.obsidianforge.ui.screens.ObsidianForgeApp
import cc.xconflictionx.obsidianforge.ui.theme.ObsidianForgeTheme
import cc.xconflictionx.obsidianforge.viewmodel.ForgeViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: ForgeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#121214")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#151518"))
        )
        setContent {
            ObsidianForgeTheme {
                ObsidianForgeApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
    }

    override fun onPause() {
        viewModel.onAppPause()
        super.onPause()
    }
}
