package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Populates a complete, realistic academic curriculum into Firestore (Course -> Subject ->
 * Sub-Subject -> Chapter -> Half-Yearly & Annual Classes w/ Links & Note Points, Timed MCQ Exams,
 * and Admin-authored Chapter Q&A).
 */
object StarterCurriculumSeeder {

    private const val SAMPLE_DIRECT_VIDEO = "https://media.w3.org/2010/05/sintel/trailer.mp4"
    private const val SAMPLE_DIRECT_VIDEO_ALT = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4"
    private const val SAMPLE_PDF_URL = "https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf"
    private const val SAMPLE_WEB_URL = "https://openstax.org/subjects/science"
    private const val SAMPLE_MATH_WEB_URL = "https://openstax.org/subjects/math"

    suspend fun seed(repo: EduWorldRepository): Result<String> {
        val uid = Firebase.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Admin must be signed in."))

        // 1. Free Course: Class 10 Science Mastery
        val sciId = repo.saveCourse(
            courseId = "course_sci_10",
            title = "Class 10 Science Mastery",
            category = "Science",
            description = "Structured Half-Yearly and Annual preparation across Physics, Chemistry, and Biology with classes, study note points, timed MCQ exams, and official chapter Q&A.",
            bannerKey = "science",
            subjectCount = 0,
            orderIndex = 0,
            isPaid = false
        ).getOrElse { return Result.failure(it) }

        val phyId = repo.saveSubject(
            courseId = sciId,
            subjectId = "subj_physics",
            title = "Physics",
            description = "Optics, electricity, and magnetic effects of current.",
            iconKey = "bolt",
            orderIndex = 0
        ).getOrElse { return Result.failure(it) }

        val opticsId = repo.saveSubSubject(
            courseId = sciId,
            subjectId = phyId,
            subSubjectId = "sub_optics",
            title = "Optics & Light",
            summary = "Reflection, spherical mirrors, refraction, and lenses.",
            orderIndex = 0
        ).getOrElse { return Result.failure(it) }

        val chLightId = repo.saveChapter(
            courseId = sciId,
            subjectId = phyId,
            subSubjectId = opticsId,
            chapterId = "ch_light_reflection",
            chapterNumber = 1,
            title = "Reflection & Spherical Mirrors",
            overview = "Master mirror formulas, ray diagrams, and sign conventions.",
            term = AcademicTerm.HALF_YEARLY
        ).getOrElse { return Result.failure(it) }

        val chLensesId = repo.saveChapter(
            courseId = sciId,
            subjectId = phyId,
            subSubjectId = opticsId,
            chapterId = "ch_lenses_refraction",
            chapterNumber = 2,
            title = "Refraction & Lenses",
            overview = "Snell's law, lens formula, and optical power for Annual exams.",
            term = AcademicTerm.ANNUAL
        ).getOrElse { return Result.failure(it) }

        repo.saveLesson(
            courseId = sciId, subjectId = phyId, subSubjectId = opticsId, chapterId = chLightId,
            lessonId = "les_reflection_intro",
            term = AcademicTerm.HALF_YEARLY,
            title = "Laws of Reflection & Spherical Mirrors",
            durationMinutes = 22,
            videoUrl = SAMPLE_DIRECT_VIDEO,
            summary = "Visual walkthrough of concave and convex mirror ray diagrams with sign conventions.",
            notesText = "",
            links = listOf(
                ClassLink("lnk_ref_vid", "Laws of Reflection Video Lecture", SAMPLE_DIRECT_VIDEO, ClassLinkType.VIDEO.storageKey),
                ClassLink("lnk_ref_pdf", "Ray Diagrams Revision Sheet (PDF)", SAMPLE_PDF_URL, ClassLinkType.PDF.storageKey),
                ClassLink("lnk_ref_web", "Interactive Physics Reference", SAMPLE_WEB_URL, ClassLinkType.WEB.storageKey)
            ),
            notePoints = listOf(
                "Angle of incidence (i) always equals angle of reflection (r) measured from the normal.",
                "The incident ray, reflected ray, and normal at the point of incidence all lie in the same plane.",
                "Mirror Formula: 1/f = 1/v + 1/u where f is focal length, v is image distance, and u is object distance.",
                "Magnification: m = h'/h = -v/u. Negative m indicates a real, inverted image.",
                "Convex mirrors always produce virtual, erect, diminished images with a wide field of view.",
                "Exam tip: Always label pole (P), focus (F), and center of curvature (C) clearly in ray diagrams."
            ),
            orderIndex = 0
        )
        repo.saveLesson(
            courseId = sciId, subjectId = phyId, subSubjectId = opticsId, chapterId = chLensesId,
            lessonId = "les_refraction_snell",
            term = AcademicTerm.ANNUAL,
            title = "Refraction Through Lenses & Snell's Law",
            durationMinutes = 26,
            videoUrl = SAMPLE_DIRECT_VIDEO_ALT,
            summary = "Complete Annual term breakdown of refractive index, lens formula, and optical power.",
            notesText = "",
            links = listOf(
                ClassLink("lnk_len_vid", "Refraction & Lens Power Class", SAMPLE_DIRECT_VIDEO_ALT, ClassLinkType.VIDEO.storageKey),
                ClassLink("lnk_len_pdf", "Lens Formula & Problems (PDF)", SAMPLE_PDF_URL, ClassLinkType.PDF.storageKey)
            ),
            notePoints = listOf(
                "Snell's Law: n = sin(i) / sin(r) defines the refractive index of the second medium.",
                "Lens Formula: 1/f = 1/v - 1/u (note the minus sign compared to mirrors).",
                "Power of a Lens: P = 1/f (in meters). SI unit is Diopter (D).",
                "Convex (converging) lenses have positive focal length and power; concave lenses have negative values."
            ),
            orderIndex = 0
        )

        repo.saveChapterQna(
            courseId = sciId, subjectId = phyId, subSubjectId = opticsId, chapterId = chLightId,
            qnaId = "qna_mirror_invert",
            term = AcademicTerm.HALF_YEARLY,
            question = "Why does a concave mirror invert images when the object is beyond the focus?",
            answer = "When an object sits beyond the focal point (F), reflected rays physically converge in front of the mirror and cross below the principal axis — forming a real, inverted image. Inside F, rays diverge and appear to meet behind the mirror, giving a virtual, upright, magnified image.",
            orderIndex = 0
        )
        repo.saveChapterQna(
            courseId = sciId, subjectId = phyId, subSubjectId = opticsId, chapterId = chLightId,
            qnaId = "qna_rear_view",
            term = AcademicTerm.HALF_YEARLY,
            question = "Why are convex mirrors preferred as vehicle rear-view mirrors?",
            answer = "Convex mirrors always produce erect, diminished images regardless of object distance, giving drivers a much wider field of view than a plane or concave mirror.",
            orderIndex = 1
        )
        repo.saveChapterQna(
            courseId = sciId, subjectId = phyId, subSubjectId = opticsId, chapterId = chLensesId,
            qnaId = "qna_lens_sign",
            term = AcademicTerm.ANNUAL,
            question = "What is the quickest rule for lens sign conventions in Annual exams?",
            answer = "Always measure distances from the optical center (O). Object distance (u) is always negative. Focal length (f) is positive for convex lenses and negative for concave lenses.",
            orderIndex = 0
        )

        repo.saveExam(
            courseId = sciId, subjectId = phyId, subSubjectId = opticsId, chapterId = chLightId,
            examId = "ex_hy_optics",
            term = AcademicTerm.HALF_YEARLY,
            title = "Half-Yearly Optics Practice Test",
            description = "Quick timed 3-question MCQ check on mirror reflection rules and formulas.",
            durationMinutes = 10,
            questions = listOf(
                McqQuestion(
                    prompt = "According to the first law of reflection, the angle of incidence equals:",
                    options = listOf("Angle of reflection", "Angle of refraction", "90 degrees", "Zero degrees"),
                    correctIndex = 0,
                    explanation = "For any reflecting surface, angle i = angle r measured from the normal."
                ),
                McqQuestion(
                    prompt = "Which mirror is commonly used as a rear-view mirror in vehicles?",
                    options = listOf("Concave mirror", "Convex mirror", "Plane mirror", "Parabolic mirror"),
                    correctIndex = 1,
                    explanation = "Convex mirrors always produce erect, diminished images with a wider field of view."
                ),
                McqQuestion(
                    prompt = "What is the correct mirror formula?",
                    options = listOf("1/f = 1/v - 1/u", "1/f = 1/v + 1/u", "f = u + v", "1/u = 1/f + 1/v"),
                    correctIndex = 1,
                    explanation = "The mirror formula relates focal length f, object distance u, and image distance v as 1/f = 1/v + 1/u."
                )
            )
        )

        repo.saveExam(
            courseId = sciId, subjectId = phyId, subSubjectId = opticsId, chapterId = chLensesId,
            examId = "ex_an_lenses",
            term = AcademicTerm.ANNUAL,
            title = "Annual Lenses & Refraction Mock",
            description = "Test your readiness on refractive index and lens power calculations.",
            durationMinutes = 12,
            questions = listOf(
                McqQuestion(
                    prompt = "What is the SI unit of power of a lens?",
                    options = listOf("Watt", "Diopter", "Meter", "Candela"),
                    correctIndex = 1,
                    explanation = "Power P = 1/f (in meters) is measured in Diopters (D)."
                ),
                McqQuestion(
                    prompt = "A lens with focal length +0.5 m has a power of:",
                    options = listOf("+0.5 D", "-2.0 D", "+2.0 D", "+5.0 D"),
                    correctIndex = 2,
                    explanation = "P = 1 / 0.5 = +2.0 Diopters (converging convex lens)."
                )
            )
        )

        val chemId = repo.saveSubject(
            courseId = sciId,
            subjectId = "subj_chemistry",
            title = "Chemistry",
            description = "Chemical reactions, acids, bases, and carbon compounds.",
            iconKey = "science",
            orderIndex = 1
        ).getOrElse { return Result.failure(it) }

        val chemSubId = repo.saveSubSubject(
            courseId = sciId,
            subjectId = chemId,
            subSubjectId = "sub_inorganic",
            title = "Reactions & Acids",
            summary = "Balanced equations, neutralization, and pH scale.",
            orderIndex = 0
        ).getOrElse { return Result.failure(it) }

        repo.saveChapter(
            courseId = sciId,
            subjectId = chemId,
            subSubjectId = chemSubId,
            chapterId = "ch_chemical_reactions",
            chapterNumber = 1,
            title = "Chemical Equations & Types",
            overview = "Combination, decomposition, displacement, and redox reactions."
        )

        // 2. Paid Course: Mathematics Foundations
        val mathId = repo.saveCourse(
            courseId = "course_math_10",
            title = "Mathematics Foundations",
            category = "Mathematics",
            description = "Build crystal-clear problem-solving skills in Algebra, Geometry, and Trigonometry for both school terms.",
            bannerKey = "math",
            subjectCount = 0,
            orderIndex = 1,
            isPaid = true,
            priceLabel = "$4.99",
            playProductId = "eduworld_math_foundations"
        ).getOrElse { return Result.failure(it) }

        val algId = repo.saveSubject(
            courseId = mathId,
            subjectId = "subj_algebra",
            title = "Algebra",
            description = "Polynomials, linear systems, and quadratic equations.",
            iconKey = "calculate",
            orderIndex = 0
        ).getOrElse { return Result.failure(it) }

        val quadSubId = repo.saveSubSubject(
            courseId = mathId,
            subjectId = algId,
            subSubjectId = "sub_quadratics",
            title = "Quadratic Equations",
            summary = "Factoring, completing the square, and discriminant analysis.",
            orderIndex = 0
        ).getOrElse { return Result.failure(it) }

        val chQuadId = repo.saveChapter(
            courseId = mathId,
            subjectId = algId,
            subSubjectId = quadSubId,
            chapterId = "ch_quadratic_basics",
            chapterNumber = 1,
            title = "Roots & Discriminant Formula",
            overview = "Identify real vs complex roots quickly using D = b² - 4ac."
        ).getOrElse { return Result.failure(it) }

        repo.saveLesson(
            courseId = mathId, subjectId = algId, subSubjectId = quadSubId, chapterId = chQuadId,
            lessonId = "les_quadratic_formula",
            term = AcademicTerm.HALF_YEARLY,
            title = "Solving Quadratics with the Formula",
            durationMinutes = 19,
            videoUrl = SAMPLE_DIRECT_VIDEO,
            summary = "Step-by-step derivations and speed shortcuts for board problems.",
            notesText = "",
            links = listOf(
                ClassLink("lnk_quad_vid", "Quadratic Formula Derivation", SAMPLE_DIRECT_VIDEO, ClassLinkType.VIDEO.storageKey),
                ClassLink("lnk_quad_pdf", "Discriminant Worksheet (PDF)", SAMPLE_PDF_URL, ClassLinkType.PDF.storageKey),
                ClassLink("lnk_quad_web", "Algebra Reference Guide", SAMPLE_MATH_WEB_URL, ClassLinkType.WEB.storageKey)
            ),
            notePoints = listOf(
                "Quadratic Formula: x = (-b ± √(b² - 4ac)) / 2a.",
                "Discriminant D = b² - 4ac determines the nature of the roots.",
                "If D > 0, the equation has two distinct real roots.",
                "If D = 0, the equation has two equal real roots (-b / 2a).",
                "If D < 0, the equation has no real roots."
            ),
            orderIndex = 0
        )

        // 3. Course: World Humanities & Writing
        repo.saveCourse(
            courseId = "course_humanities",
            title = "Humanities & Academic Writing",
            category = "Humanities",
            description = "Sharp reading comprehension, structured essay craft, and world history timelines.",
            bannerKey = "humanities",
            subjectCount = 0,
            orderIndex = 2,
            isPaid = false
        )

        return if (uid.isNotBlank()) Result.success("Starter curriculum loaded!")
        else Result.success("Starter curriculum loaded.")
    }
}
