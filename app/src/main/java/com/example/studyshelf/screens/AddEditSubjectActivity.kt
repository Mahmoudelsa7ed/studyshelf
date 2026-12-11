package com.example.studyshelf.screens

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.studyshelf.data.StudyShelfDatabase
import com.example.studyshelf.data.Subject
import com.example.studyshelf.ui.theme.StudyshelfTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddEditSubjectActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val subjectId = intent.getIntExtra("EXTRA_SUBJECT_ID", 0)
        val initialName = intent.getStringExtra("EXTRA_SUBJECT_NAME") ?: ""
        val initialDesc = intent.getStringExtra("EXTRA_SUBJECT_DESC") ?: ""
        val isEditMode = subjectId != 0

        val db = StudyShelfDatabase.getInstance(this)

        setContent {
            StudyshelfTheme {
                AddEditSubjectScreen(
                    isEditMode = isEditMode,
                    initialName = initialName,
                    initialDesc = initialDesc,
                    onSaveClick = { name, description ->
                        lifecycleScope.launch(Dispatchers.IO) {
                            if (isEditMode) {
                                db.subjectDao().updateSubject(
                                    Subject(
                                        id = subjectId,
                                        name = name,
                                        description = description
                                    )
                                )
                            } else {
                                db.subjectDao().insertSubject(
                                    Subject(
                                        name = name,
                                        description = description
                                    )
                                )
                            }

                            withContext(Dispatchers.Main) {
                                val msg = if (isEditMode) "Subject updated!" else "Subject saved!"
                                Toast.makeText(
                                    this@AddEditSubjectActivity,
                                    msg,
                                    Toast.LENGTH_SHORT
                                ).show()
                                finish()
                            }
                        }
                    },
                    onDeleteClick = {
                        lifecycleScope.launch(Dispatchers.IO) {
                            db.subjectDao().deleteSubject(
                                Subject(
                                    id = subjectId,
                                    name = initialName,
                                    description = initialDesc
                                )
                            )

                            withContext(Dispatchers.Main) {
                                Toast.makeText(
                                    this@AddEditSubjectActivity,
                                    "Subject deleted!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                finish()
                            }
                        }
                    },
                    onBackClick = {
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun AddEditSubjectScreen(
    isEditMode: Boolean,
    initialName: String,
    initialDesc: String,
    onSaveClick: (String, String) -> Unit,
    onDeleteClick: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current

    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDesc) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val primaryGreen = Color(0xFF1B5E20)

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Subject", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete '$initialName' and all its resources?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteClick()
                    }
                ) {
                    Text("Delete", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        containerColor = Color(0xFFF7F9F7),
        modifier = Modifier.imePadding()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Top Navigation Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBackClick,
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8E3)),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "←",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A211B)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEditMode) "Course Settings" else "New Course",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF6B756D)
                    )
                    Text(
                        text = if (isEditMode) "Edit Subject" else "Add Subject",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF111812)
                    )
                }

                if (isEditMode) {
                    Surface(
                        onClick = { showDeleteDialog = true },
                        shape = CircleShape,
                        color = Color(0xFFFFEBEE),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "🗑️", fontSize = 16.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Live Card Preview (زي اللي في الـ Home Screen)
            Text(
                text = "PREVIEW",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF5A655C),
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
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
                            text = name.trim().take(2).uppercase().ifBlank { "📚" },
                            color = primaryGreen,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name.trim().ifBlank { "Subject Name" },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (name.isBlank()) Color(0xFF9AA59C) else Color(0xFF141B15),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = description.trim().ifBlank { "Course description or code" },
                            fontSize = 13.sp,
                            color = Color(0xFF6B756D),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Form Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE6ECE7))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "COURSE INFORMATION",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF5A655C),
                        letterSpacing = 0.8.sp
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Subject Name * (e.g. Algorithms)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description (optional)") },
                        placeholder = { Text("Instructor, credit hours, or notes...") },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Primary Save / Update Button
            Button(
                onClick = {
                    if (name.isBlank()) {
                        Toast.makeText(
                            context,
                            "Please enter subject name",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        onSaveClick(name.trim(), description.trim())
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryGreen
                )
            ) {
                Text(
                    text = if (isEditMode) "Update Subject" else "Save Subject",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}