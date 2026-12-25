package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.MissionThemeMode
import com.example.data.model.SubjectCode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "IntelAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class QuestionEvaluation(
    val qNumber: String,
    val awarded: Double,
    val maxMarks: Double,
    val status: String, // "FULL", "PARTIAL", "MISSED"
    val missingKeywords: String,
    val correction: String
)

data class BoardEvaluationResult(
    val marksAwarded: Double,
    val totalMarks: Double,
    val percentage: Int,
    val gradeVerdict: String,
    val examinerSummary: String,
    val presentationAudit: List<String>,
    val questionEvaluations: List<QuestionEvaluation>,
    val topFixes: List<String>
)

class IntelAiRepository {

    private val doubtSystemInstruction: Content = content {
        text(
            "You are ORACLE-X (also codenamed ASTRA-X in Space Mission mode), an elite, friendly, razor-sharp " +
                "Maharashtra State Board (SSC) Class 10 tutor and doubt solver. " +
                "Explain Algebra, Geometry, Science 1 & 2, English (Kumarbharati), Marathi (Aksharbharati), " +
                "Hindi (Lokbharati), History/Pol Sci, Geography, and Practicals/Orals accurately. " +
                "Keep answers structured, concise, exam-ready with: 1) Direct concept/answer, " +
                "2) Step-by-step derivation or balanced equation with physical states (s)/(l)/(g)/(aq), " +
                "3) Exact SSC Board presentation tip (boxed formula, units, keywords). " +
                "Never give vague filler."
        )
    }

    private val checkerSystemInstruction: Content = content {
        text(
            "You are a STRICT Maharashtra State Board (SSC) Class 10 Chief Examiner checking real handwritten " +
                "answer sheets against the attached question paper. Be fair yet uncompromising—deduct 0.5 or 1 mark " +
                "for missing SI units, unbalanced chemical equations, missing physical states (s/l/g/aq), " +
                "missing 'Given / To Find / To Prove', unboxed formulas, missing geometric justifications, " +
                "illegible labels on diagrams, or missing mandatory keywords. " +
                "If a question paper image is not attached, infer the questions strictly from what the student wrote. " +
                "Never invent marks beyond the requested total."
        )
    }

    private val evaluationSchema = Schema.obj(
        properties = mapOf(
            "marksAwarded" to Schema.double(description = "Total marks awarded out of totalMarks"),
            "totalMarks" to Schema.double(description = "Maximum marks for this paper or set of questions"),
            "gradeVerdict" to Schema.enumeration(
                values = listOf("DISTINCTION", "FIRST CLASS", "NEEDS DRILL", "CRITICAL"),
                description = "Overall strict board verdict"
            ),
            "examinerSummary" to Schema.string(description = "Concise chief examiner summary (2-3 sentences)"),
            "presentationAudit" to Schema.array(
                items = Schema.string(),
                description = "3-5 checks on diagrams, boxing formulas, units, Given/To Find, handwriting clarity"
            ),
            "questionEvaluations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "qNumber" to Schema.string(description = "Question label e.g. Q.1(A) or Q.2"),
                        "awarded" to Schema.double(description = "Marks awarded for this question"),
                        "maxMarks" to Schema.double(description = "Max marks for this question"),
                        "status" to Schema.enumeration(
                            values = listOf("FULL", "PARTIAL", "MISSED"),
                            description = "Scoring status"
                        ),
                        "missingKeywords" to Schema.string(description = "Exact keywords, steps, units, or reasons deducted for"),
                        "correction" to Schema.string(description = "Short model correction or board-ideal phrasing")
                    )
                ),
                description = "Question-by-question strict evaluation"
            ),
            "topFixes" to Schema.array(
                items = Schema.string(),
                description = "Top 3 actionable improvements to gain full board marks"
            )
        )
    )

    private fun createDoubtModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = doubtSystemInstruction
        )

    private fun createCheckerModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = evaluationSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = checkerSystemInstruction
        )

    private val primaryDoubtModel by lazy {
        createDoubtModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackDoubtModel by lazy {
        createDoubtModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryCheckerModel by lazy {
        createCheckerModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackCheckerModel by lazy {
        createCheckerModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamDoubtReply(
        history: List<Content>,
        userQuestion: String,
        attachedImage: Bitmap?,
        subject: SubjectCode,
        themeMode: MissionThemeMode,
        onDelta: (String) -> Unit
    ): String {
        val persona = if (themeMode == MissionThemeMode.SPACE_MISSION) "ASTRA-X" else "ORACLE-X"
        val framedText = "[$persona | Subject: ${subject.displayName}] $userQuestion"

        val promptContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(framedText)
        }

        return runWithFallback(primaryDoubtModel, fallbackDoubtModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onDelta(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun checkBoardPaper(
        subject: SubjectCode,
        totalMarks: Int,
        questionImages: List<Bitmap>,
        answerImages: List<Bitmap>,
        extraInstructions: String
    ): BoardEvaluationResult {
        require(answerImages.isNotEmpty()) { "Attach at least one answer sheet image to evaluate." }

        val prompt = content {
            text(
                "Evaluate this Maharashtra State Board (SSC) Class 10 ${subject.displayName} paper STRICTLY " +
                    "out of $totalMarks marks. " +
                    (if (extraInstructions.isNotBlank()) "Student note: $extraInstructions. " else "") +
                    "Question paper images count: ${questionImages.size}. Answer sheet images count: ${answerImages.size}."
            )
            questionImages.forEachIndexed { idx, bmp ->
                text("QUESTION PAPER PAGE ${idx + 1}:")
                image(bmp)
            }
            answerImages.forEachIndexed { idx, bmp ->
                text("STUDENT ANSWER SHEET PAGE ${idx + 1}:")
                image(bmp)
            }
        }

        val jsonString = runWithFallback(primaryCheckerModel, fallbackCheckerModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Examiner returned an empty evaluation. Please try clearer photos.")
        }

        val root = JSONObject(jsonString)
        val awarded = root.optDouble("marksAwarded", 0.0).coerceAtLeast(0.0)
        val max = root.optDouble("totalMarks", totalMarks.toDouble()).coerceAtLeast(1.0)
        val pct = ((awarded / max) * 100.0).toInt().coerceIn(0, 100)
        val verdict = root.optString("gradeVerdict", "NEEDS DRILL")
        val summary = root.optString("examinerSummary", "Evaluation complete.")

        val auditList = mutableListOf<String>()
        root.optJSONArray("presentationAudit")?.let { arr ->
            for (i in 0 until arr.length()) auditList.add(arr.getString(i))
        }

        val evals = mutableListOf<QuestionEvaluation>()
        root.optJSONArray("questionEvaluations")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                evals.add(
                    QuestionEvaluation(
                        qNumber = o.optString("qNumber", "Q.${i + 1}"),
                        awarded = o.optDouble("awarded", 0.0),
                        maxMarks = o.optDouble("maxMarks", 0.0),
                        status = o.optString("status", "PARTIAL"),
                        missingKeywords = o.optString("missingKeywords", ""),
                        correction = o.optString("correction", "")
                    )
                )
            }
        }

        val fixes = mutableListOf<String>()
        root.optJSONArray("topFixes")?.let { arr ->
            for (i in 0 until arr.length()) fixes.add(arr.getString(i))
        }

        return BoardEvaluationResult(
            marksAwarded = awarded,
            totalMarks = max,
            percentage = pct,
            gradeVerdict = verdict,
            examinerSummary = summary,
            presentationAudit = auditList,
            questionEvaluations = evals,
            topFixes = fixes
        )
    }
}
