package eu.unibrief.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import eu.unibrief.app.MainActivity
import eu.unibrief.app.R
import eu.unibrief.app.data.preferences.AppPreferences
import eu.unibrief.app.data.repository.UniBriefRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UniBriefWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            updateWidget(context, appWidgetManager, id, WidgetState.Loading)
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            appWidgetIds.forEach { id ->
                updateWidget(context, appWidgetManager, id, loadState(context))
            }
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, UniBriefWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            ids.forEach { id -> updateWidget(context, manager, id, WidgetState.Loading) }
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                val state = loadState(context)
                ids.forEach { id -> updateWidget(context, manager, id, state) }
            }
        }

        private suspend fun loadState(context: Context): WidgetState {
            return try {
                val prefs = AppPreferences(context)
                val repository = UniBriefRepository(context)
                val articles = withContext(Dispatchers.IO) { repository.getTimeline().first() }
                val headlines = articles.take(5).map { article ->
                    val source = listOfNotNull(
                        article.universityName?.takeIf { it.isNotBlank() },
                        if (prefs.isEnglishPreferred() && !article.departmentNameEn.isNullOrBlank()) {
                            article.departmentNameEn
                        } else {
                            article.departmentName
                        }
                    ).joinToString(" • ")
                    WidgetHeadline(title = article.title, source = source, link = article.link)
                }
                WidgetState.Content(headlines, unread = articles.count { !it.isRead })
            } catch (e: Exception) {
                WidgetState.Empty
            }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            state: WidgetState
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_unibrief)
            val emptyText = context.getString(R.string.widget_empty)

            when (state) {
                WidgetState.Loading -> {
                    views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_title))
                    views.setTextViewText(R.id.widget_unread, "")
                    views.setTextViewText(R.id.widget_line_1, "…")
                    views.setTextViewText(R.id.widget_line_2, "")
                    views.setTextViewText(R.id.widget_line_3, "")
                    views.setTextViewText(R.id.widget_line_4, "")
                    views.setTextViewText(R.id.widget_line_5, "")
                    views.setViewVisibility(R.id.widget_empty, android.view.View.GONE)
                    views.setViewVisibility(R.id.widget_list, android.view.View.VISIBLE)
                }
                is WidgetState.Content -> {
                    views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_title))
                    views.setTextViewText(
                        R.id.widget_unread,
                        if (state.unread > 0) {
                            context.resources.getQuantityString(R.plurals.widget_unread, state.unread, state.unread)
                        } else {
                            ""
                        }
                    )
                    val lines = state.headlines.map { it.title }.take(5)
                    val lineIds = listOf(
                        R.id.widget_line_1,
                        R.id.widget_line_2,
                        R.id.widget_line_3,
                        R.id.widget_line_4,
                        R.id.widget_line_5
                    )
                    lineIds.forEachIndexed { index, viewId ->
                        val headline = state.headlines.getOrNull(index)
                        if (headline == null) {
                            views.setTextViewText(viewId, "")
                            views.setViewVisibility(viewId, android.view.View.GONE)
                        } else {
                            val text = if (headline.source.isBlank()) {
                                headline.title
                            } else {
                                "${headline.title}\n${headline.source}"
                            }
                            views.setTextViewText(viewId, text)
                            views.setViewVisibility(viewId, android.view.View.VISIBLE)
                            val intent = Intent(context, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                            val pending = PendingIntent.getActivity(
                                context,
                                widgetId * 10 + index,
                                intent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            views.setOnClickPendingIntent(viewId, pending)
                        }
                    }
                    if (state.headlines.isEmpty()) {
                        views.setViewVisibility(R.id.widget_list, android.view.View.GONE)
                        views.setViewVisibility(R.id.widget_empty, android.view.View.VISIBLE)
                        views.setTextViewText(R.id.widget_empty_text, emptyText)
                    } else {
                        views.setViewVisibility(R.id.widget_empty, android.view.View.GONE)
                        views.setViewVisibility(R.id.widget_list, android.view.View.VISIBLE)
                    }
                }
                WidgetState.Empty -> {
                    views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_title))
                    views.setTextViewText(R.id.widget_unread, "")
                    views.setViewVisibility(R.id.widget_list, android.view.View.GONE)
                    views.setViewVisibility(R.id.widget_empty, android.view.View.VISIBLE)
                    views.setTextViewText(R.id.widget_empty_text, emptyText)
                }
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                widgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)
            views.setOnClickPendingIntent(R.id.widget_title, openPending)
            manager.updateAppWidget(widgetId, views)
        }
    }
}

private sealed interface WidgetState {
    object Loading : WidgetState
    object Empty : WidgetState
    data class Content(val headlines: List<WidgetHeadline>, val unread: Int) : WidgetState
}

private data class WidgetHeadline(val title: String, val source: String, val link: String)
