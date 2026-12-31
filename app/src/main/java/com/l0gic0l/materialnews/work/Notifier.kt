package com.l0gic0l.materialnews.work

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.l0gic0l.materialnews.MainActivity
import com.l0gic0l.materialnews.R

/** Hands notices to the phone. */
class Notifier(private val context: Context) {
    private val phone = NotificationManagerCompat.from(context)

    private val Channel.id get() = name.lowercase()

    private val permitted get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val allowed get() = permitted && phone.areNotificationsEnabled()

    /** Tells the phone what kinds there are, so that each can be given its own sound there, or none. */
    fun introduce() = phone.createNotificationChannelsCompat(
        Channel.entries.map { NotificationChannelCompat.Builder(it.id, NotificationManagerCompat.IMPORTANCE_DEFAULT).setName(it.label).setDescription(it.about).build() },
    )

    @SuppressLint("MissingPermission") // Lint does not see that permitted looks.
    fun show(n: Notice) {
        if (!permitted) return
        val style = if (n.whole != null || n.lines.isEmpty()) NotificationCompat.BigTextStyle().bigText(n.whole ?: n.text) else NotificationCompat.InboxStyle().also { s -> n.lines.forEach { s.addLine(it) } }
        val open = PendingIntent.getActivity(context, n.tag.hashCode(), MainActivity.intent(context, n.url, if (n.url == null) "home" else null), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        phone.notify(
            n.tag, ID,
            NotificationCompat.Builder(context, n.channel.id).setSmallIcon(R.drawable.ic_news).setColor(ContextCompat.getColor(context, R.color.brand))
                .setContentTitle(n.title).setContentText(n.text).setStyle(style).setContentIntent(open).setAutoCancel(true).build(),
        )
    }

    /** Notices are told apart by their tags. */
    private companion object { const val ID = 1 }
}
