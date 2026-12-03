package com.waqanah.app.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.waqanah.app.MainActivity
import com.waqanah.app.R
import com.waqanah.app.service.ayah.CurrentAyah

@Composable
fun WaqanahWidgetContent(
    context: Context,
    current: CurrentAyah?,
    showTranslation: Boolean,
    isPlaying: Boolean
) {
    GlanceTheme {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(12.dp)
                .background(GlanceTheme.colors.widgetBackground),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.Top
        ) {
            if (current == null) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .clickable(actionStartActivity<MainActivity>()),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = context.getString(R.string.widget_empty),
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 14.sp
                        )
                    )
                }
            } else {
                // Header Row
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = context.getString(
                            R.string.surah_ref_format,
                            current.ayah.surah,
                            current.ayah.ayah
                        ),
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier
                            .defaultWeight()
                            .clickable(actionStartActivity<MainActivity>())
                    )

                    // Controls Row: Translation Toggle, Play/Pause, Refresh
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Translation Toggle Text (EN)
                        Box(
                            modifier = GlanceModifier
                                .width(40.dp)
                                .height(40.dp)
                                .clickable(actionRunCallback<ToggleTranslationActionCallback>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = context.getString(R.string.widget_translation_toggle),
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Spacer(modifier = GlanceModifier.width(4.dp))

                        // 2. Play/Pause Button
                        Box(
                            modifier = GlanceModifier
                                .width(40.dp)
                                .height(40.dp)
                                .clickable(actionRunCallback<PlayPauseActionCallback>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(
                                    if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
                                ),
                                contentDescription = context.getString(
                                    if (isPlaying) R.string.cd_widget_pause else R.string.cd_widget_play
                                ),
                                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface),
                                modifier = GlanceModifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = GlanceModifier.width(4.dp))

                        // 3. Refresh Button
                        Box(
                            modifier = GlanceModifier
                                .width(40.dp)
                                .height(40.dp)
                                .clickable(actionRunCallback<RefreshWidgetActionCallback>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_refresh),
                                contentDescription = context.getString(R.string.cd_widget_refresh),
                                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface),
                                modifier = GlanceModifier.size(24.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                // Arabic Text
                Text(
                    text = current.ayah.arabic,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    ),
                    maxLines = 5,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(actionStartActivity<MainActivity>())
                )

                if (showTranslation && current.ayah.english.isNotBlank()) {
                    Spacer(modifier = GlanceModifier.height(6.dp))

                    // English Translation Text
                    Text(
                        text = current.ayah.english,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Start
                        ),
                        maxLines = 3,
                        modifier = GlanceModifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
