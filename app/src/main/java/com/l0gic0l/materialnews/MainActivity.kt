package com.l0gic0l.materialnews

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.l0gic0l.materialnews.news.Links
import com.l0gic0l.materialnews.reader.Speaker
import com.l0gic0l.materialnews.ui.Model
import com.l0gic0l.materialnews.ui.Opening
import com.l0gic0l.materialnews.ui.Shell
import com.l0gic0l.materialnews.ui.motion.AnimationSpeed

class MainActivity : ComponentActivity() {
    private val model by viewModels<Model> { viewModelFactory { initializer { NewsApp.of(this@MainActivity).run { Model(news, blocker, Speaker(this), briefer, radio) } } } }
    private val opening = mutableStateOf<Opening?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AnimationSpeed.refresh(this)
        // After the phone was turned or the app was put away, it goes on where it was.
        if (savedInstanceState == null) opening.value = openingOf(intent)
        // The same recomposer setContent would make, except that animations run at the app's own speed.
        val recomposer = window.decorView.createLifecycleAwareWindowRecomposer(AnimationSpeed, lifecycle)
        setContent(parent = recomposer) { Shell(model, opening) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openingOf(intent)?.let { opening.value = it }
    }

    override fun onStart() {
        super.onStart()
        AnimationSpeed.refresh(this)
    }

    companion object {
        private const val STORY = "story"
        private const val SCREEN = "screen"

        /** Opens the app at the story with that address, or on one of its screens. */
        fun intent(context: Context, story: String? = null, screen: String? = null): Intent =
            Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW).putExtra(STORY, story).putExtra(SCREEN, screen).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        internal fun openingOf(intent: Intent?): Opening? {
            if (intent == null) return null
            // Another app shares an address, often with words around it.
            if (intent.action == Intent.ACTION_SEND) {
                val url = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().split(Regex("\\s+")).lastOrNull(Links::isWeb) ?: return null
                return Opening(story = Links.clean(url))
            }
            val story = intent.getStringExtra(STORY)?.takeIf(Links::isWeb)
            val screen = intent.getStringExtra(SCREEN)
            return if (story == null && screen == null) null else Opening(story, screen)
        }
    }
}
