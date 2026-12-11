package com.example.studyshelf.screens

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.studyshelf.data.Resource
import com.example.studyshelf.data.StudyShelfDatabase
import com.example.studyshelf.data.Subject
import com.example.studyshelf.ui.theme.StudyshelfTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddResourceActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        var subjectId = intent.getIntExtra("EXTRA_SUBJECT_ID", 0)
        val passedCategory = intent.getStringExtra("EXTRA_CATEGORY") ?: "Lectures"
        val sharedUrl = if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        } else {
            ""
        }

        val db = StudyShelfDatabase.getInstance(this)

        setContent {
            StudyshelfTheme {
                AddResourceScreen(
                    initialCategory = passedCategory,
                    initialUrl = sharedUrl,
                    onSaveResource = { title, url, desc, selectedCategory ->
                        lifecycleScope.launch(Dispatchers.IO) {
                            if (subjectId == 0) {
                                val allSubjects = db.subjectDao().getAllSubjects()
                                subjectId = if (allSubjects.isNotEmpty()) {
                                    allSubjects.first().id
                                } else {
                                    db.subjectDao().insertSubject(
                                        Subject(name = "General Study", description = "Shared resources")
                                    ).toInt()
                                }
                            }

                            db.resourceDao().insertResource(
                                Resource(
                                    subjectId = subjectId,
                                    title = title,
                                    category = selectedCategory,
                                    url = url,
                                    description = desc
                                )
                            )

                            withContext(Dispatchers.Main) {
                                Toast.makeText(
                                    this@AddResourceActivity,
                                    "Resource saved!",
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
fun AddResourceScreen(
    initialCategory: String,
    initialUrl: String,
    onSaveResource: (String, String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf(initialUrl) }
    var description by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable {
        mutableStateOf(
            if (initialCategory in listOf("Lectures", "Labs", "Tasks")) initialCategory else "Lectures"
        )
    }

    val primaryGreen = Color(0xFF1B5E20)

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

                Column {
                    Text(
                        text = "New Material",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF6B756D)
                    )
                    Text(
                        text = "Add Study Resource",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF111812)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Section Selector (Segmented Pills)
            Text(
                text = "CATEGORY",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF5A655C),
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val categories = listOf(
                    Triple("Lectures", "📖", Color(0xFFE8F5E9)),
                    Triple("Labs", "🧪", Color(0xFFE3F2FD)),
                    Triple("Tasks", "📝", Color(0xFFFFF3E0))
                )

                categories.forEach { (catName, icon, activeBg) ->
                    val isSelected = selectedCategory == catName
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedCategory = catName },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) activeBg else Color.White,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) primaryGreen else Color(0xFFE2E8E3)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = icon, fontSize = 18.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = catName,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) primaryGreen else Color(0xFF4A554C)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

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
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Resource Title *") },
                        placeholder = { Text("e.g., Lecture 4 - CPU Scheduling") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Link / URL") },
                        placeholder = { Text("https://youtu.be/... or Drive link") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Notes / Summary (Optional)") },
                        placeholder = { Text("Key topics covered or reminders...") },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Primary Save CTA
            Button(
                onClick = {
                    if (title.isBlank()) {
                        Toast.makeText(
                            null,
                            "Please enter a resource title",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        onSaveResource(
                            title.trim(),
                            url.trim(),
                            description.trim(),
                            selectedCategory
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryGreen,
                    disabledContainerColor = Color(0xFFC8D6CA)
                )
            ) {
                Text(
                    text = "Save to $selectedCategory",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}