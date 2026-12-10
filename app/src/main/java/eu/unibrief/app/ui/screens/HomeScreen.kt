package eu.unibrief.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.unibrief.app.R
import eu.unibrief.app.data.local.FollowedFeedEntity
import eu.unibrief.app.data.model.Article
import eu.unibrief.app.data.repository.TimelineLogic
import eu.unibrief.app.ui.components.AppLogo
import eu.unibrief.app.ui.components.ArticleCard
import eu.unibrief.app.ui.components.EmptyState
import eu.unibrief.app.ui.components.OfflineBanner
import eu.unibrief.app.ui.components.ShimmerArticleList
import eu.unibrief.app.ui.viewmodel.HomeViewModel
import eu.unibrief.app.ui.viewmodel.TimelineFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onArticleClick: (Article) -> Unit,
    onBrowseClick: () -> Unit,
    modifier: Modifier = Modifier,
    preferEnglishNames: Boolean = false
) {
    val timeline by viewModel.timeline.collectAsStateWithLifecycle()
    val followedFeeds by viewModel.followedFeeds.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val hasLoaded by viewModel.hasLoaded.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val readFilter by viewModel.readFilter.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val pullToRefreshState = rememberPullToRefreshState()

    val filteredArticles = timeline.filter { article ->
        (readFilter == TimelineFilter.All || !article.isRead) &&
            TimelineLogic.matchesQuery(article, searchQuery)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppLogo(size = 40.dp)
                        Column {
                        Text(
                            text = stringResource(R.string.home_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    if (unreadCount > 0) {
                        IconButton(onClick = { viewModel.markAllRead() }) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = stringResource(R.string.mark_all_read)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OfflineBanner()

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.onSearchQueryChange(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("home_search"),
                placeholder = { Text(text = stringResource(R.string.search_articles)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = "Search")
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = readFilter == TimelineFilter.All,
                    onClick = { viewModel.onReadFilterChange(TimelineFilter.All) },
                    label = { Text(text = stringResource(R.string.filter_all)) }
                )
                FilterChip(
                    selected = readFilter == TimelineFilter.Unread,
                    onClick = { viewModel.onReadFilterChange(TimelineFilter.Unread) },
                    label = {
                        Text(
                            text = if (unreadCount > 0) {
                                "${stringResource(R.string.filter_unread)} ($unreadCount)"
                            } else {
                                stringResource(R.string.filter_unread)
                            }
                        )
                    }
                )
            }
            Spacer(modifier = Modifier.height(4.dp))

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.refresh() },
                state = pullToRefreshState,
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    !hasLoaded -> ShimmerArticleList(count = 5)

                    followedFeeds.isEmpty() -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            EmptyState(
                                title = stringResource(R.string.no_followed_feeds_title),
                                message = stringResource(R.string.no_followed_feeds_message),
                                icon = Icons.Default.RssFeed,
                                useAppLogo = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = onBrowseClick,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .padding(bottom = 24.dp)
                            ) {
                                Text(text = stringResource(R.string.browse_to_follow))
                            }
                        }
                    }

                    filteredArticles.isEmpty() -> {
                        when {
                            isRefreshing && timeline.isEmpty() -> ShimmerArticleList(count = 5)
                            searchQuery.isNotBlank() -> EmptyState(
                                title = stringResource(R.string.no_search_results),
                                message = stringResource(R.string.search_articles)
                            )
                            readFilter == TimelineFilter.Unread -> EmptyState(
                                title = stringResource(R.string.no_unread_articles),
                                message = stringResource(R.string.no_unread_message),
                                icon = Icons.Default.DoneAll
                            )
                            else -> EmptyState(
                                title = stringResource(R.string.no_articles_title),
                                message = stringResource(R.string.no_articles_message)
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            val failedFeeds = followedFeeds.filter { !it.lastFetchError.isNullOrBlank() }
                            if (failedFeeds.isNotEmpty()) {
                                item(key = "feed-errors") {
                                    Column(
                                        modifier = Modifier.padding(top = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        failedFeeds.forEach { feed ->
                                            FeedErrorCard(
                                                feed = feed,
                                                preferEnglishNames = preferEnglishNames,
                                                onRetry = { viewModel.retryFeed(feed.rssUrl) }
                                            )
                                        }
                                    }
                                }
                            }

                            items(filteredArticles, key = { it.link }) { article ->
                                ArticleCard(
                                    article = article,
                                    onClick = { onArticleClick(article) },
                                    onBookmarkToggle = { viewModel.toggleBookmark(article) },
                                    showSource = true,
                                    preferEnglishNames = preferEnglishNames,
                                    onToggleRead = { viewModel.toggleRead(article) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedErrorCard(
    feed: FollowedFeedEntity,
    preferEnglishNames: Boolean,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.feed_unavailable_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${feed.universityName} • ${feed.displayName(preferEnglishNames)}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                feed.lastFetchError?.takeIf { it.isNotBlank() }?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(onClick = onRetry) {
                Text(text = stringResource(R.string.retry))
            }
        }
    }
}
