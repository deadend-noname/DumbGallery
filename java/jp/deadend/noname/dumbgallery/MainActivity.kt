package jp.deadend.noname.dumbgallery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import jp.deadend.noname.dumbgallery.ui.theme.DumbGalleryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        window.setNavigationBarContrastEnforced(false)

        setContent {
            DumbGalleryTheme {
                DumbGalleryScreen()
            }
        }
    }
}
