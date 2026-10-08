package com.example.data.repository

import com.example.data.local.PostDao
import com.example.data.model.Post
import com.example.data.api.RetrofitGeminiClient
import com.example.data.model.VisualPostType
import kotlinx.coroutines.flow.Flow

class SocialRepository(private val postDao: PostDao) {

    val allPosts: Flow<List<Post>> = postDao.getAllPosts()

    suspend fun purgeExpiredPosts() {
        postDao.deleteExpiredPosts(System.currentTimeMillis())
    }

    suspend fun insertPost(post: Post): Long {
        purgeExpiredPosts() // auto-cleanup expired whenever inserting
        return postDao.insertPost(post)
    }

    suspend fun deletePost(postId: Int) = postDao.deletePostById(postId)

    suspend fun deletePostsByIds(postIds: List<Int>) = postDao.deletePostsByIds(postIds)

    suspend fun generatePost(
        topic: String,
        profileType: String = "FREELANCING",
        visualType: VisualPostType = VisualPostType.FLOWCHART,
        customKey: String? = null
    ): String {
        val promptEnhanced = if (profileType == "FREELANCING") {
            "Write a high-converting, authority-building LinkedIn post for a Freelance Web & AI Developer targeting potential clients about: $topic. Highlight real-world velocity, client ROI, and reference the attached visual ${visualType.displayName}. End with a clear call to action to connect or DM."
        } else {
            "Write an educational, bite-sized post for Instagram & Facebook teaching followers and developers about: $topic. Tone is educational, mentoring, clear, explaining concepts simply with practical examples, encouraging saves, shares, and comments, referencing the attached visual ${visualType.displayName}. Include relevant hashtags and a 'Save this post 📌' CTA."
        }

        val liveOutput = RetrofitGeminiClient.generateProfessionalPost(promptEnhanced, "LinkedIn", customKey)
        if (!liveOutput.isNullOrBlank()) {
            return liveOutput
        }

        // Tailored Fallback Templates
        val cleanTopic = topic.trim()

        return if (profileType == "FREELANCING") {
            when (visualType) {
                VisualPostType.FLOWCHART -> """
                    Clients don't care how many hours you code. They care about velocity and business outcomes.

                    Last week, I completed a client delivery on "$cleanTopic". Here is the exact flowchart architecture I used to eliminate bottlenecks:

                    1️⃣ Scope Lockdown — Narrowing the problem down to what directly impacts revenue.
                    2️⃣ Architecture Pipeline — Reusable modular components with modern Web Dev & AI endpoints.
                    3️⃣ Model Integration — Sub-second response times using optimized AI pipelines.
                    4️⃣ Production Deployment — Automated CI/CD to prevent regressions.

                    The result? Delivered 10 days ahead of schedule, saving the client significant overhead.

                    (Check out the architecture flowchart in the image attached!)

                    If you're building a web app or looking to automate your workflow with AI, send me a DM! 🚀

                    #FreelanceDeveloper #WebDev #AI #SoftwareArchitecture #ClientSuccess
                """.trimIndent()

                VisualPostType.GRAPH -> """
                    Stop trading hours for dollars. Here's why value-based deliverables doubled client satisfaction on $cleanTopic:

                    When you bill hourly, efficiency is penalized. When you bill on deliverables, speed and quality become your greatest assets:

                    📊 Client Retention: 94% on sprint retainers vs 32% on hourly
                    ⏱️ Turnaround: +180% faster delivery using modern Web + AI stacks
                    💰 Predictability: Fixed outcomes with zero surprise invoices

                    (Swipe to view the benchmark comparison graph attached!)

                    How are you pricing your tech projects this year? Let's discuss in the comments below! 👇

                    #Freelancing #Consulting #WebDevelopment #SoftwareEngineering #ValuePricing
                """.trimIndent()

                VisualPostType.ROADMAP -> """
                    How to take a client project from idea to production in 4 structured milestones:

                    Too many dev projects fail because of scope creep. Here is the roadmap I follow for $cleanTopic:

                    Phase 1: Discovery & Tech Architecture
                    Phase 2: Core Frontend & Database Wireup
                    Phase 3: AI Tooling & API Integrations
                    Phase 4: Client Acceptance & Production Launch

                    (Refer to the detailed roadmap visual in the attached image!)

                    Building something new? Let's connect! 🤝

                    #ProjectRoadmap #WebDev #ClientDelivery #FullStack #TechConsultant
                """.trimIndent()

                VisualPostType.INFOGRAPHIC -> """
                    3 Key Metrics that show why $cleanTopic is dominating modern tech consulting:

                    ⚡ 12 Days: Average full-stack MVP delivery time using Next.js & AI.
                    📈 4.8x: Speed multiplier when leveraging intelligent automation.
                    💡 94%: Client satisfaction score when working with specialized contractors.

                    Delivering working software fast beats sending 40-page technical proposals every single time.

                    (Take a look at the infographic summary card attached!)

                    #AgencyLife #TechTrends #WebDevelopment #ArtificialIntelligence #Metrics
                """.trimIndent()

                VisualPostType.CHEATSHEET -> """
                    Client Tech Stack Architecture: What works vs What fails in 2025:

                    Here is my production cheat sheet for delivering $cleanTopic:

                    ✅ DO: Next.js App Router with server actions for fast SEO
                    ❌ AVOID: Over-engineered microfrontends for early-stage MVPs
                    ✅ DO: Value-based milestone retainers
                    ❌ AVOID: Hourly time-tracking that limits your earning power
                    ✅ DO: Structured AI API outputs with JSON schemas
                    ❌ AVOID: Fragile unvalidated prompts

                    (Save the attached cheat sheet graphic for your next project!)

                    #WebDev #FullStack #TypeScript #SoftwareArchitecture #CheatSheet
                """.trimIndent()
            }
        } else {
            // AUDIENCE LEARNING PROFILE (INSTAGRAM & FACEBOOK)
            when (visualType) {
                VisualPostType.ROADMAP -> """
                    Full-Stack Web Development & AI Engineer Roadmap (Save for Later! 📌):

                    Want to master modern web development and AI this year? Here is the exact learning path I put together for you to master $cleanTopic:

                    📚 Phase 1: Foundations — TypeScript strict mode, memory concepts, async JS
                    🎨 Phase 2: Modern UI — Next.js 15, React 19, Tailwind CSS, Responsive UI
                    ⚙️ Phase 3: Backend & DBs — PostgreSQL, Supabase, Prisma ORM, Docker
                    🤖 Phase 4: AI & Vector Embeddings — Gemini API, RAG Pipelines, Autonomous Agents

                    (Swipe to view the full visual roadmap graphic attached!)

                    📌 Tap Save to keep this roadmap for your daily study!
                    💬 Which phase are you currently tackling? Let me know in the comments! 👇
                    🚀 Share with a friend who is learning to code!

                    #LearnToCode #WebDevelopment #ProgrammingRoadmap #CodingCommunity #FullStack #TechEducation
                """.trimIndent()

                VisualPostType.FLOWCHART -> """
                    How $cleanTopic Works Under the Hood (Swipe to Learn! 💡):

                    Complex engineering concepts become simple when you see the visual execution loop:

                    1️⃣ Input & Intent Extraction ➔ Parsing user prompt into clean parameters.
                    2️⃣ Tool Routing ➔ Determining if live database or external API search is required.
                    3️⃣ Validation & Guardrails ➔ Verifying output format with zero hallucination.
                    4️⃣ Final Delivery ➔ Streaming the response to the user interface.

                    (Check out the complete step-by-step flowchart in the image attached!)

                    📌 Save this post so you have this architectural reference ready for your next project!
                    👥 Follow for daily visual guides and coding breakdowns!

                    #SoftwareArchitecture #LearnCoding #TechTutorial #DeveloperCommunity #AIAgents #WebDev
                """.trimIndent()

                VisualPostType.GRAPH -> """
                    Benchmark Analysis: Why $cleanTopic is Transforming Developer Productivity 📊:

                    Here is real data from my recent projects comparing legacy workflows vs modern $cleanTopic:

                    📈 Performance: 4.8x lower latency
                    ⏱️ Code Velocity: +180% faster turnaround time
                    🛡️ Reliability: 0 runtime null crashes in production

                    (See the comparative benchmark chart attached in the image!)

                    📌 Save this post to show your team or study group!
                    💬 Have you started using modern tooling in your daily projects? Let's discuss below!

                    #TechBenchmarks #TypeScript #WebDevelopment #CodingLife #ProgrammingTips #DevCommunity
                """.trimIndent()

                VisualPostType.INFOGRAPHIC -> """
                    3 Key Lessons from Building with $cleanTopic (Daily Project Breakdown) 💡:

                    Here are 3 big takeaways from today's project that will save you hours of debugging:

                    💡 Lesson 1: Understanding core fundamentals makes learning any framework 10x easier.
                    ⚡ Lesson 2: The best way to learn is by building small, functional apps and sharing in public.
                    🎯 Lesson 3: Consistency over intensity — 45 minutes every day beats a 6-hour weekend binge.

                    (Take a look at the infographic summary card attached!)

                    📌 Tap Save so you can reference these tips anytime!
                    ❤️ Double-tap if this was helpful and share with fellow tech learners!

                    #LearnInPublic #100DaysOfCode #WebDev #DeveloperTips #TechLearning #CodeNewbie
                """.trimIndent()

                VisualPostType.CHEATSHEET -> """
                    Quick Reference Cheat Sheet: $cleanTopic (Save This! 📑):

                    Save this handy cheat sheet for your next coding session:

                    ✅ DO: Write clean, self-documenting functions with explicit return types
                    ❌ AVOID: Using 'any' as an escape hatch in TypeScript
                    ✅ DO: Use structured JSON responses with AI APIs
                    ❌ AVOID: Fragile string parsing in production
                    ✅ DO: Master fundamentals before chasing every new framework
                    ❌ AVOID: Tutorial hell — always build real projects

                    (Full visual cheat sheet attached in the image!)

                    📌 Save this post to reference during your projects!
                    🚀 Tag a fellow developer who needs this today!

                    #CheatSheet #CleanCode #TypeScript #WebDev #ProgrammingTips #CodingCommunity
                """.trimIndent()
            }
        }
    }
}
