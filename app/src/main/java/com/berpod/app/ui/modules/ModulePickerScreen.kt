package com.berpod.app.ui.modules

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.berpod.app.R
import com.berpod.app.data.repository.EnabledModules
import com.berpod.app.ui.dot.DotIcon
import com.berpod.app.ui.dot.DotIconSpec
import com.berpod.app.ui.dot.DotIcons
import com.berpod.app.ui.dot.DotPrimaryButton
import com.berpod.app.ui.dot.DotTitle
import com.berpod.app.ui.theme.DotTheme
import com.berpod.app.ui.theme.DotType
import com.berpod.app.ui.theme.TabAccent
import com.berpod.app.ui.theme.TabAccentTheme

/** First launch: which modules the user wants. Everything starts ticked; at least one must stay. */
@Composable
fun ModulePickerScreen(initial: EnabledModules, onDone: (EnabledModules) -> Unit) {
    var podcasts by rememberSaveable { mutableStateOf(initial.podcasts) }
    var youtube by rememberSaveable { mutableStateOf(initial.youtube) }
    var articles by rememberSaveable { mutableStateOf(initial.articles) }
    val chosen = EnabledModules(podcasts, youtube, articles)
    val c = DotTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 20.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DotTitle(stringResource(R.string.modules_welcome))
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.modules_pick_title), style = DotType.title, color = c.text)
            Text(stringResource(R.string.modules_pick_hint), style = DotType.body, color = c.textMuted)
            Spacer(Modifier.height(6.dp))
            ModuleCard(TabAccent.Podcasts, DotIcons.Podcasts, stringResource(R.string.nav_podcasts), stringResource(R.string.module_podcasts_hint), podcasts) { podcasts = it }
            ModuleCard(TabAccent.YouTube, DotIcons.YouTube, stringResource(R.string.nav_youtube), stringResource(R.string.module_youtube_hint), youtube) { youtube = it }
            ModuleCard(TabAccent.Articles, DotIcons.Articles, stringResource(R.string.nav_articles), stringResource(R.string.module_articles_hint), articles) { articles = it }
        }
        Spacer(Modifier.height(16.dp))
        if (chosen.count == 0) {
            Text(
                stringResource(R.string.modules_pick_none),
                style = DotType.body.copy(fontSize = 13.sp),
                color = c.textMuted,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
        DotPrimaryButton(stringResource(R.string.modules_pick_continue), null, { onDone(chosen) }, enabled = chosen.count > 0)
    }
}

/** One module: its icon in the module's colour, name, what it does, and a tick box. The whole card toggles it. */
@Composable
private fun ModuleCard(
    accent: TabAccent,
    icon: DotIconSpec,
    title: String,
    hint: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    TabAccentTheme(accent) {
        val c = DotTheme.colors
        val shape = RoundedCornerShape(16.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(if (checked) 2.dp else 1.dp, if (checked) c.accent else c.outline, shape)
                .clickable(role = Role.Checkbox) { onCheckedChange(!checked) }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DotIcon(icon, 28.dp, monochrome = if (checked) c.accent else c.textMuted)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = DotType.rowTitle.copy(fontWeight = FontWeight.W700), color = c.text)
                Text(hint, style = DotType.body.copy(fontSize = 13.sp), color = c.textMuted)
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (checked) c.accent else c.background)
                    .border(if (checked) 0.dp else 1.5.dp, c.outline, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (checked) DotIcon(DotIcons.Check, 18.dp)
            }
        }
    }
}
