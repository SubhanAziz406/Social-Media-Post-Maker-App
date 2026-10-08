package com.example.util

import com.example.data.model.VisualPostType

data class VisualRecommendation(
    val visualType: VisualPostType,
    val headline: String,
    val explanation: String
)

object VisualRecommender {
    fun recommend(topic: String, profileType: String): VisualRecommendation {
        val lower = topic.lowercase()
        return when {
            lower.contains("roadmap") || lower.contains("path") || lower.contains("step by step") || lower.contains("guide") || lower.contains("phase") || lower.contains("stages") || lower.contains("learn") -> {
                VisualRecommendation(
                    visualType = VisualPostType.ROADMAP,
                    headline = "🗺️ AI Recommended: Career & Tech Roadmap",
                    explanation = "Timeline roadmaps get 4.2x more saves and shares on Instagram, Facebook & LinkedIn!"
                )
            }
            lower.contains("vs") || lower.contains("versus") || lower.contains("benchmark") || lower.contains("pricing") || lower.contains("speed") || lower.contains("hourly") || lower.contains("compare") || lower.contains("performance") -> {
                VisualRecommendation(
                    visualType = VisualPostType.GRAPH,
                    headline = "📈 AI Recommended: Benchmark & Comparison Graph",
                    explanation = "Data charts stop the scroll and build immediate authority with clients and followers!"
                )
            }
            lower.contains("architecture") || lower.contains("flow") || lower.contains("mvp") || lower.contains("pipeline") || lower.contains("how it works") || lower.contains("loop") || lower.contains("system") -> {
                VisualRecommendation(
                    visualType = VisualPostType.FLOWCHART,
                    headline = "📊 AI Recommended: Process Flowchart Diagram",
                    explanation = "Step-by-step logic nodes clarify complex tech projects for clients and students alike."
                )
            }
            lower.contains("cheat sheet") || lower.contains("rules") || lower.contains("clean code") || lower.contains("dos and donts") || lower.contains("mistakes") || lower.contains("stack") -> {
                VisualRecommendation(
                    visualType = VisualPostType.CHEATSHEET,
                    headline = "⚡ AI Recommended: Architecture Cheat Sheet",
                    explanation = "'Dos vs Don'ts' cheat sheets generate massive bookmarking and community discussions!"
                )
            }
            lower.contains("metrics") || lower.contains("stats") || lower.contains("turnaround") || lower.contains("results") || lower.contains("takeaways") -> {
                VisualRecommendation(
                    visualType = VisualPostType.INFOGRAPHIC,
                    headline = "💡 AI Recommended: Key Stats Infographic",
                    explanation = "Bold takeaway metric cards highlight measurable business ROI and educational insights!"
                )
            }
            else -> {
                if (profileType == "FREELANCING") {
                    VisualRecommendation(
                        visualType = VisualPostType.FLOWCHART,
                        headline = "📊 AI Recommended: Client Delivery Flowchart",
                        explanation = "High-converting flowchart visual showing how you solve bottlenecks and deliver for clients."
                    )
                } else {
                    VisualRecommendation(
                        visualType = VisualPostType.ROADMAP,
                        headline = "🗺️ AI Recommended: Educational Roadmap",
                        explanation = "Educational roadmap format is the #1 trending visual style for Instagram & Facebook audiences."
                    )
                }
            }
        }
    }
}
