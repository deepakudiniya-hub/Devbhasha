package com.example.ui.screens

import com.example.ui.components.DevSheetDragHandle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.models.DreamCommentItem
import com.example.ui.models.PublicDreamItem
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.CommunityModerationManager
import com.example.utils.localizedString
import kotlinx.coroutines.launch

private fun Modifier.dreamSheetTopBorder(color: Color, cornerRadiusDp: Float = 20f): Modifier =
    this.drawWithContent {
        drawContent()
        val strokePx = 1.dp.toPx()
        val half = strokePx / 2f
        val radius = cornerRadiusDp.dp.toPx()
        val path = Path().apply {
            moveTo(half, size.height)
            lineTo(half, radius + half)
            quadraticTo(half, half, radius + half, half)
            lineTo(size.width - radius - half, half)
            quadraticTo(size.width - half, half, size.width - half, radius + half)
            lineTo(size.width - half, size.height)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokePx)
        )
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DreamFeedOverlays(
    userName: String,
    activeAuthUid: String,
    isGuest: Boolean,
    isHindi: Boolean,
    isVerifiedSadhak: Boolean,
    isPostingDream: Boolean,
    showShareSheet: Boolean,
    activeCommentsDream: PublicDreamItem?,
    activeComments: List<DreamCommentItem>,
    isLoadingComments: Boolean,
    isPostingComment: Boolean,
    blockedUserIds: Set<String>,
    reportTargetData: Triple<String, String, String>?,
    reportReason: String,
    pendingBlockUserId: String?,
    deleteDreamId: String?,
    deleteCommentTarget: Pair<String, String>?,
    onDismissShareSheet: () -> Unit,
    onShareDream: (text: String, isAnonymous: Boolean, onClear: () -> Unit) -> Unit,
    onAskSadhakPrivate: (String) -> Unit,
    onDismissComments: () -> Unit,
    onPostComment: (text: String, role: String, onClear: () -> Unit) -> Unit,
    onRequestDeleteComment: (Pair<String, String>) -> Unit,
    onRequestReport: (Triple<String, String, String>) -> Unit,
    onReportReasonChange: (String) -> Unit,
    onDismissReport: () -> Unit,
    onRequestBlock: (String) -> Unit,
    onDismissBlock: () -> Unit,
    onDismissDeleteDream: () -> Unit,
    onConfirmDeleteDream: (String) -> Unit,
    onDismissDeleteComment: () -> Unit,
    onConfirmDeleteComment: (String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val sheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    val sheetBorder = if (isDark) colorScheme.outline else colorScheme.outline.copy(alpha = 0.9f)
    val dialogShape = RoundedCornerShape(20.dp)

    if (showShareSheet) {
        val shareSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!isPostingDream) onDismissShareSheet() },
            sheetState = shareSheetState,
            containerColor = colorScheme.background,
            tonalElevation = 0.dp,
            shape = sheetShape,
            dragHandle = null,
            modifier = Modifier.testTag("share_dream_bottom_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(sheetShape)
                    .background(colorScheme.background)
                    .dreamSheetTopBorder(sheetBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DevSheetDragHandle()
                }
                ShareDreamSheetContent(
                    seekerName = userName,
                    isPosting = isPostingDream,
                    isHindi = isHindi,
                    onShareDream = onShareDream,
                    onAskSadhakPrivate = onAskSadhakPrivate,
                    onClose = {
                        scope.launch {
                            shareSheetState.hide()
                            onDismissShareSheet()
                        }
                    }
                )
            }
        }
    }

    if (activeCommentsDream != null) {
        val detailSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissComments,
            sheetState = detailSheetState,
            containerColor = colorScheme.background,
            tonalElevation = 0.dp,
            shape = sheetShape,
            dragHandle = null,
            modifier = Modifier.testTag("dream_comments_bottom_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(sheetShape)
                    .background(colorScheme.background)
                    .dreamSheetTopBorder(sheetBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DevSheetDragHandle()
                }
                DreamCommentsSheetContent(
                    dream = activeCommentsDream,
                    comments = activeComments.filter { it.userId !in blockedUserIds },
                    isLoading = isLoadingComments,
                    isPosting = isPostingComment,
                    isVerifiedSadhak = isVerifiedSadhak,
                    isHindi = isHindi,
                    currentUserId = activeAuthUid,
                    onClose = {
                        scope.launch {
                            detailSheetState.hide()
                            onDismissComments()
                        }
                    },
                    onAskDeeper = {
                        onDismissComments()
                        onAskSadhakPrivate(activeCommentsDream.dreamText)
                    },
                    onPostComment = onPostComment,
                    onDeleteComment = { comment ->
                        onRequestDeleteComment(activeCommentsDream.dreamId to comment.commentId)
                    },
                    onReportComment = { comment ->
                        onReportReasonChange("Spam")
                        onRequestReport(Triple("comment", comment.commentId, comment.userId))
                    },
                    onBlockUser = onRequestBlock
                )
            }
        }
    }

    reportTargetData?.let { (targetType, targetId, ownerId) ->
        AlertDialog(
            onDismissRequest = onDismissReport,
            shape = dialogShape,
            containerColor = colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier.border(1.dp, colorScheme.outline, dialogShape),
            title = {
                val titleRes = when (targetType) {
                    "dream" -> R.string.dream_report_dream_title
                    "comment" -> R.string.dream_report_comment_title
                    else -> R.string.dream_report_generic_title
                }
                Text(
                    text = context.localizedString(titleRes, isHindi),
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = context.localizedString(R.string.dream_report_reason_prompt, isHindi),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                    CommunityModerationManager.REPORT_REASONS.forEach { reason ->
                        val reasonLabel = when (reason) {
                            "Spam" -> context.localizedString(R.string.dream_reason_spam, isHindi)
                            "Abusive" -> context.localizedString(R.string.dream_reason_abusive, isHindi)
                            "Self-harm" -> context.localizedString(R.string.dream_reason_self_harm, isHindi)
                            "Other" -> context.localizedString(R.string.dream_reason_other, isHindi)
                            else -> reason
                        }
                        val isReasonSelected = reportReason == reason
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onReportReasonChange(reason) }
                                .semantics(mergeDescendants = true) {
                                    role = Role.RadioButton
                                    selected = isReasonSelected
                                }
                        ) {
                            RadioButton(
                                selected = isReasonSelected,
                                onClick = null
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(reasonLabel, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurface)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        CommunityModerationManager.reportContent(
                            context = context,
                            targetType = targetType,
                            targetId = targetId,
                            ownerId = ownerId,
                            reason = reportReason
                        )
                        onDismissReport()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = context.localizedString(R.string.dream_report_cta, isHindi),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissReport) {
                    Text(
                        text = context.localizedString(R.string.dream_cancel, isHindi),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }

    pendingBlockUserId?.let { targetUserId ->
        AlertDialog(
            onDismissRequest = onDismissBlock,
            shape = dialogShape,
            containerColor = colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier.border(1.dp, colorScheme.outline, dialogShape),
            title = {
                Text(
                    text = context.localizedString(R.string.dream_block_title, isHindi),
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = context.localizedString(R.string.dream_block_body, isHindi),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissBlock()
                        CommunityModerationManager.blockUser(context, targetUserId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError
                    )
                ) {
                    Text(
                        text = context.localizedString(R.string.dream_block_cta, isHindi),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissBlock) {
                    Text(
                        text = context.localizedString(R.string.dream_cancel, isHindi),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }

    deleteDreamId?.let { targetDreamId ->
        AlertDialog(
            onDismissRequest = onDismissDeleteDream,
            shape = dialogShape,
            containerColor = colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier.border(1.dp, colorScheme.outline, dialogShape),
            title = {
                Text(
                    text = context.localizedString(R.string.dream_delete_title, isHindi),
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = context.localizedString(R.string.dream_delete_body, isHindi),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmDeleteDream(targetDreamId) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_dream_button")
                ) {
                    Text(
                        text = context.localizedString(R.string.dream_delete_cta, isHindi),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteDream) {
                    Text(
                        text = context.localizedString(R.string.dream_cancel, isHindi),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }

    deleteCommentTarget?.let { (targetDreamId, targetCommentId) ->
        AlertDialog(
            onDismissRequest = onDismissDeleteComment,
            shape = dialogShape,
            containerColor = colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier.border(1.dp, colorScheme.outline, dialogShape),
            title = {
                Text(
                    text = context.localizedString(R.string.dream_delete_reply_title, isHindi),
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = context.localizedString(R.string.dream_delete_reply_body, isHindi),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmDeleteComment(targetDreamId, targetCommentId) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_comment_button")
                ) {
                    Text(
                        text = context.localizedString(R.string.dream_delete_cta, isHindi),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteComment) {
                    Text(
                        text = context.localizedString(R.string.dream_cancel, isHindi),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }
}
