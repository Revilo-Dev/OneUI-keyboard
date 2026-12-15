package org.futo.inputmethod.latin.uix.settings.pages

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavHostController
import dev.oneuiproject.oneui.widget.ActionCardView
import org.futo.inputmethod.latin.BuildConfig
import org.futo.inputmethod.latin.R
import org.futo.inputmethod.latin.uix.KeyboardLayoutPreview
import org.futo.inputmethod.latin.uix.LocalKeyboardScheme
import org.futo.inputmethod.latin.uix.TextEditPopupActivity
import org.futo.inputmethod.latin.uix.settings.NavigationItem
import org.futo.inputmethod.latin.uix.settings.NavigationItemStyle
import org.futo.inputmethod.latin.uix.settings.useDataStoreValue
import org.futo.inputmethod.updates.ConditionalMigrateUpdateNotice
import org.futo.inputmethod.updates.openManualUpdateCheck
import org.futo.inputmethod.updates.openURI
import android.content.Intent
import dev.oneuiproject.oneui.design.R as ToolkitR

private data class SettingsLink(
    @StringRes val title: Int,
    val route: String,
    @StringRes val summary: Int? = null,
    @DrawableRes val icon: Int? = null,
)

private val homeLinks = listOf(
    SettingsLink(R.string.oneui_appearance, "appearance", R.string.oneui_appearance_summary, R.drawable.themes),
    SettingsLink(R.string.oneui_typing, "oneUiTyping", R.string.oneui_typing_summary, R.drawable.text_prediction),
    SettingsLink(R.string.oneui_languages, "languages", R.string.oneui_languages_summary, R.drawable.globe),
    SettingsLink(R.string.oneui_toolbar, "actions", R.string.oneui_toolbar_summary, R.drawable.smile),
    SettingsLink(R.string.oneui_layout, "oneUiLayout", R.string.oneui_layout_summary, R.drawable.keyboard),
    SettingsLink(R.string.oneui_advanced, "oneUiAdvanced", R.string.oneui_advanced_summary, R.drawable.settings),
    SettingsLink(R.string.oneui_about, "oneUiAbout", R.string.oneui_about_summary, R.drawable.help_circle),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsPage(title: Int, nav: NavHostController, home: Boolean = false, content: @Composable () -> Unit) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val page = colorResource(ToolkitR.color.oui_settings_background)
    val foreground = colorResource(ToolkitR.color.oui_primary_text_color)
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        containerColor = page,
        contentColor = foreground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(title)) },
                navigationIcon = {
                    if (!home) IconButton(onClick = { nav.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.oneui_back))
                    }
                },
                actions = {
                    if (home) IconButton(onClick = { nav.navigate("search") }) {
                        Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.settings_search_menu_title))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = page,
                    scrolledContainerColor = page,
                    titleContentColor = foreground,
                    navigationIconContentColor = foreground,
                    actionIconContentColor = foreground,
                ),
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item { Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = { content() }) }
        }
    }
}

@Composable
private fun PreferenceGroup(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colorResource(ToolkitR.color.oui_floating_nav_surface),
        contentColor = colorResource(ToolkitR.color.oui_primary_text_color),
    ) { Column { content() } }
}

@Composable
private fun LinkGroup(links: List<SettingsLink>, nav: NavHostController) {
    PreferenceGroup {
        links.forEachIndexed { index, link ->
            if (index != 0) HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            NavigationItem(
                title = stringResource(link.title),
                style = NavigationItemStyle.Misc,
                subtitle = link.summary?.let { stringResource(it) },
                icon = link.icon?.let { painterResource(it) },
                navigate = { nav.navigate(link.route) },
            )
        }
    }
}

@Composable
fun OneUiHome(nav: NavHostController) {
    val context = LocalContext.current
    val title = stringResource(R.string.oneui_try_typing_title)
    val summary = stringResource(R.string.oneui_try_typing_summary)
    val open = stringResource(R.string.oneui_open)
    val accent = LocalKeyboardScheme.current.primary.toArgb()
    SettingsPage(R.string.english_ime_name, nav, home = true) {
        ConditionalMigrateUpdateNotice()
        ConditionalUnpaidNoticeWithNav(nav)
        AndroidView(
            factory = { ActionCardView(it, false).apply { setIconResource(R.drawable.keyboard) } },
            modifier = Modifier.fillMaxWidth(),
            update = { card ->
                card.setTitle(title)
                card.setSubtitle(summary)
                card.setActionText(open)
                card.setAccentColor(accent)
                card.setOnActionClickListener { context.startActivity(Intent(context, TextEditPopupActivity::class.java)) }
            },
        )
        LinkGroup(homeLinks, nav)
    }
}

@Composable
fun OneUiAppearance(nav: NavHostController) {
    val keyboard = LocalKeyboardScheme.current
    SettingsPage(R.string.oneui_appearance, nav) {
        Surface(color = keyboard.keyboardSurface, shape = RoundedCornerShape(16.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                KeyboardLayoutPreview("qwerty", maxWidth.coerceAtMost(360.dp))
            }
        }
        LinkGroup(listOf(
            SettingsLink(R.string.theme_settings_title, "themes"),
            SettingsLink(R.string.oneui_create_color_theme, "colorTheme"),
            SettingsLink(ResizeMenuLite.title, "resize"),
        ), nav)
    }
}

@Composable
fun OneUiTyping(nav: NavHostController) = SettingsPage(R.string.oneui_typing, nav) {
    LinkGroup(listOf(TypingSettingsMenu, PredictiveTextMenu, SwipeMenu, LongPressMenu, VoiceInputMenu).map {
        SettingsLink(it.title, it.navPath)
    }, nav)
}

@Composable
fun OneUiLayout(nav: NavHostController) = SettingsPage(R.string.oneui_layout, nav) {
    LinkGroup(listOf(KeyboardSettingsMenu, NumberRowSettingMenu, ResizeMenuLite, LongPressMenu, ActionsScreen).map {
        SettingsLink(it.title, it.navPath)
    }, nav)
}

@Composable
fun OneUiAdvanced(nav: NavHostController) {
    val context = LocalContext.current
    val developer = useDataStoreValue(IS_DEVELOPER)
    SettingsPage(R.string.oneui_advanced, nav) {
        LinkGroup(buildList {
            add(SettingsLink(MiscMenu.title, MiscMenu.navPath))
            add(SettingsLink(PredictiveTextMenu.title, PredictiveTextMenu.navPath))
            add(SettingsLink(R.string.oneui_language_models, "models"))
            add(SettingsLink(R.string.oneui_dictionary, "pdict"))
            add(SettingsLink(HelpMenu.title, HelpMenu.navPath))
            if (developer) add(SettingsLink(R.string.dev_settings_title, "developer"))
        }, nav)
        PreferenceGroup {
            NavigationItem(stringResource(R.string.settings_check_for_updates_manually), NavigationItemStyle.Misc, { context.openManualUpdateCheck() })
        }
    }
}

@Composable
fun OneUiAbout(nav: NavHostController) {
    val context = LocalContext.current
    var notice by remember { mutableStateOf<Pair<Int, String>?>(null) }
    SettingsPage(R.string.oneui_about, nav) {
        PreferenceGroup {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.oneui_version, BuildConfig.VERSION_NAME))
                Text(stringResource(R.string.oneui_about_description))
            }
            listOf(
                R.string.oneui_fork_source to "https://github.com/Revilo-Dev/OneUI-keyboard",
                R.string.oneui_upstream_source to "https://github.com/futo-org/android-keyboard",
                R.string.oneui_toolkit_source to "https://github.com/Revilo-Dev/OneUI9-Toolkit",
            ).forEach { (title, url) ->
                NavigationItem(stringResource(title), NavigationItemStyle.Misc, { context.openURI(url) })
            }
        }
        PreferenceGroup {
            listOf(
                R.string.oneui_source_first_license to "futo-source-first.txt",
                R.string.oneui_android_notice to "aosp-notice.txt",
                R.string.oneui_toolkit_license to "oneui-toolkit.txt",
            ).forEach { (title, file) ->
                NavigationItem(stringResource(title), NavigationItemStyle.Misc, { notice = title to file })
            }
        }
        LinkGroup(listOf(
            SettingsLink(R.string.credits_menu_title, "credits"),
            SettingsLink(R.string.payment_screen_short_title, "payment"),
        ), nav)
    }
    notice?.let { (title, file) ->
        val terms = remember(file) { context.assets.open("licenses/$file").bufferedReader().use { it.readText() } }
        AlertDialog(
            onDismissRequest = { notice = null },
            title = { Text(stringResource(title)) },
            text = { Text(terms, Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { notice = null }) { Text(stringResource(android.R.string.ok)) } },
        )
    }
}
