package com.example.data

import com.example.ui.models.DreamSymbol
import com.example.ui.models.SwapnaSymbolCategory
import java.util.Locale

/**
 * Bundled offline Swapna Shastra symbol lookup repository.
 * Pure Kotlin, calm and grounded tone, zero network or Firestore dependencies.
 */
object SwapnaShastraRepository {

    val symbols: List<DreamSymbol> = listOf(
        DreamSymbol(
            id = "water_river",
            category = SwapnaSymbolCategory.NATURE,
            titleEn = "Water / River",
            titleHi = "जल / नदी",
            titleHiLatn = "Jal / Nadi",
            shortMeaningEn = "Traditional texts link flowing water with emotional movement, clarity, and natural change in daily life.",
            shortMeaningHi = "पारंपरिक मान्यता में बहता जल भावनाओं के प्रवाह, मन की स्पष्टता और जीवन में सहज बदलाव का संकेत माना जाता है।",
            shortMeaningHiLatn = "Paramparik vichar mein behta paani bhavnaon ke flow, mann ki clarity aur jeevan mein badlav ka sanket mana jata hai.",
            calmReflectionEn = "Pause and notice whether you feel ready to let go of a lingering worry and move forward steadily.",
            calmReflectionHi = "शांत होकर देखें कि क्या आप किसी पुरानी चिंता को छोड़कर सहजता से आगे बढ़ने के लिए तैयार हैं।",
            calmReflectionHiLatn = "Shant hokar sochein ki kya aap kisi purani chinta ko chhodkar aage badhne ke liye taiyar hain.",
            keywords = listOf("water", "river", "ganga", "stream", "lake", "pond", "ocean", "sea", "jal", "pani", "paani", "nadi", "jal", "जल", "पानी", "नदी", "गंगा", "तालाब", "समुद्र")
        ),
        DreamSymbol(
            id = "temple_mandir",
            category = SwapnaSymbolCategory.SACRED,
            titleEn = "Temple / Mandir",
            titleHi = "मंदिर / देवालय",
            titleHiLatn = "Mandir / Devalaya",
            shortMeaningEn = "A temple in dreams often reflects a longing for quiet refuge, inner grounding, and sincere focus.",
            shortMeaningHi = "सपने में मंदिर दिखना अक्सर मन की शांति, भीतर के ठहराव और सात्विक एकाग्रता की चाह को दर्शाता है।",
            shortMeaningHiLatn = "Sapne mein mandir dikhna aksar mann ki shanti, bheetar ke thehrav aur sadagi ki chah ko darshata hai.",
            calmReflectionEn = "Give yourself a few quiet minutes today to sit in stillness or offer a simple expression of gratitude.",
            calmReflectionHi = "आज कुछ शांत क्षण निकालकर मौन बैठें या मन ही मन कृतज्ञता व्यक्त करें।",
            calmReflectionHiLatn = "Aaj kuch shant pal nikaalkar maun baithein ya dil se dhanyawad vyakt karein.",
            keywords = listOf("temple", "mandir", "shrine", "deity", "puja", "pooja", "prayer", "darshan", "shiva", "krishna", "devi", "मंदिर", "देवालय", "पूजा", "दर्शन", "भगवान")
        ),
        DreamSymbol(
            id = "snake",
            category = SwapnaSymbolCategory.ANIMALS,
            titleEn = "Snake",
            titleHi = "सर्प / नाग",
            titleHiLatn = "Sarp / Naag",
            shortMeaningEn = "In Indian symbolism, a snake represents heightened awareness, transformation, and quiet vitality rather than harm.",
            shortMeaningHi = "भारतीय प्रतीकों में सर्प भय नहीं, बल्कि सजगता, आंतरिक परिवर्तन और शांत ऊर्जा का प्रतीक माना जाता है।",
            shortMeaningHiLatn = "Bharatiya prateekon mein saanp dar nahi, balki jagrukta, badlav aur shant urja ka sanket mana jata hai.",
            calmReflectionEn = "Reflect gently on what habit or mindset you may be outgrowing, and approach change with patience.",
            calmReflectionHi = "सहज भाव से देखें कि जीवन में कौन सा पुराना व्यवहार अब बदल रहा है और धैर्य रखें।",
            calmReflectionHiLatn = "Dhairya se dekhein ki jeevan mein kaun sa purana nazariya ya aadat ab badal rahi hai.",
            keywords = listOf("snake", "cobra", "serpent", "saanp", "saamp", "sanp", "sarp", "naag", "nag", "सांप", "सर्प", "नाग")
        ),
        DreamSymbol(
            id = "cow",
            category = SwapnaSymbolCategory.ANIMALS,
            titleEn = "Cow",
            titleHi = "गाय / धेनु",
            titleHiLatn = "Gaay / Dhenu",
            shortMeaningEn = "A cow traditionally symbolizes nourishment, patience, steady abundance, and gentle care for family.",
            shortMeaningHi = "गाय का स्वप्न पारंपरिक रूप से पोषण, धैर्य, संतोष और परिवार के प्रति कोमल देखभाल का संकेत माना जाता है।",
            shortMeaningHiLatn = "Gaay ka sapna paramparik roop se poshan, dhairya, santosh aur parivar ki care ka sanket mana jata hai.",
            calmReflectionEn = "Notice where kindness and steadiness can bring harmony into your home or daily routine.",
            calmReflectionHi = "देखें कि आज आपके घर और दिनचर्या में विनम्रता और संतुलन कैसे शांति ला सकते हैं।",
            calmReflectionHiLatn = "Dekhein ki aaj ghar aur routine mein namrata aur santulan kaise shanti la sakte hain.",
            keywords = listOf("cow", "calf", "gau", "gaay", "gai", "dhenu", "kamdhenu", "गाय", "गौ", "बछड़ा", "धेनु")
        ),
        DreamSymbol(
            id = "elephant",
            category = SwapnaSymbolCategory.ANIMALS,
            titleEn = "Elephant",
            titleHi = "हाथी / गज",
            titleHiLatn = "Haathi / Gaj",
            shortMeaningEn = "Swapna Shastra associates an elephant with calm strength, grounded wisdom, and dignified progress.",
            shortMeaningHi = "स्वप्न शास्त्र में हाथी को शांत शक्ति, विवेक और स्थिर प्रगति के शुभ प्रतीक के रूप में देखा जाता है।",
            shortMeaningHiLatn = "Swapna Shastra mein haathi ko shant shakti, samajh aur mazboot pragati ke roop mein dekha jata hai.",
            calmReflectionEn = "Trust your steady pace; meaningful goals grow best through patience and quiet confidence.",
            calmReflectionHi = "अपनी सहज गति पर विश्वास रखें; बड़े कार्य धैर्य और शांत आत्मविश्वास से ही सधते हैं।",
            calmReflectionHiLatn = "Apni steady raftar par bharosa rakhein; bade kaam dhairya aur shant bharose se pure hote hain.",
            keywords = listOf("elephant", "haathi", "hathi", "gaj", "ganesh", "gajendra", "हाथी", "गज", "ऐरावत")
        ),
        DreamSymbol(
            id = "flying",
            category = SwapnaSymbolCategory.EXPERIENCE,
            titleEn = "Flying",
            titleHi = "आकाश में उड़ना",
            titleHiLatn = "Aakaash mein udna",
            shortMeaningEn = "Dreaming of flying often echoes a desire for perspective, lighter responsibilities, and creative freedom.",
            shortMeaningHi = "स्वप्न में उड़ना अक्सर नई दृष्टि, हल्के मन और सीमाओं से ऊपर उठकर सोचने की इच्छा को दर्शाता है।",
            shortMeaningHiLatn = "Sapne mein udna aksar naye nazariye, halke mann aur azaad soch ki ichha ko darshata hai.",
            calmReflectionEn = "Step back from small pressures today and look at your situation from a wider, calmer angle.",
            calmReflectionHi = "छोटे दबावों से थोड़ा पीछे हटकर अपनी स्थिति को शांत और व्यापक दृष्टि से देखें।",
            calmReflectionHiLatn = "Chhoti tension se thoda peeche hatkar apni sthiti ko bade aur shant nazariye se dekhein.",
            keywords = listOf("fly", "flying", "sky", "wings", "float", "soar", "udna", "udan", "aakash", "aasman", "उड़ना", "आकाश", "आसमान")
        ),
        DreamSymbol(
            id = "falling",
            category = SwapnaSymbolCategory.EXPERIENCE,
            titleEn = "Falling",
            titleHi = "ऊंचाई से गिरना",
            titleHiLatn = "Unchai se girna",
            shortMeaningEn = "A falling dream commonly reflects momentary fatigue, feeling stretched thin, or seeking firmer footing.",
            shortMeaningHi = "गिरने का सपना सामान्यतः थकान, मानसिक खिंचाव या जीवन में अधिक स्थिर आधार की आवश्यकता को दिखाता है।",
            shortMeaningHiLatn = "Girne ka sapna aksar thakan, zyada bhaag-daud ya jeevan mein zyada sthirta ki zaroorat batata hai.",
            calmReflectionEn = "Check in with your rest and simplify one non-urgent obligation so you feel grounded again.",
            calmReflectionHi = "अपने विश्राम पर ध्यान दें और आज किसी एक अनावश्यक बोझ को सरल या कम करें।",
            calmReflectionHiLatn = "Apne aaram par dhyan dein aur kisi ek extra zimmedari ko halka karke ground feel karein.",
            keywords = listOf("fall", "falling", "slip", "drop", "cliff", "girna", "gir", "slip", "गिरना", "फिसलना")
        ),
        DreamSymbol(
            id = "ancestors_pitra",
            category = SwapnaSymbolCategory.ANCESTORS,
            titleEn = "Ancestors / Pitra",
            titleHi = "पूर्वज / पितृ",
            titleHiLatn = "Purvaj / Pitra",
            shortMeaningEn = "Seeing elders or ancestors often brings up family memory, gratitude, and quiet reflection on one's roots.",
            shortMeaningHi = "पूर्वजों या बुजुर्गों को देखना अक्सर पारिवारिक स्मृतियों, कृतज्ञता और अपनी जड़ों से जुड़ाव की भावना जगाता है।",
            shortMeaningHiLatn = "Purvajon ya buzurgon ko dekhna aksar parivarik yaadein, aabhar aur apni jadon se judav dikhata hai.",
            calmReflectionEn = "Honor their memory gently through a kind gesture, a quiet prayer, or speaking warmly with loved ones.",
            calmReflectionHi = "किसी सद्कार्य, शांत प्रार्थना या अपनों से स्नेहपूर्ण संवाद के माध्यम से उन्हें आदर से स्मरण करें।",
            calmReflectionHiLatn = "Kisi achhe kaam, shant prarthana ya parivar se pyaar se baat karke unhe aadar se yaad karein.",
            keywords = listOf("ancestor", "ancestors", "pitra", "pitr", "purvaj", "grandfather", "grandmother", "father", "mother", "dada", "dadi", "nana", "nani", "elder", "पूर्वज", "पितृ", "दादा", "दादी", "नाना", "नानी", "माता", "पिता")
        ),
        DreamSymbol(
            id = "rain",
            category = SwapnaSymbolCategory.NATURE,
            titleEn = "Rain",
            titleHi = "वर्षा / बारिश",
            titleHiLatn = "Barish / Varsha",
            shortMeaningEn = "Gentle rain traditionally symbolizes emotional release, refreshment, and quiet renewal after a dry stretch.",
            shortMeaningHi = "शांत वर्षा को मन के हल्का होने, ताजगी और कठिन समय के बाद सहज नवीनीकरण का प्रतीक माना जाता है।",
            shortMeaningHiLatn = "Halki barish ko mann halka hone, taazgi aur nayi shuruat ka sukhd sanket mana jata hai.",
            calmReflectionEn = "Welcome small moments of rest today and let built-up tension soften naturally.",
            calmReflectionHi = "आज विश्राम के छोटे पलों को अपनाएं और भीतर जमा तनाव को सहजता से शांत होने दें।",
            calmReflectionHiLatn = "Aaj aaram ke chhote pal apnayein aur andar ki thakan ko dheere-dheere shant hone dein.",
            keywords = listOf("rain", "rainfall", "drizzle", "monsoon", "barish", "baarish", "varsha", "barsaat", "वर्षा", "बारिश", "बरसात", "रिमझिम")
        ),
        DreamSymbol(
            id = "fire",
            category = SwapnaSymbolCategory.NATURE,
            titleEn = "Fire",
            titleHi = "अग्नि / आग",
            titleHiLatn = "Agni / Aag",
            shortMeaningEn = "In Vedic thought, fire reflects clarity, purification of intent, and focused inner energy when balanced.",
            shortMeaningHi = "वैदिक विचार में संतुलित अग्नि स्पष्टता, संकल्प की शुद्धता और जागरूक आंतरिक ऊर्जा का प्रतीक है।",
            shortMeaningHiLatn = "Vedic vichar mein santulit agni clarity, pakke sankalp aur andar ki shant urja ka prateek hai.",
            calmReflectionEn = "Channel strong feelings into one constructive step instead of rushing into reactive decisions.",
            calmReflectionHi = "तेज भावनाओं में तुरंत प्रतिक्रिया देने के बजाय उन्हें किसी सकारात्मक कार्य में दिशा दें।",
            calmReflectionHiLatn = "Tez bhavnaon mein jaldi faisla lene ke bajay unhe ek positive kaam mein lagayein.",
            keywords = listOf("fire", "flame", "havan", "yagya", "agni", "aag", "ag", "आग", "अग्नि", "हवन", "यज्ञ", "ज्वाला")
        ),
        DreamSymbol(
            id = "lotus",
            category = SwapnaSymbolCategory.SACRED,
            titleEn = "Lotus",
            titleHi = "कमल पुष्प",
            titleHiLatn = "Kamal Phool",
            shortMeaningEn = "A lotus signifies calm grace, resilience, and remaining balanced amidst busy or challenging surroundings.",
            shortMeaningHi = "कमल व्यस्त या चुनौतीपूर्ण परिस्थितियों के बीच भी शांत, संतुलित और सात्विक बने रहने का प्रतीक है।",
            shortMeaningHiLatn = "Kamal vyast ya mushkil halat ke beech bhi shant, santulit aur saaf rehne ka prateek hai.",
            calmReflectionEn = "Notice one area where keeping a calm, steady heart helps you respond gracefully today.",
            calmReflectionHi = "देखें कि आज किस स्थिति में शांत और स्थिर मन रखकर आप सहज उत्तर दे सकते हैं।",
            calmReflectionHiLatn = "Dekhein ki aaj kis baat par shant mann rakhkar aap behtar jawab de sakte hain.",
            keywords = listOf("lotus", "kamal", "flower", "padma", "phool", "blossom", "कमल", "पद्म", "फूल", "पुष्प")
        ),
        DreamSymbol(
            id = "moon",
            category = SwapnaSymbolCategory.NATURE,
            titleEn = "Moon",
            titleHi = "चंद्रमा / चांद",
            titleHiLatn = "Chandrama / Chand",
            shortMeaningEn = "The moon is closely tied to the mind in traditional lore, suggesting coolness, intuition, and emotional balance.",
            shortMeaningHi = "परंपरा में चंद्रमा मन से जुड़ा माना जाता है, जो शीतलता, अंतर्ज्ञान और भावनात्मक संतुलन का संकेत देता है।",
            shortMeaningHiLatn = "Parampara mein chandrama mann se juda mana jata hai, jo thandak, samajh aur emotional balance batata hai.",
            calmReflectionEn = "Protect your evening peace; a calm bedtime routine can restore clarity faster than overthinking.",
            calmReflectionHi = "संध्या समय मन को शांत रखें; अत्यधिक सोचने के बजाय सरल विश्राम अधिक स्पष्टता देता है।",
            calmReflectionHiLatn = "Shaam ko mann shant rakhein; zyada sochne ke bajay aaram zyada clarity deta hai.",
            keywords = listOf("moon", "full moon", "purnima", "crescent", "chand", "chaand", "chandra", "chandrama", "चंद्रमा", "चांद", "पूर्णिमा", "चंद्र")
        ),
        DreamSymbol(
            id = "sun",
            category = SwapnaSymbolCategory.NATURE,
            titleEn = "Sun",
            titleHi = "सूर्य / सूरज",
            titleHiLatn = "Surya / Suraj",
            shortMeaningEn = "Dreaming of the sun reflects clarity, quiet confidence, warmth, and the start of an energetic phase.",
            shortMeaningHi = "सूर्य का स्वप्न स्पष्टता, शांत आत्मविश्वास, उत्साह और एक ऊर्जावान नए चरण का संकेत माना जाता है।",
            shortMeaningHiLatn = "Suraj ka sapna clarity, shant bharose, garmi aur ek nayi positive shuruat ka sanket hai.",
            calmReflectionEn = "Step outside for a few moments of daylight and focus on one purposeful priority today.",
            calmReflectionHi = "आज कुछ देर प्राकृतिक प्रकाश में जाएं और अपने एक मुख्य उद्देश्य पर सहज ध्यान दें।",
            calmReflectionHiLatn = "Aaj kuch der roshni mein jayein aur apne ek zaroori kaam par dhyan dein.",
            keywords = listOf("sun", "sunrise", "sunlight", "morning", "surya", "suraj", "सूर्य", "सूरज", "सूर्योदय", "धूप")
        ),
        DreamSymbol(
            id = "milk",
            category = SwapnaSymbolCategory.DAILY_LIFE,
            titleEn = "Milk",
            titleHi = "दूध / क्षीर",
            titleHiLatn = "Doodh / Ksheer",
            shortMeaningEn = "Milk symbolizes simplicity, gentle nourishment, emotional comfort, and goodwill in relationships.",
            shortMeaningHi = "दूध सरलता, पोषण, मानसिक सुकून और संबंधों में सौहार्द व विश्वास का प्रतीक माना जाता है।",
            shortMeaningHiLatn = "Doodh sadagi, poshan, mann ki raahat aur rishton mein bharose ka prateek mana jata hai.",
            calmReflectionEn = "Nurture your own energy first with simple food, hydration, and honest, unhurried conversation.",
            calmReflectionHi = "सरल भोजन, जल और अपनों से शांत बातचीत द्वारा पहले अपनी ऊर्जा को संभालें।",
            calmReflectionHiLatn = "Simple khana, paani aur apnon se shant baat se pehle apni urja ko sambhalein.",
            keywords = listOf("milk", "dairy", "doodh", "dudh", "ksheer", "kheer", "दूध", "क्षीर", "खीर")
        ),
        DreamSymbol(
            id = "gold",
            category = SwapnaSymbolCategory.DAILY_LIFE,
            titleEn = "Gold",
            titleHi = "स्वर्ण / सोना",
            titleHiLatn = "Sona / Swarna",
            shortMeaningEn = "Gold often points to inner worth, enduring values, and recognizing blessings you already hold.",
            shortMeaningHi = "स्वप्न में सोना अक्सर आंतरिक गुणों, स्थायी मूल्यों और जीवन में मौजूद सौभाग्य की पहचान को दर्शाता है।",
            shortMeaningHiLatn = "Sapne mein sona aksar andar ki achhai, pakke mulyon aur maujooda achhi cheezon ki kadr dikhata hai.",
            calmReflectionEn = "Take a quiet moment to appreciate what is already steady and valuable in your life.",
            calmReflectionHi = "एक क्षण रुककर उन अच्छी बातों की सराहना करें जो आपके जीवन में पहले से स्थिर हैं।",
            calmReflectionHiLatn = "Ek pal rukkar un cheezon ka shukriya karein jo jeevan mein pehle se achi aur sthir hain.",
            keywords = listOf("gold", "golden", "jewelry", "jewellery", "ornament", "sona", "swarna", "सोना", "स्वर्ण", "गहने")
        ),
        DreamSymbol(
            id = "travel",
            category = SwapnaSymbolCategory.EXPERIENCE,
            titleEn = "Travel / Journey",
            titleHi = "यात्रा / सफर",
            titleHiLatn = "Yatra / Safar",
            shortMeaningEn = "Travel dreams commonly reflect transition, curiosity, and readiness to learn from new experiences.",
            shortMeaningHi = "यात्रा के स्वप्न जीवन के संक्रमण, जिज्ञासा और नए अनुभवों से सीखने की तत्परता को दर्शाते हैं।",
            shortMeaningHiLatn = "Yatra ke sapne badlav, jankari ki chah aur naye tajurbon se seekhne ki taiyari batate hain.",
            calmReflectionEn = "Stay open to one thoughtful shift in routine instead of trying to plan every step at once.",
            calmReflectionHi = "एक साथ सब तय करने के बजाय अपने क्रम में एक छोटे सकारात्मक बदलाव के लिए खुले रहें।",
            calmReflectionHiLatn = "Sab ek saath tay karne ke bajay ek chhote achhe badlav ke liye open rahein.",
            keywords = listOf("travel", "journey", "trip", "train", "bus", "road", "path", "yatra", "safar", "यात्रा", "सफर", "रास्ता", "ट्रेन")
        ),
        DreamSymbol(
            id = "marriage",
            category = SwapnaSymbolCategory.DAILY_LIFE,
            titleEn = "Marriage / Union",
            titleHi = "विवाह / मिलन",
            titleHiLatn = "Vivah / Shaadi",
            shortMeaningEn = "Marriage imagery often symbolizes partnership, commitment, and harmonizing different aspects of life.",
            shortMeaningHi = "विवाह का स्वप्न अक्सर साझेदारी, प्रतिबद्धता और जीवन के विभिन्न पहलुओं में संतुलन को दर्शाता है।",
            shortMeaningHiLatn = "Shaadi ka sapna aksar saath, zimmedari aur jeevan ke alag pehluon mein balance dikhata hai.",
            calmReflectionEn = "Notice where clearer listening and shared expectations can strengthen an important relationship.",
            calmReflectionHi = "देखें कि शांत संवाद और स्पष्ट समझ किस महत्वपूर्ण संबंध को और मजबूत बना सकते हैं।",
            calmReflectionHiLatn = "Dekhein ki dhyan se sunna aur clear baat kisi khaas rishte ko kaise mazboot bana sakte hain.",
            keywords = listOf("marriage", "wedding", "bride", "groom", "vivah", "shaadi", "shadi", "विवाह", "शादी", "मंगल")
        ),
        DreamSymbol(
            id = "mountains",
            category = SwapnaSymbolCategory.NATURE,
            titleEn = "Mountains",
            titleHi = "पर्वत / पहाड़",
            titleHiLatn = "Parvat / Pahad",
            shortMeaningEn = "Mountains evoke steadiness, aspiration, quiet resilience, and rising gradually toward lasting goals.",
            shortMeaningHi = "पर्वत स्थिरता, ऊंचे संकल्प, धैर्य और धीरे-धीरे स्थायी लक्ष्यों की ओर बढ़ने का संकेत देते हैं।",
            shortMeaningHiLatn = "Pahad sthirta, bade lakshya, dhairya aur dheere-dheere aage badhne ka sanket dete hain.",
            calmReflectionEn = "Focus on just the next manageable step today; patience makes steady progress effortless.",
            calmReflectionHi = "आज केवल अगले सरल कदम पर ध्यान दें; धैर्य के साथ कठिन कार्य भी सहज हो जाते हैं।",
            calmReflectionHiLatn = "Aaj sirf agle asaan kadam par dhyan dein; dhairya se mushkil kaam bhi aasan lagte hain.",
            keywords = listOf("mountain", "mountains", "hill", "peak", "himalaya", "parvat", "pahad", "pahaad", "पर्वत", "पहाड़", "हिमालय", "शिखर")
        ),
        DreamSymbol(
            id = "forest",
            category = SwapnaSymbolCategory.NATURE,
            titleEn = "Forest / Trees",
            titleHi = "वन / जंगल",
            titleHiLatn = "Van / Jungle",
            shortMeaningEn = "A forest reflects quiet introspection, finding your bearings, and reconnecting with simple natural rhythms.",
            shortMeaningHi = "वन का स्वप्न आत्मचिंतन, सही दिशा खोजने और प्रकृति की सहज लय से फिर से जुड़ने का संकेत है।",
            shortMeaningHiLatn = "Jungle ya van ka sapna khud ko samajhne, sahi raah dhoondhne aur prakriti se judne ka sanket hai.",
            calmReflectionEn = "Give your mind space away from noise for a few minutes so your natural clarity can surface.",
            calmReflectionHi = "कुछ समय शोर से दूर रहकर मन को शांत रहने दें ताकि आपकी स्वाभाविक स्पष्टता लौट आए।",
            calmReflectionHiLatn = "Kuch der shor se door rehkar mann ko shant rehne dein taki aapki samajh saaf ho sake.",
            keywords = listOf("forest", "jungle", "woods", "trees", "garden", "van", "jangal", "jungle", "ped", "वन", "जंगल", "पेड़", "वृक्ष")
        ),
        DreamSymbol(
            id = "diya_lamp",
            category = SwapnaSymbolCategory.SACRED,
            titleEn = "Diya / Lamp",
            titleHi = "दीप / दीया",
            titleHiLatn = "Diya / Deep",
            shortMeaningEn = "A lit diya represents steady hope, gentle awareness, and illuminating confusion one small step at a time.",
            shortMeaningHi = "जलता दीया शांत आशा, सजगता और एक-एक छोटे कदम से असमंजस दूर होने का प्रतीक माना जाता है।",
            shortMeaningHiLatn = "Jalta diya shant umeed, jagrukta aur dheere-dheere uljhan door hone ka prateek mana jata hai.",
            calmReflectionEn = "You do not need every answer at once; follow the single next step that brings quiet light.",
            calmReflectionHi = "एक साथ हर उत्तर आवश्यक नहीं है; उसी अगले छोटे कदम को चुनें जो मन को प्रकाश दे।",
            calmReflectionHiLatn = "Ek saath saare jawab zaroori nahi; bas woh agla kadam chunein jo mann ko roshni de.",
            keywords = listOf("diya", "lamp", "deep", "deepak", "candle", "light", "aarti", "arti", "दीया", "दीप", "दीपक", "आरती", "ज्योति")
        ),
        DreamSymbol(
            id = "rainstorm",
            category = SwapnaSymbolCategory.NATURE,
            titleEn = "Rainstorm / Thunder",
            titleHi = "आंधी / तूफान",
            titleHiLatn = "Aandhi / Toofan",
            shortMeaningEn = "A passing storm reflects busy emotions or external turbulence that clears the air once calm returns.",
            shortMeaningHi = "तूफान का स्वप्न क्षणिक मानसिक उथल-पुथल को दर्शाता है, जिसके शांत होने पर वातावरण फिर स्वच्छ हो जाता है।",
            shortMeaningHiLatn = "Toofan ka sapna thodi der ki bhavnatmak hulchal dikhata hai, jo shant hone par sab saaf kar deti hai.",
            calmReflectionEn = "Wait for intense emotions to settle before making key decisions; clarity always follows stillness.",
            calmReflectionHi = "प्रमुख निर्णय लेने से पहले तीव्र भावनाओं को शांत होने दें; स्थिरता के बाद स्पष्टता स्वयं आती है।",
            calmReflectionHiLatn = "Bade faisle se pehle tez bhavnaon ko shant hone dein; thehrav ke baad clarity khud aati hai.",
            keywords = listOf("storm", "rainstorm", "thunder", "lightning", "wind", "toofan", "tufan", "aandhi", "bijli", "तूफान", "आंधी", "बिजली", "गर्जन")
        ),
        DreamSymbol(
            id = "banyan_tree",
            category = SwapnaSymbolCategory.SACRED,
            titleEn = "Banyan Tree",
            titleHi = "बरगद / वट वृक्ष",
            titleHiLatn = "Bargad / Vat Vriksha",
            shortMeaningEn = "The banyan tree symbolizes deep roots, patient shelter, family continuity, and calm endurance.",
            shortMeaningHi = "वट वृक्ष गहरी जड़ों, धैर्यपूर्ण आश्रय, पारिवारिक निरंतरता और शांत सहनशीलता का प्रतीक है।",
            shortMeaningHiLatn = "Bargad ka ped gehri jadon, sahare, parivar ke judav aur shant dhairya ka prateek hai.",
            calmReflectionEn = "Lean on steady relationships and daily grounding habits whenever life feels scattered.",
            calmReflectionHi = "जब मन बिखरा हुआ लगे, तब अपने भरोसेमंद संबंधों और सरल दिनचर्या का सहारा लें।",
            calmReflectionHiLatn = "Jab mann bikhra lage, tab bharosemand rishton aur simple routine ka sahara lein.",
            keywords = listOf("banyan", "vat", "bargad", "peepal", "sacred tree", "बरगद", "वट", "पीपल", "वृक्ष")
        ),
        DreamSymbol(
            id = "bell",
            category = SwapnaSymbolCategory.SACRED,
            titleEn = "Temple Bell",
            titleHi = "घंटी / घंटा",
            titleHiLatn = "Ghanti / Ghanta",
            shortMeaningEn = "Hearing or seeing a bell signals mindful awakening, clear attention, and gentle spiritual focus.",
            shortMeaningHi = "घंटी सुनना या देखना सजगता, स्पष्ट ध्यान और वर्तमान क्षण की ओर लौटने का शांत संकेत माना जाता है।",
            shortMeaningHiLatn = "Ghanti dekhna ya sunna jagrukta, saaf dhyan aur vartaman pal par lautne ka sanket hai.",
            calmReflectionEn = "Take three slow breaths right now and bring your attention gently back to this moment.",
            calmReflectionHi = "अभी तीन धीमी सांसें लें और अपना ध्यान कोमलता से वर्तमान क्षण पर ले आएं।",
            calmReflectionHiLatn = "Abhi teen dheemi saansein lein aur apna dhyan aaram se is pal par wapas layein.",
            keywords = listOf("bell", "ghanti", "ghanta", "sound", "chime", "aarti", "temple bell", "घंटी", "घंटा", "नाद")
        ),
        DreamSymbol(
            id = "river_bath",
            category = SwapnaSymbolCategory.SACRED,
            titleEn = "River Bath / Snan",
            titleHi = "नदी स्नान",
            titleHiLatn = "Nadi Snan",
            shortMeaningEn = "Bathing in a clear river traditionally signifies refreshing the mind, easing regret, and starting anew.",
            shortMeaningHi = "स्वच्छ नदी में स्नान मन की शुद्धि, पुराने बोझ को हल्का करने और नई शुरुआत का प्रतीक माना जाता है।",
            shortMeaningHiLatn = "Saaf nadi mein snan mann ki taazgi, purana bojh chhodne aur nayi shuruat ka prateek mana jata hai.",
            calmReflectionEn = "Offer yourself gentle forgiveness for yesterday and step into today with a clean slate.",
            calmReflectionHi = "बीते कल की बातों के लिए स्वयं को सहजता से क्षमा करें और आज को नई शुरुआत मानें।",
            calmReflectionHiLatn = "Kal ki baaton ke liye khud ko maaf karein aur aaj ki shuruat saaf mann se karein.",
            keywords = listOf("bath", "snan", "bathing", "river bath", "holy dip", "ganga snan", "nahana", "स्नान", "नहाना", "डुबकी")
        ),
        DreamSymbol(
            id = "white_horse",
            category = SwapnaSymbolCategory.ANIMALS,
            titleEn = "White Horse",
            titleHi = "सफेद घोड़ा",
            titleHiLatn = "Safed Ghoda",
            shortMeaningEn = "A white horse reflects clear momentum, sincerity of effort, and calm determination.",
            shortMeaningHi = "सफेद घोड़ा स्वच्छ गति, निष्कपट प्रयास और शांत दृढ़ निश्चय के संकेत के रूप में देखा जाता है।",
            shortMeaningHiLatn = "Safed ghoda saaf raftaar, sacchi mehnat aur shant pakke irade ke sanket ke roop mein dekha jata hai.",
            calmReflectionEn = "Direct your energy honestly toward what truly matters rather than scattering focus.",
            calmReflectionHi = "अपनी ऊर्जा को बिखेरने के बजाय उसी कार्य में लगाएं जो वास्तव में महत्वपूर्ण है।",
            calmReflectionHiLatn = "Apni mehnat ko bhatkane ke bajay usi kaam mein lagayein jo sach mein zaroori hai.",
            keywords = listOf("white horse", "horse", "ashwa", "ghoda", "safed ghoda", "stallion", "घोड़ा", "अश्व", "सफेद घोड़ा")
        ),
        DreamSymbol(
            id = "peacock",
            category = SwapnaSymbolCategory.ANIMALS,
            titleEn = "Peacock",
            titleHi = "मोर / मयूर",
            titleHiLatn = "Mor / Mayur",
            shortMeaningEn = "A peacock brings themes of quiet joy, gratitude, creative expression, and dignified grace.",
            shortMeaningHi = "मोर का स्वप्न शांत आनंद, कृतज्ञता, रचनात्मकता और शालीन आत्मविश्वास से जुड़ा माना जाता है।",
            shortMeaningHiLatn = "Mor ka sapna shant khushi, aabhar, creativity aur shaalin bharose se juda mana jata hai.",
            calmReflectionEn = "Make room for one small creative or joyful moment that lifts your spirit naturally today.",
            calmReflectionHi = "आज किसी ऐसे छोटे रचनात्मक या आनंददायी पल के लिए समय निकालें जो मन को प्रसन्न रखे।",
            calmReflectionHiLatn = "Aaj kisi aise chhote khushi ya creative pal ke liye waqt nikaalein jo mann ko halka kare.",
            keywords = listOf("peacock", "feather", "mayur", "mor", "morpankh", "bird", "मोर", "मयूर", "मोरपंख", "पक्षी")
        ),
        DreamSymbol(
            id = "mirror",
            category = SwapnaSymbolCategory.DAILY_LIFE,
            titleEn = "Mirror",
            titleHi = "दर्पण / आईना",
            titleHiLatn = "Darpan / Aaina",
            shortMeaningEn = "Seeing a mirror invites honest self-reflection and noticing how your inner state shapes daily choices.",
            shortMeaningHi = "दर्पण आत्मनिरीक्षण का संकेत है — यह देखने के लिए कि हमारी भीतरी स्थिति निर्णयों को कैसे आकार देती है।",
            shortMeaningHiLatn = "Aaina khud ko imaandari se dekhne ka ishara hai — ki mann ki halat hamare faislon par kya asar dalti hai.",
            calmReflectionEn = "Check in gently without harsh judgment: what small kindness do you need most today?",
            calmReflectionHi = "बिना कठोर आलोचना के स्वयं से पूछें कि आज आपको किस छोटे सहयोग या सुकून की आवश्यकता है।",
            calmReflectionHiLatn = "Khud ko judge kiye bina poochein ki aaj aapko kis chhoti aaraam ya saath ki zaroorat hai.",
            keywords = listOf("mirror", "reflection", "glass", "darpan", "aaina", "shisha", "sheesha", "दर्पण", "आईना", "शीशा")
        ),
        DreamSymbol(
            id = "stairs",
            category = SwapnaSymbolCategory.EXPERIENCE,
            titleEn = "Stairs / Steps",
            titleHi = "सीढ़ियां / सोपान",
            titleHiLatn = "Seedhiyan / Sopan",
            shortMeaningEn = "Stairs reflect step-by-step growth, steady discipline, and moving gradually between chapters of life.",
            shortMeaningHi = "सीढ़ियां क्रमिक विकास, निरंतर अनुशासन और जीवन के एक चरण से दूसरे चरण की ओर बढ़ने को दर्शाती हैं।",
            shortMeaningHiLatn = "Seedhiyan ek-ek kadam badhne, discipline aur jeevan ke alag padavon ki yatra dikhati hain.",
            calmReflectionEn = "Respect your current step; steady consistency matters far more than rushing to the top.",
            calmReflectionHi = "अपने वर्तमान कदम का सम्मान करें; जल्दबाजी से अधिक निरंतरता ही स्थायी प्रगति लाती है।",
            calmReflectionHiLatn = "Apne abhi ke kadam ki kadr karein; jaldi se zyada lagatar koshish kaam aati hai.",
            keywords = listOf("stairs", "steps", "staircase", "ladder", "climb", "seedhi", "seedhiyan", "sidhi", "सीढ़ी", "सीढ़ियां", "सोपान")
        ),
        DreamSymbol(
            id = "baby",
            category = SwapnaSymbolCategory.DAILY_LIFE,
            titleEn = "Baby / Child",
            titleHi = "शिशु / बालक",
            titleHiLatn = "Shishu / Bachha",
            shortMeaningEn = "A baby traditionally symbolizes fresh beginnings, tender care, curiosity, and new responsibilities.",
            shortMeaningHi = "शिशु का स्वप्न नई शुरुआत, कोमल देखभाल, सरल जिज्ञासा और नवीन उत्तरदायित्वों का संकेत माना जाता है।",
            shortMeaningHiLatn = "Chhote bachhe ka sapna nayi shuruat, care, saaf dil aur nayi zimmedari ka sanket mana jata hai.",
            calmReflectionEn = "Protect the early stages of a new idea or habit gently instead of expecting instant perfection.",
            calmReflectionHi = "किसी नए विचार या अच्छी आदत की शुरुआत में तुरंत पूर्णता की अपेक्षा के बजाय उसे कोमलता से संभालें।",
            calmReflectionHiLatn = "Kisi naye idea ya aadat ki shuruat mein turant perfection nahi, bas dhairya aur care dein.",
            keywords = listOf("baby", "child", "infant", "newborn", "kid", "shishu", "bacha", "bachha", "balak", "शिशु", "बच्चा", "बालक")
        ),
        DreamSymbol(
            id = "lost_shoes",
            category = SwapnaSymbolCategory.DAILY_LIFE,
            titleEn = "Lost Shoes / Footwear",
            titleHi = "खोए हुए जूते / चप्पल",
            titleHiLatn = "Khoye Hue Joote / Chappal",
            shortMeaningEn = "Misplaced footwear often reflects feeling momentarily unprepared or re-evaluating which path feels right.",
            shortMeaningHi = "जूते या चप्पल खोने का सपना किसी क्षणिक असमंजस या यह पुनः सोचने का संकेत है कि कौन सा मार्ग आपके अनुकूल है।",
            shortMeaningHiLatn = "Joote ya chappal khone ka sapna thodi der ki uljhan ya sahi raaste ko dobara samajhne ka ishara hai.",
            calmReflectionEn = "Slow down before committing; double-checking practical details will help you feel steady again.",
            calmReflectionHi = "किसी बड़े कदम से पहले थोड़ा ठहरें; व्यावहारिक बातों की जांच करने से मन पुनः स्थिर होगा।",
            calmReflectionHiLatn = "Kisi bade kadam se pehle thoda rukein; zaroori details check karne se bharosa wapas aayega.",
            keywords = listOf("shoe", "shoes", "lost shoes", "footwear", "slipper", "chappal", "sandal", "joota", "joote", "jute", "जूता", "जूते", "चप्पल", "पादुका")
        )
    )

    val popularSymbolIds: List<String> = listOf(
        "water_river",
        "temple_mandir",
        "snake",
        "cow",
        "ancestors_pitra"
    )

    fun popularSymbols(): List<DreamSymbol> =
        popularSymbolIds.mapNotNull { id -> symbols.find { it.id == id } }

    fun search(query: String): List<DreamSymbol> {
        val cleaned = query.trim().lowercase(Locale.ROOT)
        if (cleaned.isEmpty()) return emptyList()
        return symbols.filter { symbol ->
            symbol.titleEn.lowercase(Locale.ROOT).contains(cleaned) ||
                symbol.titleHi.lowercase(Locale.ROOT).contains(cleaned) ||
                symbol.titleHiLatn.lowercase(Locale.ROOT).contains(cleaned) ||
                symbol.shortMeaningEn.lowercase(Locale.ROOT).contains(cleaned) ||
                symbol.shortMeaningHi.lowercase(Locale.ROOT).contains(cleaned) ||
                symbol.shortMeaningHiLatn.lowercase(Locale.ROOT).contains(cleaned) ||
                symbol.keywords.any { it.lowercase(Locale.ROOT).contains(cleaned) }
        }
    }
}
