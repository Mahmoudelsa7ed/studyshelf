package com.example.studyshelf.screens

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studyshelf.ui.theme.StudyshelfTheme

class SubjectDetailsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val subjectId = intent.getIntExtra("EXTRA_SUBJECT_ID", 0)
        val subjectName = intent.getStringExtra("EXTRA_SUBJECT_NAME") ?: "Subject"
        val subjectDesc = intent.getStringExtra("EXTRA_SUBJECT_DESC") ?: ""

        setContent {
            StudyshelfTheme {
                SubjectSectionsScreen(
                    subjectName = subjectName,
                    subjectDesc = subjectDesc,
                    onSectionClick = { category ->
                        val bundle = Bundle().apply {
                            putInt("EXTRA_SUBJECT_ID", subjectId)
                            putString("EXTRA_SUBJECT_NAME", subjectName)
                            putString("EXTRA_CATEGORY", category)
                        }

                        val intent = Intent(this, ResourcesActivity::class.java)
                        intent.putExtras(bundle)
                        startActivity(intent)
                    },
                    onBack = { finish() }
                )
            }
        }
    }
}

private data class SectionMeta(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val badgeBg: Color,
    val accentColor: Color
)

@Composable
fun SubjectSectionsScreen(
    subjectName: String,
    subjectDesc: String,
    onSectionClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val sections = listOf(
        SectionMeta(
            key = "Lectures",
            title = "Lectures",
            subtitle = "Slides, recorded sessions & PDF notes",
            icon = "📖",
            badgeBg = Color(0xFFE8F5E9),
            accentColor = Color(0xFF1B5E20)
        ),
        SectionMeta(
            key = "Labs",
            title = "Labs & Practicals",
            subtitle = "Lab sheets, code examples & tutorials",
            icon = "🧪",
            badgeBg = Color(0xFFE3F2FD),
            accentColor = Color(0xFF0D47A1)
        ),
        SectionMeta(
            key = "Tasks",
            title = "Tasks & Exams",
            subtitle = "Assignments, project briefs & past papers",
            icon = "📝",
            badgeBg = Color(0xFFFFF3E0),
            accentColor = Color(0xFFE65100)
        )
    )

    Scaffold(
        containerColor = Color(0xFFF7F9F7)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Top Navigation Bar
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
                        text = "Course Overview",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF6B756D)
                    )
                    Text(
                        text = subjectName,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF111812),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Course Description Card (if available)
            if (subjectDesc.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE6ECE7))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "ABOUT COURSE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B5E20),
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = subjectDesc,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = Color(0xFF3E4A40)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }

            Text(
                text = "Study Materials",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1A211B)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Sections Cards
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                sections.forEach { section ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSectionClick(section.key) },
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE6ECE7)),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(section.badgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = section.icon,
                                    fontSize = 24.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = section.title,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF141B15)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = section.subtitle,
                                    fontSize = 13.sp,
                                    color = Color(0xFF6B756D),
                                    lineHeight = 18.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF3F6F4)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "›",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = section.accentColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}