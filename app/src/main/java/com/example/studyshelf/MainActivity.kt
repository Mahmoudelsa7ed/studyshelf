package com.example.studyshelf

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import com.example.studyshelf.data.StudyShelfDatabase
import com.example.studyshelf.data.Subject
import com.example.studyshelf.screens.AddEditSubjectActivity
import com.example.studyshelf.screens.AgentActivity
import com.example.studyshelf.screens.SubjectDetailsActivity
import com.example.studyshelf.ui.theme.StudyshelfTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val subjectsState = mutableStateListOf<Subject>()
    private var searchQueryState by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedPref = getSharedPreferences("StudyShelfPrefs", MODE_PRIVATE)
        val savedStudent = sharedPref.getString("student_info", "Student Name - ID") ?: "Student Name - ID"

        loadSubjects("")

        setContent {
            StudyshelfTheme {
                HomeScreen(
                    initialStudentInfo = savedStudent,
                    subjects = subjectsState,
                    searchQuery = searchQueryState,
                    onSearchChange = { query ->
                        searchQueryState = query
                        loadSubjects(query)
                    },
                    onSaveStudentInfo = { newInfo ->
                        sharedPref.edit { putString("student_info", newInfo) }
                        Toast.makeText(this, "Student info saved!", Toast.LENGTH_SHORT).show()
                    },
                    onAddSubjectClick = {
                        startActivity(Intent(this, AddEditSubjectActivity::class.java))
                    },
                    onEditSubjectClick = { subject ->
                        val intent = Intent(this, AddEditSubjectActivity::class.java).apply {
                            putExtra("EXTRA_SUBJECT_ID", subject.id)
                            putExtra("EXTRA_SUBJECT_NAME", subject.name)
                            putExtra("EXTRA_SUBJECT_DESC", subject.description)
                        }
                        startActivity(intent)
                    },
                    onSubjectClick = { subject ->
                        val intent = Intent(this, SubjectDetailsActivity::class.java).apply {
                            putExtra("EXTRA_SUBJECT_ID", subject.id)
                            putExtra("EXTRA_SUBJECT_NAME", subject.name)
                            putExtra("EXTRA_SUBJECT_DESC", subject.description)
                        }
                        startActivity(intent)
                    },
                    onOpenAgentClick = {
                        startActivity(Intent(this, AgentActivity::class.java))
                    }
                )
            }
        }
    }

    override fun onRestart() {
        super.onRestart()
        loadSubjects(searchQueryState)
    }

    private fun loadSubjects(query: String) {
        val db = StudyShelfDatabase.getInstance(this)
        lifecycleScope.launch(Dispatchers.IO) {
            val list = if (query.isBlank()) {
                db.subjectDao().getAllSubjects()
            } else {
                db.subjectDao().searchSubjects(query)
            }
            withContext(Dispatchers.Main) {
                subjectsState.clear()
                subjectsState.addAll(list)
            }
        }
    }
}

@Composable
fun HomeScreen(
    initialStudentInfo: String,
    subjects: List<Subject>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSaveStudentInfo: (String) -> Unit,
    onAddSubjectClick: () -> Unit,
    onEditSubjectClick: (Subject) -> Unit,
    onSubjectClick: (Subject) -> Unit,
    onOpenAgentClick: () -> Unit
) {
    var studentInfo by remember { mutableStateOf(initialStudentInfo) }
    var isEditingStudent by remember { mutableStateOf(false) }

    val primaryGreen = Color(0xFF1B5E20)
    val softMintBg = Color(0xFFF7F9F7)

    Scaffold(
        containerColor = softMintBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddSubjectClick,
                containerColor = primaryGreen,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Subject", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // 1. Modern Header (Clean & Uncluttered)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "StudyShelf",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF111812),
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { isEditingStudent = !isEditingStudent }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = studentInfo,
                            fontSize = 13.sp,
                            color = Color(0xFF5A655C),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "✎",
                            fontSize = 12.sp,
                            color = primaryGreen
                        )
                    }
                }

                // AI Assistant Pill Button
                Surface(
                    onClick = onOpenAgentClick,
                    shape = CircleShape,
                    color = primaryGreen,
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "✦",
                            color = Color(0xFFA5D6A7),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "AI Agent",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Student Info Inline Editor
            if (isEditingStudent) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFDCE5DD))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = studentInfo,
                            onValueChange = { studentInfo = it },
                            label = { Text("Name & ID", fontSize = 12.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onSaveStudentInfo(studentInfo)
                                isEditingStudent = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = primaryGreen)
                        ) {
                            Text("Save")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Modern Search Bar
            TextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        "Search your subjects...",
                        color = Color(0xFF8C968E),
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Text("🔍", fontSize = 15.sp)
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 3. Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Courses",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A211B)
                )
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFE8F5E9)
                ) {
                    Text(
                        text = "${subjects.size} total",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Subjects List
            if (subjects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📚", fontSize = 42.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No subjects yet",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2C352D)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap '+ New Subject' or ask the AI Agent to add one",
                            fontSize = 13.sp,
                            color = Color(0xFF758077)
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(subjects, key = { it.id }) { subject ->
                        SubjectItemCard(
                            subject = subject,
                            onClick = { onSubjectClick(subject) },
                            onEditClick = { onEditSubjectClick(subject) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubjectItemCard(
    subject: Subject,
    onClick: () -> Unit,
    onEditClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE6ECE7)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Soft Botanical Gradient Badge
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFE8F5E9), Color(0xFFC8E6C9))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = subject.name.take(2).uppercase(),
                    color = Color(0xFF1B5E20),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subject.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF141B15),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subject.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = subject.description,
                        fontSize = 13.sp,
                        color = Color(0xFF6B756D),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onEditClick,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF3F6F4))
            ) {
                Text(
                    text = "✎",
                    color = Color(0xFF3E4A40),
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = "›",
                fontSize = 22.sp,
                color = Color(0xFF9AA59C),
                fontWeight = FontWeight.Medium
            )
        }
    }
}