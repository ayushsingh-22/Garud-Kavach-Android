package com.garudkavach.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import com.garudkavach.android.navigation.DemoLink
import com.garudkavach.android.navigation.RootNavGraph
import com.garudkavach.core.network.demo.DemoMode
import com.garudkavach.core.network.model.Role
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** Pending `garudkavach://demo[/<role>]` link, consumed by RootNavGraph. */
    private val demoLink = mutableStateOf<DemoLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) demoLink.value = parseDemoLink(intent)
        setContent {
            RootNavGraph(
                demoLink = demoLink.value,
                onDemoLinkHandled = { demoLink.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseDemoLink(intent)?.let { demoLink.value = it }
    }

    private fun parseDemoLink(intent: Intent?): DemoLink? {
        val uri = intent?.data ?: return null
        if (uri.scheme != DemoMode.DEEP_LINK_SCHEME || uri.host != DemoMode.DEEP_LINK_HOST) return null
        val role = uri.pathSegments.firstOrNull()?.let(Role::fromWire)?.takeIf { it in DemoMode.ROLES }
        return DemoLink(role)
    }
}
