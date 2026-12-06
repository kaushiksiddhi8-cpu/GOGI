package com.example.model

object CategoryData {
    val categories = listOf(
        CategoryItem(
            id = "study",
            title = "Study",
            iconEmoji = "📚",
            description = "Smart study hacks, memorization, history, literature & learning methods",
            sampleQuestions = listOf(
                "How does the Feynman technique help you learn?",
                "What is active recall and spaced repetition?",
                "Why did the Industrial Revolution change the world?",
                "How do mnemonics help your memory?"
            )
        ),
        CategoryItem(
            id = "science",
            title = "Science",
            iconEmoji = "🔬",
            description = "Physics, biology, space, chemistry & the wonders of the universe",
            sampleQuestions = listOf(
                "Why is the sky blue?",
                "What is photosynthesis?",
                "How do black holes work?",
                "Why do we dream at night?",
                "How does gravity work?"
            )
        ),
        CategoryItem(
            id = "maths",
            title = "Maths",
            iconEmoji = "➗",
            description = "Algebra, calculus, geometry, statistics & mathematical intuition",
            sampleQuestions = listOf(
                "What is the Pythagorean theorem used for?",
                "Why can't you divide by zero?",
                "What is the Golden Ratio in nature?",
                "How does compound interest grow so fast?"
            )
        ),
        CategoryItem(
            id = "technology",
            title = "Technology",
            iconEmoji = "💻",
            description = "AI, coding, internet, computers, blockchain & future gadgets",
            sampleQuestions = listOf(
                "How does Wi-Fi send data through thin air?",
                "How does Artificial Intelligence actually learn?",
                "What is Quantum Computing?",
                "How does a computer CPU process billions of calculations?"
            )
        ),
        CategoryItem(
            id = "general_knowledge",
            title = "General Knowledge",
            iconEmoji = "🌎",
            description = "World facts, economics, geography, societies & culture",
            sampleQuestions = listOf(
                "What causes economic inflation?",
                "Why are oceans salty?",
                "How does the global economy trade work?",
                "Why do different countries have time zones?"
            )
        ),
        CategoryItem(
            id = "languages",
            title = "Languages",
            iconEmoji = "🗣",
            description = "Grammar, linguistics, idioms, language origins & communication",
            sampleQuestions = listOf(
                "Why do different languages have different word orders?",
                "Where do words and idioms come from?",
                "How do babies learn to speak without studying grammar?",
                "What makes English spelling so tricky?"
            )
        ),
        CategoryItem(
            id = "how_things_work",
            title = "How Things Work",
            iconEmoji = "💡",
            description = "Everyday machinery, electricity, airplanes, cars & inventions",
            sampleQuestions = listOf(
                "How do airplanes stay in the air?",
                "How does a microwave oven heat food from inside?",
                "How do touchscreen displays detect your finger?",
                "How does a refrigerator keep things cold?"
            )
        )
    )

    val popularTopics = listOf(
        "Why is the sky blue?",
        "How do black holes work?",
        "What is photosynthesis?",
        "How does Wi-Fi work?",
        "Why do we dream?",
        "How does inflation work?",
        "What is quantum computing?",
        "Why can't we divide by zero?"
    )
}
