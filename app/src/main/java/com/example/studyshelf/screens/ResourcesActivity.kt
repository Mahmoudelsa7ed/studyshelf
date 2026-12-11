package com.example.studyshelf.screens

import android.content.Intent
import android.os.Bundle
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.studyshelf.data.Resource
import com.example.studyshelf.data.StudyShelfDatabase
import com.example.studyshelf.ui.theme.StudyshelfTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ResourcesActivity : ComponentActivity() {

    private lateinit var db: StudyShelfDatabase
    private val resourcesState = mutableStateListOf<Resource>()
    private var subjectId: Int = 0
    private var subjectName: String = "Subject"
    private var category: String = "Lectures"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = StudyShelfDatabase.getInstance(this)

        intent.extras?.let { bundle ->
            subjectId = bundle.getInt("EXTRA_SUBJECT_ID", 0)
            subjectName = bundle.getString("EXTRA_SUBJECT_NAME", "Subject") ?: "Subject"
            category = bundle.getString("EXTRA_CATEGORY", "Lectures") ?: "Lectures"
        }

        loadResources()

        setContent {
            StudyshelfTheme {
                ResourcesListScreen(
                    subjectName = subjectName,
                    category = category,
                    resources = resourcesState,
                    onAddResourceClick = {
                        val intent = Intent(this, AddResourceActivity::class.java).apply {
                            putExtra("EXTRA_SUBJECT_ID", subjectId)
                            putExtra("EXTRA_CATEGORY", category)
                        }
                        startActivity(intent)
                    },
                    onResourceClick = { selectedResource ->
                        val detailIntent = Intent(this, ResourceDetailActivity::class.java).apply {
                            putExtra("EXTRA_RESOURCE_ID", selectedResource.id)
                            putExtra("EXTRA_SUBJECT_ID", selectedResource.subjectId)
                            putExtra("EXTRA_RESOURCE_TITLE", selectedResource.title)
                            putExtra("EXTRA_CATEGORY", selectedResource.category)
                            putExtra("EXTRA_RESOURCE_URL", selectedResource.url)
                            putExtra("EXTRA_RESOURCE_DESC", selectedResource.description)
                        }
                        startActivity(detailIntent)
                    },
                    onBack = { finish() }
                )
            }
        }
    }

    override fun onRestart() {
        super.onRestart()
        loadResources()
    }

    private fun loadResources() {
        lifecycleScope.launch(Dispatchers.IO) {
            val list = db.resourceDao().getResourcesByCategory(subjectId, category)
            withContext(Dispatchers.Main) {
                resourcesState.clear()
                resourcesState.addAll(list)
            }
        }
    }
}

@Composable
fun ResourcesListScreen(
    subjectName: String,
    category: String,
    resources: List<Resource>,
    onAddResourceClick: () -> Unit,
    onResourceClick: (Resource) -> Unit,
    onBack: () -> Unit
) {
    val primaryGreen = Color(0xFF1B5E20)

    val (badgeBg, accentColor) = when (category) {
        "Labs" -> Color(0xFFE3F2FD) to Color(0xFF0D47A1)
        "Tasks" -> Color(0xFFFFF3E0) to Color(0xFFE65100)
        else -> Color(0xFFE8F5E9) to primaryGreen
    }

    Scaffold(
        containerColor = Color(0xFFF7F9F7),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddResourceClick,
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
                    Text("Add Resource", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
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

            // Top Navigation Header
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
                        text = subjectName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF6B756D),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = category,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF111812)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = badgeBg
                        ) {
                            Text(
                                text = "${resources.size}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Resources List or Empty State
            if (resources.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (category) {
                                    "Labs" -> "🧪"
                                    "Tasks" -> "📝"
                                    else -> "📖"
                                },
                                fontSize = 30.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No $category yet",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E2620)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap '+ Add Resource' to save links, slides or notes",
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
                    items(resources, key = { it.id }) { resource ->
                        ResourceItemCard(
                            resource = resource,
                            badgeBg = badgeBg,
                            accentColor = accentColor,
                            onClick = { onResourceClick(resource) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ResourceItemCard(
    resource: Resource,
    badgeBg: Color,
    accentColor: Color,
    onClick: () -> Unit
) {
    val typeIcon = remember(resource.url) {
        val lower = resource.url.lowercase()
        when {
            lower.contains("youtube.com") || lower.contains("youtu.be") -> "▶️"
            lower.endsWith(".pdf") || lower.contains("drive.google.com") -> "📄"
            lower.contains("github.com") -> "💻"
            lower.isBlank() -> "🗒️"
            else -> "🔗"
        }
    }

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
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Text(text = typeIcon, fontSize = 20.sp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = resource.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF141B15),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (resource.url.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = resource.url,
                        fontSize = 12.sp,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (resource.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = resource.description,
                        fontSize = 12.sp,
                        color = Color(0xFF6B756D),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "›",
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF9AA59C)
            )
        }
    }
}