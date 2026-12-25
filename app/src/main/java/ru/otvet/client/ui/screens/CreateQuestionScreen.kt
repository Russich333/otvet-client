package ru.otvet.client.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.data.network.SessionManager
import ru.otvet.client.ui.components.FormattingToolbar
import ru.otvet.client.ui.components.PendingAttachmentsRow
import ru.otvet.client.ui.components.SpaceIcon
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.OtvetViewModel

@Composable
fun CreateQuestionScreen(
    viewModel: OtvetViewModel,
    onQuestionPublished: (Long) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(SessionManager.getQuestionDraftTitle()) }
    var bodyField by remember { mutableStateOf(TextFieldValue(SessionManager.getQuestionDraftBody())) }
    var tags by remember { mutableStateOf(SessionManager.getQuestionDraftTags()) }
    var selectedSpaceId by remember { mutableIntStateOf(SessionManager.getQuestionDraftSpaceId()) }
    var topicType by remember { mutableIntStateOf(2) } // 2 = Мнения, 1 = Вопрос
    var spaceMenuExpanded by remember { mutableStateOf(false) }
    var showFormattingBar by remember { mutableStateOf(false) }
    var showVideoDialog by remember { mutableStateOf(false) }
    var videoUrlDraft by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.uploadImageFromUri(context, uri)
        }
    }

    LaunchedEffect(title, bodyField.text, tags, selectedSpaceId) {
        SessionManager.saveQuestionDraft(title, bodyField.text, tags, selectedSpaceId)
    }

    fun applyWrap(current: TextFieldValue, prefix: String, suffix: String): TextFieldValue {
        val t = current.text
        val s = current.selection.min.coerceIn(0, t.length)
        val e = current.selection.max.coerceIn(0, t.length)
        return if (s < e) {
            val sel = t.substring(s, e)
            TextFieldValue(t.substring(0, s) + prefix + sel + suffix + t.substring(e), TextRange(s + prefix.length, e + prefix.length))
        } else {
            TextFieldValue(t.substring(0, s) + prefix + suffix + t.substring(e), TextRange(s + prefix.length))
        }
    }

    fun applyLinePrefix(current: TextFieldValue, prefix: String): TextFieldValue {
        val t = current.text
        val cur = current.selection.start.coerceIn(0, t.length)
        val lineStart = t.lastIndexOf('\n', (cur - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        return TextFieldValue(t.substring(0, lineStart) + prefix + t.substring(lineStart), TextRange(cur + prefix.length))
    }

    if (showVideoDialog) {
        AlertDialog(
            onDismissRequest = { showVideoDialog = false },
            containerColor = CardDark,
            title = { Text("Прикрепить видео", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = videoUrlDraft,
                    onValueChange = { videoUrlDraft = it },
                    placeholder = { Text("Ссылка на VK Видео / YouTube / RuTube", color = TextSecondary, fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = BgDark,
                        unfocusedContainerColor = BgDark
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.pendingVideoUrl = videoUrlDraft.trim()
                        showVideoDialog = false
                    }
                ) {
                    Text("Добавить", color = AccentBlueBright, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showVideoDialog = false }) {
                    Text("Отмена", color = TextSecondary)
                }
            }
        )
    }

    val selectedSpace = viewModel.spaces.firstOrNull { it.id == selectedSpaceId }
        ?: SpaceItem(id = 1, title = "А сейчас что-то совсем другое")
    val hasDraft = title.isNotBlank() || bodyField.text.isNotBlank() || tags.isNotBlank() ||
        viewModel.pendingImages.isNotEmpty() || viewModel.pendingVideoUrl.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Создать вопрос",
                color = TextPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (hasDraft) {
                TextButton(
                    onClick = {
                        title = ""
                        bodyField = TextFieldValue("")
                        tags = ""
                        viewModel.clearAttachments()
                        SessionManager.clearQuestionDraft()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Очистить", color = TextSecondary, fontSize = 12.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        // Topic type toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (topicType == 2) TagPurple.copy(alpha = 0.18f) else CardDark,
                border = BorderStroke(0.75.dp, if (topicType == 2) TagPurple else CardBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { topicType = 2 }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lightbulb,
                        contentDescription = null,
                        tint = if (topicType == 2) TagPurple else TextSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Мнения",
                        color = if (topicType == 2) TagPurple else TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (topicType == 1) AccentBlue.copy(alpha = 0.18f) else CardDark,
                border = BorderStroke(0.75.dp, if (topicType == 1) AccentBlue else CardBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { topicType = 1 }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = if (topicType == 1) AccentBlueBright else TextSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Вопрос",
                        color = if (topicType == 1) AccentBlueBright else TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text("Пространство", color = TextSecondary, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Box {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardDark,
                border = BorderStroke(0.75.dp, CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { spaceMenuExpanded = true }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpaceIcon(space = selectedSpace, size = 24.dp, cornerRadius = 6.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = selectedSpace.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TextSecondary
                    )
                }
            }
            DropdownMenu(
                expanded = spaceMenuExpanded,
                onDismissRequest = { spaceMenuExpanded = false },
                containerColor = SurfaceElevated
            ) {
                val list = viewModel.spaces.ifEmpty {
                    listOf(SpaceItem(id = 1, title = "А сейчас что-то совсем другое"))
                }
                list.forEach { sp ->
                    DropdownMenuItem(
                        leadingIcon = { SpaceIcon(space = sp, size = 22.dp, cornerRadius = 6.dp) },
                        text = { Text(sp.title, color = TextPrimary) },
                        onClick = {
                            selectedSpaceId = sp.id
                            spaceMenuExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 200) title = it },
            label = { Text("Заголовок вопроса", color = TextSecondary) },
            supportingText = {
                Text(
                    text = "${title.length} / 200",
                    color = if (title.length > 180) AccentOrange else TextSecondary,
                    fontSize = 11.sp
                )
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentBlue,
                unfocusedBorderColor = CardBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = CardDark,
                unfocusedContainerColor = CardDark
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = bodyField,
            onValueChange = { bodyField = it },
            label = { Text("Подробности (необязательно)", color = TextSecondary) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp),
            shape = RoundedCornerShape(14.dp),
            maxLines = 10,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentBlue,
                unfocusedBorderColor = CardBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = CardDark,
                unfocusedContainerColor = CardDark
            )
        )

        AnimatedVisibility(visible = showFormattingBar) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                FormattingToolbar(
                    onWrapFormat = { pre, suf -> bodyField = applyWrap(bodyField, pre, suf) },
                    onPrefixLine = { pre -> bodyField = applyLinePrefix(bodyField, pre) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Attachment & formatting actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Image,
                    contentDescription = "Фото",
                    tint = if (viewModel.pendingImages.isNotEmpty()) AccentBlueBright else TextSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = {
                    videoUrlDraft = viewModel.pendingVideoUrl
                    showVideoDialog = true
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PlayCircle,
                    contentDescription = "Видео",
                    tint = if (viewModel.pendingVideoUrl.isNotBlank()) AccentBlueBright else TextSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (showFormattingBar) AccentBlue.copy(alpha = 0.22f) else Color.Transparent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showFormattingBar = !showFormattingBar }
            ) {
                Text(
                    text = "Aa",
                    color = if (showFormattingBar) AccentBlueBright else TextSecondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Черновик сохраняется",
                color = TextSecondary.copy(alpha = 0.7f),
                fontSize = 11.sp
            )
        }

        PendingAttachmentsRow(
            images = viewModel.pendingImages,
            videoUrl = viewModel.pendingVideoUrl,
            isUploading = viewModel.isUploadingImage,
            onRemoveImage = { viewModel.removePendingImage(it) },
            onRemoveVideo = { viewModel.pendingVideoUrl = "" }
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = tags,
            onValueChange = { tags = it },
            label = { Text("Теги через пробел (например: психология кино)", color = TextSecondary) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentBlue,
                unfocusedBorderColor = CardBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = CardDark,
                unfocusedContainerColor = CardDark
            )
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                viewModel.createQuestion(
                    title = title,
                    body = bodyField.text,
                    spaceId = selectedSpaceId,
                    tagsRaw = tags,
                    topicType = topicType,
                    onPublished = { newId ->
                        title = ""
                        bodyField = TextFieldValue("")
                        tags = ""
                        showFormattingBar = false
                        onQuestionPublished(newId)
                    }
                )
            },
            enabled = title.isNotBlank() && !viewModel.isPublishing && !viewModel.isUploadingImage,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
        ) {
            if (viewModel.isPublishing) {
                CircularProgressIndicator(color = TextPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("Опубликовать вопрос", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}
