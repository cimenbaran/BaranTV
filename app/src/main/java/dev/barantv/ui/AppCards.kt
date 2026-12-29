package dev.barantv.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import dev.barantv.Event
import dev.barantv.TvApp

@Composable
internal fun AppArt(app: TvApp, modifier: Modifier) {
    val launcher = LocalLauncher.current
    val art by produceState<ImageBitmap?>(null, app, launcher) {
        value = null
        value = launcher.icon(app)?.asImageBitmap()
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val image = art
        if (image != null) {
            Image(
                image, null, Modifier.fillMaxSize().clip(RoundedCornerShape(5.dp)),
                contentScale = ContentScale.Fit
            )
        } else {
            val initials = app.label.split(' ').mapNotNull { it.firstOrNull()?.uppercase() }
                .take(2).joinToString("")
            Text(initials, color = accent(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun AppCard(
    app: TvApp,
    modifier: Modifier,
    manage: Manage,
    compact: Boolean = false,
    markFavorite: Boolean = false,
    query: String? = null
) {
    val launcher = LocalLauncher.current
    val favorite = markFavorite && app.id in LocalPrefs.current.favorites
    Control(
        onClick = { launcher.send(Event.Open(app.id, query)) },
        onHold = { manage(app, query) },
        modifier = modifier
    ) {
        if (compact) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppArt(app, Modifier.fillMaxHeight().fillMaxWidth(.33f))
                Spacer(Modifier.width(10.dp))
                Text(app.label, color = Snow, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                    maxLines = if (query == null) 1 else 2, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AppArt(app, Modifier.weight(1f).fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Text(app.label, color = Snow, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (favorite) {
            Icon(Icons.Filled.Star, "Favorite",
                Modifier.align(Alignment.TopEnd).padding(7.dp).size(15.dp), tint = accent())
        }
    }
}
