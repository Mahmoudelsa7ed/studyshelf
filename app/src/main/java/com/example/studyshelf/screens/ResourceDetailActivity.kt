package com.example.studyshelf.screens

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.studyshelf.data.Resource
import com.example.studyshelf.data.StudyShelfDatabase
import com.example.studyshelf.ui.theme.StudyshelfTheme
import com.example.studyshelf.utils.IntentHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ResourceDetailActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val resourceId = intent.getIntExtra("EXTRA_RESOURCE_ID", 0)
        val subjectId = intent.getIntExtra("EXTRA_SUBJECT_ID", 0)
        val initialTitle = intent.getStringExtra("EXTRA_RESOURCE_TITLE") ?: "Lecture Resource"
        val category = intent.getStringExtra("EXTRA_CATEGORY") ?: "Lectures"
        val initialUrl = intent.getStringExtra("EXTRA_RESOURCE_URL") ?: ""
        val initialDesc = intent.getStringExtra("EXTRA_RESOURCE_DESC") ?: ""

        val db = StudyShelfDatabase.getInstance(this)

        setContent {
            StudyshelfTheme {
                ResourceDetailScreen(
                    initialTitle = initialTitle,
                    category = category,
                    initialUrl = initialUrl,
                    initialDesc = initialDesc,
                    onUpdateResource = { updatedTitle, updatedUrl, updatedDesc ->
                        lifecycleScope.launch(Dispatchers.IO) {
                            db.resourceDao().updateResource(
                                Resource(
                                    id = resourceId,
                                    subjectId = subjectId,
                                    title = updatedTitle,
                                    category = category,
                                    url = updatedUrl,
                                    description = updatedDesc
                                )
                            )
                            withContext(Dispatchers.Main) {
                                Toast.makeText(
                                    this@ResourceDetailActivity,
                                    "Resource updated!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                finish()
                            }
                        }
                    },
                    onDeleteResource = {
                        lifecycleScope.launch(Dispatchers.IO) {
                            db.resourceDao().deleteResource(
                                Resource(
                                    id = resourceId,
                                    subjectId = subjectId,
                                    title = initialTitle,
                                    category = category,
                                    url = initialUrl,
                                    description = initialDesc
                                )
                            )
                            withContext(Dispatchers.Main) {
                                Toast.makeText(
                                    this@ResourceDetailActivity,
                                    "Resource deleted!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                finish()
                            }
                        }
                    },
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
fun ResourceDetailScreen(
    initialTitle: String,
    category: String,
    initialUrl: String,
    initialDesc: String,
    onUpdateResource: (String, String, String) -> Unit,
    onDeleteResource: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initialTitle) }
    var url by remember { mutableStateOf(initialUrl) }
    var description by remember { mutableStateOf(initialDesc) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val primaryGreen = Color(0xFF1B5E20)

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Resource", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete '$initialTitle'?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteResource()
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

            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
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
                        text = category.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryGreen,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "Resource Details",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF111812)
                    )
                }

                // Delete Icon Button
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

            Spacer(modifier = Modifier.height(20.dp))

            // Quick Actions Card (Open, Share, Email)
            if (url.isNotBlank()) {
                Button(
                    onClick = { IntentHelper.openResourceUrl(context, url) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryGreen)
                ) {
                    Text(
                        text = "↗  Open Link in Browser",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { IntentHelper.shareResource(context, title, category, url, description) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8E3))
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📤", fontSize = 15.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Share",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1A211B)
                        )
                    }
                }

                Surface(
                    onClick = { IntentHelper.sendEmailInquiry(context, title) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8E3))
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("✉️", fontSize = 15.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Email",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1A211B)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Edit Fields Card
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
                        text = "EDIT INFORMATION",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF5A655C),
                        letterSpacing = 0.8.sp
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Resource Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Link / URL") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Notes / Description") },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Save Changes Button
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onUpdateResource(title.trim(), url.trim(), description.trim())
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = primaryGreen)
            ) {
                Text(
                    text = "Save Changes",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}