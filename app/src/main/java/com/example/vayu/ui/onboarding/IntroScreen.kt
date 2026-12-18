package com.example.vayu.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.vayu.R
import com.example.vayu.core.designsystem.LocalVayuMotion
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import kotlinx.coroutines.launch

internal const val INTRO_PAGE_COUNT = 4

internal fun shouldShowIntro(introSeen: Boolean?): Boolean = introSeen == false

internal sealed interface IntroBackAction {
    data class GoToPage(val pageIndex: Int) : IntroBackAction
    data object Skip : IntroBackAction
}

internal fun resolveIntroBackAction(currentPage: Int): IntroBackAction =
    if (currentPage > 0) IntroBackAction.GoToPage(currentPage - 1) else IntroBackAction.Skip

private data class IntroPageContent(
    val titleRes: Int,
    val bodyRes: Int,
    val icon: ImageVector? = null,
)

private val IntroPages = listOf(
    IntroPageContent(
        titleRes = R.string.intro_page_1_title,
        bodyRes = R.string.intro_page_1_body,
    ),
    IntroPageContent(
        titleRes = R.string.intro_page_2_title,
        bodyRes = R.string.intro_page_2_body,
        icon = VayuIcons.Folders,
    ),
    IntroPageContent(
        titleRes = R.string.intro_page_3_title,
        bodyRes = R.string.intro_page_3_body,
        icon = VayuIcons.PlayCircle,
    ),
    IntroPageContent(
        titleRes = R.string.intro_page_4_title,
        bodyRes = R.string.intro_page_4_body,
        icon = VayuIcons.Lyrics,
    ),
)

@Composable
fun IntroScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = LocalVayuMotion.current
    val pagerState = rememberPagerState(pageCount = { INTRO_PAGE_COUNT })
    val scope = rememberCoroutineScope()

    fun goToPage(targetPage: Int) {
        scope.launch {
            if (motion.reducedMotion) {
                pagerState.scrollToPage(targetPage)
            } else {
                pagerState.animateScrollToPage(
                    page = targetPage,
                    animationSpec = motion.defaultSpring(),
                )
            }
        }
    }

    BackHandler {
        when (val action = resolveIntroBackAction(pagerState.currentPage)) {
            is IntroBackAction.GoToPage -> goToPage(action.pageIndex)
            IntroBackAction.Skip -> onFinish()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.standard),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onFinish) {
                Text(
                    text = stringResource(R.string.intro_skip),
                    style = typography.trackTitle,
                    color = colors.secondaryText,
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { pageIndex ->
            val page = IntroPages[pageIndex]
            val pageAnnouncement = stringResource(
                R.string.intro_page_indicator_cd,
                pageIndex + 1,
                INTRO_PAGE_COUNT,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = pageAnnouncement },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = spacing.standard),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (page.icon == null) {
                        Image(
                            painter = painterResource(R.drawable.ic_logo_tile),
                            contentDescription = null,
                            modifier = Modifier.size(96.dp),
                        )
                    } else {
                        Icon(
                            imageVector = page.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(72.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(spacing.section))

                    Text(
                        text = stringResource(page.titleRes),
                        style = typography.screenTitle,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )

                    Spacer(modifier = Modifier.height(spacing.standard))

                    Text(
                        text = stringResource(page.bodyRes),
                        style = typography.body,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.standard))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(INTRO_PAGE_COUNT) { index ->
                val isSelected = pagerState.currentPage == index
                val dotWidth by animateDpAsState(
                    targetValue = if (isSelected) 24.dp else 8.dp,
                    animationSpec = motion.dpSpring(),
                    label = "intro_dot_width",
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                colors.secondaryText.copy(alpha = 0.3f)
                            },
                        ),
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.largeSection))

        val isLastPage = pagerState.currentPage == INTRO_PAGE_COUNT - 1
        Button(
            onClick = {
                if (isLastPage) {
                    onFinish()
                } else {
                    goToPage(pagerState.currentPage + 1)
                }
            },
            shape = shapes.smallButton,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .heightIn(min = spacing.minTouchTarget),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = stringResource(
                    if (isLastPage) R.string.intro_done else R.string.intro_next,
                ),
                style = typography.trackTitle,
            )
        }
    }
}
