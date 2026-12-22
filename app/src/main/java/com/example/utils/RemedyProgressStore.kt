package com.example.utils

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SaralUpayItem(
    val id: String,
    val categoryKey: String, // "morning", "evening", "family"
    val titleEn: String,
    val titleHi: String,
    val subtitleEn: String,
    val subtitleHi: String,
    val durationEn: String,
    val durationHi: String,
    val whyItHelpsEn: String,
    val whyItHelpsHi: String,
    val stepsEn: List<String>,
    val stepsHi: List<String>
)

object SaralUpayCatalog {
    val items: List<SaralUpayItem> = listOf(
        SaralUpayItem(
            id = "upay_surya_arghya",
            categoryKey = "morning",
            titleEn = "Surya Arghya Offering",
            titleHi = "सूर्य अर्घ्य साधना",
            subtitleEn = "Offer clean water facing east at sunrise for clarity and steady energy.",
            subtitleHi = "प्रातः पूर्व दिशा की ओर तांबे के लोटे से सूर्य को जल अर्पित करें।",
            durationEn = "5 min",
            durationHi = "5 मिनट",
            whyItHelpsEn = "Beginning the day in morning sunlight helps settle restlessness, build quiet discipline, and anchor your intentions before daily demands begin.",
            whyItHelpsHi = "प्रातःकालीन सूर्य प्रकाश के साथ दिन की शुरुआत करने से मन की चंचलता शांत होती है और सकारात्मक संकल्प दृढ़ होता है।",
            stepsEn = listOf(
                "Fill a clean copper or brass vessel with fresh water.",
                "Stand facing east in morning sunlight on a calm balcony or courtyard.",
                "Pour the water slowly in a steady stream while remembering gratitude.",
                "Pause for three quiet breaths before starting your day."
            ),
            stepsHi = listOf(
                "तांबे या पीतल के स्वच्छ लोटे में ताजा जल भरें।",
                "सुबह पूर्व दिशा की ओर मुख करके शांत स्थान पर खड़े हों।",
                "कृतज्ञता के भाव से धीरे-धीरे जल की धार अर्पित करें।",
                "तीन शांत श्वास लेकर दिन के कार्य आरंभ करें।"
            )
        ),
        SaralUpayItem(
            id = "upay_tulsi_water",
            categoryKey = "morning",
            titleEn = "Tulsi Water & Quiet Greeting",
            titleHi = "तुलसी पूजन एवं जल",
            subtitleEn = "Water the home Tulsi plant mindfully before opening your phone.",
            subtitleHi = "फोन देखने से पहले शांति से घर के तुलसी पौधे को जल दें।",
            durationEn = "3 min",
            durationHi = "3 मिनट",
            whyItHelpsEn = "Tending a living sacred plant first thing in the morning fosters steadiness, patience, and a grounded household rhythm.",
            whyItHelpsHi = "दिन की शुरुआत में तुलसी की सेवा करने से घर में शांति, धैर्य और सात्विक दिनचर्या का अनुभव होता है।",
            stepsEn = listOf(
                "Take a small cup of clean water after washing your face.",
                "Offer water gently at the base of the Tulsi plant without rushing.",
                "Bow calmly and wish well-being for every member of your home."
            ),
            stepsHi = listOf(
                "मुख-शुद्धि के बाद एक छोटे पात्र में स्वच्छ जल लें।",
                "जल्दबाजी के बिना तुलसी की जड़ में धीरे से जल चढ़ाएं।",
                "शांत मन से पूरे परिवार के मंगल की कामना करें।"
            )
        ),
        SaralUpayItem(
            id = "upay_sandhya_deepam",
            categoryKey = "evening",
            titleEn = "Sandhya Cow Ghee Deepam",
            titleHi = "संध्या गो-घी दीपक",
            subtitleEn = "Light a small diya at dusk to mark the transition from work to rest.",
            subtitleHi = "सूर्यास्त के समय शांत भाव से छोटा दीपक प्रज्वलित करें।",
            durationEn = "5 min",
            durationHi = "5 मिनट",
            whyItHelpsEn = "A quiet evening lamp creates a gentle visual boundary between daytime tension and restful family time.",
            whyItHelpsHi = "संध्या का दीपक दिन भर के तनाव और शाम की विश्राम बेला के बीच एक शांत सीमा रेखा बनाता है।",
            stepsEn = listOf(
                "Clean a small earthen or brass diya and place a cotton wick.",
                "Fill with a spoon of pure ghee or sesame oil.",
                "Light the lamp near your home altar or entrance around sunset.",
                "Sit quietly for two minutes letting your shoulders relax."
            ),
            stepsHi = listOf(
                "एक स्वच्छ मिट्टी या पीतल के दीपक में रुई की बाती रखें।",
                "उसमें थोड़ा शुद्ध घी या तिल का तेल डालें।",
                "सूर्यास्त के आसपास घर के पूजा स्थान पर दीपक जलाएं।",
                "दो मिनट शांत बैठकर कंधों और मन को विश्राम दें।"
            )
        ),
        SaralUpayItem(
            id = "upay_mantra_pause",
            categoryKey = "evening",
            titleEn = "11-Breath Peace Chanting",
            titleHi = "11 श्वास शांति जप",
            subtitleEn = "Repeat a calming mantra eleven times before dinner or sleep.",
            subtitleHi = "रात्रि भोजन या विश्राम से पूर्व ग्यारह बार शांति मंत्र दोहराएं।",
            durationEn = "6 min",
            durationHi = "6 मिनट",
            whyItHelpsEn = "Measured repetition slows racing thoughts and prepares the mind for deeper, calmer rest.",
            whyItHelpsHi = "लयबद्ध जप विचारों की गति को धीमा करता है और गहरी व शांत नींद में सहायता करता है।",
            stepsEn = listOf(
                "Sit comfortably with a straight spine and dimmed room lights.",
                "Inhale smoothly through the nose and exhale without force.",
                "Chant your chosen peace mantra or Om softly 11 times.",
                "Keep screens away for the next fifteen minutes."
            ),
            stepsHi = listOf(
                "हल्की रोशनी में रीढ़ सीधी रखकर आराम से बैठें।",
                "नाक से सहज श्वास लें और बिना प्रयास छोड़ें।",
                "धीमे स्वर में 11 बार अपने इष्ट मंत्र या ॐ का जप करें।",
                "अगले पंद्रह मिनट तक मोबाइल स्क्रीन से दूर रहें।"
            )
        ),
        SaralUpayItem(
            id = "upay_family_gratitude",
            categoryKey = "family",
            titleEn = "Shared Evening Gratitude",
            titleHi = "पारिवारिक कृतज्ञता संवाद",
            subtitleEn = "Share one calm sentence of appreciation with family members today.",
            subtitleHi = "आज परिवार के किसी सदस्य के प्रति एक शांत आभार वाक्य कहें।",
            durationEn = "5 min",
            durationHi = "5 मिनट",
            whyItHelpsEn = "Traditional family harmony begins with gentle speech and mutual acknowledgment before disagreements linger.",
            whyItHelpsHi = "गृह शांति की नींव मधुर वाणी और एक-दूसरे के योगदान को सम्मानपूर्वक स्वीकारने से पड़ती है।",
            stepsEn = listOf(
                "Choose a quiet moment together after evening tea or dinner.",
                "Put phones face down on the table.",
                "Thank one family member sincerely for a small effort they made today.",
                "Listen without interrupting if they wish to share something."
            ),
            stepsHi = listOf(
                "शाम की चाय या भोजन के बाद एक शांत समय चुनें।",
                "मेज पर सभी के फोन उल्टे रख दें।",
                "परिवार के किसी सदस्य के आज के छोटे प्रयास के लिए धन्यवाद दें।",
                "यदि वे कुछ साझा करें तो बिना टोके ध्यान से सुनें।"
            )
        ),
        SaralUpayItem(
            id = "upay_ancestors_remembrance",
            categoryKey = "family",
            titleEn = "Quiet Ancestor Remembrance",
            titleHi = "पितृ स्मरण एवं नमन",
            subtitleEn = "Offer silent gratitude to elders and ancestors who shaped your path.",
            subtitleHi = "अपने मार्ग को संवारने वाले बुजुर्गों व पूर्वजों को मौन नमन करें।",
            durationEn = "4 min",
            durationHi = "4 मिनट",
            whyItHelpsEn = "Honoring ancestors with warmth rather than fear strengthens belonging, steadiness, and respect across generations.",
            whyItHelpsHi = "भय के बिना प्रेम और आदर से पूर्वजों को याद करने से परिवार में जुड़ाव और स्थिरता बढ़ती है।",
            stepsEn = listOf(
                "Sit calmly and bring to mind parents, grandparents, and elders.",
                "Recall one good value or lesson they passed on to you.",
                "Offer a silent prayer of thanks and commit to carrying that goodness forward."
            ),
            stepsHi = listOf(
                "शांत बैठकर माता-पिता, दादा-दादी और पूर्वजों का स्मरण करें।",
                "उनसे मिली किसी एक अच्छी सीख या संस्कार को याद करें।",
                "मौन आभार व्यक्त करें और उस अच्छाई को आगे बढ़ाने का संकल्प लें।"
            )
        )
    )
}

/**
 * Persists daily Saral Upay checklist completion across Home and Remedies tabs.
 * Client-only daily preference scoped by date so it resets cleanly each morning.
 */
object RemedyProgressStore {
    private const val PREFS_NAME = "devbhasha_saral_upay_prefs"
    private const val KEY_DATE = "completed_date"
    private const val KEY_IDS = "completed_ids"

    private val _completedIds = MutableStateFlow<Set<String>>(emptySet())
    val completedIds: StateFlow<Set<String>> = _completedIds.asStateFlow()

    @Volatile
    private var loadedForDate: String = ""

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun ensureLoaded(context: Context) {
        val today = todayKey()
        if (loadedForDate == today) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedDate = prefs.getString(KEY_DATE, "").orEmpty()
        val ids = if (savedDate == today) {
            prefs.getStringSet(KEY_IDS, emptySet())?.toSet() ?: emptySet()
        } else {
            emptySet()
        }
        loadedForDate = today
        _completedIds.value = ids
    }

    fun toggle(context: Context, upayId: String) {
        ensureLoaded(context)
        val today = todayKey()
        val next = _completedIds.value.toMutableSet().apply {
            if (contains(upayId)) remove(upayId) else add(upayId)
        }.toSet()
        _completedIds.value = next
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_DATE, today)
            .putStringSet(KEY_IDS, next)
            .apply()
    }
}
