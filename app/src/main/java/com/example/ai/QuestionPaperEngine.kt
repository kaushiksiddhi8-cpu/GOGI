package com.example.ai

import com.example.model.GeneratedQuestionPaper
import com.example.model.PaperDifficulty
import com.example.model.PaperQuestion
import com.example.model.QuestionPaperConfig
import com.example.model.QuestionPaperSectionType
import com.example.model.PaperSection
import com.example.model.SectionBlueprint
import java.util.UUID

/**
 * Generates balanced, syllabus-aligned, class-appropriate question papers with exact mark
 * totals and complete marking schemes.
 *
 * Used automatically whenever no Gemini API key is configured, when the offline engine is
 * selected, or as a structured fallback if the Gemini API call fails.
 */
object QuestionPaperEngine {

    val presets: List<QuestionPaperConfig> = listOf(
        QuestionPaperConfig(
            institutionName = "ExplainIt AI Academy",
            examTitle = "Mid-Term Science Assessment",
            subject = "Science",
            className = "Class 10",
            syllabus = "Light: Reflection & Refraction, Electricity & Ohm's Law, Magnetic Effects of Current, Chemical Reactions",
            totalMarks = 50,
            durationMinutes = 90,
            difficulty = PaperDifficulty.BALANCED
        ),
        QuestionPaperConfig(
            institutionName = "ExplainIt AI Academy",
            examTitle = "Unit Mathematics Test",
            subject = "Mathematics",
            className = "Class 8",
            syllabus = "Linear Equations, Algebraic Identities, Mensuration, Exponents & Powers, Pythagorean Theorem",
            totalMarks = 40,
            durationMinutes = 60,
            difficulty = PaperDifficulty.BALANCED
        ),
        QuestionPaperConfig(
            institutionName = "ExplainIt AI Academy",
            examTitle = "Board Preparatory Paper",
            subject = "Physics",
            className = "Class 12",
            syllabus = "Electrostatics, Current Electricity, Electromagnetic Induction, Ray & Wave Optics, Dual Nature of Matter",
            totalMarks = 80,
            durationMinutes = 180,
            difficulty = PaperDifficulty.CHALLENGING
        ),
        QuestionPaperConfig(
            institutionName = "ExplainIt AI Academy",
            examTitle = "Weekly Foundation Quiz",
            subject = "General Science",
            className = "Class 5",
            syllabus = "Photosynthesis in Plants, Human Digestive System, States of Matter, Solar System",
            totalMarks = 25,
            durationMinutes = 45,
            difficulty = PaperDifficulty.EASY
        ),
        QuestionPaperConfig(
            institutionName = "ExplainIt AI Academy",
            examTitle = "Semester Computer Science Exam",
            subject = "Computer Science",
            className = "College Year 1",
            syllabus = "CPU Architecture, Data Structures & Algorithms, Networking & Wi-Fi Protocols, Operating Systems, Databases",
            totalMarks = 100,
            durationMinutes = 180,
            difficulty = PaperDifficulty.CHALLENGING
        )
    )

    fun suggestDurationMinutes(totalMarks: Int): Int {
        return when {
            totalMarks <= 20 -> 30
            totalMarks <= 30 -> 45
            totalMarks <= 45 -> 60
            totalMarks <= 60 -> 90
            totalMarks <= 85 -> 150
            else -> 180
        }
    }

    /**
     * Computes an exact section blueprint whose total question marks always equals [totalMarks].
     */
    fun allocateBlueprint(totalMarks: Int): List<SectionBlueprint> {
        val safeTotal = totalMarks.coerceIn(5, 200)

        if (safeTotal <= 12) {
            var mcqCount = (safeTotal * 0.35).toInt().coerceIn(1, safeTotal - 2)
            var rem = safeTotal - mcqCount
            if (rem % 2 != 0 && rem > 1) {
                mcqCount += 1
                rem -= 1
            }
            val shortCount = rem / 2
            val list = mutableListOf<SectionBlueprint>()
            if (mcqCount > 0) {
                list.add(
                    SectionBlueprint(
                        sectionLabel = "SECTION A",
                        title = "Objective / Multiple Choice Questions",
                        type = QuestionPaperSectionType.MCQ,
                        questionCount = mcqCount,
                        marksPerQuestion = 1
                    )
                )
            }
            if (shortCount > 0) {
                list.add(
                    SectionBlueprint(
                        sectionLabel = "SECTION B",
                        title = "Short Answer Questions",
                        type = QuestionPaperSectionType.SHORT_ANSWER,
                        questionCount = shortCount,
                        marksPerQuestion = 2
                    )
                )
            }
            return list
        }

        if (safeTotal <= 35) {
            val longMarks = if (safeTotal >= 20) 5 else 4
            val longCount = ((safeTotal * 0.40).toInt() / longMarks).coerceAtLeast(1)
            val afterLong = safeTotal - (longCount * longMarks)
            var mcqCount = (safeTotal * 0.22).toInt().coerceIn(2, (afterLong - 2).coerceAtLeast(2))
            var remB = afterLong - mcqCount
            if (remB % 2 != 0) {
                mcqCount += 1
                remB -= 1
            }
            val shortCount = (remB / 2).coerceAtLeast(0)
            return buildList {
                add(
                    SectionBlueprint(
                        sectionLabel = "SECTION A",
                        title = "Multiple Choice Questions",
                        type = QuestionPaperSectionType.MCQ,
                        questionCount = mcqCount,
                        marksPerQuestion = 1
                    )
                )
                if (shortCount > 0) {
                    add(
                        SectionBlueprint(
                            sectionLabel = "SECTION B",
                            title = "Short Answer Questions",
                            type = QuestionPaperSectionType.SHORT_ANSWER,
                            questionCount = shortCount,
                            marksPerQuestion = 2
                        )
                    )
                }
                add(
                    SectionBlueprint(
                        sectionLabel = if (shortCount > 0) "SECTION C" else "SECTION B",
                        title = "Long Answer & Application Questions",
                        type = QuestionPaperSectionType.LONG_ANSWER,
                        questionCount = longCount,
                        marksPerQuestion = longMarks
                    )
                )
            }
        }

        val shortMarks = if (safeTotal >= 60) 3 else 2
        val longCount = ((safeTotal * 0.45).toInt() / 5).coerceAtLeast(2)
        var shortCount = ((safeTotal * 0.33).toInt() / shortMarks).coerceAtLeast(2)
        var mcqCount = safeTotal - (longCount * 5) - (shortCount * shortMarks)
        while (mcqCount < 4 && shortCount > 1) {
            shortCount -= 1
            mcqCount += shortMarks
        }

        return listOf(
            SectionBlueprint(
                sectionLabel = "SECTION A",
                title = "Multiple Choice Questions",
                type = QuestionPaperSectionType.MCQ,
                questionCount = mcqCount,
                marksPerQuestion = 1
            ),
            SectionBlueprint(
                sectionLabel = "SECTION B",
                title = "Short Answer Questions",
                type = QuestionPaperSectionType.SHORT_ANSWER,
                questionCount = shortCount,
                marksPerQuestion = shortMarks
            ),
            SectionBlueprint(
                sectionLabel = "SECTION C",
                title = "Long Answer & Analytical Questions",
                type = QuestionPaperSectionType.LONG_ANSWER,
                questionCount = longCount,
                marksPerQuestion = 5
            )
        )
    }

    fun parseSyllabusTopics(syllabus: String, subject: String): List<String> {
        val raw = syllabus
            .split(Regex("[,;\\n•|]+"))
            .map { it.trim().removePrefix("-").removePrefix("*").trim() }
            .filter { it.length >= 2 }
            .distinct()

        if (raw.isNotEmpty()) return raw

        val s = subject.lowercase()
        return when {
            "math" in s -> listOf("Number Systems", "Algebraic Expressions", "Geometry & Triangles", "Mensuration", "Statistics & Probability")
            "phys" in s -> listOf("Laws of Motion", "Work, Energy & Power", "Electricity & Circuits", "Optics", "Magnetism")
            "chem" in s -> listOf("Atomic Structure", "Chemical Reactions", "Acids, Bases & Salts", "Periodic Table", "Carbon Compounds")
            "bio" in s -> listOf("Cell Structure", "Photosynthesis", "Human Physiology", "Genetics & DNA", "Ecosystems")
            "comp" in s || "cs" in s -> listOf("CPU & Memory Architecture", "Algorithms & Logic", "Computer Networks", "Database Systems", "Cybersecurity")
            "hist" in s || "social" in s -> listOf("Ancient Civilizations", "Modern Revolutions", "Constitutional Governance", "Economic Development")
            "eng" in s -> listOf("Reading Comprehension", "Grammar & Syntax", "Formal Letter Writing", "Literary Analysis", "Vocabulary")
            else -> listOf("$subject Fundamentals", "Core Concepts of $subject", "Applied $subject", "Problem Solving in $subject")
        }
    }

    private enum class GradeTier { PRIMARY, MIDDLE, HIGH_SCHOOL, COLLEGE }

    private fun detectGradeTier(className: String): GradeTier {
        val lower = className.lowercase()
        if (listOf("college", "university", "b.sc", "b.tech", "b.a", "undergrad", "semester", "degree", "msc").any { it in lower }) {
            return GradeTier.COLLEGE
        }
        val num = Regex("""\d+""").find(lower)?.value?.toIntOrNull() ?: 9
        return when {
            num <= 5 -> GradeTier.PRIMARY
            num <= 8 -> GradeTier.MIDDLE
            else -> GradeTier.HIGH_SCHOOL
        }
    }

    fun generatePaper(
        config: QuestionPaperConfig,
        sourceBadge: String = "⚡ Smart Syllabus Engine",
        topicFacts: Map<String, String> = emptyMap()
    ): GeneratedQuestionPaper {
        val cleanSubject = config.subject.trim().ifBlank { "General Studies" }
        val cleanClass = config.className.trim().ifBlank { "Class 10" }
        val cleanConfig = config.copy(
            institutionName = config.institutionName.trim().ifBlank { "ExplainIt AI Academy" },
            examTitle = config.examTitle.trim().ifBlank { "Assessment Examination" },
            subject = cleanSubject,
            className = cleanClass,
            totalMarks = config.totalMarks.coerceIn(5, 200),
            durationMinutes = config.durationMinutes.coerceAtLeast(15)
        )

        val blueprint = allocateBlueprint(cleanConfig.totalMarks)
        val topics = parseSyllabusTopics(cleanConfig.syllabus, cleanSubject)
        val tier = detectGradeTier(cleanClass)

        var questionCounter = 1
        val builtSections = blueprint.map { sec ->
            val questions = (0 until sec.questionCount).map { idx ->
                val topic = topics[(questionCounter - 1 + idx) % topics.size]
                val factHint = topicFacts[topic]
                val q = buildQuestionForTopic(
                    number = questionCounter++,
                    topic = topic,
                    subject = cleanSubject,
                    className = cleanClass,
                    tier = tier,
                    difficulty = cleanConfig.difficulty,
                    sectionType = sec.type,
                    marks = sec.marksPerQuestion,
                    variantIndex = idx,
                    factHint = factHint
                )
                q
            }
            val subtitle = when (sec.type) {
                QuestionPaperSectionType.MCQ ->
                    "Attempt all ${sec.questionCount} multiple-choice questions. Each question carries ${sec.marksPerQuestion} mark."
                QuestionPaperSectionType.SHORT_ANSWER ->
                    "Answer the following ${sec.questionCount} questions concisely. Each question carries ${sec.marksPerQuestion} marks."
                QuestionPaperSectionType.LONG_ANSWER ->
                    "Answer in detail with clear steps, diagrams, or examples where relevant. Each question carries ${sec.marksPerQuestion} marks."
            }
            PaperSection(
                sectionLabel = sec.sectionLabel,
                title = sec.title,
                instructions = subtitle,
                questions = questions
            )
        }

        val instructions = buildList {
            add("All questions are compulsory unless stated otherwise.")
            add("This question paper contains ${builtSections.sumOf { it.questions.size }} questions divided into ${builtSections.size} sections totaling ${cleanConfig.totalMarks} marks.")
            add("Marks allotted to each question are indicated against it in brackets [ ].")
            when (tier) {
                GradeTier.PRIMARY -> add("Write neatly in complete sentences and check your work before submitting.")
                GradeTier.MIDDLE -> add("Show step-by-step working for numerical or reasoning questions.")
                GradeTier.HIGH_SCHOOL, GradeTier.COLLEGE -> add("Draw neat, labeled diagrams and state formulas/assumptions clearly wherever applicable.")
            }
        }

        return GeneratedQuestionPaper(
            id = UUID.randomUUID().toString(),
            config = cleanConfig,
            generalInstructions = instructions,
            sections = builtSections,
            sourceBadge = sourceBadge
        )
    }

    private fun buildQuestionForTopic(
        number: Int,
        topic: String,
        subject: String,
        className: String,
        tier: GradeTier,
        difficulty: PaperDifficulty,
        sectionType: QuestionPaperSectionType,
        marks: Int,
        variantIndex: Int,
        factHint: String?
    ): PaperQuestion {
        val cleanTopic = topic.trim()
        val curatedMcq = findTopicSpecificQuestion(cleanTopic, sectionType, tier, difficulty, variantIndex)
        if (curatedMcq != null) {
            return curatedMcq.copy(number = number, marks = marks)
        }

        return when (sectionType) {
            QuestionPaperSectionType.MCQ -> buildDynamicMcq(
                number = number,
                topic = cleanTopic,
                subject = subject,
                className = className,
                tier = tier,
                difficulty = difficulty,
                variantIndex = variantIndex,
                factHint = factHint
            )
            QuestionPaperSectionType.SHORT_ANSWER -> buildDynamicShortAnswer(
                number = number,
                topic = cleanTopic,
                subject = subject,
                tier = tier,
                difficulty = difficulty,
                marks = marks,
                variantIndex = variantIndex,
                factHint = factHint
            )
            QuestionPaperSectionType.LONG_ANSWER -> buildDynamicLongAnswer(
                number = number,
                topic = cleanTopic,
                subject = subject,
                className = className,
                tier = tier,
                difficulty = difficulty,
                marks = marks,
                variantIndex = variantIndex,
                factHint = factHint
            )
        }
    }

    private fun buildDynamicMcq(
        number: Int,
        topic: String,
        subject: String,
        className: String,
        tier: GradeTier,
        difficulty: PaperDifficulty,
        variantIndex: Int,
        factHint: String?
    ): PaperQuestion {
        val summary = factHint?.take(115)?.trimEnd('.')
        val prompt = when {
            summary != null && variantIndex % 2 == 0 ->
                "Which of the following statements accurately describes '$topic' in $subject?"
            difficulty == PaperDifficulty.CHALLENGING || tier == GradeTier.COLLEGE ->
                "In $className $subject, what is the primary analytical significance of '$topic'?"
            tier == GradeTier.PRIMARY ->
                "Which statement best matches what you learned about '$topic' in $subject?"
            else ->
                "Which key principle is most closely associated with '$topic' in $subject?"
        }

        val correctOption = summary ?: when (variantIndex % 3) {
            0 -> "It explains the core concepts, structure, and principles of $topic in $subject."
            1 -> "It connects foundational theory in $topic with practical problem-solving."
            else -> "It demonstrates cause-and-effect relationships central to $topic."
        }

        val options = listOf(
            correctOption,
            "It has no application or relevance to $subject.",
            "It only applies to unrelated fields outside $className.",
            "It operates purely by random chance without governing rules."
        )

        return PaperQuestion(
            number = number,
            text = prompt,
            marks = 1,
            type = QuestionPaperSectionType.MCQ,
            options = options,
            answerKey = "(a) $correctOption"
        )
    }

    private fun buildDynamicShortAnswer(
        number: Int,
        topic: String,
        subject: String,
        tier: GradeTier,
        difficulty: PaperDifficulty,
        marks: Int,
        variantIndex: Int,
        factHint: String?
    ): PaperQuestion {
        val isMathOrPhysics = subject.lowercase().let {
            "math" in it || "phys" in it || "chem" in it
        }
        val text = when {
            isMathOrPhysics && (difficulty != PaperDifficulty.EASY || variantIndex % 2 == 1) ->
                when (variantIndex % 3) {
                    0 -> "State the key formula or law governing '$topic' and explain each term involved."
                    1 -> "Differentiate between the main concepts in '$topic' with one illustrative example."
                    else -> "Solve or explain a real-world application based on '$topic' in $subject."
                }
            tier == GradeTier.PRIMARY ->
                when (variantIndex % 2) {
                    0 -> "What is '$topic'? Write two simple sentences about it."
                    else -> "Give two everyday examples connected to '$topic'."
                }
            tier == GradeTier.COLLEGE ->
                when (variantIndex % 2) {
                    0 -> "Critically define '$topic' and explain its role within modern $subject."
                    else -> "Analyze two key assumptions or limitations associated with '$topic'."
                }
            else ->
                when (variantIndex % 3) {
                    0 -> "Define '$topic' and state two important characteristics or rules."
                    1 -> "Explain why '$topic' is important in $subject, supporting your answer with an example."
                    else -> "Summarize the working principle or main steps involved in '$topic'."
                }
        }

        val hintText = factHint?.let { "$it " } ?: ""
        val answerKey = "${hintText}Award 1 mark for accurate definition/statement of $topic, and ${marks - 1} mark(s) for clear supporting example, formula, or reasoning."

        return PaperQuestion(
            number = number,
            text = text,
            marks = marks,
            type = QuestionPaperSectionType.SHORT_ANSWER,
            answerKey = answerKey
        )
    }

    private fun buildDynamicLongAnswer(
        number: Int,
        topic: String,
        subject: String,
        className: String,
        tier: GradeTier,
        difficulty: PaperDifficulty,
        marks: Int,
        variantIndex: Int,
        factHint: String?
    ): PaperQuestion {
        val text = when {
            tier == GradeTier.PRIMARY ->
                "Explain '$topic' clearly in your own words. Draw or describe a neat example from daily life and list three key points you learned."
            difficulty == PaperDifficulty.CHALLENGING || tier == GradeTier.COLLEGE ->
                when (variantIndex % 2) {
                    0 -> "Provide a comprehensive analysis of '$topic' in $className $subject. Discuss its underlying principles, formulate key relationships/examples, and evaluate its real-world applications."
                    else -> "Case Study & Application: A practical problem in $subject relies heavily on '$topic'. Break down the theoretical framework, step-by-step methodology, and potential edge cases."
                }
            else ->
                when (variantIndex % 3) {
                    0 -> "Explain '$topic' in detail under the following headings: (i) Definition/Concept, (ii) Underlying Mechanism or Principle, (iii) Real-world Example or Diagram, and (iv) Key Applications."
                    1 -> "Describe the complete process or theorem behind '$topic'. Illustrate your explanation with a well-labeled example and explain how it connects to other topics in $subject."
                    else -> "Write an in-depth note on '$topic', highlighting important laws/formulas, practical uses, and common misconceptions to avoid."
                }
        }

        val factNote = if (factHint != null) "Core reference: $factHint. " else ""
        val answerKey = "${factNote}Marking breakdown ($marks marks): Definition & Core Concept (1.5m); Mechanism/Steps/Formula (2m); Diagram or Real-World Example (1.5m)."

        return PaperQuestion(
            number = number,
            text = text,
            marks = marks,
            type = QuestionPaperSectionType.LONG_ANSWER,
            answerKey = answerKey
        )
    }

    /**
     * Rich topic-specific bank for widely taught syllabus chapters so common queries produce
     * textbook-grade questions even completely offline.
     */
    private fun findTopicSpecificQuestion(
        topic: String,
        sectionType: QuestionPaperSectionType,
        tier: GradeTier,
        difficulty: PaperDifficulty,
        variantIndex: Int
    ): PaperQuestion? {
        val t = topic.lowercase()
        return when {
            "photosynthesis" in t -> when (sectionType) {
                QuestionPaperSectionType.MCQ -> PaperQuestion(
                    number = 0,
                    text = "Which pigment inside plant chloroplasts captures sunlight for photosynthesis?",
                    marks = 1,
                    type = sectionType,
                    options = listOf("Chlorophyll", "Hemoglobin", "Melanin", "Keratin"),
                    answerKey = "(a) Chlorophyll"
                )
                QuestionPaperSectionType.SHORT_ANSWER -> PaperQuestion(
                    number = 0,
                    text = if (tier == GradeTier.PRIMARY) {
                        "Name the three things a green plant needs to make its own food during photosynthesis."
                    } else {
                        "Write the balanced chemical equation for photosynthesis and name the organelle where it takes place."
                    },
                    marks = 2,
                    type = sectionType,
                    answerKey = if (tier == GradeTier.PRIMARY) {
                        "Sunlight, water, and carbon dioxide (in the presence of chlorophyll)."
                    } else {
                        "6CO₂ + 6H₂O + Light → C₆H₁₂O₆ + 6O₂; occurs in chloroplasts."
                    }
                )
                QuestionPaperSectionType.LONG_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "Explain the process of photosynthesis in detail, describing the role of chlorophyll, stomata, light-dependent reactions, and why it is vital for life on Earth.",
                    marks = 5,
                    type = sectionType,
                    answerKey = "Chlorophyll absorbs light; stomata take in CO₂; light reactions produce ATP/NADPH and O₂; Calvin cycle fixes CO₂ into glucose; supplies oxygen & food base."
                )
            }
            "light" in t || "reflection" in t || "refraction" in t || "optics" in t -> when (sectionType) {
                QuestionPaperSectionType.MCQ -> PaperQuestion(
                    number = 0,
                    text = "According to the laws of reflection, the angle of incidence is always:",
                    marks = 1,
                    type = sectionType,
                    options = listOf("Equal to the angle of reflection", "Half the angle of reflection", "Always 90 degrees", "Greater than the angle of reflection"),
                    answerKey = "(a) Equal to the angle of reflection (∠i = ∠r)"
                )
                QuestionPaperSectionType.SHORT_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "State Snell's law of refraction. Why does a pencil partly immersed in water appear bent?",
                    marks = 2,
                    type = sectionType,
                    answerKey = "n₁ sin(i) = n₂ sin(r). Light bends away from the normal when traveling from water (denser) to air (rarer), shifting the apparent image."
                )
                QuestionPaperSectionType.LONG_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "Distinguish between concave and convex mirrors with ray behavior. Write the mirror formula and solve: An object is placed 30 cm in front of a concave mirror of focal length 15 cm; find the image position and magnification.",
                    marks = 5,
                    type = sectionType,
                    answerKey = "1/f = 1/v + 1/u; u = -30 cm, f = -15 cm ⇒ 1/v = -1/15 + 1/30 = -1/30 ⇒ v = -30 cm (real, inverted, same size, m = -1)."
                )
            }
            "electric" in t || "ohm" in t || "circuit" in t -> when (sectionType) {
                QuestionPaperSectionType.MCQ -> PaperQuestion(
                    number = 0,
                    text = "What is the SI unit of electrical resistance?",
                    marks = 1,
                    type = sectionType,
                    options = listOf("Ohm (Ω)", "Volt (V)", "Ampere (A)", "Watt (W)"),
                    answerKey = "(a) Ohm (Ω)"
                )
                QuestionPaperSectionType.SHORT_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "State Ohm's Law. If a 12 V battery drives a current of 3 A through a resistor, calculate its resistance.",
                    marks = 2,
                    type = sectionType,
                    answerKey = "V = I × R at constant temperature. R = V / I = 12 / 3 = 4 Ω."
                )
                QuestionPaperSectionType.LONG_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "Derive the formula for equivalent resistance when three resistors R₁, R₂, and R₃ are connected (a) in series and (b) in parallel. Why are household appliances wired in parallel?",
                    marks = 5,
                    type = sectionType,
                    answerKey = "Series: R_eq = R₁+R₂+R₃; Parallel: 1/R_eq = 1/R₁+1/R₂+1/R₃. Parallel wiring keeps voltage constant and lets each appliance switch independently."
                )
            }
            "magnet" in t -> when (sectionType) {
                QuestionPaperSectionType.MCQ -> PaperQuestion(
                    number = 0,
                    text = "Which rule determines the direction of magnetic field lines around a straight current-carrying conductor?",
                    marks = 1,
                    type = sectionType,
                    options = listOf("Right-hand thumb rule", "Archimedes' principle", "Boyle's law", "Snell's law"),
                    answerKey = "(a) Right-hand thumb rule"
                )
                QuestionPaperSectionType.SHORT_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "List two properties of magnetic field lines. Why do two magnetic field lines never intersect each other?",
                    marks = 2,
                    type = sectionType,
                    answerKey = "They emerge from North to South outside a magnet and form closed loops; intersection would imply two directions at a single point, which is impossible."
                )
                QuestionPaperSectionType.LONG_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "Explain electromagnetic induction as discovered by Michael Faraday. Describe two ways to induce electric current in a coil and state one practical device that uses this principle.",
                    marks = 5,
                    type = sectionType,
                    answerKey = "Changing magnetic flux through a conductor induces EMF; moving magnet/coil or varying current; used in electric generators and transformers."
                )
            }
            "pythagor" in t || "triangle" in t -> when (sectionType) {
                QuestionPaperSectionType.MCQ -> PaperQuestion(
                    number = 0,
                    text = "In a right triangle with legs of 6 cm and 8 cm, what is the length of the hypotenuse?",
                    marks = 1,
                    type = sectionType,
                    options = listOf("10 cm", "12 cm", "14 cm", "7 cm"),
                    answerKey = "(a) 10 cm (since √(6² + 8²) = √100 = 10)"
                )
                QuestionPaperSectionType.SHORT_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "State the Pythagorean theorem. Verify whether side lengths 5 cm, 12 cm, and 13 cm form a right-angled triangle.",
                    marks = 2,
                    type = sectionType,
                    answerKey = "a² + b² = c². 5² + 12² = 25 + 144 = 169 = 13², so yes, it is a right triangle."
                )
                QuestionPaperSectionType.LONG_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "A ladder 15 m long leans against a vertical wall so its top reaches 12 m high. (i) Find how far the foot of the ladder is from the wall. (ii) If the foot slides 3 m farther away, how high does the ladder reach?",
                    marks = 5,
                    type = sectionType,
                    answerKey = "(i) √(15² - 12²) = √81 = 9 m. (ii) New base = 12 m ⇒ new height = √(15² - 12²) = 9 m."
                )
            }
            "linear equation" in t || "algebra" in t || "quadratic" in t -> when (sectionType) {
                QuestionPaperSectionType.MCQ -> PaperQuestion(
                    number = 0,
                    text = "What is the solution to the linear equation 3x - 7 = 11?",
                    marks = 1,
                    type = sectionType,
                    options = listOf("x = 6", "x = 4", "x = 18", "x = 3"),
                    answerKey = "(a) x = 6 (3x = 18 ⇒ x = 6)"
                )
                QuestionPaperSectionType.SHORT_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "Factorize the algebraic expression x² - 9x + 20 and state its roots.",
                    marks = 2,
                    type = sectionType,
                    answerKey = "(x - 4)(x - 5) = 0; roots are x = 4 and x = 5."
                )
                QuestionPaperSectionType.LONG_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "The sum of two numbers is 27 and their product is 182. Form a quadratic equation representing this problem and solve it step-by-step to find both numbers.",
                    marks = 5,
                    type = sectionType,
                    answerKey = "x(27 - x) = 182 ⇒ x² - 27x + 182 = 0 ⇒ (x - 13)(x - 14) = 0 ⇒ Numbers are 13 and 14."
                )
            }
            "pi" == t || "circle" in t || "mensuration" in t -> when (sectionType) {
                QuestionPaperSectionType.MCQ -> PaperQuestion(
                    number = 0,
                    text = "The constant Pi (π ≈ 3.14159) represents the ratio of a circle's circumference to its:",
                    marks = 1,
                    type = sectionType,
                    options = listOf("Diameter", "Radius squared", "Tangent", "Chord"),
                    answerKey = "(a) Diameter (π = C / d)"
                )
                QuestionPaperSectionType.SHORT_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "Find the circumference and area of a circle whose radius is 7 cm. (Use π ≈ 22/7).",
                    marks = 2,
                    type = sectionType,
                    answerKey = "Circumference = 2πr = 2 × (22/7) × 7 = 44 cm; Area = πr² = (22/7) × 49 = 154 cm²."
                )
                QuestionPaperSectionType.LONG_ANSWER -> PaperQuestion(
                    number = 0,
                    text = "A circular garden of radius 21 m has a 3.5 m wide walking path built all around its outer edge. Calculate (i) the circumference of the inner garden and (ii) the total area of the walking path.",
                    marks = 5,
                    type = sectionType,
                    answerKey = "Inner C = 2 × (22/7) × 21 = 132 m. Outer R = 24.5 m; Path Area = π(R² - r²) = (22/7)(600.25 - 441) = 500.5 m²."
                )
            }
            "cpu" in t || "architecture" in t || "operating system" in t || "network" in t || "database" in t || "algorithm" in t -> {
                if (variantIndex % 2 == 0) {
                    when (sectionType) {
                        QuestionPaperSectionType.MCQ -> PaperQuestion(
                            number = 0,
                            text = "Which three steps make up the fundamental instruction cycle executed by a CPU?",
                            marks = 1,
                            type = sectionType,
                            options = listOf("Fetch, Decode, Execute", "Compile, Zip, Upload", "Ping, Route, Cache", "Save, Print, Exit"),
                            answerKey = "(a) Fetch, Decode, Execute"
                        )
                        QuestionPaperSectionType.SHORT_ANSWER -> PaperQuestion(
                            number = 0,
                            text = "Explain the difference between primary volatile memory (RAM) and secondary non-volatile storage with respect to '$topic'.",
                            marks = 3,
                            type = sectionType,
                            answerKey = "RAM provides fast volatile working storage cleared on power-off, while SSD/HDD preserves data persistently."
                        )
                        QuestionPaperSectionType.LONG_ANSWER -> PaperQuestion(
                            number = 0,
                            text = "Discuss the architecture and workflow of '$topic'. Explain how data flows between hardware/software layers, identify key performance bottlenecks, and propose optimization strategies.",
                            marks = 5,
                            type = sectionType,
                            answerKey = "Award marks for layered architecture diagram (2m), data flow & bottlenecks such as latency/I/O (1.5m), and optimizations like caching/pipelining/indexing (1.5m)."
                        )
                    }
                } else null
            }
            else -> null
        }
    }
}
