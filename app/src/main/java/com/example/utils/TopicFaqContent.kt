package com.example.utils

/**
 * Home topic cards (परिवार, धन, नकारात्मकता, पितृदोष, स्वास्थ्य): 10 local FAQ each.
 * Text is copied verbatim from research/qa/selected_noastro.md (no spiritual guidance, no remedies).
 * Generated 2026-11-02 — do not edit wording here without the content owner.
 */
data class TopicFaqItem(val question: String, val answer: String)

data class TopicFaq(
    val topicId: String,
    val titleHi: String,
    val subtitleHi: String,
    val items: List<TopicFaqItem>,
    val titleEn: String,
    val subtitleEn: String,
    val itemsEn: List<TopicFaqItem>
) {
    fun title(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
    fun subtitle(isHindi: Boolean): String = if (isHindi) subtitleHi else subtitleEn
    fun items(isHindi: Boolean): List<TopicFaqItem> = if (isHindi) items else itemsEn
}

object TopicFaqContent {

    /** Card ids that have a local FAQ screen (same ids as HomeV2CategoryRow). */
    val topicIds: List<String> = listOf("family", "wealth", "negativity", "pitrdosh", "health")

    fun get(topicId: String): TopicFaq? = all[topicId]

    fun titleHi(topicId: String): String = all[topicId]?.titleHi ?: topicId

    fun title(topicId: String, isHindi: Boolean): String = all[topicId]?.title(isHindi) ?: topicId
    fun subtitle(topicId: String, isHindi: Boolean): String = all[topicId]?.subtitle(isHindi) ?: ""
    fun items(topicId: String, isHindi: Boolean): List<TopicFaqItem> = all[topicId]?.items(isHindi) ?: emptyList()

    private val all: Map<String, TopicFaq> = mapOf(
        "family" to TopicFaq(
            topicId = "family",
            titleHi = "परिवार",
            subtitleHi = "गृह क्लेश, मनमुटाव, विवाह, संतान",
            items = listOf(
                TopicFaqItem(
                    "घर में रोज़-रोज़ झगड़े क्यों होते हैं?",
                    "अक्सर इसकी जड़ में बातचीत की कमी, अनकही शिकायतें, काम का दबाव और एक-दूसरे से अलग-अलग अपेक्षाएँ होती हैं। परंपरा में घर की अशांति को परिवार के सामूहिक मन और माहौल से भी जोड़ा जाता है।"
                ),
                TopicFaqItem(
                    "कलह और क्लेश में क्या फ़र्क है?",
                    "\"कलह\" का मतलब है झगड़ा या ऊँची आवाज़ में बहस, जो कुछ देर चलती है। \"क्लेश\" वह भारीपन है जो झगड़े के बाद भी मन में रह जाता है, जैसे चुप्पी, ताने या एक-दूसरे से कतराना।"
                ),
                TopicFaqItem(
                    "छोटी-छोटी बातों पर बहस क्यों बढ़ जाती है?",
                    "जब मन पहले से थका, तनाव में या आहत होता है, तो छोटी बात भी बड़ी लगने लगती है। कई बार असली नाराज़गी किसी और बात की होती है, जो छोटी बहस के रूप में बाहर आती है।"
                ),
                TopicFaqItem(
                    "शादी के कुछ साल बाद रिश्ते में दूरी क्यों आ जाती है?",
                    "ज़िम्मेदारियाँ, बच्चे, नौकरी और पैसों की चिंता में पति-पत्नी के पास एक-दूसरे के लिए समय कम रह जाता है। धीरे-धीरे बातचीत केवल ज़रूरत की बातों तक सीमित हो जाती है और भावनात्मक दूरी बढ़ती है।"
                ),
                TopicFaqItem(
                    "पति-पत्नी में पैसों को लेकर झगड़े क्यों होते हैं?",
                    "ख़र्च और बचत को लेकर दोनों की आदतें और प्राथमिकताएँ अक्सर अलग होती हैं। जब पैसों के फ़ैसले मिलकर नहीं होते, तो भरोसे और सम्मान का सवाल भी जुड़ जाता है।"
                ),
                TopicFaqItem(
                    "ससुराल की दखलअंदाज़ी से विवाद क्यों बढ़ता है?",
                    "जब पति-पत्नी के निजी फ़ैसलों में परिवार के दूसरे लोग ज़्यादा बोलने लगते हैं, तो किसी एक को लगता है कि उसकी बात का महत्व नहीं है। ऐसे में दो परिवारों के बीच बँटे रहने का दबाव रिश्ते पर पड़ता है।"
                ),
                TopicFaqItem(
                    "बार-बार रिश्ता तय होते-होते क्यों टूट जाता है?",
                    "लोक-मान्यता में इसे \"रुकावट\" या पारिवारिक बाधा से जोड़ा जाता है। व्यावहारिक रूप से परिवारों की अपेक्षाएँ, लेन-देन की बातें या आपसी भरोसे की कमी भी बड़ा कारण होती हैं।"
                ),
                TopicFaqItem(
                    "बच्चों और माता-पिता के बीच टकराव क्यों होता है?",
                    "हर पीढ़ी की सोच, ज़रूरतें और दुनिया अलग होती है, इसलिए नज़रिए में फ़र्क आना स्वाभाविक है। जब बात सुनने की जगह केवल समझाने की कोशिश होती है, तो दूरी बढ़ती है।"
                ),
                TopicFaqItem(
                    "भाई-बहनों में प्रॉपर्टी को लेकर विवाद क्यों होते हैं?",
                    "संपत्ति के साथ भावनाएँ, बचपन की तुलना और \"किसे ज़्यादा मिला\" जैसी पुरानी शिकायतें भी जुड़ जाती हैं। यह कानूनी विषय भी है; यह जानकारी कानूनी सलाह नहीं है।"
                ),
                TopicFaqItem(
                    "घर में झगड़े हिंसा तक पहुँच जाएँ तो क्या समझें?",
                    "मारपीट, धमकी या डर का माहौल किसी मान्यता का विषय नहीं, बल्कि सुरक्षा का सवाल है। ऐसी स्थिति में महिला हेल्पलाइन 181 या पुलिस 112 पर तुरंत संपर्क करें।"
                )
            ),
            titleEn = "Family",
            subtitleEn = "Domestic tension, discord, marriage, children",
            itemsEn = listOf(
                TopicFaqItem(
                    "Why do daily arguments happen at home?",
                    "Often rooted in lack of communication, unexpressed grievances, work pressure, and differing expectations from one another. Tradition also associates domestic unrest with the collective mood and environment of the family."
                ),
                TopicFaqItem(
                    "What is the difference between daily friction and lingering discord (klesh)?",
                    "Friction refers to arguments or heated debates that occur for a short time. Lingering discord (klesh) is the heavy feeling that remains in the mind long after an argument ends, such as silence, taunts, or avoiding each other."
                ),
                TopicFaqItem(
                    "Why do debates escalate over small matters?",
                    "When the mind is already tired, stressed, or hurt, even a small matter starts to feel large. Often, the real frustration stems from something else entirely, which surfaces as a minor argument."
                ),
                TopicFaqItem(
                    "Why does distance grow in relationships a few years after marriage?",
                    "Amid responsibilities, children, jobs, and financial worries, couples have less time for each other. Gradually, conversation gets limited to essential needs, and emotional distance increases."
                ),
                TopicFaqItem(
                    "Why do disputes regarding money happen between spouses?",
                    "Habits and priorities regarding spending and saving often differ. When financial decisions are not made together, questions of trust and mutual respect also arise."
                ),
                TopicFaqItem(
                    "Why do conflicts increase due to in-laws' interference?",
                    "When others in the family begin speaking too much in the private decisions of a couple, one person may feel their voice is not valued. The pressure of balancing two families then weighs on the relationship."
                ),
                TopicFaqItem(
                    "Why do marriage proposals repeatedly break off near finalization?",
                    "In folk tradition, this is associated with obstacles or familial blocks. Practically, differing family expectations, discussions on exchanges, or a lack of mutual trust are major reasons."
                ),
                TopicFaqItem(
                    "Why do clashes happen between children and parents?",
                    "Each generation has different thinking, needs, and worlds, so differences in perspective are natural. When attempts focus only on lecturing rather than listening, distance grows."
                ),
                TopicFaqItem(
                    "Why do property disputes occur among siblings?",
                    "Emotions, childhood comparisons, and old grievances like 'who got more' become attached to property. This is also a legal subject; this information is not legal advice."
                ),
                TopicFaqItem(
                    "What should be understood if domestic arguments reach violence?",
                    "Assault, threats, or an atmosphere of fear are not matters of tradition, but questions of safety. In such situations, contact women's helpline 181 or police 112 immediately."
                )
            )
        ),
        "wealth" to TopicFaq(
            topicId = "wealth",
            titleHi = "धन",
            subtitleHi = "आर्थिक तंगी, कर्ज़, व्यापार, नौकरी",
            items = listOf(
                TopicFaqItem(
                    "मेहनत से कमाता हूँ, फिर भी पैसा टिकता क्यों नहीं?",
                    "अक्सर अचानक आने वाले ख़र्च, बिना योजना के ख़र्च और बचत की आदत न होना इसकी वजह होती है। परंपरा में इसे \"लक्ष्मी का न ठहरना\" कहा जाता है।"
                ),
                TopicFaqItem(
                    "अचानक बड़े ख़र्चे बार-बार क्यों आ जाते हैं?",
                    "बीमारी, मरम्मत या पारिवारिक ज़रूरतें बिना बताए आती हैं, और आपात-बचत न हो तो हर बार झटका लगता है। लोक-मान्यता में इसे घर पर \"भारी समय\" चलना भी कहा जाता है।"
                ),
                TopicFaqItem(
                    "कर्ज़ उतरता क्यों नहीं, बढ़ता ही जाता है?",
                    "जब ब्याज कमाई से तेज़ बढ़ता है या एक कर्ज़ चुकाने के लिए दूसरा लिया जाता है, तो कर्ज़ का चक्र बन जाता है। यह वित्तीय सलाह नहीं है; कर्ज़ के लिए किसी विशेषज्ञ से बात करें।"
                ),
                TopicFaqItem(
                    "उधार दिया पैसा वापस क्यों नहीं मिलता?",
                    "अक्सर बिना लिखा-पढ़ी के, रिश्ते के भरोसे दिया गया पैसा लौटाना सामने वाले की प्राथमिकता नहीं रहता। परंपरा में भी कहा गया है कि उधार रिश्तों में दूरी ला सकता है।"
                ),
                TopicFaqItem(
                    "व्यापार में लगातार घाटा क्यों होता है?",
                    "बाज़ार में बदलाव, ग़लत साझेदार, ज़्यादा उधार में बिक्री या लागत पर नज़र न रखना इसके आम कारण हैं। लोक-मान्यता में व्यापार पर \"नज़र लगना\" भी इसका कारण माना जाता है।"
                ),
                TopicFaqItem(
                    "साझेदारी (पार्टनरशिप) में नुकसान क्यों होता है?",
                    "जब ज़िम्मेदारियाँ, हिसाब और मुनाफ़े का बँटवारा शुरुआत में साफ़ नहीं होता, तो बाद में शक और विवाद होते हैं। भरोसा टूटने पर व्यापार से पहले रिश्ता बिगड़ता है।"
                ),
                TopicFaqItem(
                    "ग़लत लोगों पर भरोसा करके धोखा क्यों मिलता है?",
                    "जल्दी पैसा कमाने का लालच, दबाव या मदद की ज़रूरत में इंसान जाँच-परख कम करता है। \"पैसा दोगुना\" जैसे वादे और ऑनलाइन ठगी आज धोखे के सबसे आम रास्ते हैं।"
                ),
                TopicFaqItem(
                    "नौकरी बार-बार क्यों छूट जाती है?",
                    "कंपनी की स्थिति, काम का माहौल, कौशल का मेल न होना या आपसी तालमेल की कमी इसके कारण हो सकते हैं। लोक-मान्यता में इसे \"स्थिरता न मिलना\" या भाग्य का साथ न देना कहा जाता है।"
                ),
                TopicFaqItem(
                    "सैलरी अच्छी है पर घर का ख़र्च पूरा क्यों नहीं होता?",
                    "कमाई बढ़ने के साथ अक्सर ख़र्च और EMI भी बढ़ जाते हैं, इसलिए हाथ में कुछ नहीं बचता। इसे \"कमाई अच्छी, बचत शून्य\" वाली स्थिति कहा जाता है।"
                ),
                TopicFaqItem(
                    "लक्ष्मी को \"चंचला\" क्यों कहा जाता है?",
                    "परंपरा में लक्ष्मी को चंचल यानी एक जगह न टिकने वाली माना गया है। इसका भाव यह है कि धन आता-जाता रहता है, और उसे संभालने के लिए समझ और संयम चाहिए।"
                )
            ),
            titleEn = "Wealth",
            subtitleEn = "Financial distress, debt, business, employment",
            itemsEn = listOf(
                TopicFaqItem(
                    "I earn through hard work, yet why does money not stay?",
                    "Often unexpected expenses, unplanned spending, and a lack of savings habits are the reasons. In tradition, this is referred to as 'Lakshmi not lingering'."
                ),
                TopicFaqItem(
                    "Why do sudden large expenses keep recurring?",
                    "Illness, repairs, or family needs arrive unannounced, and without emergency savings, every event hits hard. In folk tradition, this is also called running through a 'heavy time'."
                ),
                TopicFaqItem(
                    "Why does debt not clear and instead keep growing?",
                    "When interest grows faster than earnings or a second loan is taken to pay off the first, a debt cycle forms. This is not financial advice; speak with a professional regarding debt."
                ),
                TopicFaqItem(
                    "Why is lent money never returned?",
                    "Often, money lent on relationship trust without documentation is not prioritized for repayment by the other party. Tradition also notes that lending can distance relationships."
                ),
                TopicFaqItem(
                    "Why do continuous losses happen in business?",
                    "Changes in the market, wrong partners, selling too much on credit, or ignoring costs are common causes. In folk tradition, business being 'overlooked by the evil eye' is also considered a reason."
                ),
                TopicFaqItem(
                    "Why do losses happen in partnerships?",
                    "When responsibilities, accounting, and profit sharing are not clear from the start, doubts and disputes arise later. When trust breaks, relationships sour before business does."
                ),
                TopicFaqItem(
                    "Why do people trust the wrong individuals and face deception?",
                    "Greed for quick money, pressure, or urgency for help leads individuals to skip thorough verification. Promises like 'doubling money' and online scams are the most common paths of deception today."
                ),
                TopicFaqItem(
                    "Why do jobs get lost repeatedly?",
                    "Company conditions, work environment, lack of skill matching, or poor interpersonal coordination can be causes. In folk tradition, this is called 'lacking stability' or bad fortune."
                ),
                TopicFaqItem(
                    "Salary is good, but why does household expense fall short?",
                    "With rising earnings, expenses and EMIs often increase too, leaving little in hand. This is known as the 'good earnings, zero savings' condition."
                ),
                TopicFaqItem(
                    "Why is Lakshmi called 'Chanchala' (unstable)?",
                    "In tradition, Lakshmi is considered unstable or fleeting. The underlying sentiment is that wealth comes and goes, requiring wisdom and self-control to manage."
                )
            )
        ),
        "negativity" to TopicFaq(
            topicId = "negativity",
            titleHi = "नकारात्मकता",
            subtitleHi = "नज़र, नकारात्मक ऊर्जा, भय, भारीपन",
            items = listOf(
                TopicFaqItem(
                    "नज़र दोष या बुरी नज़र क्या होती है?",
                    "परंपरा के अनुसार जब कोई व्यक्ति ईर्ष्या या अत्यधिक प्रशंसा के भाव से किसी को देखता है, तो उसका नकारात्मक असर पड़ना \"नज़र लगना\" कहलाता है। यह एक लोक-मान्यता है, जिसका कोई वैज्ञानिक प्रमाण नहीं है।"
                ),
                TopicFaqItem(
                    "बुरी नज़र क्यों लगती है?",
                    "मान्यता है कि किसी की उन्नति, नया घर, व्यापार या सुंदर बच्चे को देखकर मन में उठने वाली ईर्ष्या नकारात्मक ऊर्जा बनकर सामने वाले तक पहुँचती है। इसलिए ख़ुशी के मौकों पर नज़र की बात ज़्यादा होती है।"
                ),
                TopicFaqItem(
                    "क्या नज़र लगना सच में होता है या अंधविश्वास है?",
                    "इस पर राय बँटी हुई है: कई परिवार इसे अनुभव के आधार पर सच मानते हैं, तो कई इसे मन का भ्रम मानते हैं। विज्ञान में इसका कोई प्रमाण नहीं है।"
                ),
                TopicFaqItem(
                    "बच्चों को नज़र जल्दी क्यों लगती है?",
                    "मान्यता है कि बच्चे कोमल और आकर्षक होते हैं, इसलिए उन पर लोगों की नज़र ज़्यादा जाती है। ध्यान दें कि बच्चे का रोना या बुखार किसी बीमारी का संकेत भी हो सकता है, इसलिए डॉक्टर को ज़रूर दिखाएँ।"
                ),
                TopicFaqItem(
                    "नज़र लगने के लक्षण क्या माने जाते हैं?",
                    "परंपरा में अचानक थकान, सिर दर्द, भूख न लगना, चिड़चिड़ापन और बेवजह उदासी को इसके लक्षण बताया जाता है। ये लक्षण कई सामान्य बीमारियों में भी होते हैं, इसलिए लगातार रहें तो डॉक्टर से मिलें।"
                ),
                TopicFaqItem(
                    "नकारात्मक ऊर्जा क्या होती है?",
                    "आध्यात्मिक परंपरा में माना जाता है कि हर व्यक्ति और स्थान में सकारात्मक और नकारात्मक दोनों तरह की ऊर्जा होती है। भारीपन, बेचैनी और बिना कारण उदासी को नकारात्मक ऊर्जा से जोड़ा जाता है।"
                ),
                TopicFaqItem(
                    "घर में घुसते ही भारीपन क्यों महसूस होता है?",
                    "परंपरा में इसे घर के माहौल में जमी नकारात्मकता से जोड़ा जाता है। वैज्ञानिक दृष्टि से कम रोशनी, बंद हवा, अव्यवस्था और घर का तनाव भी थकान और उदासी बढ़ाते हैं।"
                ),
                TopicFaqItem(
                    "कुछ लोगों से बात करके थकान क्यों होती है?",
                    "आध्यात्मिक धारणा में कुछ लोगों को \"ऊर्जा खींचने वाला\" माना जाता है। मनोविज्ञान में भी माना जाता है कि लगातार शिकायत, आलोचना या तनाव भरी बातचीत मन को थका देती है।"
                ),
                TopicFaqItem(
                    "बिना कारण डर या बेचैनी क्यों रहती है?",
                    "लोक-मान्यता में इसे ऊपरी असर या नकारात्मकता से जोड़ा जाता है, पर अक्सर इसके पीछे तनाव, नींद की कमी या एंग्ज़ायटी होती है। यह लगातार बनी रहे तो डॉक्टर या मनोचिकित्सक से मिलें।"
                ),
                TopicFaqItem(
                    "क्या ऊपरी बाधा और मानसिक बीमारी में फ़र्क होता है?",
                    "कई बार जिन लक्षणों को ऊपरी बाधा माना जाता है, वे मानसिक बीमारी के लक्षण होते हैं। अजीब व्यवहार, आवाज़ें सुनाई देना या तीव्र डर हो तो तुरंत डॉक्टर या मनोचिकित्सक से मिलना सबसे ज़रूरी है।"
                )
            ),
            titleEn = "Negativity",
            subtitleEn = "The evil eye, negative energy, fear, heaviness",
            itemsEn = listOf(
                TopicFaqItem(
                    "What is the evil eye (nazar dosh)?",
                    "According to tradition, when someone looks at another with envy or excessive praise, the resulting negative effect is called 'getting affected by the evil eye'. This is a folk belief with no scientific proof."
                ),
                TopicFaqItem(
                    "Why does the evil eye happen?",
                    "The belief is that jealousy arising in the mind upon seeing someone's progress, new home, business, or beautiful children reaches the other person as negative energy. Hence, talk of nazar is prominent on joyous occasions."
                ),
                TopicFaqItem(
                    "Is the evil eye real or superstition?",
                    "Opinions are divided: many families consider it real based on experience, while others consider it a mental illusion. There is no scientific proof for it."
                ),
                TopicFaqItem(
                    "Why do children get affected by the evil eye quickly?",
                    "The belief is that children are tender and attractive, drawing more attention. Note that a child's crying or fever may indicate illness, so consulting a doctor is essential."
                ),
                TopicFaqItem(
                    "What are considered symptoms of the evil eye?",
                    "Tradition associates sudden fatigue, headaches, loss of appetite, irritability, and unexplained sadness as symptoms. These symptoms also occur in many common illnesses, so consult a doctor if they persist."
                ),
                TopicFaqItem(
                    "What is negative energy?",
                    "In spiritual tradition, every person and place is believed to hold both positive and negative energies. Heavy feelings, restlessness, and causeless sadness are linked to negative energy."
                ),
                TopicFaqItem(
                    "Why is a heavy feeling experienced immediately upon entering home?",
                    "Tradition links this to accumulated negativity in the home environment. Scientifically, low lighting, poor ventilation, clutter, and household stress also increase fatigue and sadness."
                ),
                TopicFaqItem(
                    "Why does talking to certain people cause fatigue?",
                    "Spiritual belief considers some individuals as 'energy drainers'. Psychology also notes that constant complaining, criticism, or stressful conversations exhaust the mind."
                ),
                TopicFaqItem(
                    "Why do causeless fear or restlessness persist?",
                    "Folk belief connects this to external influence or negativity, but stress, sleep deprivation, or anxiety are usually behind it. Consult a doctor or mental health professional if it persists."
                ),
                TopicFaqItem(
                    "What is the difference between spiritual disturbance and mental illness?",
                    "Often, symptoms considered spiritual disturbances are actually signs of mental illness. If strange behavior, hearing voices, or intense fear occurs, consulting a doctor or psychiatrist immediately is vital."
                )
            )
        ),
        "pitrdosh" to TopicFaq(
            topicId = "pitrdosh",
            titleHi = "पितृदोष",
            subtitleHi = "पूर्वजों से जुड़ी अशांति",
            items = listOf(
                TopicFaqItem(
                    "पितृदोष क्या होता है?",
                    "\"पितृ\" का अर्थ है पिता और पूर्वज, और \"दोष\" का अर्थ है कमी या बाधा। मान्यता है कि पूर्वजों से जुड़ा कोई अधूरा कर्तव्य या कर्म-ऋण वंश में अशांति के रूप में दिखता है।"
                ),
                TopicFaqItem(
                    "पितर किसे कहते हैं?",
                    "हिंदू मान्यता में दिवंगत पूर्वजों की आत्माओं को पितर कहा जाता है और उन्हें देवतुल्य माना गया है। श्राद्ध की परंपरा में आमतौर पर पिता, दादा और परदादा, इन तीन पीढ़ियों को याद किया जाता है।"
                ),
                TopicFaqItem(
                    "पितृ ऋण क्या है?",
                    "शास्त्रों के अनुसार हर व्यक्ति तीन ऋणों के साथ जन्म लेता है: देव ऋण, ऋषि ऋण और पितृ ऋण। पितृ ऋण वह ऋण है जो हम पर माता-पिता और पूर्वजों का है, क्योंकि उन्हीं से हमें जीवन और संस्कार मिले।"
                ),
                TopicFaqItem(
                    "क्या पितृदोष पूर्वजों का श्राप है?",
                    "लोक-मान्यता में इसे अक्सर \"पितरों की नाराज़गी\" कहा जाता है। लेकिन हिंदू परंपरा पूर्वजों को डर के रूप में नहीं, कृतज्ञता और प्रेम से याद करने की बात करती है।"
                ),
                TopicFaqItem(
                    "क्या पितृदोष सच में होता है या अंधविश्वास है?",
                    "यह आस्था का विषय है, इसलिए राय बँटी हुई है। विद्वान भी मानते हैं कि हर पारिवारिक परेशानी को पितृदोष मान लेना ठीक नहीं।"
                ),
                TopicFaqItem(
                    "पितृदोष क्यों लगता है?",
                    "माना जाता है कि अगर किसी पूर्वज की इच्छाएँ अधूरी रह गई हों, उसकी अकाल मृत्यु हुई हो या उसके संस्कार ठीक से न हुए हों, तो इसका असर वंश में आगे जाता है।"
                ),
                TopicFaqItem(
                    "क्या अकाल मृत्यु से पितृदोष लगता है?",
                    "लोक-मान्यता में कहा जाता है कि परिवार में किसी की अकाल या दुर्घटना में मृत्यु हो और उसके संस्कार विधि से न हों, तो यह पितृदोष का कारण बन सकता है। गरुड़ पुराण में भी अकाल मृत्यु के बाद की स्थिति का वर्णन है।"
                ),
                TopicFaqItem(
                    "परिवार में एक ही व्यक्ति को पितृदोष क्यों माना जाता है?",
                    "मान्यता के अनुसार इसका असर पूरे कुल पर होता है, लेकिन घर के मुखिया या किसी एक सदस्य के जीवन में यह ज़्यादा दिखाई देता है। इसलिए एक ही घर में अनुभव अलग-अलग होते हैं।"
                ),
                TopicFaqItem(
                    "पितृदोष के लक्षण क्या माने जाते हैं?",
                    "परंपरा में बार-बार गृह क्लेश, विवाह में देरी, संतान में बाधा और काम में रुकावट को इसके लक्षण बताया जाता है। ये लक्षण इतने आम हैं कि इनमें से किसी एक के होने से पितृदोष साबित नहीं होता।"
                ),
                TopicFaqItem(
                    "श्राद्ध और तर्पण का अर्थ क्या है?",
                    "\"श्राद्ध\" शब्द \"श्रद्धा\" से बना है, यानी पूर्वजों के लिए श्रद्धा से किया गया कर्म। \"तर्पण\" का अर्थ है \"तृप्त करना\", और यह पूर्वजों को याद करने की परंपरा का हिस्सा है।"
                )
            ),
            titleEn = "Ancestral Disquiet",
            subtitleEn = "Unrest related to ancestors",
            itemsEn = listOf(
                TopicFaqItem(
                    "What is Pitr Dosh?",
                    "\"Pitr\" means father and ancestors, and \"Dosh\" means deficiency or obstacle. The belief is that an unfulfilled duty or karmic debt related to ancestors manifests as unrest in the lineage."
                ),
                TopicFaqItem(
                    "Who are Pitrs?",
                    "In Hindu belief, the souls of departed ancestors are called Pitrs and are considered divine. In the tradition of Shradh, three generations—father, grandfather, and great-grandfather—are typically remembered."
                ),
                TopicFaqItem(
                    "What is Pitr Rin (ancestral debt)?",
                    "According to scriptures, every person is born with three debts: Deva Rin, Rishi Rin, and Pitr Rin. Pitr Rin is the debt we owe to our parents and ancestors for giving us life and values."
                ),
                TopicFaqItem(
                    "Is Pitr Dosh a curse from ancestors?",
                    "Folk tradition often terms it 'anger of ancestors'. However, Hindu tradition speaks of remembering ancestors through gratitude and love rather than fear."
                ),
                TopicFaqItem(
                    "Is Pitr Dosh real or superstition?",
                    "This is a matter of faith, so opinions are divided. Scholars also note that every family trouble should not be labeled as Pitr Dosh."
                ),
                TopicFaqItem(
                    "Why does Pitr Dosh occur?",
                    "It is believed that if an ancestor's wishes remained unfulfilled, suffered an untimely death, or lacked proper final rites, the effect carries forward in the family."
                ),
                TopicFaqItem(
                    "Does untimely death cause Pitr Dosh?",
                    "Folk tradition states that if someone in the family dies untimely or in an accident without ritual rites, it can cause Pitr Dosh. Garuda Purana also describes post-death conditions."
                ),
                TopicFaqItem(
                    "Why is Pitr Dosh attributed to a single individual in a family?",
                    "According to belief, its effect spans the lineage, but it appears more prominently in the life of the household head or a specific member, so experiences differ within the same home."
                ),
                TopicFaqItem(
                    "What are considered symptoms of Pitr Dosh?",
                    "Tradition cites recurring domestic discord, delays in marriage, obstacles in children, and work roadblocks as symptoms. These symptoms are common enough that any single one does not prove Pitr Dosh."
                ),
                TopicFaqItem(
                    "What is the meaning of Shradh and Tarpana?",
                    "The word \"Shradh\" derives from \"Shraddha\" (reverence), meaning actions done for ancestors with reverence. \"Tarpana\" means \"satisfying\" and is part of the tradition of remembering ancestors."
                )
            )
        ),
        "health" to TopicFaq(
            topicId = "health",
            titleHi = "स्वास्थ्य",
            subtitleHi = "तनाव, अनिद्रा, लंबी बीमारी",
            items = listOf(
                TopicFaqItem(
                    "बिना बीमारी के भी हर समय थकान क्यों रहती है?",
                    "नींद की कमी, तनाव, ग़लत खान-पान या ख़ून की कमी जैसी चीज़ें इसके आम कारण होते हैं। परंपरा में इसे मन के भारीपन से भी जोड़ा जाता है, पर लगातार थकान में जाँच करवाना ज़रूरी है।"
                ),
                TopicFaqItem(
                    "मन और शरीर का आपस में क्या संबंध माना जाता है?",
                    "आयुर्वेद और आध्यात्मिक परंपरा दोनों मानते हैं कि मन अशांत हो तो उसका असर शरीर पर पड़ता है। आज का विज्ञान भी मानता है कि लंबा तनाव नींद, पाचन और इम्युनिटी को कमज़ोर करता है।"
                ),
                TopicFaqItem(
                    "तनाव शरीर पर कैसे असर करता है?",
                    "लंबे समय तक तनाव रहने से सिर दर्द, ब्लड प्रेशर, पेट की समस्याएँ और नींद की परेशानी बढ़ सकती है। तनाव लगातार बना रहे तो डॉक्टर या काउंसलर से बात करें।"
                ),
                TopicFaqItem(
                    "रात को नींद क्यों नहीं आती?",
                    "चिंता, देर तक मोबाइल देखना, अनियमित दिनचर्या और कैफ़ीन नींद न आने के आम कारण हैं। अनिद्रा कुछ हफ़्तों से ज़्यादा रहे तो डॉक्टर से मिलें।"
                ),
                TopicFaqItem(
                    "बुरे सपने बार-बार क्यों आते हैं?",
                    "लोक-मान्यता में इसे नकारात्मकता या ऊपरी असर से जोड़ा जाता है। विज्ञान के अनुसार तनाव, डर, किसी पुराने दुख की याद या कुछ दवाइयाँ बुरे सपनों का कारण हो सकती हैं।"
                ),
                TopicFaqItem(
                    "क्या पूर्णिमा और अमावस्या का मन और नींद पर असर पड़ता है?",
                    "परंपरा में इन दिनों मन के ज़्यादा चंचल या भारी रहने की बात कही जाती है। विज्ञान में इस पर शोध सीमित और मिले-जुले हैं; नींद या मूड की लगातार समस्या में डॉक्टर से सलाह लें।"
                ),
                TopicFaqItem(
                    "बार-बार बीमार पड़ने के पीछे क्या माना जाता है?",
                    "लोक-मान्यता में इसे घर की नकारात्मकता या नज़र से जोड़ा जाता है। व्यावहारिक रूप से कमज़ोर इम्युनिटी, पोषण की कमी या कोई छिपी बीमारी कारण हो सकती है, इसलिए जाँच करवाएँ।"
                ),
                TopicFaqItem(
                    "जब डॉक्टर भी बीमारी न पकड़ पाएँ तो लोग क्या मानते हैं?",
                    "ऐसी स्थिति में कई लोग इसे ऊपरी बाधा या पूर्वजों से जुड़ा असर मानने लगते हैं। लेकिन कई बीमारियाँ देर से पकड़ में आती हैं, इसलिए किसी दूसरे विशेषज्ञ डॉक्टर की राय लेना ज़रूरी है।"
                ),
                TopicFaqItem(
                    "क्या पिछले जन्म के कर्मों से बीमारी होती है, ऐसा माना जाता है?",
                    "कर्म-सिद्धांत में माना जाता है कि जीवन के सुख-दुख पिछले कर्मों से जुड़े होते हैं। लेकिन बीमारी का असली कारण और इलाज जानने के लिए हमेशा डॉक्टर से मिलें।"
                ),
                TopicFaqItem(
                    "क्या आस्था इलाज की जगह ले सकती है?",
                    "नहीं। आस्था मन को सहारा दे सकती है, लेकिन जाँच और इलाज की जगह नहीं ले सकती; इलाज रोकना या टालना ख़तरनाक हो सकता है।"
                )
            ),
            titleEn = "Health & Wellbeing",
            subtitleEn = "Stress, insomnia, chronic illness",
            itemsEn = listOf(
                TopicFaqItem(
                    "Why is there constant fatigue even without illness?",
                    "Sleep deprivation, stress, poor diet, or anemia are common causes. Tradition connects this to mental heaviness, but persistent fatigue requires medical checkups."
                ),
                TopicFaqItem(
                    "What is the connection between mind and body?",
                    "Both Ayurveda and spiritual traditions hold that an unsettled mind affects the body. Modern science also confirms that prolonged stress weakens sleep, digestion, and immunity."
                ),
                TopicFaqItem(
                    "How does stress affect the body?",
                    "Long-term stress can increase headaches, blood pressure, digestive issues, and sleep disturbances. If stress persists, consult a doctor or counselor."
                ),
                TopicFaqItem(
                    "Why does sleep not come at night?",
                    "Worry, late-night phone use, irregular routine, and caffeine are common causes of sleeplessness. If insomnia lasts more than a few weeks, see a doctor."
                ),
                TopicFaqItem(
                    "Why do nightmares occur repeatedly?",
                    "Folk tradition connects this to negativity or external influence. Scientifically, stress, fear, past trauma, or certain medications can cause nightmares."
                ),
                TopicFaqItem(
                    "Do Full Moon and New Moon affect mind and sleep?",
                    "Tradition notes that the mind feels more restless or heavy on these days. Scientific research on this is limited and mixed; consult a doctor for persistent sleep or mood issues."
                ),
                TopicFaqItem(
                    "What is believed behind falling sick repeatedly?",
                    "Folk tradition links this to home negativity or the evil eye. Practically, weak immunity, nutritional deficiencies, or underlying conditions could be causes, so get tested."
                ),
                TopicFaqItem(
                    "What do people believe when doctors cannot diagnose an illness?",
                    "In such cases, many attribute it to external blockages or ancestral effects. However, some conditions take time to diagnose, making a second expert medical opinion essential."
                ),
                TopicFaqItem(
                    "Is illness believed to result from past life karma?",
                    "Karmic theory holds that life's joys and sorrows link to past actions. However, always consult a doctor to understand the true cause and treatment of any illness."
                ),
                TopicFaqItem(
                    "Can faith replace medical treatment?",
                    "No. Faith can provide emotional support, but cannot replace diagnosis and treatment; stopping or delaying medical care can be dangerous."
                )
            )
        )
    )
}
