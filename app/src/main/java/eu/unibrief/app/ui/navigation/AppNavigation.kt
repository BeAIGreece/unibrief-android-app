package eu.unibrief.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import eu.unibrief.app.R
import eu.unibrief.app.data.preferences.AppLanguage
import eu.unibrief.app.ui.screens.ArticleDetailScreen
import eu.unibrief.app.ui.screens.ArticlesScreen
import eu.unibrief.app.ui.screens.BookmarksScreen
import eu.unibrief.app.ui.screens.CountriesScreen
import eu.unibrief.app.ui.screens.DepartmentsScreen
import eu.unibrief.app.ui.screens.HomeScreen
import eu.unibrief.app.ui.screens.SettingsScreen
import eu.unibrief.app.ui.screens.UniversitiesScreen
import eu.unibrief.app.ui.viewmodel.ArticlesViewModel
import eu.unibrief.app.ui.viewmodel.BookmarksViewModel
import eu.unibrief.app.ui.viewmodel.CountriesViewModel
import eu.unibrief.app.ui.viewmodel.DepartmentsViewModel
import eu.unibrief.app.ui.viewmodel.HomeViewModel
import eu.unibrief.app.ui.viewmodel.SettingsViewModel
import eu.unibrief.app.ui.viewmodel.UniversitiesViewModel

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Hide bottom bar on ArticleDetail screen
    val showBottomBar = currentRoute != NavRoutes.ArticleDetail.route

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    val isHomeSelected = currentRoute == NavRoutes.Home.route
                    val isBrowseSelected = currentRoute == NavRoutes.Countries.route ||
                            currentRoute?.startsWith("universities") == true ||
                            currentRoute?.startsWith("departments") == true ||
                            currentRoute?.startsWith("articles") == true
                    val isBookmarksSelected = currentRoute == NavRoutes.Bookmarks.route
                    val isSettingsSelected = currentRoute == NavRoutes.Settings.route

                    NavigationBarItem(
                        selected = isHomeSelected,
                        onClick = { navigateTopLevel(NavRoutes.Home.route) },
                        icon = {
                            Icon(
                                imageVector = if (isHomeSelected) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = stringResource(R.string.nav_home)
                            )
                        },
                        label = { Text(text = stringResource(R.string.nav_home)) }
                    )

                    NavigationBarItem(
                        selected = isBrowseSelected,
                        onClick = { navigateTopLevel(NavRoutes.Countries.route) },
                        icon = {
                            Icon(
                                imageVector = if (isBrowseSelected) Icons.Filled.Public else Icons.Outlined.Public,
                                contentDescription = stringResource(R.string.nav_browse)
                            )
                        },
                        label = { Text(text = stringResource(R.string.nav_browse)) }
                    )

                    NavigationBarItem(
                        selected = isBookmarksSelected,
                        onClick = { navigateTopLevel(NavRoutes.Bookmarks.route) },
                        icon = {
                            Icon(
                                imageVector = if (isBookmarksSelected) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(R.string.nav_bookmarks)
                            )
                        },
                        label = { Text(text = stringResource(R.string.nav_bookmarks)) }
                    )

                    NavigationBarItem(
                        selected = isSettingsSelected,
                        onClick = { navigateTopLevel(NavRoutes.Settings.route) },
                        icon = {
                            Icon(
                                imageVector = if (isSettingsSelected) Icons.Filled.Settings else Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.nav_settings)
                            )
                        },
                        label = { Text(text = stringResource(R.string.nav_settings)) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavRoutes.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // 0. Home Screen (timeline of followed feeds)
            composable(route = NavRoutes.Home.route) {
                val homeViewModel: HomeViewModel = viewModel()
                val settingsViewModel: SettingsViewModel = viewModel()
                val language by settingsViewModel.language.collectAsStateWithLifecycle(
                    initialValue = AppLanguage.Local
                )
                HomeScreen(
                    viewModel = homeViewModel,
                    preferEnglishNames = language == AppLanguage.English,
                    onArticleClick = { article ->
                        homeViewModel.markRead(article.link)
                        navController.navigate(
                            NavRoutes.ArticleDetail.createRoute(article.link, article.title)
                        )
                    },
                    onBrowseClick = { navigateTopLevel(NavRoutes.Countries.route) }
                )
            }

            // 1. Countries Screen
            composable(route = NavRoutes.Countries.route) {
                val countriesViewModel: CountriesViewModel = viewModel()
                CountriesScreen(
                    viewModel = countriesViewModel,
                    onCountryClick = { country ->
                        navController.navigate(
                            NavRoutes.Universities.createRoute(country.file, country.name)
                        )
                    }
                )
            }

            // 2. Universities Screen
            composable(
                route = NavRoutes.Universities.route,
                arguments = listOf(
                    navArgument("file") { type = NavType.StringType },
                    navArgument("countryName") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val encodedFile = backStackEntry.arguments?.getString("file") ?: ""
                val encodedCountry = backStackEntry.arguments?.getString("countryName") ?: ""
                val file = NavRoutes.decode(encodedFile)
                val countryName = NavRoutes.decode(encodedCountry)

                val universitiesViewModel: UniversitiesViewModel = viewModel()
                UniversitiesScreen(
                    countryFile = file,
                    countryName = countryName,
                    viewModel = universitiesViewModel,
                    onBackClick = { navController.popBackStack() },
                    onUniversityClick = { university ->
                        navController.navigate(
                            NavRoutes.Departments.createRoute(university.file, university.name)
                        )
                    }
                )
            }

            // 3. Departments Screen
            composable(
                route = NavRoutes.Departments.route,
                arguments = listOf(
                    navArgument("file") { type = NavType.StringType },
                    navArgument("universityName") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val encodedFile = backStackEntry.arguments?.getString("file") ?: ""
                val encodedUni = backStackEntry.arguments?.getString("universityName") ?: ""
                val file = NavRoutes.decode(encodedFile)
                val universityName = NavRoutes.decode(encodedUni)

                val departmentsViewModel: DepartmentsViewModel = viewModel()
                DepartmentsScreen(
                    universityFile = file,
                    universityName = universityName,
                    viewModel = departmentsViewModel,
                    onBackClick = { navController.popBackStack() },
                    onFeedClick = { feed ->
                        navController.navigate(
                            NavRoutes.Articles.createRoute(
                                rssUrl = feed.rssUrl,
                                universityName = universityName,
                                departmentName = feed.name,
                                feedNameEn = feed.nameEn.orEmpty(),
                                feedType = feed.type
                            )
                        )
                    }
                )
            }

            // 4. Articles Screen
            composable(
                route = NavRoutes.Articles.route,
                arguments = listOf(
                    navArgument("rssUrl") { type = NavType.StringType },
                    navArgument("universityName") { type = NavType.StringType },
                    navArgument("departmentName") { type = NavType.StringType },
                    navArgument("feedNameEn") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("feedType") {
                        type = NavType.StringType
                        defaultValue = "department"
                    }
                )
            ) { backStackEntry ->
                val encodedUrl = backStackEntry.arguments?.getString("rssUrl") ?: ""
                val encodedUni = backStackEntry.arguments?.getString("universityName") ?: ""
                val encodedDep = backStackEntry.arguments?.getString("departmentName") ?: ""
                val encodedNameEn = backStackEntry.arguments?.getString("feedNameEn") ?: ""
                val encodedType = backStackEntry.arguments?.getString("feedType") ?: ""
                val rssUrl = NavRoutes.decode(encodedUrl)
                val universityName = NavRoutes.decode(encodedUni)
                val departmentName = NavRoutes.decode(encodedDep)
                val feedNameEn = NavRoutes.decode(encodedNameEn).takeIf { it.isNotBlank() }
                val feedType = NavRoutes.decode(encodedType).ifBlank { "department" }

                val articlesViewModel: ArticlesViewModel = viewModel()
                ArticlesScreen(
                    rssUrl = rssUrl,
                    universityName = universityName,
                    departmentName = departmentName,
                    feedNameEn = feedNameEn,
                    feedType = feedType,
                    viewModel = articlesViewModel,
                    onBackClick = { navController.popBackStack() },
                    onArticleClick = { article ->
                        navController.navigate(
                            NavRoutes.ArticleDetail.createRoute(article.link, article.title)
                        )
                    }
                )
            }

            // 5. Article Detail Screen
            composable(
                route = NavRoutes.ArticleDetail.route,
                arguments = listOf(
                    navArgument("url") { type = NavType.StringType },
                    navArgument("title") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val encodedUrl = backStackEntry.arguments?.getString("url") ?: ""
                val encodedTitle = backStackEntry.arguments?.getString("title") ?: ""
                val url = NavRoutes.decode(encodedUrl)
                val title = NavRoutes.decode(encodedTitle)
                val settingsViewModel: SettingsViewModel = viewModel()
                val readerFontSize by settingsViewModel.readerFontSize.collectAsStateWithLifecycle(
                    initialValue = eu.unibrief.app.data.preferences.AppPreferences.DEFAULT_READER_FONT_SIZE
                )

                ArticleDetailScreen(
                    url = url,
                    title = title,
                    readerFontSize = readerFontSize,
                    onBackClick = { navController.popBackStack() }
                )
            }

            // 6. Bookmarks Screen
            composable(route = NavRoutes.Bookmarks.route) {
                val bookmarksViewModel: BookmarksViewModel = viewModel()
                BookmarksScreen(
                    viewModel = bookmarksViewModel,
                    onArticleClick = { article ->
                        navController.navigate(
                            NavRoutes.ArticleDetail.createRoute(article.link, article.title)
                        )
                    }
                )
            }

            // 7. Settings Screen
            composable(route = NavRoutes.Settings.route) {
                val settingsViewModel: SettingsViewModel = viewModel()
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }
}
