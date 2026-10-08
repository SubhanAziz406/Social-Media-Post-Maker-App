package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VisualPostType

val DarkSlateGradient = Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B)))
val TealNavyGradient = Brush.linearGradient(listOf(Color(0xFF042F2E), Color(0xFF0F172A)))
val PurpleIndigoGradient = Brush.linearGradient(listOf(Color(0xFF2E1065), Color(0xFF0F172A)))
val EmeraldGradient = Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF062820)))

@Composable
fun VisualPostCardRenderer(
    visualType: VisualPostType,
    title: String,
    watermark: String,
    profileType: String,
    modifier: Modifier = Modifier
) {
    val gradient = when (visualType) {
        VisualPostType.FLOWCHART -> TealNavyGradient
        VisualPostType.GRAPH -> DarkSlateGradient
        VisualPostType.ROADMAP -> PurpleIndigoGradient
        VisualPostType.INFOGRAPHIC -> EmeraldGradient
        VisualPostType.CHEATSHEET -> DarkSlateGradient
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF334155)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Title (Prominent at top, wraps gracefully up to 3 lines)
                Text(
                    text = title.ifBlank { "Modern Web & AI Architecture" },
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                // Visual Content Body based on type
                when (visualType) {
                    VisualPostType.FLOWCHART -> FlowchartVisualContent()
                    VisualPostType.GRAPH -> GraphVisualContent()
                    VisualPostType.ROADMAP -> RoadmapVisualContent()
                    VisualPostType.INFOGRAPHIC -> InfographicVisualContent()
                    VisualPostType.CHEATSHEET -> CheatSheetVisualContent()
                }

                // Watermark & Branding Footer (Clean, only custom watermark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Custom Watermark Pill
                    Surface(
                        color = Color(0xFF1E293B),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, Color(0xFF475569))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(11.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = watermark.ifBlank { "@MyProfile" },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FlowchartVisualContent() {
    val steps = listOf(
        Pair("1. Client Discovery", "Pinpoint core revenue bottlenecks & ROI"),
        Pair("2. Next.js & DB Schema", "Pre-built modular SaaS architecture"),
        Pair("3. Gemini AI Pipeline", "Sub-second structured output models"),
        Pair("4. Production & CI/CD", "Automated deployment & client handoff")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        steps.forEachIndexed { index, step ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E293B), RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(8.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0284C7)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(step.first, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(step.second, fontSize = 9.sp, color = Color(0xFF94A3B8))
                }
            }
            if (index < steps.size - 1) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxHeight().width(2.dp)) {
                        drawLine(
                            color = Color(0xFF38BDF8),
                            start = Offset(0f, 0f),
                            end = Offset(0f, size.height),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GraphVisualContent() {
    val metrics = listOf(
        Triple("Value-Based Retainers", 0.92f, "92% Retention"),
        Triple("Speed with Modern Stacks", 0.85f, "+180% Velocity"),
        Triple("Client Conversion Rate", 0.76f, "3.8x Higher"),
        Triple("Legacy Hourly Billing", 0.32f, "32% Baseline")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        metrics.forEach { (label, progress, display) ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Text(display, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(Color(0xFF334155))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(100.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF0284C7), Color(0xFF38BDF8))
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun RoadmapVisualContent() {
    val phases = listOf(
        Triple("Phase 1: Foundations", "TypeScript Strict Mode, Async JS, DOM", "Done"),
        Triple("Phase 2: Modern Frontend", "Next.js 15, React 19, Server Actions", "Active"),
        Triple("Phase 3: Backend & DBs", "PostgreSQL, Supabase, Prisma ORM", "Next"),
        Triple("Phase 4: AI & Vector Embeddings", "Gemini API, RAG Pipelines, Agents", "Goal")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        phases.forEachIndexed { index, (phaseTitle, details, status) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = when (status) {
                        "Done" -> Color(0xFF10B981)
                        "Active" -> Color(0xFF0EA5E9)
                        else -> Color(0xFF475569)
                    },
                    shape = CircleShape,
                    modifier = Modifier.size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("${index + 1}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(phaseTitle, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(details, fontSize = 9.sp, color = Color(0xFF94A3B8))
                }
                Surface(
                    color = Color(0xFF1E293B),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, Color(0xFF334155))
                ) {
                    Text(
                        text = status,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (status) {
                            "Done" -> Color(0xFF34D399)
                            "Active" -> Color(0xFF38BDF8)
                            else -> Color(0xFF94A3B8)
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun InfographicVisualContent() {
    val stats = listOf(
        Pair("12 Days", "Average Full-Stack MVP Turnaround"),
        Pair("4.8x", "Faster Client Feature Delivery with AI"),
        Pair("94%", "Client Satisfaction on Retainers")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            stats.forEach { (metric, label) ->
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(metric, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF34D399))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(label, fontSize = 8.sp, color = Color(0xFF94A3B8), textAlign = TextAlign.Center, lineHeight = 10.sp)
                    }
                }
            }
        }

        Surface(
            color = Color(0xFF064E3B).copy(alpha = 0.3f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "💡 Strategic Insight: Delivering working software fast beats sending 40-page technical proposals every single time.",
                fontSize = 9.sp,
                color = Color(0xFFA7F3D0),
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Composable
fun CheatSheetVisualContent() {
    val items = listOf(
        Pair("Modern Next.js App Router", "Over-engineered micro-frontends"),
        Pair("Value-based project retainers", "Selling commoditized dev hours"),
        Pair("Gemini API structured output", "Unvalidated hallucinating prompts"),
        Pair("Automated CI/CD deployments", "Manual Friday night FTP deploys")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { (doItem, dontItem) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // DO
                Surface(
                    color = Color(0xFF064E3B).copy(alpha = 0.4f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("✅", fontSize = 9.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(doItem, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFA7F3D0))
                    }
                }

                // DON'T
                Surface(
                    color = Color(0xFF7F1D1D).copy(alpha = 0.4f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.3f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("❌", fontSize = 9.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(dontItem, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFECACA))
                    }
                }
            }
        }
    }
}
