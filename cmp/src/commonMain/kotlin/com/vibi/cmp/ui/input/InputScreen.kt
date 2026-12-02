package com.vibi.cmp.ui.input

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.vibi.cmp.platform.rememberMediaPickerLauncher
import com.vibi.shared.ui.credits.ServiceCreditNotice
import com.vibi.cmp.theme.LocalVibiColors
import com.vibi.cmp.theme.LocalVibiTypography
import com.vibi.cmp.theme.VibiSpacing
import com.vibi.cmp.ui.account.UserAvatarButton
import com.vibi.cmp.ui.components.VibiDialog
import com.vibi.cmp.ui.components.VibiPrimaryButton
import com.vibi.cmp.ui.account.UserMenuSheet
import com.vibi.cmp.ui.cupertino.BodyText
import com.vibi.cmp.ui.cupertino.PageScaffold
import com.vibi.cmp.ui.cupertino.SecondaryText
import com.vibi.cmp.ui.cupertino.Section
import com.vibi.cmp.ui.cupertino.SectionRow
import com.vibi.shared.domain.model.ValidationError
import com.vibi.shared.domain.model.ValidationResult
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.vibi.shared.ui.account.UserMenuViewModel
import com.vibi.shared.platform.currentTimeMillis
import com.vibi.shared.platform.formatRelative
import com.vibi.shared.platform.formatTimestamp
import com.vibi.shared.ui.input.DraftSummary
import com.vibi.shared.ui.input.InputViewModel
import com.vibi.shared.ui.input.PreparingSummary
import com.vibi.shared.ui.input.VideoPreparationStage
import com.vibi.shared.ui.timeline.localizeProgressReason
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun InputScreen(
    onNavigateToTimeline: (projectId: String) -> Unit,
    onSignedOut: () -> Unit,
    viewModel: InputViewModel = koinViewModel(),
    userMenuViewModel: UserMenuViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val userMenuState by userMenuViewModel.uiState.collectAsState()
    var menuOpen by remember { mutableStateOf(false) }
    // "준비중" 카드 X 취소 경고 대상 projectId (null = 닫힘). "다시 보지 않기" 영속 시엔 경고 없이 바로 취소.
    var cancelWarnProjectId by remember { mutableStateOf<String?>(null) }
    // Draft 카드 X 삭제 확인 대상 projectId (null = 닫힘). "다시 보지 않기" 영속 시엔 확인 없이 바로 삭제.
    var deleteWarnProjectId by remember { mutableStateOf<String?>(null) }

    // 화면 재진입 시 이전 비디오/검증/언어 선택 리셋. drafts ("이어서 작업") 카드는
    // EditProjectRepository.observeAllProjects() 가 영속 상태에서 직접 읽어 노출.
    LaunchedEffect(Unit) { viewModel.onResetSelection() }

    // 홈 진입 시마다 BFF 권위 잔액 1회 refresh — 분리(차감)·구매·다른 기기 변경을 프로필 sheet 를
    // 열지 않아도 크레딧 배지에 반영. Timeline 등에서 돌아올 때도 재진입으로 다시 동기화된다.
    // refreshBalance 는 viewModelScope fire-and-forget 이라 화면 표시를 막지 않는다.
    LaunchedEffect(userMenuViewModel) { userMenuViewModel.refreshBalance() }

    LaunchedEffect(viewModel) {
        viewModel.navigateToTimeline.collect { projectId ->
            onNavigateToTimeline(projectId)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.navigateToLogin.collect { onSignedOut() }
    }

    val pickLauncher = rememberMediaPickerLauncher { uri -> viewModel.onVideoPicked(uri) }

    PageScaffold(
        title = "VIBI",
        trailing = {
            UserAvatarButton(
                user = userMenuState.user,
                onClick = { menuOpen = true },
            )
        }
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(4.dp))
            GreetingRow(
                name = userMenuState.user?.name,
                credits = userMenuState.credits,
            )

            // 서비스(Perso 계정) 크레딧 소진 공지 — GET /credits 응답의 separationAvailable=false
            // 일 때만 노출. 홈 진입마다 refreshBalance 로 갱신되므로 별도 조회 없음.
            if (!userMenuState.separationAvailable) {
                Spacer(Modifier.height(12.dp))
                ServiceOutOfCreditsNotice()
            }

            // Hero CTA — 화면에 들어오자마자 가장 큰 element 가 "갤러리에서 영상 선택".
            // 카드 전체가 클릭 가능. 영상 선택 후에도 홈 화면을 그대로 유지 — "다른 영상 선택" 으로
            // 변환하지 않는다 (선택 직후엔 로딩 오버레이 → 분리 확인 팝업으로 흐름이 이어짐).
            Spacer(Modifier.height(16.dp))
            // 서비스(Perso) quota 소진 시 영상 선택부터 차단 — 선택·로딩을 거쳐 확인 팝업에서
            // 거절당하면 개인 잔액 문제로 오해하기 때문. 사유는 위 배너 + 카드 부제로 안내.
            val pickBlocked = state.videoPickBlocked
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF6E45E2),
                                Color(0xFF88D3CE)
                            )
                        )
                    )
                    // 비활성 표현은 카드 전체 alpha 가 아니라 스크림 — 차단 사유 문구까지 흐려져
                    // 정작 읽어야 할 때 안 읽히는 것 방지.
                    .then(if (pickBlocked) Modifier.background(Color(0x66000000)) else Modifier)
                    .clickable(enabled = !pickBlocked, role = Role.Button) { pickLauncher() }
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    // 큰 갤러리 글리프 — 사진 아이콘 자리. UTF 글리프로 무료, 추후 vector asset 교체 가능.
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "▶",
                            modifier = Modifier.clearAndSetSemantics {},
                            style = TextStyle(
                                fontSize = 30.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "영상 선택",
                        style = TextStyle(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (pickBlocked) {
                            ServiceCreditNotice.SHORT
                        } else {
                            "영상에서 목소리와 배경음을 분리해 보세요."
                        },
                        style = TextStyle(
                            fontSize = 13.sp,
                            color = if (pickBlocked) Color.White else Color(0xCCFFFFFF),
                        )
                    )
                }
            }

            // 선택된 영상 메타·검증 결과 박스는 노출하지 않는다.
            // Invalid 인 경우에만 사용자에게 사유를 알려준다.
            (state.validationResult as? ValidationResult.Invalid)?.let { v ->
                Section {
                    SectionRow {
                        Text(
                            v.reason.userMessage(),
                            style = TextStyle(
                                fontSize = 17.sp,
                                color = Color(0xFFFF453A),
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }

            // "작업 준비중" — 영상 선택 직후 백그라운드로 전체 음원분리가 도는 프로젝트들.
            // drafts 위에 위치. 분리 완료되면 카드가 여기서 빠지고 아래 "이어서 작업"으로 내려간다.
            if (state.preparing.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "분리 중인 영상",
                    style = TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "소리 분리가 끝나면 편집할 수 있어요.",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(items = state.preparing, key = { it.projectId }) { item ->
                        PreparingCard(
                            item = item,
                            onRetry = { viewModel.onRetryPreparing(item.projectId) },
                            onDelete = {
                                if (viewModel.preparingCancelNeedsWarning(item.failed)) {
                                    cancelWarnProjectId = item.projectId
                                } else {
                                    viewModel.onDeleteDraft(item.projectId)
                                }
                            },
                        )
                    }
                }
            }

            // "이어서 작업" — drafts 가 비어있으면 섹션 자체 숨김.
            // (갤러리에서 영상 선택 섹션 아래에 위치 — 신규 영상 선택 흐름이 우선.)
            if (state.drafts.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "편집 중인 영상",
                    style = TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "편집 중인 영상은 7일간 보관해요.",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(items = state.drafts, key = { it.projectId }) { draft ->
                        DraftCard(
                            draft = draft,
                            onClick = { viewModel.onContinueDraft(draft.projectId) },
                            onDelete = {
                                if (viewModel.draftDeleteNeedsWarning) {
                                    deleteWarnProjectId = draft.projectId
                                } else {
                                    viewModel.onDeleteDraft(draft.projectId)
                                }
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
      }
    }

    state.videoPreparationStage?.let { stage ->
        val tokens = LocalVibiColors.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.backgroundPrimary.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {},
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(VibiSpacing.sm),
            ) {
                Text(
                    text = when (stage) {
                        VideoPreparationStage.CHECKING_VIDEO -> "영상 확인 중"
                        VideoPreparationStage.CHECKING_SEPARATION_COST -> "분리 비용 확인 중"
                    },
                    style = LocalVibiTypography.current.bodyMd,
                    color = tokens.onBackgroundPrimary,
                )
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = tokens.accent,
                    trackColor = tokens.onBackgroundPrimary.copy(alpha = 0.22f),
                )
            }
        }
    }

    if (menuOpen) {
        UserMenuSheet(
            onDismiss = { menuOpen = false },
            onSignedOut = {
                menuOpen = false
                onSignedOut()
            },
            viewModel = userMenuViewModel,
        )
    }

    // 분리 시작 확인 — 영상 선택 직후 바로 분리하지 않고, 영상 길이만큼의 크레딧 소모를 고지한 뒤 시작.
    // 차감량(분당 1크레딧, 올림)은 BFF 가 단일 source 로 state.separationCreditCost 에 담긴다.
    // 취소하면 선택만 해제(크레딧 미소모). 잔액 부족 시엔 시작 후 "준비중" 카드가 실패로 안내.
    if (state.awaitingSeparationConfirm) {
        val credits = state.separationCreditCost ?: 1
        val tokens = LocalVibiColors.current
        val typo = LocalVibiTypography.current
        VibiDialog(
            title = "이 영상의 소리를 분리할까요?",
            onDismiss = { viewModel.onCancelStartSeparation() },
            primary = {
                VibiPrimaryButton(
                    "분리 시작",
                    enabled = state.separationServiceAvailable,
                    onClick = { viewModel.onConfirmStartSeparation() },
                )
            },
        ) {
            Text(
                text = if (state.separationServiceAvailable) {
                    "소리를 분리하는 데 ${credits}크레딧을 사용해요."
                } else {
                    // 서비스(Perso) quota 소진 — Start 비활성 사유. 개인 잔액과 무관.
                    ServiceCreditNotice.BODY
                },
                style = typo.bodySm,
                color = tokens.mutedText,
            )
        }
    }

    // "준비중" 카드 X 취소 경고 — 진행 중 분리는 어느 단계든 취소 시 크레딧 환불이 안 되므로 항상 고지.
    // "다시 보지 않기" 체크는 계정별로 영속(타임라인 취소 경로와 공유)돼 다음부터는 바로 취소된다.
    cancelWarnProjectId?.let { projectId ->
        val tokens = LocalVibiColors.current
        val typo = LocalVibiTypography.current
        var dontShowAgain by remember(projectId) { mutableStateOf(false) }
        // 우측 상단 X = 기존 "Keep processing" 과 동일하게 그냥 닫기(폴링 유지).
        VibiDialog(
            title = "소리 분리를 중단할까요?",
            onDismiss = { cancelWarnProjectId = null },
            primary = {
                VibiPrimaryButton(
                    "분리 중단",
                    destructive = true,
                    onClick = {
                        if (dontShowAgain) viewModel.setSkipSeparationCancelWarning(true)
                        viewModel.onDeleteDraft(projectId)
                        cancelWarnProjectId = null
                    },
                )
            },
        ) {
            Text(
                "분리를 중단하면 이 프로젝트가 삭제돼요. " +
                    "이미 사용한 크레딧은 환불되지 않아요.",
                style = typo.bodySm,
                color = tokens.mutedText,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { dontShowAgain = !dontShowAgain },
            ) {
                Checkbox(
                    checked = dontShowAgain,
                    onCheckedChange = { dontShowAgain = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = tokens.accent,
                        uncheckedColor = tokens.mutedText,
                    ),
                )
                Text(
                    "다시 보지 않기",
                    style = typo.bodySm,
                    color = tokens.onBackgroundPrimary,
                )
            }
        }
    }

    // Draft 카드 X 삭제 확인 — 프로젝트와 편집 내역이 되돌릴 수 없이 지워지므로 기본은 확인 후 삭제.
    // "다시 보지 않기" 체크는 계정별로 영속돼 다음부터는 바로 삭제된다.
    deleteWarnProjectId?.let { projectId ->
        val tokens = LocalVibiColors.current
        val typo = LocalVibiTypography.current
        var dontShowAgain by remember(projectId) { mutableStateOf(false) }
        VibiDialog(
            title = "이 영상을 삭제할까요?",
            onDismiss = { deleteWarnProjectId = null },
            primary = {
                VibiPrimaryButton(
                    "삭제",
                    destructive = true,
                    onClick = {
                        if (dontShowAgain) viewModel.setSkipDraftDeleteWarning(true)
                        viewModel.onDeleteDraft(projectId)
                        deleteWarnProjectId = null
                    },
                )
            },
        ) {
            Text(
                "이 영상과 편집 내용이 함께 삭제돼요. 삭제한 뒤에는 복구할 수 없어요.",
                style = typo.bodySm,
                color = tokens.mutedText,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { dontShowAgain = !dontShowAgain },
            ) {
                Checkbox(
                    checked = dontShowAgain,
                    onCheckedChange = { dontShowAgain = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = tokens.accent,
                        uncheckedColor = tokens.mutedText,
                    ),
                )
                Text(
                    "다시 보지 않기",
                    style = typo.bodySm,
                    color = tokens.onBackgroundPrimary,
                )
            }
        }
    }
}

/**
 * "이어서 작업" 한 카드. 클릭 → onContinueDraft, 우상단 X → onDeleteDraft.
 *
 * title 이 null 이면 createdAt 의 fallback 표시. 본 phase 에선 타이틀 편집 UI / 썸네일 추출
 * 없음 — minimal text-only 카드.
 */
@Composable
private fun DraftCard(
    draft: DraftSummary,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val titleText = draft.title?.takeIf { it.isNotBlank() }
        ?: formatTimestamp(draft.createdAt)
    val now = currentTimeMillis()
    val relative = "마지막 편집 · " + formatRelative(draft.updatedAt, now)

    Box(
        modifier = Modifier
            .width(220.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF2C2C2E),
                        Color(0xFF1C1C1E),
                    )
                )
            )
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 비디오 한 장면 썸네일 — InputViewModel 이 사전 추출한 JPEG path 를 Coil AsyncImage 로 표시.
            // ExoPlayer/AVPlayer 인스턴스 없이 정적 이미지 한 장만 메모리 → drafts N개에서도 비용 일정.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                val thumb = draft.thumbnailPath
                if (!thumb.isNullOrBlank()) {
                    AsyncImage(
                        model = thumb,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                Text(
                    text = titleText,
                    maxLines = 1,
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    ),
                    modifier = Modifier.padding(end = 24.dp)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = relative,
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = Color(0xCCFFFFFF),
                    )
                )
                draft.jobsRunningSummary?.let { summary ->
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF30D158))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = summary,
                            style = TextStyle(
                                fontSize = 11.sp,
                                color = Color(0xCCFFFFFF),
                            )
                        )
                    }
                }
            }
        }
        // 우상단 작은 X 버튼 — 카드 전체 클릭 영역과 분리하기 위해 별도 clickable Box.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onDelete)
                .semantics { contentDescription = "편집 중인 영상 삭제" },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "✕",
                modifier = Modifier.background(Color(0x88000000), CircleShape).padding(5.dp).clearAndSetSemantics {},
                style = TextStyle(
                    fontSize = 12.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            )
        }
    }
}

/**
 * "작업 준비중" 한 카드. [DraftCard] 와 같은 썸네일/레이아웃이되, 하단에 음원분리 진행 바 + 퍼센트를
 * 보여준다. 진행 중에는 탭 비활성(분리 완료 전 에디터 진입 불가), 실패 시 "다시 시도" 노출.
 */
@Composable
private fun PreparingCard(
    item: PreparingSummary,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
) {
    val titleText = item.title?.takeIf { it.isNotBlank() }
        ?: formatTimestamp(item.createdAt)

    Box(
        modifier = Modifier
            .width(220.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF2C2C2E),
                        Color(0xFF1C1C1E),
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                val thumb = item.thumbnailPath
                if (!thumb.isNullOrBlank()) {
                    AsyncImage(
                        model = thumb,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                Text(
                    text = titleText,
                    maxLines = 1,
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    ),
                    modifier = Modifier.padding(end = 24.dp)
                )
                Spacer(Modifier.height(8.dp))
                if (item.failed) {
                    Text(
                        // BFF 가 내려준 friendly 실패 안내(progressReason)를 그대로 표시 — 크레딧 부족은
                        // 전용 문구, 그 외는 서버 문구(없으면 generic 폴백).
                        text = when {
                            item.insufficientCredits -> "크레딧이 부족해요"
                            else -> item.progressReason ?: "소리를 분리하지 못했어요"
                        },
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = Color(0xFFFF453A),
                            fontWeight = FontWeight.Medium,
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x33FFFFFF))
                            .clickable(onClick = onRetry)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "다시 시도",
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                            )
                        )
                    }
                } else {
                    LinearProgressIndicator(
                        progress = { (item.progress / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = Color(0xFF30D158),
                        trackColor = Color(0x33FFFFFF),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${item.progress}% · ${localizeProgressReason(item.progressReason)}",
                        style = TextStyle(
                            fontSize = 11.sp,
                            color = Color(0xCCFFFFFF),
                        )
                    )
                }
            }
        }
        // 우상단 X — 준비중 취소(프로젝트 삭제). DraftCard 와 동일 패턴.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onDelete)
                .semantics { contentDescription = "분리 작업 취소" },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "✕",
                modifier = Modifier.background(Color(0x88000000), CircleShape).padding(5.dp).clearAndSetSemantics {},
                style = TextStyle(
                    fontSize = 12.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            )
        }
    }
}

/**
 * 서비스(Perso 계정) 크레딧 소진 공지. 이 상태에선 새 분리 요청이 실패하므로 시도 전에 메인화면에서
 * 미리 알린다. 사용자 개인 잔액과 무관한 전역 상태 — [FreeCreditsUsedNote] 와 같은 중립 안내 규약
 * (CTA·행동 유도 없음).
 */
@Composable
private fun ServiceOutOfCreditsNotice() {
    val tokens = LocalVibiColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.gradientPeach.copy(alpha = 0.35f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = ServiceCreditNotice.TITLE,
            style = TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = ServiceCreditNotice.BODY,
            style = TextStyle(
                fontSize = 12.sp,
                color = tokens.mutedText,
            ),
        )
    }
}

@Composable
private fun GreetingRow(name: String?, credits: Int) {
    val safeName = name?.trim()?.takeIf { it.isNotBlank() }
    val title = if (safeName != null) "${safeName}님, 안녕하세요" else "어떤 영상을 편집할까요?"
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }
        // 잔여 크레딧 칩은 결제(iapEnabled)와 무관하게 항상 노출 — 무료 선출시에도 남은 무료
        // 분리 횟수를 보여준다. 구매/충전 UI 만 iapEnabled 로 게이팅(다른 화면에서 처리).
        val tokens = LocalVibiColors.current
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(tokens.chipBg)
                .clearAndSetSemantics { contentDescription = "남은 크레딧 ${credits}개" }
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = "✦",
                style = TextStyle(fontSize = 12.sp, color = tokens.accent)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "$credits",
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            )
        }
    }
}

private fun ValidationError.userMessage(): String = when (this) {
    ValidationError.UNSUPPORTED_FORMAT ->
        "MP4, MOV 또는 WebM 형식의 영상을 선택해 주세요."
    ValidationError.DURATION_EXCEEDS_LIMIT ->
        "길이가 5분 이하인 영상을 선택해 주세요."
    ValidationError.RESOLUTION_EXCEEDS_LIMIT ->
        "영상의 긴 쪽 해상도가 1920픽셀 이하여야 해요."
    ValidationError.METADATA_UNREADABLE ->
        "영상을 읽을 수 없어요. 다른 파일을 선택해 주세요."
}
