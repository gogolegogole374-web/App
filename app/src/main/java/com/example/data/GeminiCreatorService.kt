package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.ConceptStatus
import com.example.model.DoctorAuditResult
import com.example.model.HookIdea
import com.example.model.ThumbnailConcept
import com.example.model.TitleIdea
import com.example.model.TrendTopic
import com.example.model.ViralConcept
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiCreatorService"
private const val MODEL_TEXT = "gemini-3.8-flash"
private const val MODEL_IMAGE = "gemini-nano-banana-2.1"
private const val AI_TIMEOUT_MS = 60_000L

class GeminiCreatorService {

    private val trendSchema = Schema.obj(
        properties = mapOf(
            "trends" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Catchy trending video topic angle"),
                        "angle" to Schema.string(description = "Specific content framing or unique spin"),
                        "momentumScore" to Schema.integer(description = "Viral momentum score from 1 to 100"),
                        "velocityLabel" to Schema.string(description = "Short velocity badge like Surging, Breakout, or Rising"),
                        "viralReason" to Schema.string(description = "Why viewers are clicking and sharing this right now"),
                        "audienceTrigger" to Schema.string(description = "Psychological hook trigger like Curiosity, FOMO, or Contrarian")
                    )
                ),
                description = "4 trending video topic opportunities"
            )
        )
    )

    private val conceptSchema = Schema.obj(
        properties = mapOf(
            "viralScore" to Schema.integer(description = "Overall viral potential score from 1 to 100"),
            "hooks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.string(description = "Hook archetype e.g. Pattern Interrupt, Curiosity Gap, Contrarian"),
                        "spokenLine" to Schema.string(description = "Exact first 3-second spoken opening line"),
                        "visualCue" to Schema.string(description = "Opening camera/B-roll/editing instruction for seconds 0-3"),
                        "retentionScore" to Schema.integer(description = "Estimated 3-second hold score 1-100")
                    )
                ),
                description = "5 high-retention script hooks"
            ),
            "titles" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "High-CTR viral video title"),
                        "ctrTrigger" to Schema.string(description = "Primary click psychology trigger"),
                        "predictedCtr" to Schema.integer(description = "Estimated CTR strength score 1-100")
                    )
                ),
                description = "5 viral title candidates"
            ),
            "thumbnailConcepts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "conceptName" to Schema.string(description = "Short concept name"),
                        "composition" to Schema.string(description = "Exact subject pose, framing, foreground, and background layout"),
                        "overlayText" to Schema.string(description = "2 to 4 punchy words for thumbnail text"),
                        "colorHexes" to Schema.array(
                            items = Schema.string(),
                            description = "3 hex color codes like #FF3B5C for high contrast"
                        ),
                        "eyeTrackTip" to Schema.string(description = "Visual hierarchy and mobile legibility tip")
                    )
                ),
                description = "3 high-converting thumbnail design concepts"
            ),
            "scriptOutline" to Schema.string(description = "Concise 3-act retention script blueprint: Hook (0-5s), Tension & Value Escalation, Payoff & CTA")
        )
    )

    private val doctorSchema = Schema.obj(
        properties = mapOf(
            "readinessScore" to Schema.integer(description = "Overall viral readiness score 1 to 100"),
            "verdict" to Schema.string(description = "Crisp 1-2 sentence diagnostic verdict"),
            "strengths" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 things already working well"
            ),
            "risks" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 retention drop-off or low-CTR risks"
            ),
            "upgradedHooks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.string(),
                        "spokenLine" to Schema.string(),
                        "visualCue" to Schema.string(),
                        "retentionScore" to Schema.integer()
                    )
                ),
                description = "3 stronger rewritten hooks"
            ),
            "upgradedTitles" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "ctrTrigger" to Schema.string(),
                        "predictedCtr" to Schema.integer()
                    )
                ),
                description = "3 upgraded high-CTR titles"
            ),
            "thumbnailAdvice" to Schema.string(description = "Actionable visual & thumbnail improvement advice")
        )
    )

    private val trendModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_TEXT,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = trendSchema
            }
        )
    }

    private val conceptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_TEXT,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = conceptSchema
            }
        )
    }

    private val doctorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_TEXT,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = doctorSchema
            }
        )
    }

    private val thumbnailImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_IMAGE,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    suspend fun analyzeTrendingTopics(
        niche: String,
        platform: String,
        seedKeyword: String
    ): List<TrendTopic> {
        val keywordLine = if (seedKeyword.isNotBlank()) {
            "Focus around this creator seed keyword/theme: \"$seedKeyword\"."
        } else {
            "Surface the freshest high-velocity content angles in this niche right now."
        }

        val prompt = """
            You are an elite viral video strategist for $platform creators.
            Analyze emerging audience attention patterns in the "$niche" niche.
            $keywordLine
            Return 4 distinct, non-generic trending video topic angles with high click-through and share potential.
            Keep titles sharp, authentic, and tailored to $platform pacing.
        """.trimIndent()

        val jsonText = executeJsonCall(trendModel::generateContent, prompt)
        val root = JSONObject(jsonText)
        val array = root.optJSONArray("trends") ?: JSONArray()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    TrendTopic(
                        title = obj.optString("title"),
                        angle = obj.optString("angle"),
                        momentumScore = obj.optInt("momentumScore", 80).coerceIn(1, 100),
                        velocityLabel = obj.optString("velocityLabel", "Rising"),
                        viralReason = obj.optString("viralReason"),
                        audienceTrigger = obj.optString("audienceTrigger", "Curiosity")
                    )
                )
            }
        }
    }

    suspend fun generateViralConcept(
        topic: String,
        niche: String,
        platform: String,
        tone: String,
        audienceNotes: String
    ): ViralConcept {
        val audienceLine = if (audienceNotes.isNotBlank()) {
            "Target audience context: $audienceNotes"
        } else {
            "Target audience: ambitious viewers scrolling $platform feeds."
        }

        val prompt = """
            You are a top-1% YouTube, TikTok, and Reels creative director.
            Build a complete viral production package for:
            - Topic: "$topic"
            - Niche: "$niche"
            - Platform: "$platform"
            - Tone/Style: "$tone"
            - $audienceLine

            Requirements:
            1. 5 script hooks using varied archetypes (Pattern Interrupt, Curiosity Gap, Contrarian Take, Story Open, Stakes/Data Shock). Each spokenLine must hit within 3 seconds and include a concrete visualCue.
            2. 5 viral video titles under 62 characters optimized for CTR without cheap clickbait.
            3. 3 distinct thumbnail design concepts with crisp 2-4 word overlayText, clear composition, 3 valid #RRGGBB hex codes, and eye-tracking mobile legibility advice.
            4. A punchy 3-act retention scriptOutline tailored to $platform.
        """.trimIndent()

        val jsonText = executeJsonCall(conceptModel::generateContent, prompt)
        val root = JSONObject(jsonText)

        val hooks = parseHooks(root.optJSONArray("hooks"))
        val titles = parseTitles(root.optJSONArray("titles"))
        val thumbnails = parseThumbnails(root.optJSONArray("thumbnailConcepts"))

        return ViralConcept(
            topic = topic,
            niche = niche,
            platform = platform,
            tone = tone,
            status = ConceptStatus.IDEA.name,
            viralScore = root.optInt("viralScore", 85).coerceIn(1, 100).toLong(),
            selectedHook = hooks.firstOrNull()?.spokenLine.orEmpty(),
            selectedTitle = titles.firstOrNull()?.title.orEmpty(),
            hooks = hooks,
            titles = titles,
            thumbnailConcepts = thumbnails,
            scriptOutline = root.optString("scriptOutline")
        )
    }

    suspend fun auditDraft(
        draftHook: String,
        draftTitle: String,
        niche: String,
        platform: String,
        thumbnailBitmap: Bitmap?
    ): DoctorAuditResult {
        val promptText = """
            You are a brutal yet constructive viral retention & CTR doctor for $platform creators in the "$niche" niche.
            Audit this creator draft:
            - Draft Title: "${draftTitle.ifBlank { "(Not provided)" }}"
            - Draft Hook (first 3-5 seconds): "${draftHook.ifBlank { "(Not provided)" }}"
            ${if (thumbnailBitmap != null) "- A draft thumbnail image is attached. Critique its mobile legibility, focal clarity, emotion, and contrast." else ""}

            Provide an honest readinessScore (1-100), concise verdict, specific strengths, drop-off/CTR risks, 3 upgraded hooks, 3 upgraded titles, and actionable thumbnailAdvice.
        """.trimIndent()

        val jsonText = try {
            withTimeout(AI_TIMEOUT_MS) {
                val response = if (thumbnailBitmap != null) {
                    val scaled = scaleBitmapIfNeeded(thumbnailBitmap, maxDim = 1024)
                    doctorModel.generateContent(
                        content {
                            image(scaled)
                            text(promptText)
                        }
                    )
                } else {
                    doctorModel.generateContent(promptText)
                }
                response.text ?: throw IllegalStateException("Gemini returned an empty response.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Draft audit timed out", e)
            throw IllegalStateException("Analysis timed out after 60 seconds. Please try again.", e)
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Quota exceeded during draft audit", e)
            throw IllegalStateException("AI quota limit reached. Please try again shortly.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Draft audit failed", e)
            throw e
        }

        val root = JSONObject(jsonText)
        return DoctorAuditResult(
            readinessScore = root.optInt("readinessScore", 70).coerceIn(1, 100),
            verdict = root.optString("verdict"),
            strengths = parseStringArray(root.optJSONArray("strengths")),
            risks = parseStringArray(root.optJSONArray("risks")),
            upgradedHooks = parseHooks(root.optJSONArray("upgradedHooks")),
            upgradedTitles = parseTitles(root.optJSONArray("upgradedTitles")),
            thumbnailAdvice = root.optString("thumbnailAdvice")
        )
    }

    suspend fun generateThumbnailPreview(
        topic: String,
        concept: ThumbnailConcept
    ): Bitmap {
        val paletteDesc = concept.colorHexes.take(3).joinToString(", ").ifBlank { "#FF3B5C, #14121B, #FFB020" }
        val prompt = """
            Create a bold, high-CTR 16:9 YouTube video thumbnail visual concept for "$topic".
            Visual composition: ${concept.composition}.
            Color palette emphasis: $paletteDesc.
            Style: ultra crisp, dramatic studio lighting, strong depth separation, focal clarity optimized for mobile feeds.
            Include subtle space for the short headline "${concept.overlayText}" or clean dramatic visual storytelling without messy small text.
        """.trimIndent()

        return try {
            withTimeout(AI_TIMEOUT_MS) {
                val response = thumbnailImageModel.generateContent(prompt)
                val imagePart = response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                imagePart?.image
                    ?: throw IllegalStateException("No thumbnail image was returned by the model.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Thumbnail generation timed out", e)
            throw IllegalStateException("Thumbnail generation timed out after 60 seconds.", e)
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Thumbnail generation quota exceeded", e)
            throw IllegalStateException("Image generation quota exceeded or requires Firebase Blaze plan.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Thumbnail generation failed", e)
            throw e
        }
    }

    private suspend fun executeJsonCall(
        call: suspend (String) -> com.google.firebase.ai.type.GenerateContentResponse,
        prompt: String
    ): String {
        return try {
            withTimeout(AI_TIMEOUT_MS) {
                val response = call(prompt)
                val text = response.text
                if (text.isNullOrBlank()) {
                    throw IllegalStateException("Gemini returned an empty response.")
                }
                text
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini generation timed out", e)
            throw IllegalStateException("Generation timed out after 60 seconds. Please try again.", e)
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Gemini quota exceeded", e)
            throw IllegalStateException("AI quota limit reached. Please try again shortly.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini generation failed", e)
            throw e
        }
    }

    private fun parseHooks(array: JSONArray?): List<HookIdea> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    HookIdea(
                        category = obj.optString("category", "Hook"),
                        spokenLine = obj.optString("spokenLine"),
                        visualCue = obj.optString("visualCue"),
                        retentionScore = obj.optInt("retentionScore", 82).coerceIn(1, 100).toLong()
                    )
                )
            }
        }
    }

    private fun parseTitles(array: JSONArray?): List<TitleIdea> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    TitleIdea(
                        title = obj.optString("title"),
                        ctrTrigger = obj.optString("ctrTrigger", "Curiosity"),
                        predictedCtr = obj.optInt("predictedCtr", 84).coerceIn(1, 100).toLong()
                    )
                )
            }
        }
    }

    private fun parseThumbnails(array: JSONArray?): List<ThumbnailConcept> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    ThumbnailConcept(
                        conceptName = obj.optString("conceptName", "Concept ${i + 1}"),
                        composition = obj.optString("composition"),
                        overlayText = obj.optString("overlayText"),
                        colorHexes = parseStringArray(obj.optJSONArray("colorHexes")),
                        eyeTrackTip = obj.optString("eyeTrackTip")
                    )
                )
            }
        }
    }

    private fun parseStringArray(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i)
                if (value.isNotBlank()) add(value)
            }
        }
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxOf(width, height).toFloat()
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
