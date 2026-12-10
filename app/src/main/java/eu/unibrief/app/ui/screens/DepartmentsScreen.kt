package eu.unibrief.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.unibrief.app.R
import eu.unibrief.app.data.model.DepartmentFeed
import eu.unibrief.app.ui.components.EmptyState
import eu.unibrief.app.ui.components.ErrorState
import eu.unibrief.app.ui.components.ShimmerArticleList
import eu.unibrief.app.ui.viewmodel.DepartmentsViewModel
import eu.unibrief.app.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartmentsScreen(
    universityFile: String,
    universityName: String,
    viewModel: DepartmentsViewModel,
    onBackClick: () -> Unit,
    onFeedClick: (DepartmentFeed) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(universityFile) {
        viewModel.loadDepartmentFeeds(universityFile)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val followedFeeds by viewModel.followedFeeds.collectAsStateWithLifecycle()
    val followedRssUrls = followedFeeds.map { it.rssUrl }.toSet()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = universityName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.departments),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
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
            when (val state = uiState) {
                is UiState.Loading -> {
                    ShimmerArticleList(count = 5)
                }
                is UiState.Error -> {
                    ErrorState(
                        message = state.message,
                        onRetry = { viewModel.loadDepartmentFeeds(universityFile, forceRefresh = true) }
                    )
                }
                is UiState.Empty -> {
                    // Graceful handling of empty university JSON files ([])
                    EmptyState(
                        title = stringResource(R.string.no_feeds_title),
                        message = stringResource(R.string.no_feeds_message)
                    )
                }
                is UiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)
                    ) {
                        // 1. Main Feeds Section
                        if (state.data.mainFeeds.isNotEmpty()) {
                            item {
                                SectionHeader(title = stringResource(R.string.main_feed))
                            }
                            items(state.data.mainFeeds, key = { it.rssUrl }) { feed ->
                                DepartmentFeedCard(
                                    feed = feed,
                                    isFollowed = feed.rssUrl in followedRssUrls,
                                    onFollowToggle = { viewModel.toggleFollow(feed, universityName) },
                                    onClick = { onFeedClick(feed) }
                                )
                            }
                        }

                        // 2. Department Feeds Section
                        if (state.data.departmentFeeds.isNotEmpty()) {
                            item {
                                SectionHeader(title = stringResource(R.string.departments))
                            }
                            items(state.data.departmentFeeds, key = { it.rssUrl }) { feed ->
                                DepartmentFeedCard(
                                    feed = feed,
                                    isFollowed = feed.rssUrl in followedRssUrls,
                                    onFollowToggle = { viewModel.toggleFollow(feed, universityName) },
                                    onClick = { onFeedClick(feed) }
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
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
fun DepartmentFeedCard(
    feed: DepartmentFeed,
    isFollowed: Boolean = false,
    onFollowToggle: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.RssFeed,
                contentDescription = null,
                tint = if (feed.isMain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Greek Name
                Text(
                    text = feed.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // English Name (if present)
                if (!feed.nameEn.isNullOrBlank() && !feed.nameEn.equals(feed.name, ignoreCase = true)) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = feed.nameEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Type Chip Badge
                SuggestionChip(
                    onClick = { },
                    label = {
                        Text(
                            text = if (feed.isMain) stringResource(R.string.main_feed) else stringResource(R.string.department_feed),
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = if (feed.isMain) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        labelColor = if (feed.isMain) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
            }

            if (onFollowToggle != null) {
                IconButton(onClick = onFollowToggle) {
                    Icon(
                        imageVector = if (isFollowed) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(
                            if (isFollowed) R.string.unfollow_feed else R.string.follow_feed
                        ),
                        tint = if (isFollowed) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline
            )
        }
    }
}
