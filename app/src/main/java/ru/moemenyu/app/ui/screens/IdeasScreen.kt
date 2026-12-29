package ru.moemenyu.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.moemenyu.app.R
import ru.moemenyu.app.data.CommunityComment
import ru.moemenyu.app.data.CommunityIdea
import ru.moemenyu.app.data.DoneIdea
import ru.moemenyu.app.data.UserIdentity
import ru.moemenyu.app.domain.IdeaRules
import ru.moemenyu.app.domain.Weeks
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.Tabs
import ru.moemenyu.app.ui.components.EmptyState
import ru.moemenyu.app.ui.components.EmojiTile
import ru.moemenyu.app.ui.components.Pill
import ru.moemenyu.app.ui.components.PrimaryButton
import ru.moemenyu.app.ui.components.ScreenHeader
import ru.moemenyu.app.ui.components.SecondaryButton
import ru.moemenyu.app.ui.components.SoftCard

@Composable
fun IdeasScreen(vm: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    var tab by rememberSaveable { mutableStateOf(0) }
    var showSubmit by remember { mutableStateOf(false) }
    var reportIdeaId by remember { mutableStateOf<String?>(null) }
    val voting = remember(vm.ideas) { IdeaRules.sortedForVoting(vm.ideas) }
    val myIdea = vm.myIdea

    LaunchedEffect(Unit) { vm.loadCommunity() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                title = "Идеи сообщества",
                subtitle = "Одна идея в неделю · побеждает та, что набрала больше лайков",
                trailing = {
                    BadgedBox(
                        badge = {
                            if (vm.unreadNotifications > 0) {
                                Badge { Text(if (vm.unreadNotifications > 99) "99+" else vm.unreadNotifications.toString()) }
                            }
                        }
                    ) {
                        IconButton(onClick = vm::openNotifications) {
                            Icon(
                                painter = painterResource(R.drawable.ic_notifications),
                                contentDescription = "Уведомления",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    IconButton(onClick = vm::refreshIdeas, enabled = !vm.ideasLoading) {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = "Обновить идеи",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
            )
        }
        item {
            IdeasTabs(
                selected = tab,
                doneCount = vm.doneIdeas.size,
                onSelect = { tab = it },
            )
        }

        if (tab == 0) {
            item {
                SoftCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.primaryContainer.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Неделя ${Weeks.formatRange(vm.ideasWeekId)}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Приём идей и голосование до воскресенья 23:59 МСК",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item {
                SubmitIdeaCard(
                    myIdea = myIdea,
                    identity = vm.identity,
                    onPropose = { showSubmit = true },
                    onOpenProfile = { vm.switchTab(Tabs.PROFILE) },
                )
            }
            vm.previousWinner?.let { winner ->
                item {
                    PreviousWinnerCard(winner = winner, weekId = vm.previousWinnerWeekId)
                }
            }
            when {
                vm.ideasLoading && voting.isEmpty() -> item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.primary)
                        Spacer(Modifier.height(8.dp))
                        Text("Загружаем идеи…", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
                voting.isEmpty() && vm.ideasError != null -> item {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            vm.ideasError ?: "Не удалось загрузить идеи",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        SecondaryButton(
                            text = "Повторить",
                            onClick = vm::refreshIdeas,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                voting.isEmpty() -> item {
                    EmptyState(
                        emoji = "💡",
                        title = "Идей пока нет",
                        text = "Предложите первую — что добавить или изменить в приложении?",
                    )
                }
                else -> {
                    items(voting, key = { it.id }) { idea ->
                        IdeaCard(
                            idea = idea,
                            isMine = idea.authorUid == vm.communityUid,
                            pending = idea.id in vm.likesInFlight,
                            myUid = vm.communityUid,
                            hasNickname = vm.identity.hasNickname,
                            comments = vm.commentsByIdea[idea.id],
                            commentsLoading = idea.id in vm.commentsLoading,
                            commentSubmitting = idea.id in vm.commentSubmitting,
                            onLike = { vm.toggleIdeaLike(idea.id) },
                            onReport = { reportIdeaId = idea.id },
                            onLoadComments = { vm.loadComments(idea.id) },
                            onAddComment = { text, cb -> vm.addComment(idea.id, text, cb) },
                            onDeleteComment = { commentId -> vm.deleteComment(idea.id, commentId) },
                            onOpenProfile = { vm.switchTab(Tabs.PROFILE) },
                        )
                    }
                    if (vm.ideasError != null) {
                        item {
                            Text(
                                vm.ideasError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error,
                            )
                        }
                    }
                }
            }
        } else {
            if (vm.doneIdeas.isEmpty()) {
                item {
                    EmptyState(
                        emoji = "🛠️",
                        title = "Пока ничего не реализовано",
                        text = "Идеи, победившие в голосовании и уже сделанные, появятся здесь.",
                    )
                }
            } else {
                items(vm.doneIdeas, key = { it.id }) { done ->
                    DoneIdeaCard(done)
                }
            }
        }
    }

    if (showSubmit) {
        SubmitIdeaDialog(
            vm = vm,
            onDismiss = { showSubmit = false },
        )
    }
    reportIdeaId?.let { id ->
        AlertDialog(
            onDismissRequest = { reportIdeaId = null },
            containerColor = colors.surfaceContainerLowest,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Пожаловаться на идею?") },
            text = {
                Text(
                    "Если идея нарушает правила, она будет скрыта после нескольких жалоб.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.reportIdea(id)
                    reportIdeaId = null
                }) { Text("Пожаловаться", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { reportIdeaId = null }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun IdeasTabs(selected: Int, doneCount: Int, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainerLowest)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val labels = listOf("Голосование", if (doneCount > 0) "Сделано ($doneCount)" else "Сделано")
        labels.forEachIndexed { index, label ->
            val active = selected == index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) colors.primary else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) colors.onPrimary else colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SubmitIdeaCard(
    myIdea: CommunityIdea?,
    identity: UserIdentity,
    onPropose: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        if (myIdea != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ваша идея на этой неделе", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Pill(text = "отправлена", container = colors.primaryContainer, content = colors.onPrimaryContainer)
            }
            Spacer(Modifier.height(6.dp))
            Text(myIdea.text, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "Новую идею можно предложить с понедельника.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        } else if (!identity.hasNickname) {
            Text("Нужен ник, чтобы предложить идею", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Ник и аватар выбираются в профиле — они показываются рядом с вашей идеей.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            PrimaryButton(text = "Выбрать ник в профиле", onClick = onOpenProfile, modifier = Modifier.fillMaxWidth())
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Есть идея?", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Одна идея в неделю. Побеждает самая популярная.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                EmojiTile(emoji = identity.emoji, size = 42.dp, emojiSize = 22, background = colors.primaryContainer.copy(alpha = 0.6f))
            }
            Spacer(Modifier.height(10.dp))
            PrimaryButton(
                text = "Предложить идею",
                onClick = onPropose,
                modifier = Modifier.fillMaxWidth(),
                iconRes = R.drawable.ic_ideas,
            )
        }
    }
}

@Composable
private fun PreviousWinnerCard(winner: CommunityIdea, weekId: String) {
    val colors = MaterialTheme.colorScheme
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Победитель прошлой недели",
                style = MaterialTheme.typography.titleSmall,
                color = colors.primary,
                modifier = Modifier.weight(1f),
            )
            Pill(
                text = if (winner.isInProgress) "в работе" else "победитель",
                container = colors.tertiaryContainer.copy(alpha = 0.75f),
                content = colors.onTertiaryContainer,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(winner.text, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "${winner.authorEmoji} ${winner.authorNickname.ifBlank { "Участник" }} · ♥ ${winner.likeCount} · ${Weeks.formatRange(weekId)}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun IdeaCard(
    idea: CommunityIdea,
    isMine: Boolean,
    pending: Boolean,
    myUid: String?,
    hasNickname: Boolean,
    comments: List<CommunityComment>?,
    commentsLoading: Boolean,
    commentSubmitting: Boolean,
    onLike: () -> Unit,
    onReport: () -> Unit,
    onLoadComments: () -> Unit,
    onAddComment: (String, (Boolean) -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit,
    onOpenProfile: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var commentsOpen by rememberSaveable(idea.id) { mutableStateOf(false) }
    var commentText by remember(idea.id) { mutableStateOf("") }
    var commentError by remember(idea.id) { mutableStateOf<String?>(null) }

    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            EmojiTile(
                emoji = idea.authorEmoji,
                size = 42.dp,
                emojiSize = 22,
                background = colors.primaryContainer.copy(alpha = 0.55f),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        idea.authorNickname.ifBlank { "Участник" },
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    if (idea.isInProgress) {
                        Pill(text = "в работе", container = colors.tertiaryContainer.copy(alpha = 0.75f), content = colors.onTertiaryContainer)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(idea.text, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(4.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onLike,
                    enabled = !pending,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(if (idea.likedByMe) R.drawable.ic_heart_filled else R.drawable.ic_heart),
                        contentDescription = if (idea.likedByMe) "Убрать лайк" else "Нравится",
                        tint = if (idea.likedByMe) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text(
                    idea.likeCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (idea.likedByMe) colors.primary else colors.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "💬 Комментарии" + if (comments != null) " (${comments.size})" else "",
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        commentsOpen = !commentsOpen
                        if (commentsOpen) onLoadComments()
                    }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
            )
            Spacer(Modifier.weight(1f))
            if (!isMine) {
                Text(
                    "Пожаловаться",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onReport)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        }
        if (commentsOpen) {
            Spacer(Modifier.height(4.dp))
            when {
                commentsLoading && comments == null -> Text(
                    "Загружаем комментарии…",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                comments.isNullOrEmpty() -> Text(
                    "Пока нет комментариев — напишите первым.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                else -> {
                    comments.forEach { comment ->
                        CommentRow(
                            comment = comment,
                            canDelete = myUid != null && comment.authorUid == myUid,
                            onDelete = { onDeleteComment(comment.id) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (!hasNickname) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Чтобы комментировать, выберите ник.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onOpenProfile) { Text("Выбрать") }
                }
            } else {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = {
                        commentText = it.take(IdeaRules.MAX_COMMENT_LENGTH + 20)
                        commentError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Комментарий…") },
                    maxLines = 4,
                    isError = commentError != null,
                    supportingText = {
                        Text(
                            commentError ?: "${commentText.trim().length}/${IdeaRules.MAX_COMMENT_LENGTH}",
                            color = if (commentError != null) colors.error else colors.onSurfaceVariant,
                        )
                    },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = {
                            val error = IdeaRules.validateComment(commentText)
                            if (error != null) {
                                commentError = error
                            } else {
                                onAddComment(commentText) { ok ->
                                    if (ok) {
                                        commentText = ""
                                        commentError = null
                                    }
                                }
                            }
                        },
                        enabled = commentText.isNotBlank() && !commentSubmitting,
                    ) {
                        Text(if (commentSubmitting) "Отправляем…" else "Отправить", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentRow(
    comment: CommunityComment,
    canDelete: Boolean,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        EmojiTile(
            emoji = comment.authorEmoji,
            size = 30.dp,
            emojiSize = 16,
            background = colors.surfaceContainer,
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                comment.authorNickname.ifBlank { "Участник" },
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
            Text(comment.text, style = MaterialTheme.typography.bodySmall)
        }
        if (canDelete) {
            Text(
                "Удалить",
                style = MaterialTheme.typography.labelSmall,
                color = colors.error,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onDelete)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun DoneIdeaCard(done: DoneIdea) {
    val colors = MaterialTheme.colorScheme
    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiTile(
                emoji = done.authorEmoji,
                size = 38.dp,
                emojiSize = 20,
                background = colors.tertiaryContainer.copy(alpha = 0.6f),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (done.doneVersion.isBlank()) "Сделано" else "Сделано в версии ${done.doneVersion}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                )
                val author = if (done.authorNickname.isBlank()) "по просьбам пользователей" else "${done.authorEmoji} ${done.authorNickname}"
                Text(
                    if (done.likeCount > 0) "$author · ♥ ${done.likeCount}" else author,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Text("✅", fontSize = 22.sp)
        }
        Spacer(Modifier.height(8.dp))
        Text(done.text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SubmitIdeaDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var text by remember { mutableStateOf("") }
    val validation = IdeaRules.validateIdea(text)
    val trimmedLength = text.trim().length
    AlertDialog(
        onDismissRequest = { if (!vm.ideasSubmitting) onDismiss() },
        containerColor = colors.surfaceContainerLowest,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Идея для приложения") },
        text = {
            Column {
                Text(
                    "Опишите, что добавить или изменить. Идея появится в голосовании до конца недели.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Например: таймер сразу для нескольких блюд") },
                    minLines = 3,
                    maxLines = 5,
                    supportingText = {
                        Text(
                            "${validation ?: ""}${if (validation != null) " · " else ""}$trimmedLength/${IdeaRules.MAX_IDEA_LENGTH}",
                            color = if (validation != null && text.isNotBlank()) colors.error else colors.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    isError = validation != null && text.isNotBlank(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    vm.submitIdea(text)
                    onDismiss()
                },
                enabled = validation == null && !vm.ideasSubmitting,
            ) {
                Text(if (vm.ideasSubmitting) "Отправляем…" else "Предложить", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !vm.ideasSubmitting) { Text("Отмена") }
        },
    )
}
