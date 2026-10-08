package com.example.data.model

data class FlowchartNode(
    val step: Int,
    val title: String,
    val description: String,
    val tag: String = ""
)

data class GraphBarItem(
    val label: String,
    val percentage: Float, // 0.0f to 1.0f
    val displayValue: String,
    val growthBadge: String? = null
)

data class RoadmapStage(
    val stageNumber: Int,
    val title: String,
    val duration: String,
    val skills: List<String>,
    val statusBadge: String = "Essential"
)

data class InfographicKeyPoint(
    val metricValue: String,
    val metricLabel: String,
    val takeawayText: String
)

data class CheatSheetRule(
    val topic: String,
    val recommended: String,
    val avoid: String
)

enum class VisualPostType(val key: String, val displayName: String, val iconDescription: String) {
    FLOWCHART("flowchart", "Flowchart Diagram", "Step-by-step logic and architecture tree"),
    GRAPH("graph", "Growth & Benchmark Graph", "High-impact comparative bar metrics"),
    ROADMAP("roadmap", "Learning & Career Roadmap", "Structured phases and milestones"),
    INFOGRAPHIC("infographic", "Key Stats Infographic", "High-contrast hero takeaway metrics"),
    CHEATSHEET("cheatsheet", "Architecture Cheat Sheet", "Dos vs Don'ts & syntax comparison");

    companion object {
        fun fromKey(key: String?): VisualPostType {
            return entries.find { it.key.equals(key, ignoreCase = true) } ?: FLOWCHART
        }
    }
}
