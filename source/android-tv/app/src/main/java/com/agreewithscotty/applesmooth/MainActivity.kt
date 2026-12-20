package com.agreewithscotty.applesmooth

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import com.agreewithscotty.applesmooth.data.AppleClient
import com.agreewithscotty.applesmooth.data.CatalogRepository
import com.agreewithscotty.applesmooth.data.DiskCache
import com.agreewithscotty.applesmooth.data.LibraryStore
import com.agreewithscotty.applesmooth.data.SessionGate
import com.agreewithscotty.applesmooth.data.SessionStore
import com.agreewithscotty.applesmooth.ui.Room

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val session = SessionStore(this)
        val startHome = SessionGate.startOnHome(session.hasSession())
        val catalog = CatalogRepository(AppleClient(DiskCache(this)))
        val library = LibraryStore(this)
        setContent {
            Box(Modifier.fillMaxSize().background(Room.Black)) {
                AppleSmoothApp(
                    startHome = startHome,
                    session = session,
                    catalog = catalog,
                    library = library,
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return super.onKeyDown(keyCode, event)
    }
}
