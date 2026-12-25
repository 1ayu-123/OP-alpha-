package com.example.data.local

import com.example.data.model.ChapterStatus
import com.example.data.model.RadarThreatLevel
import com.example.data.model.StickyZone
import com.example.data.model.SubjectCode

object SeedData {

    fun syllabusChapters(): List<SyllabusChapterEntity> = listOf(
        // Mathematics Part 1 (Algebra)
        SyllabusChapterEntity(subjectCode = SubjectCode.ALGEBRA.name, chapterNumber = 1, title = "Linear Equations in Two Variables", topics = "Cramer's rule, graphical method, reducible equations, word problems", status = ChapterStatus.IN_PROGRESS.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.ALGEBRA.name, chapterNumber = 2, title = "Quadratic Equations", topics = "Factorisation, completing square, formula method, discriminant & roots", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.ALGEBRA.name, chapterNumber = 3, title = "Arithmetic Progression", topics = "nth term (tn), sum of n terms (Sn), AP applications", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.ALGEBRA.name, chapterNumber = 4, title = "Financial Planning", topics = "GST, tax invoice, shares, mutual funds, brokerage & dividend", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.ALGEBRA.name, chapterNumber = 5, title = "Probability", topics = "Sample space, events, classical probability P(A) = n(A)/n(S)", status = ChapterStatus.MASTERED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.ALGEBRA.name, chapterNumber = 6, title = "Statistics", topics = "Mean, median, mode, histogram, frequency polygon, pie diagram", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),

        // Mathematics Part 2 (Geometry)
        SyllabusChapterEntity(subjectCode = SubjectCode.GEOMETRY.name, chapterNumber = 1, title = "Similarity", topics = "BPT theorem, angle bisector, areas of similar triangles, AA/SAS/SSS tests", status = ChapterStatus.IN_PROGRESS.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.GEOMETRY.name, chapterNumber = 2, title = "Pythagoras Theorem", topics = "Geometric mean, Pythagoras proof, Apollonius theorem, triplets", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.GEOMETRY.name, chapterNumber = 3, title = "Circle", topics = "Tangent theorem, tangent segments, inscribed angle, cyclic quadrilateral", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.GEOMETRY.name, chapterNumber = 4, title = "Geometric Constructions", topics = "Similar triangle constructions, tangents from external/on-circle point", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.GEOMETRY.name, chapterNumber = 5, title = "Co-ordinate Geometry", topics = "Distance formula, section & midpoint formula, centroid, slope of line", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.GEOMETRY.name, chapterNumber = 6, title = "Trigonometry", topics = "Trigonometric identities, proofs, angles of elevation & depression", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.GEOMETRY.name, chapterNumber = 7, title = "Mensuration", topics = "Cylinder, cone, sphere, frustum, arc length & sector area", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),

        // Science & Technology Part 1
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_1.name, chapterNumber = 1, title = "Gravitation", topics = "Kepler's laws, universal law, free fall, g variation, escape velocity", status = ChapterStatus.IN_PROGRESS.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_1.name, chapterNumber = 2, title = "Periodic Classification of Elements", topics = "Dobereiner, Newlands, Mendeleev, modern periodic trends", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_1.name, chapterNumber = 3, title = "Chemical Reactions & Equations", topics = "Balancing, types of reactions, oxidation-reduction, corrosion & rancidity", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_1.name, chapterNumber = 4, title = "Effects of Electric Current", topics = "Joule's law, magnetic field, Fleming's rules, motor & generator", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_1.name, chapterNumber = 5, title = "Heat", topics = "Latent heat, regelation, anomalous behaviour of water, specific heat", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_1.name, chapterNumber = 6, title = "Refraction of Light", topics = "Snell's law, refractive index, dispersion, twinkling of stars", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_1.name, chapterNumber = 7, title = "Lenses", topics = "Ray diagrams, lens formula, magnification, eye defects & corrections", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_1.name, chapterNumber = 8, title = "Metallurgy", topics = "Reactivity series, ore concentration, extraction of aluminium, alloying", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_1.name, chapterNumber = 9, title = "Carbon Compounds", topics = "Hydrocarbons, functional groups, IUPAC naming, ethanol & ethanoic acid", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_1.name, chapterNumber = 10, title = "Space Missions", topics = "Orbits, satellite launch vehicles, Chandrayaan & Mangalyaan, escape speed", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 1),

        // Science & Technology Part 2
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_2.name, chapterNumber = 1, title = "Heredity & Evolution", topics = "Transcription, translation, translocation, evidences of evolution, Darwinism", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_2.name, chapterNumber = 2, title = "Life Processes in Living Organisms (Part 1)", topics = "Aerobic/anaerobic respiration, ATP, mitosis & meiosis stages", status = ChapterStatus.IN_PROGRESS.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_2.name, chapterNumber = 3, title = "Life Processes in Living Organisms (Part 2)", topics = "Asexual & sexual reproduction, flower anatomy, human reproductive system", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_2.name, chapterNumber = 4, title = "Environmental Management", topics = "Ecosystem balance, biodiversity conservation, hot spots, environmental acts", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_2.name, chapterNumber = 5, title = "Towards Green Energy", topics = "Thermal, nuclear, hydro, wind, solar PV & thermal power diagrams", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_2.name, chapterNumber = 6, title = "Animal Classification", topics = "Criteria for classification, non-chordate phyla & chordate classes", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_2.name, chapterNumber = 7, title = "Introduction to Microbiology", topics = "Dairy products, bio-fuels, microbial enzymes, sewage management", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_2.name, chapterNumber = 8, title = "Cell Biology & Biotechnology", topics = "Stem cells, organ transplantation, GM crops, DNA fingerprinting", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_2.name, chapterNumber = 9, title = "Social Health", topics = "Mental stress factors, cyber crimes, addiction control & de-addiction", status = ChapterStatus.MASTERED.name, priorityWeight = 1),
        SyllabusChapterEntity(subjectCode = SubjectCode.SCIENCE_2.name, chapterNumber = 10, title = "Disaster Management", topics = "Disaster types, first aid, mock drills, NDMA objectives & phases", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),

        // Languages & Social Studies
        SyllabusChapterEntity(subjectCode = SubjectCode.LANG_SS.name, chapterNumber = 1, title = "English (Kumarbharati)", topics = "Seen/unseen passages, poem appreciation, letter writing, speech, expansion of idea", status = ChapterStatus.IN_PROGRESS.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.LANG_SS.name, chapterNumber = 2, title = "Marathi (Aksharbharati)", topics = "Gadya, padya rasagrahan, sthoolvachan, vyakaran, patralekhan & nibandh", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.LANG_SS.name, chapterNumber = 3, title = "Hindi (Lokbharati)", topics = "Gadya, padya bhavarth, purak pathan, vyakaran, upyojit lekhan", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.LANG_SS.name, chapterNumber = 4, title = "History & Political Science", topics = "Historiography, Indian traditions, tourism, constitution, election & parties", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.LANG_SS.name, chapterNumber = 5, title = "Geography", topics = "India vs Brazil: physiography, climate, drainage, wildlife, economy & maps", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),

        // Practical & Oral Prep (Deadline: Jan 25, 2027)
        SyllabusChapterEntity(subjectCode = SubjectCode.PRACTICAL.name, chapterNumber = 1, title = "Science 1 Practical Journal", topics = "Complete all experiments, neat diagrams, readings, teacher sign-off", status = ChapterStatus.IN_PROGRESS.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.PRACTICAL.name, chapterNumber = 2, title = "Science 2 Practical Journal", topics = "Slide observations, specimen diagrams, index completion & certification", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.PRACTICAL.name, chapterNumber = 3, title = "Mathematics Practicals (Part 1 & 2)", topics = "Algebra/Geometry activity sheets, graph plotting, viva formula prep", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 3),
        SyllabusChapterEntity(subjectCode = SubjectCode.PRACTICAL.name, chapterNumber = 4, title = "Language Orals (Eng / Mar / Hin)", topics = "Listening comprehension, reading aloud fluency & conversation prep", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2),
        SyllabusChapterEntity(subjectCode = SubjectCode.PRACTICAL.name, chapterNumber = 5, title = "Internal Assignments & Projects", topics = "History/Pol Sci & Geography internal projects, neat cover & bibliography", status = ChapterStatus.UNEXPLORED.name, priorityWeight = 2)
    )

    fun scheduleBlocks(): List<ScheduleBlockEntity> {
        val presets = mapOf(
            5 to ("Morning Recon: Formulas & Theorems" to "ALG/GEO"),
            6 to ("Deep Math Drilling (PYQs)" to "ALGEBRA"),
            7 to ("PT, Breakfast & Gear Check" to "RECOVERY"),
            8 to ("Science 1 Concept Sweep" to "SCI-1"),
            9 to ("Balanced Equations & Numericals" to "SCI-1"),
            10 to ("Science 2 Diagrams & Definitions" to "SCI-2"),
            11 to ("Tactical Break / Active Recall" to "RECON"),
            12 to ("Language Writing Skills Practice" to "LANG"),
            13 to ("Lunch & Brief Rest" to "RECOVERY"),
            14 to ("Full Board Paper Simulation (Slot A)" to "MOCK"),
            15 to ("Full Board Paper Simulation (Slot B)" to "MOCK"),
            16 to ("Paper Audit & Mistake Logging" to "DEBRIEF"),
            17 to ("Practical Journal & Oral Prep" to "PRAC"),
            18 to ("Social Studies Map & Timeline Drill" to "HIST/GEO"),
            19 to ("Evening Walk & Mental Reset" to "RECOVERY"),
            20 to ("Geometry Proofs & Constructions" to "GEOMETRY"),
            21 to ("Dinner & Red Alert Flash Review" to "ALERTS"),
            22 to ("Tomorrow's Mission Briefing" to "OPS"),
            23 to ("Lights Out — Sleep Protocol" to "REST")
        )
        return (0..23).map { hour ->
            val start = String.format("%02d:00", hour)
            val end = String.format("%02d:00", (hour + 1) % 24)
            val preset = presets[hour] ?: ("Standby / Rest Protocol" to "REST")
            ScheduleBlockEntity(
                hourIndex = hour,
                timeLabel = "$start - $end",
                missionTitle = preset.first,
                subjectTag = preset.second,
                isExecuted = false
            )
        }
    }

    fun stickyNotes(): List<StickyNoteEntity> = listOf(
        StickyNoteEntity(
            zone = StickyZone.RED_ALERT.name,
            subjectCode = SubjectCode.SCIENCE_1.name,
            title = "Fleming's Left vs Right Hand Rule",
            body = "Keep mixing up motor (Left) vs generator (Right). Practice thumb/forefinger/middle diagrams 5x before mock."
        ),
        StickyNoteEntity(
            zone = StickyZone.RED_ALERT.name,
            subjectCode = SubjectCode.GEOMETRY.name,
            title = "BPT & Apollonius Theorem Proofs",
            body = "Revise exact construction steps and 'Given / To Prove / Proof' structure for 4-mark board questions."
        ),
        StickyNoteEntity(
            zone = StickyZone.AMBER_INTEL.name,
            subjectCode = SubjectCode.ALGEBRA.name,
            title = "Solve 2023–2026 Board PYQs",
            body = "Timed 2-hour sprint covering Cramer's rule and Statistics pie chart problems."
        ),
        StickyNoteEntity(
            zone = StickyZone.AMBER_INTEL.name,
            subjectCode = SubjectCode.PRACTICAL.name,
            title = "Complete Sci-1 Journal Sign-Off",
            body = "Finish refractive index reading table and draw neat pencil ray diagrams before Jan 25."
        ),
        StickyNoteEntity(
            zone = StickyZone.GREEN_CLEARED.name,
            subjectCode = SubjectCode.ALGEBRA.name,
            title = "Probability Formula Sheet",
            body = "Card, dice, and coin sample spaces fully verified with zero errors."
        )
    )

    fun strategyItems(): List<StrategyItemEntity> = listOf(
        // Science
        StrategyItemEntity(category = "Science", ruleTitle = "Highlight Core Keywords", ruleDetail = "Underline scientific terms, laws, and SI units cleanly with pencil so examiners spot points instantly."),
        StrategyItemEntity(category = "Science", ruleTitle = "Neat Labeled Pencil Diagrams", ruleDetail = "Use sharp pencil only, draw a clean margin box, and place all label arrows parallel on the right side."),
        StrategyItemEntity(category = "Science", ruleTitle = "Balanced Equations with States", ruleDetail = "Always balance atoms and mark physical states: (s), (l), (g), (aq) plus heat/catalyst arrows."),
        StrategyItemEntity(category = "Science", ruleTitle = "Distinguish Between in Tables", ruleDetail = "Write minimum 2–4 point-to-point comparisons in a two-column ruled table for full marks."),

        // Algebra & Geometry
        StrategyItemEntity(category = "Algebra & Geometry", ruleTitle = "Given / To Find / Solution Format", ruleDetail = "Begin every word problem and proof with explicit Given, To Find / To Prove, and Construction lines."),
        StrategyItemEntity(category = "Algebra & Geometry", ruleTitle = "Box Every Formula & Final Answer", ruleDetail = "Draw a neat rectangular box around applied formulas and final answers with exact units (cm², ₹, m)."),
        StrategyItemEntity(category = "Algebra & Geometry", ruleTitle = "Step-Wise Justification", ruleDetail = "Never skip algebraic signs or geometric reasons (e.g., 'alternate angles', 'cyclic quadrilateral')."),
        StrategyItemEntity(category = "Algebra & Geometry", ruleTitle = "Scale on Graphs & Pie Charts", ruleDetail = "Always state X-axis and Y-axis scales at the top-right corner of graph paper."),

        // Languages
        StrategyItemEntity(category = "Languages", ruleTitle = "Letter Writing Format Check", ruleDetail = "Keep left-aligned block format: Sender address, Date, Receiver block, Subject, Salutation, Body, Sign-off."),
        StrategyItemEntity(category = "Languages", ruleTitle = "Expansion of Idea Structure", ruleDetail = "Write Title, 3 crisp paragraphs (Intro meaning, Real-life example, Moral/Conclusion)."),
        StrategyItemEntity(category = "Languages", ruleTitle = "Poem Appreciation Rubric", ruleDetail = "Cover Title, Poet, Rhyme Scheme, Figures of Speech, and Central Theme in bulleted/labeled blocks."),
        StrategyItemEntity(category = "Languages", ruleTitle = "Fresh Page for New Questions", ruleDetail = "Start every main question (Q.1, Q.2, Q.3...) cleanly on a new page with double-underlined headings.")
    )

    fun radarTracks(): List<RadarTrackEntity> = listOf(
        RadarTrackEntity(
            callsign = "TRK-01",
            title = "Jan 25 Practicals & Viva Readiness",
            subjectCode = SubjectCode.PRACTICAL.name,
            threatLevel = RadarThreatLevel.CRITICAL.name,
            angleDeg = 330f,
            notes = "Science 1 & 2 journals, Math activities, language reading tests.",
            pingCount = 3
        ),
        RadarTrackEntity(
            callsign = "TRK-02",
            title = "IUPAC Carbon Compounds Naming",
            subjectCode = SubjectCode.SCIENCE_1.name,
            threatLevel = RadarThreatLevel.HIGH.name,
            angleDeg = 148f,
            notes = "Practice functional groups: aldehyde, ketone, carboxylic acid.",
            pingCount = 2
        ),
        RadarTrackEntity(
            callsign = "TRK-03",
            title = "Trigonometry Proof Set 6.1",
            subjectCode = SubjectCode.GEOMETRY.name,
            threatLevel = RadarThreatLevel.HIGH.name,
            angleDeg = 94f,
            notes = "Solve 12 identity proofs without looking at digest.",
            pingCount = 1
        ),
        RadarTrackEntity(
            callsign = "TRK-04",
            title = "Brazil vs India Map Plotting",
            subjectCode = SubjectCode.LANG_SS.name,
            threatLevel = RadarThreatLevel.MODERATE.name,
            angleDeg = 272f,
            notes = "River basins, coastal states, population density zones.",
            pingCount = 1
        )
    )
}
