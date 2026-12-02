package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ConceptStatus(val label: String) {
    IDEA("Idea"),
    SCRIPTING("Scripting"),
    FILMING("Filming"),
    PUBLISHED("Published");

    companion object {
        fun fromRaw(raw: String?): ConceptStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IDEA
    }
}

@Keep
@IgnoreExtraProperties
data class HookIdea(
    val category: String = "",
    val spokenLine: String = "",
    val visualCue: String = "",
    val retentionScore: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class TitleIdea(
    val title: String = "",
    val ctrTrigger: String = "",
    val predictedCtr: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class ThumbnailConcept(
    val conceptName: String = "",
    val composition: String = "",
    val overlayText: String = "",
    val colorHexes: List<String> = emptyList(),
    val eyeTrackTip: String = ""
)

@Keep
@IgnoreExtraProperties
data class ViralConcept(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val niche: String = "",
    val platform: String = "",
    val tone: String = "",
    val status: String = ConceptStatus.IDEA.name,
    val notes: String = "",
    val viralScore: Long = 0L,
    val selectedHook: String = "",
    val selectedTitle: String = "",
    val hooks: List<HookIdea> = emptyList(),
    val titles: List<TitleIdea> = emptyList(),
    val thumbnailConcepts: List<ThumbnailConcept> = emptyList(),
    val scriptOutline: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class TrendTopic(
    val title: String,
    val angle: String,
    val momentumScore: Int,
    val velocityLabel: String,
    val viralReason: String,
    val audienceTrigger: String
)

data class DoctorAuditResult(
    val readinessScore: Int,
    val verdict: String,
    val strengths: List<String>,
    val risks: List<String>,
    val upgradedHooks: List<HookIdea>,
    val upgradedTitles: List<TitleIdea>,
    val thumbnailAdvice: String
)

object CreatorPresets {
    val niches = listOf(
        "Tech & AI",
        "Finance & Business",
        "Fitness & Health",
        "Creator Economy",
        "Gaming",
        "Cooking & Food",
        "Travel & Lifestyle",
        "Education & Science"
    )

    val platforms = listOf(
        "YouTube Long",
        "YouTube Shorts",
        "TikTok",
        "Instagram Reels"
    )

    val tones = listOf(
        "High-Energy",
        "Contrarian",
        "Storytelling",
        "Analytical",
        "Cinematic"
    )
}
