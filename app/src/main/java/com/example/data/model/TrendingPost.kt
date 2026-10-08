package com.example.data.model

data class TrendingPostItem(
    val id: String,
    val profileType: String, // "FREELANCING" (LinkedIn Clients) or "LEARNING" (Insta/FB Audience Education)
    val category: String, // "Client Attention", "Web Dev Trends", "Roadmaps", "AI & Agents", "Language Learning"
    val title: String,
    val engagementBadge: String,
    val recommendedVisualType: VisualPostType,
    val hookText: String,
    val postContent: String,
    val suggestedTopic: String
)

object TrendingPostsRepository {
    val items: List<TrendingPostItem> = listOf(
        // FREELANCING / CLIENT ATTENTION (LINKEDIN)
        TrendingPostItem(
            id = "trend_freelance_1",
            profileType = "FREELANCING",
            category = "Client Attention",
            title = "How I Delivered an AI Web App for a Client in 12 Days",
            engagementBadge = "🔥 24.3k Views • 85 Client Inquiries",
            recommendedVisualType = VisualPostType.FLOWCHART,
            hookText = "Clients don't care how many hours you code. They care about velocity and outcome.",
            postContent = """
                Clients don't care how many hours you code. They care about velocity and business outcomes.

                Last week, I shipped a full-stack Web & AI MVP for a SaaS founder in just 12 days. Here is the exact delivery flowchart I used to cut project timelines in half:

                1️⃣ Scope Lockdown — Narrowing down to the ONE core problem that generates customer revenue.
                2️⃣ Architecture Pipeline — Pre-built Next.js frontend + FastAPI + Supabase backend.
                3️⃣ AI Model Integration — Integrating Gemini 2.5 Flash for sub-second responses and low token cost.
                4️⃣ Production Polish & CI/CD — Automated deployment on Vercel and automated regression tests.

                The result? The client launched 3 weeks ahead of schedule and signed up their first 12 paying users on day one.

                If you're building a web platform or integrating AI into your workflow, drop a comment or DM me! 🚀

                #Freelancing #WebDevelopment #AI #ClientSuccess #TechConsulting
            """.trimIndent(),
            suggestedTopic = "Delivering a full-stack Web & AI MVP for client in 12 days"
        ),
        TrendingPostItem(
            id = "trend_freelance_2",
            profileType = "FREELANCING",
            category = "Client Attention",
            title = "Hourly Billing vs Value Retainers (Freelancer Benchmark)",
            engagementBadge = "📈 18.9k Views • High Client Engagement",
            recommendedVisualType = VisualPostType.GRAPH,
            hookText = "Stop trading hours for dollars. Here's why value-based pricing doubled my freelance client retention.",
            postContent = """
                Stop trading hours for dollars. If you become faster and more efficient with modern dev tools, hourly billing actively punishes you for being good at your job.

                Here is what happened when I shifted from hourly billing to sprint-based value retainers:

                📊 Client Satisfaction: 65% ➔ 94% (Clients get predictable budgets without surprise invoices)
                ⏱️ Delivery Speed: +180% faster turnaround using modern frameworks & AI tooling
                💰 Monthly Predictability: +220% growth in recurring client retainers

                Clients don't hire a developer to sit in a chair for 40 hours. They hire a strategic partner to solve technical bottlenecks.

                Are you billing hourly or on deliverables? Let's discuss in the comments below! 👇

                #FreelanceLife #WebDevAgency #SoftwareEngineering #CareerGrowth
            """.trimIndent(),
            suggestedTopic = "Why value-based retainers beat hourly billing for tech freelancers"
        ),
        TrendingPostItem(
            id = "trend_freelance_3",
            profileType = "FREELANCING",
            category = "Web Dev Trends",
            title = "Modern Client Web App Architecture: The 2025 Stack",
            engagementBadge = "⚡ 15.6k Views • 340 Reposts",
            recommendedVisualType = VisualPostType.CHEATSHEET,
            hookText = "The tech stack you choose for a client project can make or break their runway.",
            postContent = """
                The tech stack you choose for a client project can make or break their startup runway.

                Here is my production-tested stack comparison for building scalable client applications in 2025:

                ✅ Frontend: Next.js App Router (Fast SEO, SSR, edge rendering)
                ❌ Avoid: Over-engineered microfrontends for early-stage MVPs
                ✅ Backend & Auth: Supabase + PostgreSQL with Row Level Security
                ❌ Avoid: Self-hosted MongoDB servers that require constant DevOps maintenance
                ✅ AI Layer: Gemini API / OpenAI structured outputs via lightweight server actions
                ❌ Avoid: Running heavy local LLMs when cloud APIs deliver 99.9% uptime at 1/10th cost

                Keep it lean, keep it fast, and ship what actually moves the needle for the client.

                What does your go-to client tech stack look like this year?

                #WebDev #FullStack #SoftwareArchitecture #TypeScript #Startups
            """.trimIndent(),
            suggestedTopic = "Optimal production tech stack for client web apps in 2025"
        ),

        // INSTAGRAM & FACEBOOK: AUDIENCE EDUCATION, ROADMAPS & DAILY PROJECTS
        TrendingPostItem(
            id = "trend_learning_1",
            profileType = "LEARNING",
            category = "Roadmaps",
            title = "Full-Stack Web Dev + AI Engineer 2025 Roadmap (Save for Later)",
            engagementBadge = "📌 42.1k Saves • 3.2k Shares on IG/FB",
            recommendedVisualType = VisualPostType.ROADMAP,
            hookText = "Want to master Web Dev and AI this year? Here is the exact step-by-step roadmap I put together for you.",
            postContent = """
                Want to master modern Web Development and AI Engineering this year? Here is the exact step-by-step roadmap I broke down so you can follow it at your own pace! 🚀

                Swipe through to see the full visual roadmap! 👉

                Phase 1: Foundations & TypeScript Mastery
                • TypeScript strict mode, closures, promises, async/await, and clean modular code.

                Phase 2: Modern Frontend & Server Components
                • React 19, Next.js 15, Tailwind CSS, responsive mobile-first UI, and state management.

                Phase 3: Backend, DBs & Cloud
                • PostgreSQL, Supabase, Prisma ORM, REST APIs, and Docker basics.

                Phase 4: AI Engineering & Agents
                • Prompt engineering, Gemini 2.5 Flash API, function calling, RAG vector pipelines.

                📌 Save this post so you don't lose it during your study sessions!
                💬 Drop a comment: Which phase are you currently tackling?
                👥 Share this with a friend who is learning to code!

                #WebDevelopment #LearnToCode #CodingRoadmap #ProgrammingTips #TechCommunity #InstaDev
            """.trimIndent(),
            suggestedTopic = "Complete Step-by-Step Full-Stack Web Development & AI Roadmap for Beginners & Pros"
        ),
        TrendingPostItem(
            id = "trend_learning_2",
            profileType = "LEARNING",
            category = "AI & Agents",
            title = "How AI Agent Workflows Actually Work (Swipe to Learn)",
            engagementBadge = "🤖 31.8k Views • 1,450 Saves",
            recommendedVisualType = VisualPostType.FLOWCHART,
            hookText = "AI agents look like magic until you see the visual execution loop. Let's break it down in 4 simple steps.",
            postContent = """
                AI agents look like black magic until you see how they actually work under the hood! 🤖✨

                I made this visual diagram to explain the entire agentic loop in 4 simple steps so anyone can understand it:

                1️⃣ User Intent Parsing: The model extracts user intent and required parameters into structured JSON.
                2️⃣ Tool Calling Decision: Does the query need live web data or a database lookup? If yes, it calls external tools.
                3️⃣ Schema Validation: Output is verified against a strict schema to prevent hallucinations.
                4️⃣ Streamed Result: The final response is delivered cleanly back to the user.

                Once you see the loop, building your own AI apps becomes a fun engineering challenge rather than guesswork!

                📌 Tap Save to keep this visual reference on hand!
                💬 Have you built an AI agent yet? Let me know in the comments! 👇

                #ArtificialIntelligence #AIAgents #TechEducation #LearnAI #Python #CodingCommunity
            """.trimIndent(),
            suggestedTopic = "Visual Guide: How AI Agents and Tool Calling Work Under the Hood"
        ),
        TrendingPostItem(
            id = "trend_learning_3",
            profileType = "LEARNING",
            category = "Language Learning",
            title = "Learning Rust as a Web Developer: 3 Things You Need to Know",
            engagementBadge = "🦀 27.4k Views • 890 Comments",
            recommendedVisualType = VisualPostType.INFOGRAPHIC,
            hookText = "Thinking about learning Rust? Here is an honest breakdown of what makes it amazing and what's tricky.",
            postContent = """
                Thinking about picking up Rust as a JavaScript/Python developer? Here are 3 big lessons from my daily projects that will help you decide if it's right for you! 🦀💡

                Check out the infographic slide attached! 📊

                1️⃣ Memory Safety Without Garbage Collection: The borrow checker takes a few days to get used to, but it completely eliminates memory bugs and null crashes.
                2️⃣ Blazing Fast Speed: Rebuilding data endpoints in Rust resulted in 8.2x lower latency (140ms down to 17ms!).
                3️⃣ Better Code Everywhere: Even when you go back to TypeScript or Python, understanding memory makes you write much cleaner code.

                📌 Save this guide for when you start your Rust journey!
                🚀 Share with fellow developers who want to level up their programming skills!

                #RustProgramming #CodingJourney #DeveloperTips #LearnInPublic #CodeNewbie #WebDev
            """.trimIndent(),
            suggestedTopic = "Why Every Web Developer Should Learn Rust: 3 Key Insights for Followers"
        ),
        TrendingPostItem(
            id = "trend_learning_4",
            profileType = "LEARNING",
            category = "Daily Projects",
            title = "Daily Project Breakdown: How I Built a Full-Stack AI Tool",
            engagementBadge = "⚡ 36.5k Views • 2,100 Saves",
            recommendedVisualType = VisualPostType.CHEATSHEET,
            hookText = "Here is the exact tech stack and architecture I used to build today's project from scratch.",
            postContent = """
                Here is the complete project breakdown of what I built today! 💻✨

                If you want to build your own full-stack projects, here is the cheat sheet of what worked best vs what I avoided:

                ✅ DO: Use Next.js 15 App Router with server actions for instant backend integration
                ❌ AVOID: Spending 2 weeks configuring webpack manually
                ✅ DO: Use PostgreSQL + Supabase for quick schema setup and Row Level Security
                ❌ AVOID: Overcomplicating early DB architecture with 5 microservices
                ✅ DO: Use Gemini 2.5 Flash for fast, low-latency AI responses
                ❌ AVOID: Heavy local models that crash mobile web users

                📌 Save this project cheat sheet for your next hackathon or portfolio build!
                ❤️ Double-tap if this was helpful and follow for daily project breakdowns!

                #100DaysOfCode #ProjectShowcase #WebDev #FullStack #BuildInPublic #LearnProgramming
            """.trimIndent(),
            suggestedTopic = "Daily Project Architecture Breakdown: What to DO vs AVOID for Web Dev Learners"
        )
    )
}
