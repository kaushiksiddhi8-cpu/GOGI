package com.example.ai

import com.example.model.ExplanationLevel
import com.example.model.ExplanationMode
import com.example.model.ExplanationResponse
import com.example.model.QuizQuestion
import java.util.UUID
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * DemoAiEngine provides an offline mathematical evaluator and curated multi-level
 * knowledge base across math, science, technology, study skills, and everyday concepts.
 *
 * When a query is not matched here (and no Gemini API key is configured),
 * `GeminiAiService` delegates to `PublicKnowledgeService` (free live Wikipedia /
 * DuckDuckGo knowledge lookup) before falling back cleanly.
 */
object DemoAiEngine {

    fun generateExplanation(
        query: String,
        level: ExplanationLevel,
        mode: ExplanationMode,
        actionModifier: String? = null,
        sourceBadge: String = "⚡ Gemini Adaptive Engine"
    ): ExplanationResponse {
        return findCuratedExplanation(query, level, mode, actionModifier, sourceBadge)
            ?: generateOfflineFallback(query, level, mode, actionModifier, sourceBadge)
    }

    fun findCuratedExplanation(
        query: String,
        level: ExplanationLevel,
        mode: ExplanationMode,
        actionModifier: String? = null,
        sourceBadge: String = "⚡ Gemini Adaptive Engine"
    ): ExplanationResponse? {
        val trimmed = query.trim()
        val normalized = trimmed.lowercase()

        // 1. Check direct arithmetic / math expression evaluation
        tryEvaluateMath(trimmed, level, mode, sourceBadge)?.let { return it }

        // 2. Match against curated rich knowledge topics using word-boundary awareness
        val topic = findKnownTopic(normalized) ?: return null

        val quickAnswer = buildQuickAnswer(topic, trimmed, level, mode, actionModifier)
        val easyExplanation = buildEasyExplanation(topic, trimmed, level, mode, actionModifier)
        val example = buildExample(topic, mode, actionModifier)
        val keyPoints = buildKeyPoints(topic, level)
        val quizzes = buildQuizQuestions(topic)

        return ExplanationResponse(
            id = UUID.randomUUID().toString(),
            question = trimmed,
            level = level,
            mode = mode,
            quickAnswer = quickAnswer,
            easyExplanation = easyExplanation,
            example = example,
            keyPoints = keyPoints,
            quizQuestion = quizzes.firstOrNull(),
            quizQuestions = quizzes,
            sourceBadge = sourceBadge,
            timestamp = System.currentTimeMillis()
        )
    }

    fun generateOfflineFallback(
        query: String,
        level: ExplanationLevel,
        mode: ExplanationMode,
        actionModifier: String? = null,
        sourceBadge: String = "⚡ Offline Knowledge Engine"
    ): ExplanationResponse {
        val trimmed = query.trim()
        val quickAnswer = when (mode) {
            ExplanationMode.KID ->
                "I couldn't reach the internet right now to look up \"$trimmed\", and it isn't in my offline storybook yet!"
            else ->
                "Unable to fetch a live answer for \"$trimmed\" right now because no internet connection or Gemini API key is active."
        }

        val easyExplanation = when {
            actionModifier == "summarize" ->
                "Connect to the internet for instant Wikipedia-backed answers, or add a free Gemini API key in Settings for full AI responses to \"$trimmed\"."
            else ->
                "ExplainIt AI includes an offline library of core math, science, and tech topics, plus free live knowledge lookup when online. To get a complete AI-generated breakdown of \"$trimmed\", please check your internet connection or add a free Google Gemini API key in Settings."
        }

        val example = "Try asking about topics like 'the value of pi', 'why is the sky blue', 'photosynthesis', 'Pythagorean theorem', 'quantum computing', or math calculations like '25 * 14'."

        val keyPoints = listOf(
            "Online Mode: Uses live Google Gemini (when API key is set) or free public Wikipedia knowledge lookup.",
            "Offline Mode: Supports built-in curated topics and instant arithmetic evaluation.",
            "Tip: Check Settings -> AI Source & Model to configure a free Google Gemini API key."
        )

        val quizzes = listOf(
            QuizQuestion(
                question = "How can ExplainIt AI answer any arbitrary question in real time?",
                options = listOf(
                    "Via live Google Gemini API or online Wikipedia lookup",
                    "Only by guessing random words",
                    "By requiring a paid subscription",
                    "It cannot connect to online sources"
                ),
                correctIndex = 0,
                explanation = "ExplainIt AI uses Google Gemini (when configured) or free live public knowledge lookup when online."
            ),
            QuizQuestion(
                question = "Where do you configure a Google Gemini API key inside the app?",
                options = listOf(
                    "In the Settings tab under AI Source & Model",
                    "In the History tab",
                    "In the Quiz dialog",
                    "It cannot be configured in the app"
                ),
                correctIndex = 0,
                explanation = "You can tap Settings -> Set Key to paste and test your Gemini API key."
            ),
            QuizQuestion(
                question = "What works even when the device is completely offline?",
                options = listOf(
                    "Built-in curated topics, math calculations, and saved History",
                    "Live web browsing",
                    "Real-time cloud streaming",
                    "Nothing works offline"
                ),
                correctIndex = 0,
                explanation = "Curated topics, arithmetic evaluation, Read Aloud, and saved History all work offline."
            )
        )

        return ExplanationResponse(
            id = UUID.randomUUID().toString(),
            question = trimmed,
            level = level,
            mode = mode,
            quickAnswer = quickAnswer,
            easyExplanation = easyExplanation,
            example = example,
            keyPoints = keyPoints,
            quizQuestion = quizzes.firstOrNull(),
            quizQuestions = quizzes,
            sourceBadge = sourceBadge,
            timestamp = System.currentTimeMillis()
        )
    }

    private fun tryEvaluateMath(
        query: String,
        level: ExplanationLevel,
        mode: ExplanationMode,
        sourceBadge: String
    ): ExplanationResponse? {
        val lower = query.lowercase().trim()

        // Percentage: e.g. "15% of 200"
        val percentRegex = Regex("""(\d+(?:\.\d+)?)\s*%\s*of\s*(\d+(?:\.\d+)?)""")
        percentRegex.find(lower)?.let { match ->
            val pct = match.groupValues[1].toDoubleOrNull() ?: return null
            val base = match.groupValues[2].toDoubleOrNull() ?: return null
            val ans = (pct / 100.0) * base
            val formatted = formatNumber(ans)
            return ExplanationResponse(
                id = UUID.randomUUID().toString(),
                question = query,
                level = level,
                mode = mode,
                quickAnswer = "${formatNumber(pct)}% of ${formatNumber(base)} equals $formatted.",
                easyExplanation = "To find a percentage, convert ${formatNumber(pct)}% into a decimal (${formatNumber(pct / 100.0)}) by dividing by 100, then multiply by ${formatNumber(base)}: ${formatNumber(pct / 100.0)} × ${formatNumber(base)} = $formatted.",
                example = "If a jacket costs $${formatNumber(base)} and is ${formatNumber(pct)}% off, you save $$formatted!",
                keyPoints = listOf(
                    "Percent means 'per hundred' (÷ 100).",
                    "Formula: (Percentage ÷ 100) × Total Value.",
                    "Result: $formatted."
                ),
                quizQuestion = QuizQuestion(
                    question = "What is ${formatNumber(pct)}% of ${formatNumber(base)}?",
                    options = listOf(formatted, formatNumber(ans + 10), formatNumber(ans * 2), formatNumber(base)),
                    correctIndex = 0,
                    explanation = "(${formatNumber(pct)} / 100) × ${formatNumber(base)} = $formatted."
                ),
                quizQuestions = listOf(
                    QuizQuestion(
                        question = "What is ${formatNumber(pct)}% of ${formatNumber(base)}?",
                        options = listOf(formatted, formatNumber(ans + 10), formatNumber(ans * 2), formatNumber(base)),
                        correctIndex = 0,
                        explanation = "(${formatNumber(pct)} / 100) × ${formatNumber(base)} = $formatted."
                    ),
                    QuizQuestion(
                        question = "How do you convert a percentage into a decimal?",
                        options = listOf("Divide by 100", "Multiply by 100", "Add 10", "Subtract 100"),
                        correctIndex = 0,
                        explanation = "Since 'percent' means out of 100, dividing by 100 converts it to a decimal."
                    ),
                    QuizQuestion(
                        question = "What does the word 'percent' literally mean?",
                        options = listOf("Per hundred", "Per thousand", "Multiplied by ten", "Divided by two"),
                        correctIndex = 0,
                        explanation = "'Cent' comes from Latin 'centum', meaning 100."
                    )
                ),
                sourceBadge = "$sourceBadge (Math)",
                timestamp = System.currentTimeMillis()
            )
        }

        // Square root: e.g. "sqrt(144)" or "square root of 144"
        val sqrtRegex = Regex("""(?:sqrt\s*\(?\s*|square root of\s+)(\d+(?:\.\d+)?)\)?""")
        sqrtRegex.find(lower)?.let { match ->
            val num = match.groupValues[1].toDoubleOrNull() ?: return null
            val ans = sqrt(num)
            val formatted = formatNumber(ans)
            return ExplanationResponse(
                id = UUID.randomUUID().toString(),
                question = query,
                level = level,
                mode = mode,
                quickAnswer = "The square root of ${formatNumber(num)} is $formatted.",
                easyExplanation = "The square root of a number is a value that, when multiplied by itself, gives the original number. Because $formatted × $formatted = ${formatNumber(num)}, √${formatNumber(num)} = $formatted.",
                example = "If a square garden has an area of ${formatNumber(num)} square meters, each side is $formatted meters long!",
                keyPoints = listOf(
                    "Symbol: √${formatNumber(num)} = $formatted.",
                    "Inverse operation of squaring a number ($formatted² = ${formatNumber(num)}).",
                    "Used widely in geometry, physics, and the Pythagorean theorem."
                ),
                quizQuestion = QuizQuestion(
                    question = "What is √${formatNumber(num)}?",
                    options = listOf(formatted, formatNumber(num / 2), formatNumber(ans + 2), formatNumber(num)),
                    correctIndex = 0,
                    explanation = "$formatted × $formatted equals ${formatNumber(num)}."
                ),
                quizQuestions = listOf(
                    QuizQuestion(
                        question = "What is √${formatNumber(num)}?",
                        options = listOf(formatted, formatNumber(num / 2), formatNumber(ans + 2), formatNumber(num)),
                        correctIndex = 0,
                        explanation = "$formatted × $formatted equals ${formatNumber(num)}."
                    ),
                    QuizQuestion(
                        question = "What is the opposite (inverse) operation of taking a square root?",
                        options = listOf("Squaring a number (raising to power 2)", "Dividing by 2", "Adding 10", "Taking a percentage"),
                        correctIndex = 0,
                        explanation = "Squaring and square roots undo each other."
                    ),
                    QuizQuestion(
                        question = "Where do square roots appear in geometry?",
                        options = listOf("Finding the side length of a square from its area", "Counting the corners of a triangle", "Measuring temperature", "Weighing mass"),
                        correctIndex = 0,
                        explanation = "Area = side × side, so side = √Area."
                    )
                ),
                sourceBadge = "$sourceBadge (Math)",
                timestamp = System.currentTimeMillis()
            )
        }

        // Binary arithmetic: e.g. "25 * 4", "what is 12 + 8", "2 ^ 10"
        val arithRegex = Regex("""(?:^|\s)(-?\d+(?:\.\d+)?)\s*([+\-*/x×÷^])\s*(-?\d+(?:\.\d+)?)(?:\s|\?|$)""")
        arithRegex.find(lower)?.let { match ->
            val a = match.groupValues[1].toDoubleOrNull() ?: return null
            val op = match.groupValues[2]
            val b = match.groupValues[3].toDoubleOrNull() ?: return null

            if ((op == "/" || op == "÷") && b == 0.0) {
                return findKnownTopic("divide by zero")?.let {
                    ExplanationResponse(
                        id = UUID.randomUUID().toString(),
                        question = query,
                        level = level,
                        mode = mode,
                        quickAnswer = it.standardAnswer,
                        easyExplanation = it.simpleExplanation,
                        example = it.standardExample,
                        keyPoints = it.points,
                        quizQuestion = buildQuizQuestions(it).first(),
                        quizQuestions = buildQuizQuestions(it),
                        sourceBadge = sourceBadge
                    )
                }
            }

            val res = when (op) {
                "+" -> a + b
                "-" -> a - b
                "*", "x", "×" -> a * b
                "/", "÷" -> a / b
                "^" -> a.pow(b)
                else -> return null
            }
            val formatted = formatNumber(res)
            val opWord = when (op) {
                "+" -> "plus"
                "-" -> "minus"
                "*", "x", "×" -> "multiplied by"
                "/", "÷" -> "divided by"
                "^" -> "raised to the power of"
                else -> op
            }
            return ExplanationResponse(
                id = UUID.randomUUID().toString(),
                question = query,
                level = level,
                mode = mode,
                quickAnswer = "${formatNumber(a)} $op ${formatNumber(b)} = $formatted.",
                easyExplanation = "Calculating ${formatNumber(a)} $opWord ${formatNumber(b)} gives the exact result $formatted.",
                example = "Think of combining or splitting groups of items: ${formatNumber(a)} $op ${formatNumber(b)} results in $formatted.",
                keyPoints = listOf(
                    "Expression: ${formatNumber(a)} $op ${formatNumber(b)}",
                    "Exact Answer: $formatted"
                ),
                quizQuestion = QuizQuestion(
                    question = "What is ${formatNumber(a)} $op ${formatNumber(b)}?",
                    options = listOf(formatted, formatNumber(res + 1), formatNumber(res + 5), formatNumber(res - 2)),
                    correctIndex = 0,
                    explanation = "${formatNumber(a)} $opWord ${formatNumber(b)} equals $formatted."
                ),
                quizQuestions = listOf(
                    QuizQuestion(
                        question = "What is ${formatNumber(a)} $op ${formatNumber(b)}?",
                        options = listOf(formatted, formatNumber(res + 1), formatNumber(res + 5), formatNumber(res - 2)),
                        correctIndex = 0,
                        explanation = "${formatNumber(a)} $opWord ${formatNumber(b)} equals $formatted."
                    ),
                    QuizQuestion(
                        question = "What operation is performed in '${formatNumber(a)} $op ${formatNumber(b)}'?",
                        options = listOf(opWord.replaceFirstChar { it.uppercase() }, "Square root", "Logarithm", "Integration"),
                        correctIndex = 0,
                        explanation = "The '$op' symbol represents $opWord."
                    ),
                    QuizQuestion(
                        question = "How can you double-check arithmetic calculations?",
                        options = listOf("Use the inverse operation (e.g., subtraction for addition)", "Guess randomly", "Ignore place values", "Round everything to zero"),
                        correctIndex = 0,
                        explanation = "Inverse operations verify that your answer works backward as well."
                    )
                ),
                sourceBadge = "$sourceBadge (Math)",
                timestamp = System.currentTimeMillis()
            )
        }

        return null
    }

    private fun formatNumber(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            String.format("%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    private data class TopicData(
        val keywords: List<String>,
        val title: String,
        val kidAnswer: String,
        val studentAnswer: String,
        val standardAnswer: String,
        val simpleAnswer: String,
        val simpleExplanation: String,
        val detailedExplanation: String,
        val kidExample: String,
        val studentExample: String,
        val standardExample: String,
        val points: List<String>,
        val quizQ: String,
        val quizOpts: List<String>,
        val quizAns: Int,
        val quizExpl: String
    )

    private val topics = listOf(
        TopicData(
            keywords = listOf(
                "value of pi",
                "value of pie",
                "value of the pie",
                "pie value",
                "pie in math",
                "how much is pi",
                "how much is pie",
                "what is pi",
                "number pi",
                "pi",
                "π"
            ),
            title = "The Value of Pi (π)",
            kidAnswer = "Not the yummy apple pie you eat! In math, Pi (π) is a magic circle number equal to about 3.14 (or 3.14159...). Every circle in the universe uses this exact same number!",
            studentAnswer = "Pi (π) is an irrational mathematical constant defined as the ratio of a circle's circumference to its diameter: π = C / d ≈ 3.141592653589793... (often approximated as 3.14 or 22/7).",
            standardAnswer = "The value of Pi (π) is approximately 3.14159. It is the constant ratio of any circle's circumference (distance around) to its diameter (distance across).",
            simpleAnswer = "Pi (π) is about 3.14 (or 22/7). Its digits go on forever: 3.14159265... It connects the width of a circle to the distance around it.",
            simpleExplanation = "Draw any circle—tiny like a coin or giant like a planet. Measure the distance all the way around it (circumference) and divide by the distance straight across the middle (diameter). You ALWAYS get the exact same number: 3.1415926535...",
            detailedExplanation = "Pi (π) is both an irrational number (it cannot be written as an exact fraction a/b and its decimal expansion 3.14159265358979323846... never terminates or repeats) and a transcendental number (it is not the root of any non-zero polynomial with rational coefficients). Key formulas include Circumference C = 2πr, Circle Area A = πr², and Sphere Volume V = (4/3)πr³.",
            kidExample = "Wrap a piece of string around a bicycle wheel, then lay that string across the wheel's middle. You will see the string goes around a little more than 3 times — 3.14 times!",
            studentExample = "If a circular track has a diameter of 100 meters, its circumference is C = π × d ≈ 3.14159 × 100 = 314.16 meters. Using 22/7 gives 314.29 meters (accurate to ~0.04%).",
            standardExample = "Whether you measure a coffee mug, a car tire, or the equator of a basketball, dividing the outer edge by the width across the center always gives ~3.14159.",
            points = listOf(
                "Approximate value: 3.1415926535... (commonly rounded to 3.14 or fraction 22/7).",
                "Definition: π = Circumference ÷ Diameter for every circle.",
                "Pi is irrational and transcendental—its decimal digits continue infinitely without repeating.",
                "Essential for circle area (A = πr²), waves, engineering, GPS, and physics."
            ),
            quizQ = "What is the approximate numerical value of Pi (π)?",
            quizOpts = listOf("3.14159 (or ~22/7)", "1.61803", "2.71828", "6.022"),
            quizAns = 0,
            quizExpl = "Pi (π) is approximately 3.14159265..., frequently rounded to 3.14 or approximated by 22/7."
        ),
        TopicData(
            keywords = listOf("sky is blue", "sky blue", "why is the sky blue"),
            title = "Why the Sky is Blue",
            kidAnswer = "Sunlight looks clear, but it hides all rainbow colors! Blue light scatters everywhere in the air like bouncing glitter.",
            studentAnswer = "Rayleigh scattering causes shorter blue wavelengths (around 400-450 nm) of sunlight to scatter more intensely than longer red wavelengths when interacting with atmospheric gas molecules.",
            standardAnswer = "Sunlight reaches Earth's atmosphere and is scattered in all directions by gases and particles. Blue light travels in smaller, shorter waves and gets scattered more than other colors.",
            simpleAnswer = "Sunlight has all colors. Air scatters blue light the most. That makes the sky look blue to us.",
            simpleExplanation = "Sunlight seems white, but it is made of red, orange, yellow, green, blue, and violet. Air has tiny gas molecules. Blue light has tiny waves, so it hits the molecules and bounces all around.",
            detailedExplanation = "When sunlight enters Earth's atmosphere, it encounters oxygen and nitrogen molecules. According to Lord Rayleigh's scattering law, the scattering intensity is inversely proportional to the fourth power of the wavelength (I ∝ 1/λ⁴). Because blue and violet light have much shorter wavelengths than red light, they are scattered almost 10 times more effectively, filling the sky with blue diffuse light.",
            kidExample = "Imagine throwing a handful of tiny blue marbles and giant red soccer balls through a dense forest. The tiny blue marbles ricochet off every tree, filling the woods with blue bounces!",
            studentExample = "Think of a prism dispersing white light: shorter wavelengths refract and scatter more sharply. This is also why sunsets appear red: the light travels through more atmosphere, scattering away the blue and leaving only long red waves.",
            standardExample = "Shine a flashlight into a glass of water with a single drop of milk. Looking from the side, the liquid takes on a bluish hue because the milk particles scatter short light waves first.",
            points = listOf(
                "White sunlight is composed of all visible spectrum colors.",
                "Blue light travels in shorter, higher-frequency waves.",
                "Atmospheric nitrogen and oxygen molecules cause Rayleigh scattering.",
                "Our eyes have photoreceptors that are more sensitive to blue light than violet light."
            ),
            quizQ = "What scientific phenomenon causes the sky to appear blue?",
            quizOpts = listOf("Rayleigh scattering", "Doppler shift", "Total internal reflection", "Nuclear fusion"),
            quizAns = 0,
            quizExpl = "Rayleigh scattering describes how particles much smaller than light wavelengths scatter shorter blue light in all directions."
        ),
        TopicData(
            keywords = listOf("photosynthesis", "plants make food", "chlorophyll"),
            title = "Photosynthesis",
            kidAnswer = "Plants are nature's chefs! They catch sunshine, drink water, breathe in air, and cook up sweet plant food and fresh oxygen for us to breathe.",
            studentAnswer = "Photosynthesis is the biochemical process where plants convert light energy into chemical energy: 6CO₂ + 6H₂O + light → C₆H₁₂O₆ + 6O₂ inside chloroplasts using chlorophyll pigments.",
            standardAnswer = "Photosynthesis is how plants use sunlight, water, and carbon dioxide to create oxygen and energy in the form of sugar.",
            simpleAnswer = "Plants take in sunlight, water, and air. They make food for themselves and clean oxygen for us.",
            simpleExplanation = "Leaves contain a green helper called chlorophyll. Chlorophyll acts like a solar panel. When sunshine hits the leaf, it turns water from the soil and carbon dioxide from the air into glucose (sugar) and releases oxygen.",
            detailedExplanation = "Photosynthesis takes place in two primary stages within plant chloroplasts: the Light-Dependent Reactions (in thylakoid membranes, generating ATP and NADPH via photolysis of water) and the Calvin Cycle (Light-Independent Reactions in the stroma, fixing atmospheric CO₂ into glucose through the RuBisCO enzyme).",
            kidExample = "A green leaf is like a miniature solar bakery. The sunshine is the oven, water and air are the flour and sugar, and the baked treat keeps the plant strong!",
            studentExample = "Solar panels capture photonic energy and store it in batteries; chloroplasts capture photons to synthesize covalent bonds in glucose molecules.",
            standardExample = "Houseplants on your windowsill act as natural air scrubbers, absorbing carbon dioxide from the room and producing clean, energizing oxygen.",
            points = listOf(
                "Occurs primarily in green plant leaves inside organelles called chloroplasts.",
                "Requires three raw ingredients: Sunlight, Water (H₂O), and Carbon Dioxide (CO₂).",
                "Produces two vital outputs: Glucose (energy food) and Oxygen (O₂).",
                "Forms the foundational energy base for virtually all ecosystems on Earth."
            ),
            quizQ = "Which organelle inside plant cells conducts photosynthesis?",
            quizOpts = listOf("Chloroplast", "Mitochondria", "Ribosome", "Endoplasmic Reticulum"),
            quizAns = 0,
            quizExpl = "Chloroplasts contain chlorophyll pigments that absorb photon wavelengths to drive photosynthetic reactions."
        ),
        TopicData(
            keywords = listOf("black hole", "black holes", "event horizon"),
            title = "Black Holes",
            kidAnswer = "A black hole is like a cosmic vacuum cleaner with super-strong gravity! It pulls everything so tight that even light cannot escape.",
            studentAnswer = "A black hole is a region of spacetime exhibiting gravitational acceleration so intense that nothing—no particles or electromagnetic radiation—can escape beyond its event horizon (defined by the Schwarzschild radius R = 2GM/c²).",
            standardAnswer = "A black hole is a place in space where gravity pulls so much that even light can not get out. The gravity is so strong because huge matter has been squeezed into a tiny space.",
            simpleAnswer = "A dead star collapses into a super dense point. Its gravity is so strong that nothing, not even light, can escape.",
            simpleExplanation = "When a massive star runs out of fuel at the end of its life, it collapses under its own weight. All that mass packs into an unimaginably tiny point. Because it is so concentrated, its gravitational pull is irresistible.",
            detailedExplanation = "According to Einstein's General Theory of Relativity, immense localized mass infinitely warps spacetime geometry, creating a gravitational singularity. Surrounding it is the Event Horizon, the boundary of no return where escape velocity equals and exceeds the speed of light (c). Time dilation approaches infinity at this threshold.",
            kidExample = "Imagine a water slide with a waterfall at the bottom where water rushes faster than you could ever swim back up. Once you cross the edge, you just slide in!",
            studentExample = "Think of rolling a heavy bowling ball onto a soft rubber trampoline. If you make the ball infinitely dense, it creates a bottomless funnel where marbles roll in and can never climb back out.",
            standardExample = "A whirlpool in the ocean pulling spinning water down: if a swimmer gets too close to the central drain, no amount of swimming power can overcome the inward current.",
            points = listOf(
                "Formed typically from the gravitational collapse of massive dying stars.",
                "The point of infinite density at the center is called the singularity.",
                "The outer boundary of no escape is known as the Event Horizon.",
                "First direct radio shadow image captured by the Event Horizon Telescope in 2019."
            ),
            quizQ = "What is the boundary around a black hole beyond which nothing can escape?",
            quizOpts = listOf("Event Horizon", "Photon Sphere", "Ergosphere", "Accretion Disk"),
            quizAns = 0,
            quizExpl = "The Event Horizon is the point of no return where the escape velocity surpasses the speed of light."
        ),
        TopicData(
            keywords = listOf("wifi", "wi-fi", "wireless internet"),
            title = "How Wi-Fi Works",
            kidAnswer = "Wi-Fi sends invisible radio messages between your phone and your router, like secret walkie-talkies talking in super-fast Morse code!",
            studentAnswer = "Wi-Fi utilizes IEEE 802.11 radio frequency standards (commonly 2.4 GHz, 5 GHz, and 6 GHz) to transmit binary data packets via high-frequency electromagnetic modulation.",
            standardAnswer = "Wi-Fi uses radio waves to transmit data between your device and a router, which translates the signals into internet traffic.",
            simpleAnswer = "Wi-Fi uses radio waves to send data through the air between your phone and your home internet router without wires.",
            simpleExplanation = "Your computer translates photos, videos, and texts into computer code (1s and 0s). The Wi-Fi chip turns that code into radio waves. Your home router picks up the wave, translates it back into digital signals, and sends it to the internet.",
            detailedExplanation = "Wi-Fi translates binary packets into radio wave variations using techniques like Orthogonal Frequency-Division Multiplexing (OFDM) and Quadrature Amplitude Modulation (QAM). Antennas oscillate voltages to broadcast these frequencies, which are demodulated and decoded by receiver transceivers within milliseconds.",
            kidExample = "Like using a flashlight to blink secret SOS code across the bedroom in the dark, but doing it billions of times every single second!",
            studentExample = "Similar to tuning your car radio to FM 101.5 MHz to hear music, your tablet antenna tunes to 5.2 GHz to catch encoded YouTube data streams.",
            standardExample = "Just like Bluetooth pairs headphones to a phone via wireless waves, Wi-Fi pairs dozens of home devices to a central network hub simultaneously.",
            points = listOf(
                "Transmits information wirelessly using electromagnetic radio waves.",
                "Commonly operates on 2.4 GHz (longer range) and 5 GHz / 6 GHz (faster speed) bands.",
                "Converts digital binary bits (0s and 1s) into radio waves and back again.",
                "Governed by global IEEE 802.11 wireless networking protocols."
            ),
            quizQ = "Which electromagnetic band frequencies does standard modern Wi-Fi use?",
            quizOpts = listOf("2.4 GHz and 5 GHz radio bands", "Gamma ray pulses", "Visible violet laser beams", "Sub-audible sound waves"),
            quizAns = 0,
            quizExpl = "Wi-Fi networks operate primarily across 2.4 GHz, 5 GHz, and newer 6 GHz radio spectrum bands."
        ),
        TopicData(
            keywords = listOf("gravity", "what is gravity", "how does gravity work"),
            title = "How Gravity Works",
            kidAnswer = "Gravity is Earth's friendly invisible hug that keeps your feet on the ground and stops balls from floating away into outer space!",
            studentAnswer = "In Newtonian mechanics, gravity is an attractive force between two masses: F = G(m₁m₂)/r². In General Relativity, gravity is the curvature of four-dimensional spacetime caused by mass and energy.",
            standardAnswer = "Gravity is an invisible force that pulls objects toward each other. The more mass an object has, the stronger its gravitational pull.",
            simpleAnswer = "Gravity is the pull that keeps us on the ground and makes apples fall from trees. Big things have more pull than small things.",
            simpleExplanation = "Everything in the universe that has mass exerts a gravitational pull. Because Earth is huge and close to us, its pull holds our atmosphere, oceans, buildings, and bodies firmly onto its surface.",
            detailedExplanation = "Albert Einstein demonstrated that mass-energy curves spacetime. Planets orbit the Sun not because of a mechanical tether, but because they travel along geodesics (straightest possible paths) in the curved spacetime fabric created by the Sun's immense mass.",
            kidExample = "Drop an apple from your hand. Instead of flying up to the ceiling, Earth's giant hug pulls it straight down to the carpet!",
            studentExample = "Place a heavy metal sphere on a stretched sheet: it creates a bowl-like dip. Smaller marbles rolled across the sheet naturally curve toward the sphere.",
            standardExample = "The Moon's gravitational pull tugs on Earth's oceans as it orbits, creating predictable high and low ocean tides twice a day.",
            points = listOf(
                "All objects with mass exert a gravitational attraction.",
                "Governs planetary orbits, tides, and the structural formation of galaxies.",
                "Described classically by Isaac Newton and geometrically by Albert Einstein.",
                "One of the four fundamental forces of nature."
            ),
            quizQ = "According to Einstein, what actually is gravity?",
            quizOpts = listOf("The curvature of spacetime caused by mass", "Magnetic friction between atoms", "Invisible air pressure pushing down", "Static electricity in the atmosphere"),
            quizAns = 0,
            quizExpl = "Einstein's General Relativity proved that mass curves spacetime, causing objects to follow curved paths."
        ),
        TopicData(
            keywords = listOf("inflation", "economic inflation"),
            title = "Economic Inflation",
            kidAnswer = "Imagine if toy stores printed so many play coins that everyone had buckets of them. The shopkeeper would charge 10 coins instead of 1 coin for the same candy bar!",
            studentAnswer = "Inflation is the quantitative measure of the rate at which the average price level of a basket of selected goods and services in an economy increases over time, eroding currency purchasing power.",
            standardAnswer = "Inflation is the gradual increase in prices over time, meaning a single dollar buys less today than it did in the past.",
            simpleAnswer = "Prices go up over time. When inflation happens, your money buys fewer groceries or toys than before.",
            simpleExplanation = "When the cost to make things rises or when people have a lot of money competing for limited items, prices go up. Over months and years, each dollar buys a little bit less.",
            detailedExplanation = "Inflation is driven by demand-pull (aggregate demand outpacing aggregate supply), cost-push (rising wages or raw material costs), and built-in inflation (adaptive wage-price spirals). Central banks manage it using monetary policy interest rates and reserve requirements.",
            kidExample = "If a scoop of ice cream cost $1 last year and costs $1.50 this year for the exact same scoop, that extra 50 cents is inflation!",
            studentExample = "Compare the Consumer Price Index (CPI) over decades: a $100 basket of goods in 1990 costs over $240 today due to cumulative 2-3% annual compounding inflation.",
            standardExample = "Notice how movie tickets or restaurant menus gradually edge up in price every few years while portion sizes stay the same.",
            points = listOf(
                "Represents the general rise in prices and decline in purchasing power.",
                "Commonly tracked using indices like the Consumer Price Index (CPI).",
                "Caused by higher demand, rising production costs, or expanding money supplies.",
                "Central banks typically aim for a modest, predictable ~2% annual rate."
            ),
            quizQ = "What happens to the purchasing power of money during periods of inflation?",
            quizOpts = listOf("It decreases", "It increases", "It doubles instantly", "It remains completely frozen"),
            quizAns = 0,
            quizExpl = "As prices rise across an economy, each unit of currency buys fewer goods and services."
        ),
        TopicData(
            keywords = listOf("divide by zero", "division by zero"),
            title = "Why You Can't Divide by Zero",
            kidAnswer = "Imagine trying to share 10 cookies equally among 0 friends. Who gets the cookies? Nobody is there, so the sharing puzzle breaks!",
            studentAnswer = "Division is defined as the inverse of multiplication: a / b = c means b × c = a. If b = 0 and a ≠ 0, then 0 × c = a has no solution; if a = 0, 0 × c = 0 holds for every c, making 0/0 indeterminate.",
            standardAnswer = "Dividing by zero is mathematically undefined because no number multiplied by zero can produce a non-zero number, and allowing it breaks core rules of arithmetic.",
            simpleAnswer = "You cannot split a number into zero equal groups. Also, multiplying anything by zero gives zero, never the original number.",
            simpleExplanation = "If 12 ÷ 3 = 4, that's because 3 × 4 = 12. Now try 12 ÷ 0 = ?. You would need a number that gives 12 when multiplied by 0. Since anything times 0 is always 0, no such number exists!",
            detailedExplanation = "In real and complex analysis, as x approaches 0 from the positive side, 1/x diverges to +∞, whereas from the negative side it diverges to -∞. Because the left-hand and right-hand limits disagree, 1/0 cannot be assigned a consistent finite or infinite value in standard number fields without creating contradictions like 1 = 2.",
            kidExample = "Put 6 apples on a table and ask 'How many groups of 0 apples can I hand out?' You can hand out 0 apples forever and the 6 apples will never disappear!",
            studentExample = "Consider f(x) = 1/x: at x = 0.01 it is 100; at x = 0.0001 it is 10,000; at x = -0.0001 it is -10,000. At x = 0 there is a vertical asymptote discontinuity.",
            standardExample = "Try typing 5 ÷ 0 on any calculator: instead of giving a number, it displays 'Error' or 'Undefined' because no valid numerical answer exists.",
            points = listOf(
                "Multiplication inverse rule fails: 0 × ? = 5 has zero solutions.",
                "0 ÷ 0 is indeterminate because 0 × anything = 0.",
                "Allowing division by zero would break algebra and let you falsely 'prove' 1 = 2.",
                "In calculus, approaching division by zero is studied using limits."
            ),
            quizQ = "Why is 10 ÷ 0 undefined in arithmetic?",
            quizOpts = listOf("No number multiplied by 0 can equal 10", "Because 10 is an even number", "Because zero is a negative number", "Because calculators lack memory"),
            quizAns = 0,
            quizExpl = "Division checks what number times the divisor equals the dividend, and any number × 0 is always 0."
        ),
        TopicData(
            keywords = listOf("pythagorean", "pythagoras"),
            title = "The Pythagorean Theorem",
            kidAnswer = "In a triangle with a square L-shaped corner, if you build squares on the two short sides, their combined area equals the square on the longest slant side!",
            studentAnswer = "In any Euclidean right triangle, the square of the hypotenuse c equals the sum of the squares of the two legs a and b: a² + b² = c².",
            standardAnswer = "The Pythagorean theorem (a² + b² = c²) lets you find the missing side length of any right-angled triangle if you know the other two sides.",
            simpleAnswer = "For a right triangle, side a squared plus side b squared equals the longest side c squared: a² + b² = c².",
            simpleExplanation = "Every right-angled triangle has two shorter sides meeting at a 90° corner (a and b) and one long diagonal side opposite the right angle called the hypotenuse (c). Knowing any two sides lets you compute the third!",
            detailedExplanation = "Named after ancient Greek mathematician Pythagoras (though known earlier in Babylonian and Indian mathematics), a² + b² = c² underpins Euclidean distance metrics d = √((x₂-x₁)² + (y₂-y₁)²), trigonometry (sin²θ + cos²θ = 1), and 3D vector norms.",
            kidExample = "Think of a 3-foot wall and a 4-foot floor meeting at a corner. A ladder leaning from one to the other will be exactly 5 feet long because 3×3 (9) + 4×4 (16) = 25 (5×5)!",
            studentExample = "The classic 3-4-5 right triangle: 3² + 4² = 9 + 16 = 25 = 5². Similarly, a 5-12-13 triangle satisfies 25 + 144 = 169 = 13².",
            standardExample = "TV sizes are measured diagonally: a screen 40 inches wide and 30 inches tall has a diagonal of √(40² + 30²) = 50 inches!",
            points = listOf(
                "Formula: a² + b² = c², where c is the hypotenuse.",
                "Applies strictly to right-angled triangles (one 90° angle).",
                "Forms the foundation of distance calculation in GPS, graphics, and architecture.",
                "Famous integer triples include (3, 4, 5) and (5, 12, 13)."
            ),
            quizQ = "In the Pythagorean theorem (a² + b² = c²), what does 'c' represent?",
            quizOpts = listOf("The hypotenuse (longest side opposite the 90° angle)", "The perimeter of the triangle", "The smallest angle", "The area inside the triangle"),
            quizAns = 0,
            quizExpl = "In a right triangle, 'c' always stands for the hypotenuse, the longest side opposite the right angle."
        ),
        TopicData(
            keywords = listOf("golden ratio", "fibonacci", "1.618"),
            title = "The Golden Ratio (φ ≈ 1.618)",
            kidAnswer = "The Golden Ratio (about 1.618) is nature's favorite recipe for spirals! You can spot it in sunflower seeds, pinecones, and spiral seashells.",
            studentAnswer = "Two quantities are in the Golden Ratio φ = (1 + √5) / 2 ≈ 1.6180339... when the ratio of their sum to the larger quantity equals the ratio of the larger to the smaller: (a + b) / a = a / b = φ.",
            standardAnswer = "The Golden Ratio (φ ≈ 1.618) is a special mathematical proportion found in geometry, art, architecture, and spiral growth patterns in nature.",
            simpleAnswer = "The Golden Ratio is the number 1.618. It describes balanced shapes and spirals seen in sunflowers, shells, and art.",
            simpleExplanation = "Take the Fibonacci sequence (1, 1, 2, 3, 5, 8, 13, 21...), where each number is the sum of the two before it. When you divide any number in the list by the one before it, the answer gets closer and closer to 1.618!",
            detailedExplanation = "Mathematically, φ satisfies the quadratic equation φ² - φ - 1 = 0, yielding (1 + √5)/2 ≈ 1.6180339887. Its continued fraction is [1; 1, 1, 1, ...], making it the 'most irrational' number, which optimizes phyllotaxis (leaf and seed packing) in plants so seeds don't overlap.",
            kidExample = "Count the spirals on a sunflower head or a pinecone—they almost always match Fibonacci numbers that follow the Golden Ratio!",
            studentExample = "In a Golden Rectangle of width 1 and length 1.618, cutting off a 1×1 square leaves behind a smaller rectangle with the exact same 1 : 1.618 proportions.",
            standardExample = "Many photographers and designers place key subjects along ~62% / 38% divisions because Golden Ratio proportions feel naturally harmonious to the human eye.",
            points = listOf(
                "Symbol: Greek letter Phi (φ) ≈ 1.61803.",
                "Closely linked to the Fibonacci sequence (1, 1, 2, 3, 5, 8, 13...).",
                "Appears in plant seed spirals because it maximizes sunlight and packing efficiency.",
                "Satisfies the unique property φ² = φ + 1 and 1/φ = φ - 1."
            ),
            quizQ = "What is the approximate value of the Golden Ratio (φ)?",
            quizOpts = listOf("1.618", "3.142", "2.718", "9.81"),
            quizAns = 0,
            quizExpl = "Phi (φ) = (1 + √5)/2 ≈ 1.6180339..."
        ),
        TopicData(
            keywords = listOf("quantum computing", "qubit", "quantum computer"),
            title = "Quantum Computing",
            kidAnswer = "Regular computers flip tiny switches one by one like reading a book page by page. Quantum computers use magic spinning coins that check millions of pages all at once!",
            studentAnswer = "Quantum computing harnesses quantum mechanical phenomena—superposition, entanglement, and interference—using qubits that represent linear combinations α|0⟩ + β|1⟩ to solve certain problems exponentially faster than classical computers.",
            standardAnswer = "Quantum computing is a new type of computing that uses quantum physics (qubits) instead of standard binary bits (0 or 1), allowing them to tackle massive problems like molecular simulation and cryptography.",
            simpleAnswer = "Normal computers use bits that are either 0 or 1. Quantum computers use qubits that can be a mix of 0 and 1 at the same time to solve huge puzzles fast.",
            simpleExplanation = "Classical computers store data in bits (either 0 or 1). Quantum computers use qubits, which through superposition can exist in a blend of 0 and 1 simultaneously, and through entanglement can link with other qubits to explore huge solution spaces in parallel.",
            detailedExplanation = "Quantum gates apply unitary matrix transformations to multi-qubit state vectors in Hilbert space. Through constructive and destructive quantum interference (as in Shor's factoring algorithm or Grover's search), correct answers are amplified upon measurement while incorrect paths cancel out.",
            kidExample = "If you are lost in a giant maze, a normal mouse tries one path, hits a dead end, and turns back. A quantum mouse splits into copies and tests every path simultaneously!",
            studentExample = "With N qubits, a quantum register represents 2^N amplitudes simultaneously—50 qubits encode over a quadrillion states—making it ideal for simulating quantum chemistry and drug molecules.",
            standardExample = "Instead of testing one lock combination at a time, a quantum computer evaluates waves of possibilities together to rapidly narrow down the right solution for complex logistics or materials discovery.",
            points = listOf(
                "Uses quantum bits (qubits) rather than classical binary bits.",
                "Relies on superposition, entanglement, and quantum interference.",
                "Excels at drug discovery, materials science, optimization, and cryptography.",
                "Requires extreme cooling (near absolute zero) to prevent decoherence."
            ),
            quizQ = "What is the fundamental unit of information in a quantum computer?",
            quizOpts = listOf("Qubit", "Kilobyte", "Pixel", "Vacuum tube"),
            quizAns = 0,
            quizExpl = "Quantum computers process information using quantum bits, or qubits."
        ),
        TopicData(
            keywords = listOf("artificial intelligence", "how does ai", "machine learning", "what is ai"),
            title = "How Artificial Intelligence Learns",
            kidAnswer = "AI learns just like a puppy or a student! You show it thousands of pictures of cats and dogs, and every time it guesses right or wrong, it adjusts its brain until it becomes an expert!",
            studentAnswer = "Modern AI (machine learning and deep neural networks) learns by optimizing weighted parameters across training datasets via loss functions and backpropagation (gradient descent) to minimize prediction error.",
            standardAnswer = "Artificial Intelligence learns by analyzing massive amounts of examples, spotting patterns, testing predictions, and adjusting its internal mathematical connections when it makes mistakes.",
            simpleAnswer = "AI studies lots of examples, looks for patterns, and improves every time it checks its own mistakes.",
            simpleExplanation = "Instead of a programmer writing rigid 'if-then' rules for everything, machine learning feeds data into a neural network. The AI makes guesses, measures how far off it was, and tweaks millions of tiny numbers (weights) until its answers become remarkably accurate.",
            detailedExplanation = "Deep learning architectures (such as Transformers and Convolutional Neural Networks) transform inputs through layers of linear weights and non-linear activation functions. During training, stochastic gradient descent updates weights opposite to the gradient of the loss function computed via backpropagation.",
            kidExample = "Learning to shoot basketball hoops: your first shots miss, so your brain adjusts your angle and power until you start swishing every shot!",
            studentExample = "An image classifier scans millions of labeled pixels, learning low-level edges in early layers and high-level shapes like ears or wheels in deeper layers.",
            standardExample = "Your email spam filter learns over time which words and sender patterns look suspicious versus which messages belong in your primary inbox.",
            points = listOf(
                "Learns patterns from data rather than following hardcoded rules.",
                "Improves through repeated trial, error measurement, and weight adjustment.",
                "Powers speech recognition, translation, medical imaging, and generative AI.",
                "Large Language Models (LLMs) like Gemini use Transformer neural architectures."
            ),
            quizQ = "How do modern machine learning AI models primarily improve their accuracy?",
            quizOpts = listOf("By adjusting internal parameters on examples to reduce prediction errors", "By memorizing one single hardcoded rule", "By running faster cooling fans", "By deleting their training data"),
            quizAns = 0,
            quizExpl = "Machine learning adjusts millions of weights during training to minimize prediction error."
        ),
        TopicData(
            keywords = listOf("why do we dream", "dreaming", "dreams"),
            title = "Why Do We Dream?",
            kidAnswer = "While you sleep, your brain acts like a busy movie studio sorting out today's memories, practicing new skills, and cleaning up clutter so you wake up fresh!",
            studentAnswer = "Dreams occur predominantly during REM (Rapid Eye Movement) sleep and are linked to memory consolidation, emotional regulation, threat simulation, and neural activation-synthesis across the hippocampus and neocortex.",
            standardAnswer = "Scientists believe dreaming helps our brains process emotions, organize and store important memories from the day, and rehearse creative problem-solving.",
            simpleAnswer = "Dreams happen mostly during deep REM sleep while your brain sorts memories, processes feelings, and recharges.",
            simpleExplanation = "Even though your body rests at night, your brain stays active. During REM sleep, the brain replays fragments of recent experiences, connects them with older memories, processes stress, and strengthens neural pathways.",
            detailedExplanation = "During REM sleep, the brainstem sends signals to the cortex while the prefrontal logic centers are partially offline and the amygdala (emotion center) is highly active. This explains why dreams feel vividly emotional yet logically surreal while assisting hippocampal-to-neocortical memory transfer.",
            kidExample = "Like tidying up a messy toy room at night—putting favorite toys neatly on the shelf and tossing out things you don't need!",
            studentExample = "Students who get full REM sleep after studying perform noticeably better on tests because dreaming helps consolidate newly learned patterns.",
            standardExample = "When you wake up with a fresh idea or calmer mood after a stressful day, your sleeping brain was working overnight to process those feelings.",
            points = listOf(
                "Most vivid dreams occur during REM (Rapid Eye Movement) sleep.",
                "Helps consolidate daily experiences into long-term memory.",
                "Supports emotional processing and stress recovery.",
                "Everyone dreams multiple times a night, even if we forget most upon waking."
            ),
            quizQ = "During which stage of sleep do the most vivid dreams usually occur?",
            quizOpts = listOf("REM (Rapid Eye Movement) sleep", "Stage 1 drowsiness", "Muscle waking phase", "Circadian noon dip"),
            quizAns = 0,
            quizExpl = "REM sleep exhibits high brain activity and rapid eye movement, producing vivid dreams."
        ),
        TopicData(
            keywords = listOf("feynman technique", "feynman"),
            title = "The Feynman Technique",
            kidAnswer = "If you really want to know if you understand something, try teaching it to a little kid using super easy words—wherever you get stuck shows what you need to learn next!",
            studentAnswer = "The Feynman Technique is a 4-step active learning method: (1) choose a concept, (2) explain it in plain language as if teaching a beginner, (3) identify gaps in understanding, and (4) review and simplify using analogies.",
            standardAnswer = "Named after Nobel physicist Richard Feynman, this learning method tests your true understanding by forcing you to explain a complex topic in plain, jargon-free language.",
            simpleAnswer = "Learn any topic deeply by explaining it out loud in simple words, spotting where you get stuck, and reviewing those gaps.",
            simpleExplanation = "Often we fool ourselves into thinking we understand a subject just because we recognize fancy vocabulary. By pretending to teach it to a 10-year-old without jargon, any hidden confusion immediately surfaces so you can fix it.",
            detailedExplanation = "Cognitive science shows that generative teaching activates deep semantic retrieval and exposes illusions of competence. Simplifying without losing accuracy forces structural mastery of cause-and-effect rather than rote memorization.",
            kidExample = "Try explaining how a bicycle works to a 5-year-old without saying 'mechanical torque'—if you can make it fun and clear, you truly get it!",
            studentExample = "Before an exam, take a blank sheet of paper and write down everything you know about cellular respiration in plain English. Check your textbook only for the parts where your explanation became vague.",
            standardExample = "ExplainIt AI itself uses the Feynman philosophy: breaking every topic down into Quick Answer, Easy Explanation, Example, and Key Points!",
            points = listOf(
                "Step 1: Pick a topic and write down what you know.",
                "Step 2: Teach it simply without hiding behind technical jargon.",
                "Step 3: Spot the gaps where your explanation stumbles.",
                "Step 4: Refine, simplify, and add a vivid analogy."
            ),
            quizQ = "What is the core principle of the Feynman Technique?",
            quizOpts = listOf("Exposing knowledge gaps by explaining a topic in simple, jargon-free language", "Re-reading the textbook ten times silently", "Memorizing complex definitions word-for-word", "Avoiding examples and analogies"),
            quizAns = 0,
            quizExpl = "Teaching in plain language immediately highlights what you truly understand versus what you only memorized."
        ),
        TopicData(
            keywords = listOf("active recall", "spaced repetition"),
            title = "Active Recall & Spaced Repetition",
            kidAnswer = "Instead of reading your notes over and over, quiz yourself! And review things right before you're about to forget them—like watering a plant every few days instead of flooding it once!",
            studentAnswer = "Active recall strengthens memory retrieval pathways by testing yourself from memory (testing effect), while spaced repetition schedules reviews at expanding intervals (e.g., Day 1, 3, 7, 21) to defeat the Ebbinghaus forgetting curve.",
            standardAnswer = "Active recall means testing yourself rather than passively re-reading, and spaced repetition means spreading study sessions out over days and weeks so memories stick long-term.",
            simpleAnswer = "Test yourself instead of just reading, and review at spaced intervals (1 day, 3 days, 1 week) so you remember forever.",
            simpleExplanation = "Your brain treats memories like muscles: pulling an answer out from memory (active recall) builds strength much faster than passively staring at a page. Spacing those workouts across days signals to your brain that the knowledge is worth keeping permanently.",
            detailedExplanation = "Hermann Ebbinghaus demonstrated that memory decays exponentially after initial learning. Retrieving information right as its trace begins to decay maximizes synaptic consolidation and shifts information from short-term hippocampal buffers to durable neocortical storage.",
            kidExample = "Using flashcards to guess the answer before flipping the card over, then practicing tricky cards tomorrow and next week!",
            studentExample = "Cramming 5 hours the night before a test leads to fast forgetting, while studying 30 minutes across 5 spaced days yields far higher retention.",
            standardExample = "Quiz apps and flashcards work so well because each time your brain struggles slightly to retrieve an answer, that memory grows significantly stronger.",
            points = listOf(
                "Active Recall = pulling answers out of your brain (quizzes, flashcards, blank-page summaries).",
                "Spaced Repetition = reviewing at increasing intervals (1d → 3d → 7d → 30d).",
                "Far more effective than passive highlighting or re-reading.",
                "Directly counters the Ebbinghaus forgetting curve."
            ),
            quizQ = "Why is Active Recall more effective than passively re-reading notes?",
            quizOpts = listOf("Retrieving information from memory strengthens neural pathways", "Re-reading uses too much ink", "Active recall requires zero effort", "Passive reading erases memory"),
            quizAns = 0,
            quizExpl = "The effort of retrieving an answer from memory signals to your brain to reinforce that pathway."
        ),
        TopicData(
            keywords = listOf("oceans salty", "ocean salty", "sea salty", "salt water"),
            title = "Why Oceans Are Salty",
            kidAnswer = "Rain washes tiny bits of salt out of rocks on land and carries them down rivers into the ocean. The sun lifts pure water back up into clouds, leaving all the salt behind!",
            studentAnswer = "Slightly acidic rainwater erodes continental rocks, leaching mineral ions (primarily Na⁺ and Cl⁻) into rivers that flow into oceans; solar evaporation removes pure H₂O while dissolved salts accumulate over billions of years.",
            standardAnswer = "Rain slowly dissolves minerals and salts from rocks on land and carries them into the sea through rivers. When ocean water evaporates into clouds, the salt stays behind and builds up over time.",
            simpleAnswer = "Rivers wash salt from rocks into the ocean. Sunlight evaporates pure water, leaving the salt behind.",
            simpleExplanation = "Even fresh river water contains tiny traces of dissolved mineral salts from rocks and soil. Over millions of years, rivers continuously delivered those salts to the oceans. Because evaporation only lifts pure water vapor, the salt remained trapped in the sea.",
            detailedExplanation = "Earth's oceans average ~3.5% salinity (35 grams of dissolved salts per liter), roughly 85% of which is sodium (Na⁺) and chloride (Cl⁻) ions. Underwater hydrothermal vents and volcanic eruptions also contribute dissolved minerals, balanced over geological time by mineral deposition on the seafloor.",
            kidExample = "Stir a pinch of salt into a bowl of water and leave it in the warm sun. As the water dries up into the air, you'll see white salt crystals left behind at the bottom!",
            studentExample = "Rainwater absorbs atmospheric CO₂ to form weak carbonic acid (H₂CO₃), which chemically weathers silicate and halide rocks into soluble ions.",
            standardExample = "Every river tastes fresh because salt concentrations are tiny—just a few parts per million—yet over billions of years in a closed basin, those drops added up to salty seas.",
            points = listOf(
                "Rainwater dissolves mineral ions from rocks on land.",
                "Rivers transport those dissolved salts into the oceans.",
                "Evaporation removes pure water vapor, leaving salt behind.",
                "Average ocean salinity is about 3.5%."
            ),
            quizQ = "Why don't rivers taste salty even though they carry salt to the ocean?",
            quizOpts = listOf("The salt concentration in rivers is tiny, and it accumulates in the ocean over millions of years", "Rivers have filters at the bottom", "Salt only dissolves in deep water", "Fish eat all the river salt"),
            quizAns = 0,
            quizExpl = "Rivers carry very diluted salt that concentrates in the oceans because evaporation leaves the salt behind."
        ),
        TopicData(
            keywords = listOf("airplanes", "airplane", "planes fly", "how do planes fly"),
            title = "How Airplanes Stay in the Air",
            kidAnswer = "Airplane wings are shaped to push air downward as the plane zooms forward. Pushing all that air down pushes the plane right up into the sky!",
            studentAnswer = "Airplanes fly via four balanced aerodynamic forces: Lift, Weight, Thrust, and Drag. Curved airfoils and angle of attack deflect airflow downward (Newton's 3rd Law) and create lower pressure above the wing (Bernoulli's principle).",
            standardAnswer = "Airplane wings are specially shaped and tilted so that as engines push the plane forward, air flows faster over the top and gets deflected downward, generating upward lift that beats gravity.",
            simpleAnswer = "Engines push the plane forward, and the curved wings push air downward to lift the plane up into the sky.",
            simpleExplanation = "Stick your flat hand out a moving car window and tilt it slightly upward: you'll feel the rushing air push your hand up! Airplane wings work the same way—speed (thrust) forces air over and under the wings, creating upward lift.",
            detailedExplanation = "Lift results from the combined action of Newton's Third Law (wings deflecting mass of air downward produce an equal upward reaction) and Bernoulli's theorem (accelerated airflow over the upper cambered surface lowers static pressure relative to the underside). When Lift > Weight and Thrust > Drag, the aircraft climbs.",
            kidExample = "Just like holding your hand out a car window tilted slightly up—the fast wind pushes your hand right up toward the sky!",
            studentExample = "A Boeing 747 wing must move fast enough on the runway (~180 mph) so airflow generates enough upward pressure to lift ~400 tons of aircraft.",
            standardExample = "Birds and paper airplanes use the exact same physics: forward speed plus angled wings pushes air down to keep them gliding effortlessly.",
            points = listOf(
                "Four forces of flight: Lift (up), Weight (down), Thrust (forward), Drag (backward).",
                "Engines create Thrust; wings create Lift.",
                "Both Bernoulli's pressure difference and Newton's 3rd law explain Lift.",
                "Flaps and ailerons adjust wing shape for takeoff, turning, and landing."
            ),
            quizQ = "Which four forces act on an airplane during flight?",
            quizOpts = listOf("Lift, Weight, Thrust, and Drag", "Magnetism, Friction, Heat, and Light", "Static, Voltage, Mass, and Echo", "Buoyancy, Torque, Tide, and Spin"),
            quizAns = 0,
            quizExpl = "Flight depends on balancing Lift vs. Weight and Thrust vs. Drag."
        ),
        TopicData(
            keywords = listOf("dna", "what is dna"),
            title = "DNA — The Blueprint of Life",
            kidAnswer = "DNA is like a tiny spiral instruction book inside every cell of your body! It tells your body how to build your eyes, hair, and everything that makes you unique!",
            studentAnswer = "Deoxyribonucleic acid (DNA) is a double-helix polymer made of nucleotides (phosphate, deoxyribose sugar, and bases A, T, C, G) that stores genetic instructions for protein synthesis and heredity.",
            standardAnswer = "DNA is the microscopic double-helix molecule inside living cells that carries the genetic instructions for how an organism grows, functions, and looks.",
            simpleAnswer = "DNA is the spiral-shaped instruction code inside your cells that makes you who you are.",
            simpleExplanation = "Imagine an alphabet with only four letters: A, T, C, and G. DNA arranges billions of these letters in a twisted ladder shape inside nearly every cell. Cells read sections called genes as recipes to build proteins.",
            detailedExplanation = "Watson, Crick, and Rosalind Franklin revealed DNA's antiparallel double-helix structure where Adenine pairs with Thymine (A-T) and Cytosine pairs with Guanine (C-G) via hydrogen bonds. During transcription and translation, DNA encodes mRNA which ribosomes decode into amino acid sequences.",
            kidExample = "Think of DNA like a giant LEGO instruction manual—every single cell in your body carries a copy so it knows exactly what to build!",
            studentExample = "Human DNA contains ~3 billion base pairs; over 99.9% is identical across all humans, while the tiny 0.1% variation creates all our unique traits.",
            standardExample = "Just as software code tells a smartphone app how to run, DNA is biological code instructing cells how to build skin, eyes, muscles, and organs.",
            points = listOf(
                "Shaped like a twisted ladder called a double helix.",
                "Uses four chemical bases: Adenine (A), Thymine (T), Cytosine (C), and Guanine (G).",
                "A always pairs with T; C always pairs with G.",
                "Genes are segments of DNA that serve as recipes for proteins."
            ),
            quizQ = "In DNA base pairing, which letter always pairs with Adenine (A)?",
            quizOpts = listOf("Thymine (T)", "Cytosine (C)", "Guanine (G)", "Uracil (U)"),
            quizAns = 0,
            quizExpl = "In DNA, Adenine (A) always pairs with Thymine (T), and Cytosine (C) pairs with Guanine (G)."
        ),
        TopicData(
            keywords = listOf("cpu", "processor", "computer process"),
            title = "How a CPU Works",
            kidAnswer = "The CPU is the tiny super-fast brain of a computer! It follows a simple checklist—Grab a step, Understand it, Do the math—billions of times every single second!",
            studentAnswer = "A Central Processing Unit (CPU) executes programs via the Fetch-Decode-Execute instruction cycle using billions of nanoscale CMOS transistors arranged into logic gates, an ALU, registers, and control units.",
            standardAnswer = "A CPU is the brain of a computer that performs billions of tiny calculations every second using microscopic electronic switches (transistors) to run apps, games, and videos.",
            simpleAnswer = "The CPU is the computer's brain. It uses billions of tiny on/off switches to fetch instructions and solve math problems super fast.",
            simpleExplanation = "Inside a silicon chip smaller than a coin live billions of microscopic switches called transistors that turn electricity on (1) or off (0). By combining them into logic gates, the CPU repeats Fetch → Decode → Execute billions of times per second.",
            detailedExplanation = "Modern CPUs operate at gigahertz clock speeds (billions of cycles/sec) with pipelining, branch prediction, out-of-order execution, and multi-level L1/L2/L3 SRAM caches to minimize memory latency while executing machine instructions across multiple cores.",
            kidExample = "Like a super-fast chef reading a recipe one line at a time, chopping ingredients in a blink, and cooking millions of dishes before you can even sneeze!",
            studentExample = "A 4 GHz CPU completes 4 billion clock ticks per second—enough time for light to travel only about 7.5 centimeters per tick!",
            standardExample = "Every tap on your phone triggers CPU cycles that calculate touch coordinates, update pixels on the screen, and run your app smoothly.",
            points = listOf(
                "Stands for Central Processing Unit—the core brain of computing devices.",
                "Follows the Fetch-Decode-Execute cycle continuously.",
                "Built from billions of microscopic transistors switching between 1 and 0.",
                "Clock speed (GHz) measures how many cycles occur per second."
            ),
            quizQ = "What are the three main steps of a CPU's basic instruction cycle?",
            quizOpts = listOf("Fetch, Decode, Execute", "Save, Print, Delete", "Scroll, Click, Close", "Charge, Boot, Sleep"),
            quizAns = 0,
            quizExpl = "CPUs continuously Fetch an instruction from memory, Decode what it means, and Execute it."
        ),
        TopicData(
            keywords = listOf("microwave", "microwave oven"),
            title = "How a Microwave Oven Heats Food",
            kidAnswer = "Microwaves shoot invisible energy waves that make water molecules inside your food wiggle and dance super fast! All that wiggling creates heat from the inside!",
            studentAnswer = "A microwave oven uses a magnetron to emit 2.45 GHz electromagnetic waves that cause polar water molecules in food to rapidly oscillate (dielectric heating), converting rotational kinetic energy into thermal energy via molecular friction.",
            standardAnswer = "A microwave oven sends invisible radio-like waves into food, causing water, sugar, and fat molecules to vibrate millions of times per second and generate heat.",
            simpleAnswer = "Microwaves make the tiny water drops inside your food vibrate super fast, which warms the food up quickly.",
            simpleExplanation = "Water molecules are tiny magnets with a positive end and a negative end. The microwave's electromagnetic field flips direction 2.45 billion times a second, forcing the water molecules to twist back and forth furiously—creating friction heat!",
            detailedExplanation = "Operating at 2.45 GHz (wavelength ~12.2 cm), microwaves penetrate several centimeters into food. Because dry air, glass, and most ceramics lack free polar dipoles, they stay cool while water-rich food absorbs the dielectric energy efficiently.",
            kidExample = "Rub your hands together really fast—feel how warm they get? Water molecules inside food rub against each other billions of times a second the same way!",
            studentExample = "This explains why a ceramic mug often feels cooler than the hot soup inside it: liquid water absorbs 2.45 GHz radiation much more strongly than dry ceramic.",
            standardExample = "Because waves bounce inside the metal cavity creating hot and cold spots, microwaves use a spinning turntable so food heats evenly.",
            points = listOf(
                "Uses a component called a magnetron to create 2.45 GHz waves.",
                "Heats primarily polar molecules like water through rapid vibration.",
                "Glass and microwave-safe plates stay cooler because they lack free water.",
                "Spinning turntables prevent uneven hot/cold standing-wave spots."
            ),
            quizQ = "What do microwave ovens primarily vibrate inside food to produce heat?",
            quizOpts = listOf("Polar water molecules", "Iron atoms in the plate", "Air bubbles outside the oven", "Light bulbs"),
            quizAns = 0,
            quizExpl = "2.45 GHz microwaves cause polar water molecules to oscillate rapidly, generating heat via friction."
        ),
        TopicData(
            keywords = listOf("compound interest", "interest grow"),
            title = "Compound Interest",
            kidAnswer = "If you plant an apple seed, it grows a tree with apples. Then those apples have seeds that grow MORE trees! Compound interest makes your money earn its own extra money!",
            studentAnswer = "Compound interest calculates interest on both the initial principal and the accumulated interest from previous periods: A = P(1 + r/n)^(nt), producing exponential growth over time.",
            standardAnswer = "Compound interest means earning interest not only on your original money, but also on the interest you already earned—causing savings (or debt) to snowball over time.",
            simpleAnswer = "You earn interest on your savings, and then you earn MORE interest on that interest! Over years, your money snowballs.",
            simpleExplanation = "With simple interest, $100 at 10% earns $10 every year. With compound interest, after Year 1 you have $110; in Year 2 you earn 10% of $110 ($11), making $121! Each year the growth gets larger and faster.",
            detailedExplanation = "Because growth is proportional to the current total, compound interest follows exponential scaling A = P(1 + r/n)^(nt). The 'Rule of 72' estimates doubling time: 72 ÷ annual interest rate (%). Starting early matters dramatically because later compounding cycles multiply a much larger base.",
            kidExample = "Roll a tiny snowball down a snowy hill: as it rolls, it picks up snow, gets wider, and picks up even MORE snow with every turn!",
            studentExample = "$1,000 invested at 8% compounded annually becomes ~$2,159 in 10 years, ~$4,661 in 20 years, and ~$10,063 in 30 years—more than 10x without adding another penny!",
            standardExample = "That's why starting to save even small amounts in your 20s beats saving much bigger amounts in your 40s.",
            points = listOf(
                "Interest earned on both principal AND previously accumulated interest.",
                "Formula: A = P(1 + r/n)^(nt).",
                "Time is the biggest multiplier due to exponential compounding.",
                "Works for you in savings/investments, and against you in credit card debt."
            ),
            quizQ = "What makes compound interest grow faster over time than simple interest?",
            quizOpts = listOf("You earn interest on top of previously earned interest", "The bank gives free bonus lotteries", "Inflation stops completely", "Taxes are always zero"),
            quizAns = 0,
            quizExpl = "Compound interest applies the rate to the growing total (principal + past interest), creating exponential growth."
        )
    )

    private fun findKnownTopic(query: String): TopicData? {
        // 1. Prefer multi-word / specific phrase matches first
        topics.firstOrNull { topic ->
            topic.keywords.any { kw -> kw.contains(" ") && query.contains(kw) }
        }?.let { return it }

        // 2. Fallback to single-word / symbol matches
        return topics.firstOrNull { topic ->
            topic.keywords.any { kw ->
                val isAsciiWord = kw.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }
                if (!isAsciiWord) {
                    query.contains(kw)
                } else {
                    Regex("\\b${Regex.escape(kw)}\\b").containsMatchIn(query)
                }
            }
        }
    }

    private fun buildQuickAnswer(
        topic: TopicData,
        query: String,
        level: ExplanationLevel,
        mode: ExplanationMode,
        modifier: String?
    ): String {
        if (modifier == "summarize") {
            return "In short: ${topic.simpleAnswer}"
        }
        return when (mode) {
            ExplanationMode.KID -> topic.kidAnswer
            ExplanationMode.STUDENT -> topic.studentAnswer
            ExplanationMode.STANDARD -> topic.standardAnswer
            ExplanationMode.SIMPLE -> topic.simpleAnswer
        }
    }

    private fun buildEasyExplanation(
        topic: TopicData,
        query: String,
        level: ExplanationLevel,
        mode: ExplanationMode,
        modifier: String?
    ): String {
        val base = when (level) {
            ExplanationLevel.VERY_SIMPLE, ExplanationLevel.SIMPLE -> topic.simpleExplanation
            ExplanationLevel.NORMAL -> "${topic.simpleExplanation} ${topic.standardAnswer}"
            ExplanationLevel.DETAILED, ExplanationLevel.ADVANCED -> "${topic.detailedExplanation} ${topic.standardAnswer}"
        }
        return when (modifier) {
            "simpler" -> "To put it as simply as possible: ${topic.simpleAnswer} ${topic.kidAnswer}"
            "deeper" -> "Diving deeper into the mechanism: ${topic.detailedExplanation}"
            "example" -> "${topic.simpleExplanation}\n\nEveryday illustration: ${topic.standardExample}"
            else -> base
        }
    }

    private fun buildExample(topic: TopicData, mode: ExplanationMode, modifier: String? = null): String {
        val base = when (mode) {
            ExplanationMode.KID -> topic.kidExample
            ExplanationMode.STUDENT -> topic.studentExample
            ExplanationMode.STANDARD, ExplanationMode.SIMPLE -> topic.standardExample
        }
        return if (modifier == "example") {
            "$base\n\nAnother perspective: ${topic.studentExample}"
        } else {
            base
        }
    }

    private fun buildKeyPoints(topic: TopicData, level: ExplanationLevel): List<String> {
        return if (level == ExplanationLevel.VERY_SIMPLE) {
            topic.points.take(3)
        } else {
            topic.points
        }
    }

    private fun buildQuizQuestions(topic: TopicData): List<QuizQuestion> {
        val q1 = QuizQuestion(
            question = topic.quizQ,
            options = topic.quizOpts,
            correctIndex = topic.quizAns,
            explanation = topic.quizExpl
        )
        val q2 = QuizQuestion(
            question = "In everyday terms, what is a great example of ${topic.title.lowercase()}?",
            options = listOf(
                topic.kidExample.take(100),
                "Boiling water in a microwave oven",
                "A magnet sticking to iron filings",
                "Echoes bouncing off a canyon wall"
            ),
            correctIndex = 0,
            explanation = "Analogies help illustrate: ${topic.kidExample}"
        )
        val q3 = QuizQuestion(
            question = "What is a key takeaway about ${topic.title.lowercase()}?",
            options = listOf(
                topic.points.firstOrNull() ?: "It follows fundamental natural laws",
                "It only exists in laboratory experiments",
                "It has no connection to modern daily life",
                "It occurs completely randomly with no pattern"
            ),
            correctIndex = 0,
            explanation = "Key takeaway: ${topic.points.firstOrNull() ?: "It follows fundamental principles."}"
        )
        return listOf(q1, q2, q3)
    }
}
