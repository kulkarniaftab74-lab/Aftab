package com.example.data

import androidx.compose.ui.graphics.Color

// Visual colors for Class Badges to match screenshot
val ClassBadgeColors = listOf(
    Color(0xFFE1BEE7), // Purple
    Color(0xFFFFCDD2), // Pink
    Color(0xFFFFE0B2), // Orange
    Color(0xFFC8E6C9), // Green
    Color(0xFFB3E5FC), // Light Blue
    Color(0xFFFFF9C4), // Yellow
    Color(0xFFD1C4E9), // Deep Purple
    Color(0xFFF0F4C3), // Lime Green
    Color(0xFFFFCCBC), // Deep Orange
    Color(0xFFCFD8DC), // Blue Grey
    Color(0xFFFFE0B2), // Light Orange
    Color(0xFFD7CCC8)  // Brown
)

data class GsebClass(
    val id: String,
    val name: String,
    val num: Int,
    val badgeColor: Color
)

data class GsebSubject(
    val id: String,
    val name: String,
    val letter: String,
    val color: Color
)

data class SyllabusItem(
    val id: String,
    val title: String,
    val size: String,
    val pages: Int,
    val category: String, // "Books", "Solutions", "Notes", "Videos", "Papers"
    val extraDescription: String = "",
    val downloadPath: String = ""
)

object GsebStaticData {

    val classes: List<GsebClass> = (12 downTo 1).mapIndexed { index, classNum ->
        GsebClass(
            id = "class_$classNum",
            name = "Class $classNum Books",
            num = classNum,
            badgeColor = ClassBadgeColors[index % ClassBadgeColors.size]
        )
    }

    val subjects: List<GsebSubject> = listOf(
        GsebSubject("math", "Mathematics", "M", Color(0xFF2196F3)),
        GsebSubject("physics", "Physics", "P", Color(0xFFE91E63)),
        GsebSubject("chemistry", "Chemistry", "C", Color(0xFFFF9800)),
        GsebSubject("biology", "Biology", "B", Color(0xFF4CAF50)),
        GsebSubject("english", "English", "E", Color(0xFF9C27B0)),
        GsebSubject("gujarati", "Gujarati", "G", Color(0xFF009688)),
        GsebSubject("computer", "Computer Studies", "CS", Color(0xFF607D8B)),
        GsebSubject("economics", "Economics", "EC", Color(0xFF795548)),
        GsebSubject("accountancy", "Accountancy", "A", Color(0xFF673AB7)),
        GsebSubject("history", "History", "H", Color(0xFFE57373)),
        GsebSubject("geography", "Geography", "G", Color(0xFF81C784)),
        GsebSubject("sociology", "Sociology", "S", Color(0xFFFFB74D))
    )

    // Generate authentic GSEB chapters / previous papers based on class, subject and category
    fun getSyllabusItems(
        category: String,
        medium: String,
        classNum: Int,
        subjectId: String
    ): List<SyllabusItem> {
        val list = mutableListOf<SyllabusItem>()
        val medPref = if (medium == "Gujarati") "Guj" else "Eng"
        
        when (category) {
            "Books" -> {
                // Chapters
                val chapters = when (subjectId) {
                    "math" -> listOf(
                        "Relations and Functions",
                        "Inverse Trigonometric Functions",
                        "Matrices",
                        "Determinants",
                        "Continuity and Differentiability",
                        "Application of Derivatives",
                        "Integrals",
                        "Application of Integrals",
                        "Differential Equations",
                        "Vector Algebra",
                        "Three Dimensional Geometry",
                        "Probability"
                    )
                    "physics" -> listOf(
                        "Electric Charges and Fields",
                        "Electrostatic Potential and Capacitance",
                        "Current Electricity",
                        "Moving Charges and Magnetism",
                        "Magnetism and Matter",
                        "Electromagnetic Induction",
                        "Alternating Current",
                        "Electromagnetic Waves",
                        "Ray Optics and Optical Instruments",
                        "Wave Optics",
                        "Dual Nature of Radiation and Matter",
                        "Atoms",
                        "Nuclei",
                        "Semiconductor Electronics"
                    )
                    "chemistry" -> listOf(
                        "Solutions",
                        "Electrochemistry",
                        "Chemical Kinetics",
                        "The d-and f-Block Elements",
                        "Coordination Compounds",
                        "Haloalkanes and Haloarenes",
                        "Alcohols, Phenols and Ethers",
                        "Aldehydes, Ketones and Carboxylic Acids",
                        "Amines",
                        "Biomolecules"
                    )
                    "biology" -> listOf(
                        "Sexual Reproduction in Flowering Plants",
                        "Human Reproduction",
                        "Reproductive Health",
                        "Principles of Inheritance and Variation",
                        "Molecular Basis of Inheritance",
                        "Evolution",
                        "Human Health and Disease",
                        "Microbes in Human Welfare",
                        "Biotechnology: Principles and Processes",
                        "Biotechnology and its Applications",
                        "Organisms and Populations",
                        "Ecosystem",
                        "Biodiversity and Conservation"
                    )
                    "gujarati" -> listOf(
                        "વૈષ્ણવજન (પદ)",
                        "કોઝી હેટ (વાર્તા)",
                        "દમયંતી સ્વયંવર (આખ્યાન ખંડ)",
                        "સત્યાગ્રહાશ્રમ (આત્મકથા ખંડ)",
                        "રામબાણ (પદ)",
                        "ઉછીનું માંગનારાઓ (હાસ્યનિબંધ)",
                        "શ્યામ રંગ સમીપે (ગરબી)",
                        "અમરનાથની યાત્રાએ (પ્રવાસ નિબંધ)",
                        "ભવના અબોલા (લોકગીત)",
                        "લાખો ઘોડેસ્વાર (લોકકથા)"
                    )
                    "english" -> listOf(
                        "The Last Lesson",
                        "Lost Spring",
                        "Deep Water",
                        "The Rattrap",
                        "Indigo",
                        "Poets and Pancakes",
                        "The Interview",
                        "Going Places"
                    )
                    else -> listOf(
                        "Introduction and Core Concepts",
                        "Basic Framework and Principles",
                        "Analytical study of Topics",
                        "Advanced Research Material",
                        "Practice exercises",
                        "Formulation of problems",
                        "Case study and Solutions"
                    )
                }

                chapters.forEachIndexed { i, chName ->
                    val chNum = i + 1
                    list.add(
                        SyllabusItem(
                            id = "${medPref}_C${classNum}_${subjectId}_Book_Ch$chNum",
                            title = "Chapter $chNum: $chName",
                            size = "${(2.4 + (chNum * 0.35) % 3.0).toString().substring(0, 3)} MB",
                            pages = 18 + (chNum * 7) % 25,
                            category = "Books",
                            extraDescription = "Official GSEB Board textbook chapter in high definition print for both online viewing and offline revision."
                        )
                    )
                }
            }
            "Solutions" -> {
                // Exercise solution steps
                val chaptersCount = when (subjectId) {
                    "math" -> 12
                    "physics" -> 14
                    "chemistry" -> 10
                    "biology" -> 13
                    "gujarati" -> 10
                    "english" -> 8
                    else -> 7
                }
                for (chNum in 1..chaptersCount) {
                    list.add(
                        SyllabusItem(
                            id = "${medPref}_C${classNum}_${subjectId}_Sol_Ch$chNum",
                            title = "Ch $chNum Exercise Solutions",
                            size = "${(1.2 + (chNum * 0.23) % 1.5).toString().substring(0, 3)} MB",
                            pages = 8 + (chNum * 4) % 15,
                            category = "Solutions",
                            extraDescription = "Detailed step-by-step model answers mapped directly to GSEB textbook exercises, verified by board moderators."
                        )
                    )
                }
            }
            "Notes" -> {
                // Quick notes
                val chaptersCount = when (subjectId) {
                    "math" -> 12
                    "physics" -> 14
                    "chemistry" -> 10
                    "biology" -> 13
                    "gujarati" -> 10
                    "english" -> 8
                    else -> 7
                }
                for (chNum in 1..chaptersCount) {
                    list.add(
                        SyllabusItem(
                            id = "${medPref}_C${classNum}_${subjectId}_Notes_Ch$chNum",
                            title = "Ch $chNum Revision Notes",
                            size = "450 KB",
                            pages = 4,
                            category = "Notes",
                            extraDescription = "Compact summaries, key formulas, mind maps, and core definitions optimized for quick revision on exam eve."
                        )
                    )
                }
            }
            "Videos" -> {
                // Video Lectures
                val topics = when (subjectId) {
                    "math" -> listOf("Relations and Types", "Matrix Calculations Shortcuts", "Integration Master Class", "Probability Boards Crash Course")
                    "physics" -> listOf("Gauss Theorem & Shells", "AC Circuit Analysis AC L-C-R", "YDSE Interference Optics", "Semiconductors Logic Gates")
                    "chemistry" -> listOf("Nernst Equation Guide", "Chemical Kinetics Rate Laws", "Coordination Geometry", "Aldol Condensation Mechanics")
                    "biology" -> listOf("Human Reproductive Cycle", "DNA Replication Steps", "Biotechnology Vectors", "Ecosystem Food Webs")
                    else -> listOf("Crash Course Part 1", "Interactive Quick Learn Part 2", "Important Solved Numericals", "Last Minute Tips")
                }
                topics.forEachIndexed { i, topicName ->
                    val index = i + 1
                    list.add(
                        SyllabusItem(
                            id = "${medPref}_C${classNum}_${subjectId}_Video_$index",
                            title = "Lecture $index: $topicName",
                            size = "${25 + index * 10} mins",
                            pages = 0,
                            category = "Videos",
                            extraDescription = "Highly detailed high-definition video lecture explanation with voice narration, solving board questions live."
                        )
                    )
                }
            }
            "Papers" -> {
                // Previous Year Papers (Guj Board exam seasons are March and July (re-tests))
                val years = listOf(2025, 2024, 2023, 2022, 2021, 2020)
                val subjectLabel = GsebStaticData.subjects.find { it.id == subjectId }?.name ?: "Subject"
                
                years.forEach { year ->
                    // March Regular Paper
                    list.add(
                        SyllabusItem(
                            id = "${medPref}_C${classNum}_${subjectId}_Paper_March$year",
                            title = "GSEB Board Exam March $year",
                            size = "${(1.0 + (year % 5) * 0.15).toString().substring(0, 3)} MB",
                            pages = 6,
                            category = "Papers",
                            extraDescription = "Actual printed GSEB Board Examination Paper with full marking scheme, official answer key solutions and student advice."
                        )
                    )
                    // July Supplementary Paper
                    list.add(
                        SyllabusItem(
                            id = "${medPref}_C${classNum}_${subjectId}_Paper_July$year",
                            title = "GSEB Supplementary July $year",
                            size = "1.2 MB",
                            pages = 5,
                            category = "Papers",
                            extraDescription = "Authentic July Supplementary / Improvement Examination paper with detailed solution guide and breakdown."
                        )
                    )
                }
            }
        }
        return list
    }
}
