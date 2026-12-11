package com.example.studyshelf.screens

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.lifecycleScope
import com.example.studyshelf.agent.AgentCommand
import com.example.studyshelf.agent.AgentCommandParser
import com.example.studyshelf.agent.GeminiAgentClient
import com.example.studyshelf.data.Resource
import com.example.studyshelf.data.StudyRepository
import com.example.studyshelf.data.StudyShelfDatabase
import com.example.studyshelf.data.Subject
import com.example.studyshelf.ui.theme.StudyshelfTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
)

enum class MessageSender {
    USER, ASSISTANT
}

class AgentActivity : ComponentActivity() {

    private lateinit var agentClient: GeminiAgentClient
    private lateinit var repository: StudyRepository

    private val messages = mutableStateListOf<ChatMessage>()
    private var isLoading by mutableStateOf(false)
    private var chatBgColor by mutableStateOf(Color(0xFFF6F8F6))
    private var subjectsCount by mutableIntStateOf(0)

    private var pendingDeleteSubject by mutableStateOf<Subject?>(null)
    private var showApiKeyDialog by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        // جعل أيقونات شريط الحالة (الساعة والبطارية) داكنة لتظهر بوضوح على الخلفية الفاتحة
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        super.onCreate(savedInstanceState)

        agentClient = GeminiAgentClient(this)
        val db = StudyShelfDatabase.getInstance(this)
        repository = StudyRepository(db.subjectDao(), db.resourceDao())

        refreshSubjectsCount()

        if (agentClient.getApiKey().isBlank()) {
            showApiKeyDialog = true
        }

        messages.add(
            ChatMessage(
                sender = MessageSender.ASSISTANT,
                text = "Hello! I'm your StudyShelf AI Assistant. How can I help you organize your subjects or resources today?"
            )
        )

        setContent {
            StudyshelfTheme {
                AgentChatScreen(
                    messages = messages,
                    isLoading = isLoading,
                    chatBgColor = chatBgColor,
                    subjectsCount = subjectsCount,
                    pendingDeleteSubject = pendingDeleteSubject,
                    showApiKeyDialog = showApiKeyDialog,
                    currentApiKey = agentClient.getApiKey(),
                    onSaveApiKey = { newKey ->
                        agentClient.saveApiKey(newKey)
                        showApiKeyDialog = false
                        Toast.makeText(this, "API Key saved!", Toast.LENGTH_SHORT).show()
                    },
                    onOpenApiKeyDialog = { showApiKeyDialog = true },
                    onDismissApiKeyDialog = { showApiKeyDialog = false },
                    onSendMessage = { prompt -> sendMessageToAgent(prompt) },
                    onClearChat = {
                        agentClient.clearHistory()
                        messages.clear()
                        messages.add(
                            ChatMessage(
                                sender = MessageSender.ASSISTANT,
                                text = "Chat cleared! How can I assist you now?"
                            )
                        )
                    },
                    onConfirmDelete = { subject ->
                        subject?.let { executeDeleteSubject(it) }
                        pendingDeleteSubject = null
                    },
                    onDismissDelete = {
                        pendingDeleteSubject = null
                    },
                    onBackClick = { finish() }
                )
            }
        }
    }

    private fun refreshSubjectsCount() {
        lifecycleScope.launch(Dispatchers.IO) {
            val count = repository.getAllSubjects().size
            withContext(Dispatchers.Main) {
                subjectsCount = count
            }
        }
    }

    private fun sendMessageToAgent(userPrompt: String) {
        if (userPrompt.isBlank() || isLoading) return

        if (agentClient.getApiKey().isBlank()) {
            showApiKeyDialog = true
            return
        }

        messages.add(ChatMessage(sender = MessageSender.USER, text = userPrompt.trim()))
        isLoading = true

        val assistantMsgId = java.util.UUID.randomUUID().toString()
        var isMessageAdded = false
        val rawAccumulator = StringBuilder()

        agentClient.sendMessageStream(
            userPrompt = userPrompt,
            onChunk = { chunk ->
                rawAccumulator.append(chunk)
                val visibleText = rawAccumulator.toString().substringBefore("||").trimStart()

                lifecycleScope.launch(Dispatchers.Main) {
                    if (visibleText.isNotEmpty()) {
                        isLoading = false
                        if (!isMessageAdded) {
                            messages.add(
                                ChatMessage(
                                    id = assistantMsgId,
                                    sender = MessageSender.ASSISTANT,
                                    text = visibleText
                                )
                            )
                            isMessageAdded = true
                        } else {
                            val index = messages.indexOfFirst { it.id == assistantMsgId }
                            if (index != -1) {
                                messages[index] = messages[index].copy(text = visibleText)
                            }
                        }
                    }
                }
            },
            onComplete = { fullResponse ->
                lifecycleScope.launch(Dispatchers.Main) {
                    isLoading = false
                    val parsed = AgentCommandParser.parse(fullResponse)

                    if (parsed.replyText.isNotBlank()) {
                        if (!isMessageAdded) {
                            messages.add(
                                ChatMessage(
                                    id = assistantMsgId,
                                    sender = MessageSender.ASSISTANT,
                                    text = parsed.replyText
                                )
                            )
                        } else {
                            val index = messages.indexOfFirst { it.id == assistantMsgId }
                            if (index != -1) {
                                messages[index] = messages[index].copy(text = parsed.replyText)
                            }
                        }
                    }

                    executeCommand(parsed.command, assistantMsgId)
                }
            },
            onError = { error ->
                lifecycleScope.launch(Dispatchers.Main) {
                    isLoading = false
                    if (error == "MISSING_API_KEY") {
                        showApiKeyDialog = true
                    } else {
                        messages.add(ChatMessage(sender = MessageSender.ASSISTANT, text = "Error: $error"))
                    }
                }
            }
        )
    }

    private fun executeCommand(command: AgentCommand, assistantMsgId: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            when (command) {
                is AgentCommand.AddSubject -> {
                    val existing = repository.findSubjectByName(command.name)
                    if (existing == null) {
                        repository.addSubject(command.name, command.description)
                        refreshSubjectsCount()
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@AgentActivity, "Added subject: ${command.name}", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@AgentActivity, "Subject '${command.name}' already exists", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                is AgentCommand.AddResource -> {
                    var subject = repository.findSubjectByName(command.subjectName)
                    if (subject == null) {
                        val newId = repository.addSubject(command.subjectName, "Created by AI Assistant")
                        subject = repository.getSubjectById(newId.toInt())
                        refreshSubjectsCount()
                    }
                    if (subject != null) {
                        repository.addResource(
                            Resource(
                                subjectId = subject.id,
                                title = command.title,
                                category = command.category,
                                url = command.url,
                                description = "Added by AI Assistant"
                            )
                        )
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@AgentActivity, "Added resource to ${subject.name}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                is AgentCommand.ListSubjects -> {
                    val allSubjects = repository.getAllSubjects()
                    withContext(Dispatchers.Main) {
                        val subjectsListText = if (allSubjects.isEmpty()) {
                            "You don't have any subjects saved yet."
                        } else {
                            "Your current subjects:\n" + allSubjects.joinToString("\n") { "• ${it.name}" }
                        }
                        val index = messages.indexOfFirst { it.id == assistantMsgId }
                        if (index != -1) {
                            messages[index] = messages[index].copy(text = subjectsListText)
                        } else {
                            messages.add(ChatMessage(sender = MessageSender.ASSISTANT, text = subjectsListText))
                        }
                    }
                }
                is AgentCommand.DeleteSubject -> {
                    val subject = repository.findSubjectByName(command.name)
                    withContext(Dispatchers.Main) {
                        if (subject != null) {
                            pendingDeleteSubject = subject
                        } else {
                            Toast.makeText(this@AgentActivity, "Subject '${command.name}' not found", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                is AgentCommand.SetBg -> {
                    withContext(Dispatchers.Main) {
                        try {
                            val hex = if (!command.hexColor.startsWith("#")) "#${command.hexColor}" else command.hexColor
                            val parsedColor = Color(hex.toColorInt())
                            chatBgColor = parsedColor
                        } catch (_: Exception) {
                            Toast.makeText(this@AgentActivity, "Invalid color code: ${command.hexColor}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                AgentCommand.None -> {}
            }
        }
    }

    private fun executeDeleteSubject(subject: Subject) {
        lifecycleScope.launch(Dispatchers.IO) {
            repository.deleteSubject(subject)
            refreshSubjectsCount()
            withContext(Dispatchers.Main) {
                Toast.makeText(this@AgentActivity, "Deleted subject: ${subject.name}", Toast.LENGTH_SHORT).show()
                messages.add(ChatMessage(sender = MessageSender.ASSISTANT, text = "Deleted subject: ${subject.name}."))
            }
        }
    }
}

@Composable
fun AgentChatScreen(
    messages: List<ChatMessage>,
    isLoading: Boolean,
    chatBgColor: Color,
    subjectsCount: Int,
    pendingDeleteSubject: Subject?,
    showApiKeyDialog: Boolean,
    currentApiKey: String,
    onSaveApiKey: (String) -> Unit,
    onOpenApiKeyDialog: () -> Unit,
    onDismissApiKeyDialog: () -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onConfirmDelete: (Subject?) -> Unit,
    onDismissDelete: () -> Unit,
    onBackClick: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var apiKeyInput by remember(currentApiKey) { mutableStateOf(currentApiKey) }
    val listState = rememberLazyListState()
    val lastMessageLength = messages.lastOrNull()?.text?.length ?: 0

    val primaryGreen = Color(0xFF1B5E20)
    val iconDark = Color(0xFF1F2922)

    LaunchedEffect(messages.size, lastMessageLength) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.size - 1)
        }
    }

    if (showApiKeyDialog) {
        AlertDialog(
            onDismissRequest = onDismissApiKeyDialog,
            title = { Text("Gemini API Key", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Enter your Gemini API Key to activate StudyShelf AI:")
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text("API Key") },
                        placeholder = { Text("AIzaSy...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSaveApiKey(apiKeyInput.trim()) },
                    enabled = apiKeyInput.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryGreen)
                ) {
                    Text("Save Key")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissApiKeyDialog) {
                    Text("Cancel")
                }
            }
        )
    }

    if (pendingDeleteSubject != null) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text("Delete Subject", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete '${pendingDeleteSubject.name}' and all its resources?") },
            confirmButton = {
                TextButton(onClick = { onConfirmDelete(pendingDeleteSubject) }) {
                    Text("Delete", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = chatBgColor,
        topBar = {
            Surface(
                color = Color(0xFFF6F8F6),
                modifier = Modifier.statusBarsPadding()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Back Vector Button
                        Surface(
                            onClick = onBackClick,
                            shape = CircleShape,
                            color = Color(0xFFE9EFEA),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AgentVectorIcons.ArrowBack,
                                    contentDescription = "Back",
                                    tint = iconDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // AI Avatar with Online Dot
                        Box(modifier = Modifier.size(40.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF2E7D32), Color(0xFF1B5E20))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AgentVectorIcons.Sparkles,
                                    contentDescription = null,
                                    tint = Color(0xFFDCE775),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF6F8F6))
                                    .padding(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(Color(0xFF2E7D32))
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Clean Title & Subtitle
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "StudyShelf AI",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFF111812),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Online • Study Assistant",
                                fontSize = 12.sp,
                                color = Color(0xFF5A655C),
                                maxLines = 1
                            )
                        }

                        // Key Vector Button
                        Surface(
                            onClick = onOpenApiKeyDialog,
                            shape = CircleShape,
                            color = Color(0xFFE9EFEA),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AgentVectorIcons.Key,
                                    contentDescription = "API Key",
                                    tint = iconDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Clear Chat Vector Button
                        Surface(
                            onClick = onClearChat,
                            shape = CircleShape,
                            color = Color(0xFFE9EFEA),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AgentVectorIcons.Trash,
                                    contentDescription = "Clear Chat",
                                    tint = iconDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = Color(0xFFE4EAE5), thickness = 1.dp)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            // Messages List (بدون بطاقة Quick Actions المكررة)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    ChatBubble(message = message)
                }

                if (isLoading) {
                    item {
                        Row(
                            modifier = Modifier.padding(start = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(primaryGreen),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AgentVectorIcons.Sparkles,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8E3))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        color = primaryGreen,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Thinking...",
                                        fontSize = 13.sp,
                                        color = Color(0xFF5A655C)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Single-Row Horizontal Scrollable Chips (محاذاة نظيفة في سطر واحد + Title Case موحد)
            if (messages.size <= 1 && !isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActionChip(
                        icon = AgentVectorIcons.Book,
                        label = "List My Subjects",
                        badgeCount = subjectsCount,
                        onClick = { onSendMessage("List all my subjects") }
                    )
                    ActionChip(
                        icon = AgentVectorIcons.Plus,
                        label = "Add Subject",
                        onClick = { onSendMessage("Add a new subject") }
                    )
                    ActionChip(
                        icon = AgentVectorIcons.Link,
                        label = "Add Resource Link",
                        onClick = { onSendMessage("Help me add a resource link") }
                    )
                    ActionChip(
                        icon = AgentVectorIcons.Sparkles,
                        label = "Quick Summary",
                        onClick = { onSendMessage("What can you help me with in StudyShelf?") }
                    )
                }
            }

            // Compact Floating Pill Input Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFDFE6E0)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { onSendMessage("List my subjects") },
                            shape = CircleShape,
                            border = BorderStroke(1.2.dp, Color(0xFF5A655C)),
                            color = Color.Transparent,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AgentVectorIcons.Plus,
                                    contentDescription = "Quick Prompt",
                                    tint = Color(0xFF5A655C),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        TextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    text = "Ask StudyShelf AI...",
                                    color = Color(0xFF8C968E),
                                    fontSize = 14.sp,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent
                            )
                        )

                        val canSend = inputText.isNotBlank() && !isLoading
                        IconButton(
                            onClick = {
                                val text = inputText
                                inputText = ""
                                onSendMessage(text)
                            },
                            enabled = canSend,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (canSend) primaryGreen else Color(0xFFC8D6CA))
                        ) {
                            Icon(
                                imageVector = AgentVectorIcons.Send,
                                contentDescription = "Send",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionChip(
    icon: ImageVector,
    label: String,
    badgeCount: Int? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFDCE4DD))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF1B5E20),
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF1E2620),
                maxLines = 1,
                softWrap = false
            )
            if (badgeCount != null && badgeCount > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFE8F5E9))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$badgeCount",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B5E20),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.sender == MessageSender.USER
    val primaryGreen = Color(0xFF1B5E20)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
        ) {
            if (!isUser) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(primaryGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AgentVectorIcons.Sparkles,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            Surface(
                modifier = Modifier.widthIn(min = 56.dp, max = 285.dp),
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isUser) 18.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 18.dp
                ),
                color = if (isUser) primaryGreen else Color.White,
                border = if (isUser) null else BorderStroke(1.dp, Color(0xFFE2E8E3)),
                shadowElevation = 1.dp
            ) {
                Text(
                    text = message.text,
                    color = if (isUser) Color.White else Color(0xFF161D17),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 21.sp,
                        fontSize = 14.5.sp
                    ),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        // Clean Timestamp without redundant checkmark (✓) on bot messages
        if (!isUser) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${message.timestamp} • AI Assistant",
                fontSize = 11.sp,
                color = Color(0xFF6B756D),
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(start = 36.dp)
            )
        }
    }
}

/**
 * Unified Vector Icons (Zero external dependency)
 */
private object AgentVectorIcons {

    val ArrowBack: ImageVector by lazy {
        ImageVector.Builder(
            name = "ArrowBack",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 12f)
                lineTo(5f, 12f)
                moveTo(12f, 19f)
                lineTo(5f, 12f)
                lineTo(12f, 5f)
            }
        }.build()
    }

    val Key: ImageVector by lazy {
        ImageVector.Builder(
            name = "Key",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 2f)
                lineTo(11.4f, 11.6f)
                moveTo(15.5f, 7.5f)
                lineTo(18.5f, 10.5f)
                moveTo(18f, 5f)
                lineTo(20f, 7f)
                moveTo(7.5f, 10.5f)
                arcTo(5f, 5f, 0f, true, false, 12.5f, 15.5f)
                arcTo(5f, 5f, 0f, true, false, 7.5f, 10.5f)
                close()
            }
        }.build()
    }

    val Trash: ImageVector by lazy {
        ImageVector.Builder(
            name = "Trash",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 6f)
                lineTo(21f, 6f)
                moveTo(8f, 6f)
                lineTo(8f, 4f)
                arcTo(2f, 2f, 0f, false, true, 10f, 2f)
                lineTo(14f, 2f)
                arcTo(2f, 2f, 0f, false, true, 16f, 4f)
                lineTo(16f, 6f)
                moveTo(19f, 6f)
                lineTo(19f, 20f)
                arcTo(2f, 2f, 0f, false, true, 17f, 22f)
                lineTo(7f, 22f)
                arcTo(2f, 2f, 0f, false, true, 5f, 20f)
                lineTo(5f, 6f)
            }
        }.build()
    }

    val Sparkles: ImageVector by lazy {
        ImageVector.Builder(
            name = "Sparkles",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(14.4f, 9.6f)
                lineTo(22f, 12f)
                lineTo(14.4f, 14.4f)
                lineTo(12f, 22f)
                lineTo(9.6f, 14.4f)
                lineTo(2f, 12f)
                lineTo(9.6f, 9.6f)
                close()
            }
        }.build()
    }

    val Book: ImageVector by lazy {
        ImageVector.Builder(
            name = "Book",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 19.5f)
                arcTo(2.5f, 2.5f, 0f, false, true, 6.5f, 17f)
                lineTo(20f, 17f)
                moveTo(6.5f, 2f)
                lineTo(20f, 2f)
                lineTo(20f, 22f)
                lineTo(6.5f, 22f)
                arcTo(2.5f, 2.5f, 0f, false, true, 4f, 19.5f)
                lineTo(4f, 4.5f)
                arcTo(2.5f, 2.5f, 0f, false, true, 6.5f, 2f)
                close()
            }
        }.build()
    }

    val Plus: ImageVector by lazy {
        ImageVector.Builder(
            name = "Plus",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }.build()
    }

    val Link: ImageVector by lazy {
        ImageVector.Builder(
            name = "Link",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 13f)
                arcTo(5f, 5f, 0f, false, false, 17.54f, 13.54f)
                lineTo(20.54f, 10.54f)
                arcTo(5f, 5f, 0f, false, false, 13.47f, 3.47f)
                lineTo(11.75f, 5.18f)
                moveTo(14f, 11f)
                arcTo(5f, 5f, 0f, false, false, 6.46f, 10.46f)
                lineTo(3.46f, 13.46f)
                arcTo(5f, 5f, 0f, false, false, 10.53f, 20.53f)
                lineTo(12.24f, 18.82f)
            }
        }.build()
    }

    val Send: ImageVector by lazy {
        ImageVector.Builder(
            name = "Send",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(2.01f, 21f)
                lineTo(23f, 12f)
                lineTo(2.01f, 3f)
                lineTo(2f, 10f)
                lineTo(17f, 12f)
                lineTo(2f, 14f)
                close()
            }
        }.build()
    }
}