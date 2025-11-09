import androidx.compose.ui.window.ComposeUIViewController
import com.photogallery.App
import com.photogallery.di.initKoin
import com.photogallery.di.iosPlatformModule

fun MainViewController() = ComposeUIViewController(
    configure = {
        initKoin {
            modules(iosPlatformModule())
        }
    }
) { 
    App() 
}
