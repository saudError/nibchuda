package com.example.model

enum class LearningGoal(
    val id: String,
    val title: String,
    val shortTitle: String,
    val description: String,
    val focusAreas: List<String>
) {
    DAILY_CONVERSATION(
        id = "daily_conversation",
        title = "Daily Life Conversation",
        shortTitle = "Daily Life",
        description = "Everyday chats, shopping, travel, asking questions & natural social flow",
        focusAreas = listOf("Talking with friends", "Shopping & errands", "Travel & directions", "Asking questions", "Everyday communication")
    ),
    PROFESSIONAL(
        id = "professional",
        title = "Professional Fluency",
        shortTitle = "Professional",
        description = "Job interviews, workplace meetings, introductions & formal communication",
        focusAreas = listOf("Job interviews", "Office conversations", "Professional introductions", "Meetings", "Workplace communication")
    ),
    ACCENT_TRAINING(
        id = "accent_training",
        title = "Accent & Pronunciation",
        shortTitle = "Accent",
        description = "Natural rhythm, clear consonant/vowel articulation & regional dialect control",
        focusAreas = listOf("Phonetic clarity", "Stress & intonation", "Listening precision", "Natural pacing")
    ),
    GENERAL_FLUENCY(
        id = "general_fluency",
        title = "General Fluency",
        shortTitle = "Fluency",
        description = "Balanced sentence formation, vocabulary growth, grammar & spontaneous speaking",
        focusAreas = listOf("Sentence formation", "Core vocabulary", "Grammar accuracy", "Natural conversations")
    );

    companion object {
        fun fromId(raw: String?): LearningGoal {
            return entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: DAILY_CONVERSATION
        }
    }
}

enum class CefrLevel(
    val code: String,
    val title: String,
    val summary: String,
    val order: Int
) {
    A1("A1", "Beginner", "Can understand and use familiar everyday expressions and simple phrases.", 1),
    A2("A2", "Elementary", "Can communicate in simple routine tasks and describe immediate background.", 2),
    B1("B1", "Intermediate", "Can handle travel situations, opinions, and connected everyday conversations.", 3),
    B2("B2", "Upper Intermediate", "Can interact with fluency and spontaneity on a wide range of topics.", 4),
    C1("C1", "Advanced", "Can express ideas fluently, flexibly, and effectively for social and professional use.", 5),
    C2("C2", "Mastery", "Can understand virtually everything and speak with subtle precision.", 6);

    companion object {
        fun fromCode(raw: String?): CefrLevel {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: A1
        }
    }
}

data class AccentConfig(
    val id: String,
    val label: String,
    val bcp47Locale: String,
    val voiceHint: String
)

data class VocabSeed(
    val word: String,
    val phonetic: String,
    val meaning: String,
    val exampleSentence: String
)

data class GrammarSeed(
    val topic: String,
    val explanation: String,
    val exampleMistake: String,
    val exampleCorrection: String,
    val questionPrompt: String,
    val options: List<String>,
    val correctOptionIndex: Int
)

data class ConversationScenario(
    val id: String,
    val title: String,
    val description: String,
    val goal: LearningGoal,
    val minLevel: CefrLevel = CefrLevel.A1
)

data class LanguageConfig(
    val code: String,
    val name: String,
    val nativeName: String,
    val badge: String,
    val isRtl: Boolean = false,
    val voiceAssessmentSupported: Boolean = true,
    val supportedAccents: List<AccentConfig>,
    val pronunciationTips: List<String>,
    val vocabSeeds: List<VocabSeed>,
    val grammarSeeds: List<GrammarSeed>,
    val lessonTopicBank: Map<LearningGoal, List<String>>,
    val scenarios: List<ConversationScenario>
) {
    val defaultAccent: AccentConfig
        get() = supportedAccents.first()

    fun toLanguageOption(accentId: String? = null): LanguageOption {
        val accent = supportedAccents.firstOrNull { it.id == accentId } ?: defaultAccent
        return LanguageOption(
            code = code,
            name = name,
            nativeName = nativeName,
            bcp47Locale = accent.bcp47Locale,
            badge = badge,
            isRtl = isRtl
        )
    }
}

object LanguageCatalog {
    val allConfigs: List<LanguageConfig> = listOf(
        LanguageConfig(
            code = "en",
            name = "English",
            nativeName = "English",
            badge = "EN",
            supportedAccents = listOf(
                AccentConfig("en-US", "American English", "en-US", "General American rhotic R and crisp flap-T"),
                AccentConfig("en-GB", "British English", "en-GB", "Received Pronunciation non-rhotic endings and clear T"),
                AccentConfig("en-AU", "Australian English", "en-AU", "Relaxed Australian vowel glide and rising friendliness"),
                AccentConfig("en-IN", "Indian English", "en-IN", "Clear syllable-timed Indian English articulation")
            ),
            pronunciationTips = listOf(
                "Keep 'th' (/θ/ and /ð/) light with tongue touching upper teeth, not /d/ or /t/.",
                "Contrast 'v' (upper teeth on lower lip) with rounded 'w'.",
                "Link final consonants smoothly into the next vowel sound in natural phrases."
            ),
            vocabSeeds = listOf(
                VocabSeed("Appreciate", "uh-PREE-shee-ayt", "To be grateful for something", "I really appreciate your help today."),
                VocabSeed("Schedule", "SKEJ-ool / SHED-yool", "A plan of timed activities", "Let me check my schedule for tomorrow."),
                VocabSeed("Clarify", "KLAR-ih-fy", "To make a point easier to understand", "Could you clarify what you meant by that?"),
                VocabSeed("Recommend", "rek-uh-MEND", "To suggest something as good", "What dish would you recommend here?"),
                VocabSeed("Commute", "kuh-MYOOT", "Regular travel between home and work", "My morning commute takes thirty minutes.")
            ),
            grammarSeeds = listOf(
                GrammarSeed(
                    topic = "Polite Requests with Modals",
                    explanation = "Use 'Could I' or 'Would you mind' instead of direct commands for polite daily and workplace speech.",
                    exampleMistake = "Give me the menu now.",
                    exampleCorrection = "Could I see the menu, please?",
                    questionPrompt = "Which sounds most natural and polite at a cafe?",
                    options = listOf("Could I get an iced coffee, please?", "Give me one iced coffee.", "I am wanting iced coffee."),
                    correctOptionIndex = 0
                ),
                GrammarSeed(
                    topic = "Present Perfect vs Simple Past",
                    explanation = "Use simple past with a finished time ('yesterday', 'last week'); use present perfect for life experience or unfinished time.",
                    exampleMistake = "I have visited Delhi yesterday.",
                    exampleCorrection = "I visited Delhi yesterday.",
                    questionPrompt = "Choose the grammatically accurate sentence:",
                    options = listOf("She finished the report two hours ago.", "She has finished the report two hours ago.", "She finish the report two hours ago."),
                    correctOptionIndex = 0
                )
            ),
            lessonTopicBank = mapOf(
                LearningGoal.DAILY_CONVERSATION to listOf("Warm Greetings & Small Talk", "Ordering Food & Coffee", "Asking Directions Politely", "Shopping & Returns", "Making Weekend Plans", "Doctor & Pharmacy Visits", "Sharing Daily Routines", "Handling Phone Calls"),
                LearningGoal.PROFESSIONAL to listOf("Confident Self-Introduction", "Discussing Your Role & Skills", "Running Project Check-ins", "Agreeing & Disagreeing Tactfully", "Interview Behavioral Answers", "Follow-ups & Next Steps"),
                LearningGoal.ACCENT_TRAINING to listOf("Th, V, and W Contrast", "Sentence Stress & Rhythm", "Connected Speech Linking", "Intonation for Questions", "Natural Phrasal Reductions", "Conversational Flow"),
                LearningGoal.GENERAL_FLUENCY to listOf("Building Longer Sentences", "Past Tense Storytelling", "Future Plans & Conditionals", "Expressing Clear Opinions", "Idioms in Everyday Speech", "Spontaneous Q&A Fluency")
            ),
            scenarios = listOf(
                ConversationScenario("en_cafe", "Ordering at a Busy Cafe", "Order a custom drink and ask about pastries naturally.", LearningGoal.DAILY_CONVERSATION),
                ConversationScenario("en_interview", "Tech / Office Interview", "Introduce yourself and answer a strength question.", LearningGoal.PROFESSIONAL, CefrLevel.A2),
                ConversationScenario("en_airport", "Travel & Hotel Check-in", "Confirm a booking and ask for local transit tips.", LearningGoal.DAILY_CONVERSATION)
            )
        ),
        LanguageConfig(
            code = "hi",
            name = "Hindi",
            nativeName = "हिन्दी",
            badge = "HI",
            supportedAccents = listOf(
                AccentConfig("hi-IN", "Standard Hindi (Khari Boli)", "hi-IN", "Clear Delhi/Standard Hindi pronunciation and natural cadence"),
                AccentConfig("hi-IN-colloquial", "Conversational Everyday Hindi", "hi-IN", "Relaxed everyday spoken Hindi with natural phrasing"),
                AccentConfig("hi-IN-formal", "Formal Shuddh Hindi", "hi-IN", "Respectful formal Hindi suitable for presentations and elders")
            ),
            pronunciationTips = listOf(
                "Distinguish aspirated consonants (ख, घ, थ, ध, फ, भ) with a clear burst of breath.",
                "Contrast dental (त, द) vs retroflex (ट, ड) tongue positions.",
                "Honor nasalization (अनुस्वार / चंद्रबिंदु) on endings like 'हैं' and 'मैं'."
            ),
            vocabSeeds = listOf(
                VocabSeed("स्वागत है (Swagat hai)", "svaa-gat hai", "Welcome", "हमारे घर में आपका स्वागत है।"),
                VocabSeed("माफ़ कीजिए (Maaf kijiye)", "maaf kee-ji-ye", "Excuse me / Sorry (polite)", "माफ़ कीजिए, रास्ता बता सकते हैं?"),
                VocabSeed("ज़रूर (Zaroor)", "za-roor", "Of course / Definitely", "जी हाँ, मैं ज़रूर मदद करूँगा।"),
                VocabSeed("कितना हुआ? (Kitna hua?)", "kit-naa hu-aa", "How much does it cost?", "भैया, इस चाय का कितना हुआ?"),
                VocabSeed("समझ गया (Samajh gaya)", "sa-majh ga-yaa", "I understood", "अच्छा, अब मैं पूरा समझ गया।")
            ),
            grammarSeeds = listOf(
                GrammarSeed(
                    topic = "आप vs तुम vs तू (Politeness Levels)",
                    explanation = "Use 'आप' with verbs ending in -इए / हैं for respectful or unfamiliar people, 'तुम' with friends.",
                    exampleMistake = "आप कहाँ जाता है?",
                    exampleCorrection = "आप कहाँ जा रहे हैं?",
                    questionPrompt = "Pick the respectful and grammatically right question:",
                    options = listOf("आप कैसे हैं?", "आप कैसा है?", "तुम कैसे हैं?"),
                    correctOptionIndex = 0
                ),
                GrammarSeed(
                    topic = "Gender Agreement (पुल्लिंग / स्त्रीलिंग)",
                    explanation = "Hindi verbs and adjectives agree with the subject or object gender (-आ masculine, -ई feminine).",
                    exampleMistake = "मेरी भाई घर आया।",
                    exampleCorrection = "मेरा भाई घर आया।",
                    questionPrompt = "Which sentence uses correct gender agreement?",
                    options = listOf("मेरी बहन आज आ रही है।", "मेरा बहन आज आ रहा है।", "मेरी बहन आज आ रहा है।"),
                    correctOptionIndex = 0
                )
            ),
            lessonTopicBank = mapOf(
                LearningGoal.DAILY_CONVERSATION to listOf("नमस्ते और परिचय (Greetings)", "चाय और खाना ऑर्डर करना", "रास्ता और ऑटो पूछना", "बाज़ार में मोल-भाव", "दोस्तों से बातचीत", "डॉक्टर और दवा की बात", "फ़ोन पर बात करना", "सप्ताह के प्लान"),
                LearningGoal.PROFESSIONAL to listOf("औपचारिक परिचय (आप)", "ऑफ़िस मीटिंग की शुरुआत", "इंटरव्यू में अनुभव बताना", "विनम्र असहमति", "क्लाइंट कॉल बातचीत", "प्रोजेक्ट अपडेट देना"),
                LearningGoal.ACCENT_TRAINING to listOf("अल्पप्राण और महाप्राण (क vs ख)", "ट-ठ-ड vs त-थ-द स्पष्टता", "अनुनासिक ध्वनियाँ (हैं / मैं)", "वाक्य लय और विराम", "तेज़ और स्वाभाविक बोलचाल", "संवाद अभ्यास"),
                LearningGoal.GENERAL_FLUENCY to listOf("वाक्य संरचना (SOV क्रम)", "भूतकाल और 'ने' प्रयोग", "भविष्य की योजनाएँ", "अपनी राय रखना", "मुहावरे और बोलचाल", "मुक्त संवाद प्रवाह")
            ),
            scenarios = listOf(
                ConversationScenario("hi_chai", "Ordering Chai & Samosa", "Chat casually with a street vendor in polite Hindi.", LearningGoal.DAILY_CONVERSATION),
                ConversationScenario("hi_auto", "Taking an Auto-Rickshaw", "Ask the fare and explain your destination clearly.", LearningGoal.DAILY_CONVERSATION),
                ConversationScenario("hi_office", "Office Team Check-in", "Give a short update using respectful 'आप' phrasing.", LearningGoal.PROFESSIONAL, CefrLevel.A2)
            )
        ),
        LanguageConfig(
            code = "ko",
            name = "Korean",
            nativeName = "한국어",
            badge = "KO",
            supportedAccents = listOf(
                AccentConfig("ko-KR", "Korean Standard (Seoul)", "ko-KR", "Smooth Seoul intonation and polite -요 / -습니다 endings"),
                AccentConfig("ko-KR-casual", "Conversational Seoul Youth", "ko-KR", "Natural everyday Seoul spoken cadence"),
                AccentConfig("ko-KR-busan", "Busan Regional Flavor", "ko-KR", "Distinctive pitch accent nuance from Busan")
            ),
            pronunciationTips = listOf(
                "Distinguish plain (ㄱ, ㄷ, ㅂ), aspirated (ㅋ, ㅌ, ㅍ), and tense (ㄲ, ㄸ, ㅃ) consonants.",
                "Pay attention to final batchim (받침) assimilation between syllables.",
                "Keep vowel 'ㅓ' (eo) relaxed and open, distinct from rounded 'ㅗ' (o)."
            ),
            vocabSeeds = listOf(
                VocabSeed("안녕하세요", "an-nyeong-ha-se-yo", "Hello (polite)", "안녕하세요, 오늘 기분이 어때요?"),
                VocabSeed("감사합니다", "gam-sa-ham-ni-da", "Thank you (formal)", "도와주셔서 정말 감사합니다."),
                VocabSeed("잠시만요", "jam-si-man-yo", "Excuse me / Just a moment", "잠시만요, 여기 주문할게요."),
                VocabSeed("얼마예요?", "eol-ma-ye-yo", "How much is it?", "이 아메리카노 얼마예요?"),
                VocabSeed("괜찮아요", "gwaen-cha-na-yo", "It's okay / No thank you", "봉투는 괜찮아요.")
            ),
            grammarSeeds = listOf(
                GrammarSeed(
                    topic = "Polite Sentence Endings (-아요 / -어요)",
                    explanation = "Use -아요 after bright vowels ㅏ/ㅗ and -어요 after other vowels in everyday polite speech.",
                    exampleMistake = "저는 커피 마시아요.",
                    exampleCorrection = "저는 커피 마셔요.",
                    questionPrompt = "Choose the natural polite conjugation for 먹다 (to eat):",
                    options = listOf("먹어요", "먹아요", "먹다요"),
                    correctOptionIndex = 0
                ),
                GrammarSeed(
                    topic = "Topic vs Subject Particles (은/는 vs 이/가)",
                    explanation = "Use 은/는 to introduce a topic or contrast, and 이/가 to highlight the grammatical subject.",
                    exampleMistake = "저가 한국어 공부해요.",
                    exampleCorrection = "저는 한국어를 공부해요.",
                    questionPrompt = "Which sentence correctly says 'I study Korean'?",
                    options = listOf("저는 한국어를 공부해요.", "저는 한국어에 공부해요.", "저은 한국어를 공부해요."),
                    correctOptionIndex = 0
                )
            ),
            lessonTopicBank = mapOf(
                LearningGoal.DAILY_CONVERSATION to listOf("인사와 자기소개", "카페에서 주문하기", "길 묻기와 지하철", "쇼핑과 가격 묻기", "친구와 주말 약속", "식당에서 추천 받기", "전화 통화 표현", "일상 루틴 말하기"),
                LearningGoal.PROFESSIONAL to listOf("정중한 비즈니스 인사", "직무와 경력 소개", "회의 의견 말하기", "면접 질문 답변", "정중하게 거절하기", "업무 진행 보고"),
                LearningGoal.ACCENT_TRAINING to listOf("예사소리·거센소리·된소리", "받침 연음 법칙", "어(ㅓ) vs 오(ㅗ) 모음 구별", "서울 표준 억양 패턴", "자연스러운 연결 말하기", "실전 발음 대화"),
                LearningGoal.GENERAL_FLUENCY to listOf("조사 은/는·이/가·을/를", "과거 시제 -았/었-", "미래와 계획 -(으)ㄹ 거예요", "이유 말하기 -아/어서", "의견과 감정 표현", "자연스러운 자유 대화")
            ),
            scenarios = listOf(
                ConversationScenario("ko_cafe", "Ordering in Seoul Cafe", "Order iced Americano and ask for Wi-Fi politely.", LearningGoal.DAILY_CONVERSATION),
                ConversationScenario("ko_subway", "Asking Subway Directions", "Ask which line goes to Hongdae Station.", LearningGoal.DAILY_CONVERSATION),
                ConversationScenario("ko_work", "Team Introduction", "Introduce your role formally using -습니다 endings.", LearningGoal.PROFESSIONAL, CefrLevel.A2)
            )
        ),
        LanguageConfig(
            code = "ru",
            name = "Russian",
            nativeName = "Русский",
            badge = "RU",
            supportedAccents = listOf(
                AccentConfig("ru-RU", "Standard Russian (Moscow)", "ru-RU", "Classic Moscow akanie vowel reduction and soft consonants"),
                AccentConfig("ru-RU-spb", "St. Petersburg Russian", "ru-RU", "Crisp northern enunciation and clear vowel contrast")
            ),
            pronunciationTips = listOf(
                "Unstressed 'о' sounds like 'а' in standard Moscow Russian (akanie).",
                "Master palatalized (soft) consonants before я, е, ё, ю, и, ь.",
                "Roll 'р' lightly at the front ridge behind upper teeth."
            ),
            vocabSeeds = listOf(
                VocabSeed("Здравствуйте", "zdrah-stvuy-tye", "Hello (formal)", "Здравствуйте! Как ваши дела?"),
                VocabSeed("Спасибо", "spa-see-ba", "Thank you", "Большое спасибо за помощь!"),
                VocabSeed("Извините", "eez-vee-nee-tye", "Excuse me / Sorry", "Извините, где находится метро?"),
                VocabSeed("Сколько стоит?", "skol-ka sto-eet", "How much does it cost?", "Сколько стоит этот кофе?"),
                VocabSeed("Конечно", "ka-nyesh-na", "Of course", "Да, конечно, давайте начнём.")
            ),
            grammarSeeds = listOf(
                GrammarSeed(
                    topic = "Russian Cases: Accusative Direct Object",
                    explanation = "Feminine nouns ending in -а/-я change to -у/-ю when they are the direct object of a verb.",
                    exampleMistake = "Я читаю книга.",
                    exampleCorrection = "Я читаю книгу.",
                    questionPrompt = "Which sentence is grammatically accurate?",
                    options = listOf("Я пью воду.", "Я пью вода.", "Я пью воде."),
                    correctOptionIndex = 0
                )
            ),
            lessonTopicBank = mapOf(
                LearningGoal.DAILY_CONVERSATION to listOf("Приветствие и знакомство", "Заказ в кафе", "Как пройти к метро", "Покупки и цены", "Планы на выходные", "В аптеке и у врача"),
                LearningGoal.PROFESSIONAL to listOf("Деловое представление", "Обсуждение опыта работы", "Собеседование", "Рабочие встречи", "Вежливые просьбы"),
                LearningGoal.ACCENT_TRAINING to listOf("Аканье и безударные гласные", "Твёрдые и мягкие согласные", "Звук Ы и Р", "Интонация вопроса ИК-3", "Беглая речь"),
                LearningGoal.GENERAL_FLUENCY to listOf("Падежи в жизни", "Прошедшее время", "Глаголы движения", "Выражение мнения", "Свободный диалог")
            ),
            scenarios = listOf(
                ConversationScenario("ru_cafe", "Ordering Borscht & Tea", "Order lunch politely at a Moscow bistro.", LearningGoal.DAILY_CONVERSATION),
                ConversationScenario("ru_metro", "Finding the Metro", "Ask a passerby how to reach the nearest station.", LearningGoal.DAILY_CONVERSATION)
            )
        ),
        LanguageConfig(
            code = "ja",
            name = "Japanese",
            nativeName = "日本語",
            badge = "JA",
            supportedAccents = listOf(
                AccentConfig("ja-JP", "Standard Japanese (Tokyo)", "ja-JP", "Clean Tokyo pitch accent and polite -ます/-です speech"),
                AccentConfig("ja-JP-kansai", "Kansai Dialect Flavor", "ja-JP", "Warm Osaka-style conversational rhythm")
            ),
            pronunciationTips = listOf(
                "Give every mora equal timing; hold long vowels (おう, えい) for two beats.",
                "Tap the Japanese 'r' (らりるれろ) lightly between English 'l' and 'd'.",
                "Keep final vowels short and clean without trailing diphthongs."
            ),
            vocabSeeds = listOf(
                VocabSeed("すみません", "su-mi-ma-sen", "Excuse me / Sorry", "すみません、駅はどこですか？"),
                VocabSeed("ありがとうございます", "a-ri-ga-tou go-za-i-masu", "Thank you very much", "教えてくれてありがとうございます。"),
                VocabSeed("お願いします", "o-ne-ga-i shi-masu", "Please (requesting)", "ホットコーヒーをお願いします。"),
                VocabSeed("いくらですか", "i-ku-ra de-su ka", "How much is it?", "これはいくらですか？"),
                VocabSeed("わかりました", "wa-ka-ri-ma-shi-ta", "I understand", "はい、よくわかりました。")
            ),
            grammarSeeds = listOf(
                GrammarSeed(
                    topic = "Particles は (wa), を (o), に (ni), で (de)",
                    explanation = "Use で for location of an action and に for destination or static existence.",
                    exampleMistake = "カフェにコーヒーを飲みます。",
                    exampleCorrection = "カフェでコーヒーを飲みます。",
                    questionPrompt = "Pick the natural sentence for 'I drink coffee at a cafe':",
                    options = listOf("カフェでコーヒーを飲みます。", "カフェをコーヒーに飲みます。", "カフェはコーヒーへ飲みます。"),
                    correctOptionIndex = 0
                )
            ),
            lessonTopicBank = mapOf(
                LearningGoal.DAILY_CONVERSATION to listOf("あいさつと自己紹介", "カフェ・レストランで注文", "道を聞く・電車に乗る", "買い物と値段", "週末の予定を話す", "電話やお願い"),
                LearningGoal.PROFESSIONAL to listOf("ビジネス敬語の基本", "自己紹介と仕事内容", "会議での発言", "面接の質問練習", "丁寧な断り方"),
                LearningGoal.ACCENT_TRAINING to listOf("モーラと長音・促音", "東京アクセントの基礎", "ら行の自然な発音", "無声化（です・ます）", "会話のリズム"),
                LearningGoal.GENERAL_FLUENCY to listOf("助詞の使い方", "て形とお願い表現", "過去形と経験", "理由を説明する（から・ので）", "フリートーク")
            ),
            scenarios = listOf(
                ConversationScenario("ja_izakaya", "Ordering at an Izakaya", "Order dishes politely and ask for recommendations.", LearningGoal.DAILY_CONVERSATION),
                ConversationScenario("ja_train", "Buying a Train Ticket", "Ask which platform goes to Shibuya.", LearningGoal.DAILY_CONVERSATION)
            )
        ),
        LanguageConfig(
            code = "zh",
            name = "Chinese (Mandarin)",
            nativeName = "中文",
            badge = "ZH",
            supportedAccents = listOf(
                AccentConfig("zh-CN", "Standard Mandarin (Putonghua)", "zh-CN", "Standard Beijing/Putonghua 4 tones + neutral tone"),
                AccentConfig("zh-TW", "Taiwanese Mandarin", "zh-TW", "Softer Taiwanese Mandarin tone flow and phrasing")
            ),
            pronunciationTips = listOf(
                "Keep all four Mandarin tones distinct—pitch contour changes word meaning completely.",
                "Distinguish retroflex zh/ch/sh/r from flat z/c/s and palatal j/q/x.",
                "Apply third-tone sandhi naturally (你好 ní hǎo)."
            ),
            vocabSeeds = listOf(
                VocabSeed("你好", "nǐ hǎo", "Hello", "你好，很高兴认识你！"),
                VocabSeed("谢谢", "xiè xie", "Thank you", "太谢谢你的帮忙了。"),
                VocabSeed("请问", "qǐng wèn", "Excuse me (may I ask)", "请问洗手间在哪里？"),
                VocabSeed("多少钱", "duō shao qián", "How much money?", "请问这杯茶多少钱？"),
                VocabSeed("没关系", "méi guān xi", "No problem / It's okay", "没关系，我们再试一次。")
            ),
            grammarSeeds = listOf(
                GrammarSeed(
                    topic = "Measure Words (个, 杯, 本)",
                    explanation = "Always place an appropriate measure word between a number/demonstrative and a noun.",
                    exampleMistake = "我要一咖啡。",
                    exampleCorrection = "我要一杯咖啡。",
                    questionPrompt = "How do you politely order one cup of tea?",
                    options = listOf("我要一杯茶。", "我要一个茶去。", "我要一茶。"),
                    correctOptionIndex = 0
                )
            ),
            lessonTopicBank = mapOf(
                LearningGoal.DAILY_CONVERSATION to listOf("打招呼与自我介绍", "点餐与喝茶", "问路与坐地铁", "买东西和砍价", "周末计划", "日常交流"),
                LearningGoal.PROFESSIONAL to listOf("商务问候", "介绍工作经验", "会议沟通", "面试问答", "礼貌表达意见"),
                LearningGoal.ACCENT_TRAINING to listOf("四声与轻声", "声调变化（变调）", "zh/ch/sh 与 z/c/s", "j/q/x 发音技巧", "自然语流"),
                LearningGoal.GENERAL_FLUENCY to listOf("常用量词", "了与过表达完成", "时间与地点词序", "表达原因和想法", "自由对话")
            ),
            scenarios = listOf(
                ConversationScenario("zh_tea", "Ordering Bubble Tea", "Pick sweetness and ice level naturally in Mandarin.", LearningGoal.DAILY_CONVERSATION),
                ConversationScenario("zh_taxi", "Taking a Taxi", "Tell the driver your destination and ask ETA.", LearningGoal.DAILY_CONVERSATION)
            )
        ),
        LanguageConfig(
            code = "fr",
            name = "French",
            nativeName = "Français",
            badge = "FR",
            supportedAccents = listOf(
                AccentConfig("fr-FR", "Parisian French", "fr-FR", "Standard Metropolitan French liaison and nasal vowels"),
                AccentConfig("fr-CA", "Canadian French", "fr-CA", "Quebec French cadence and everyday idioms")
            ),
            pronunciationTips = listOf(
                "Round lips tightly for 'u' (/y/) while keeping tongue forward, unlike 'ou' (/u/).",
                "Don't pronounce silent final consonants unless linking with a following vowel (liaison).",
                "Nasalize -an/-en, -on, -in smoothly without closing with a hard 'n' or 'g'."
            ),
            vocabSeeds = listOf(
                VocabSeed("Bonjour", "bohn-zhoor", "Hello / Good day", "Bonjour ! Comment allez-vous ?"),
                VocabSeed("S'il vous plaît", "seel voo pleh", "Please (polite)", "Un café allongé, s'il vous plaît."),
                VocabSeed("Excusez-moi", "ek-skyoo-zay mwa", "Excuse me", "Excusez-moi, où est la gare ?"),
                VocabSeed("C'est combien ?", "seh kohm-byen", "How much is it?", "C'est combien pour cette baguette ?"),
                VocabSeed("Pas de souci", "pah duh soo-see", "No worries", "Pas de souci, on recommence !")
            ),
            grammarSeeds = listOf(
                GrammarSeed(
                    topic = "Tu vs Vous & Polite Requests (Je voudrais)",
                    explanation = "Use 'vous' and 'Je voudrais...' with strangers, shopkeepers, and colleagues.",
                    exampleMistake = "Je veux un croissant.",
                    exampleCorrection = "Je voudrais un croissant, s'il vous plaît.",
                    questionPrompt = "Which phrasing sounds polite at a Parisian bakery?",
                    options = listOf("Je voudrais une baguette, s'il vous plaît.", "Donne-moi une baguette.", "Moi vouloir baguette."),
                    correctOptionIndex = 0
                )
            ),
            lessonTopicBank = mapOf(
                LearningGoal.DAILY_CONVERSATION to listOf("Saluer et se présenter", "Commander au café", "Demander son chemin", "Faire les courses", "Parler du week-end", "Chez le médecin"),
                LearningGoal.PROFESSIONAL to listOf("Présentation professionnelle", "Réunions en français", "Entretien d'embauche", "Exprimer son avis", "Appels clients"),
                LearningGoal.ACCENT_TRAINING to listOf("Voyelles nasales (on, an, in)", "Le son U vs OU", "Le R français", "Liaisons naturelles", "Rythme et fluidité"),
                LearningGoal.GENERAL_FLUENCY to listOf("Passé composé vs imparfait", "Les pronoms y et en", "Le futur proche", "Donner son opinion", "Conversation libre")
            ),
            scenarios = listOf(
                ConversationScenario("fr_boulangerie", "At a French Bakery", "Order pastries politely using 'Je voudrais'.", LearningGoal.DAILY_CONVERSATION),
                ConversationScenario("fr_cafe", "Meeting a Friend", "Catch up over coffee and ask about their week.", LearningGoal.DAILY_CONVERSATION)
            )
        ),
        LanguageConfig(
            code = "de",
            name = "German",
            nativeName = "Deutsch",
            badge = "DE",
            supportedAccents = listOf(
                AccentConfig("de-DE", "Standard German (Hochdeutsch)", "de-DE", "Clear Standard German articulation and V2 word order"),
                AccentConfig("de-AT", "Austrian German", "de-AT", "Warm Viennese/Austrian rhythm and vocabulary nuances")
            ),
            pronunciationTips = listOf(
                "Pronounce umlauts (ä, ö, ü) distinctly—especially rounded 'ü' and 'ö'.",
                "Keep 'ch' soft after e/i (ich) and throaty after a/o/u (Buch).",
                "Pronounce 'w' like an English 'v' and 'v' usually like an 'f'."
            ),
            vocabSeeds = listOf(
                VocabSeed("Guten Tag", "GOO-ten tahk", "Hello / Good day", "Guten Tag! Wie geht es Ihnen?"),
                VocabSeed("Entschuldigung", "ent-SHOOL-dee-goong", "Excuse me / Sorry", "Entschuldigung, sprechen Sie Englisch?"),
                VocabSeed("Ich hätte gern...", "ikh HET-uh gern", "I would like...", "Ich hätte gern einen Kaffee, bitte."),
                VocabSeed("Was kostet das?", "vas KOS-tet das", "How much does this cost?", "Entschuldigung, was kostet das?"),
                VocabSeed("Kein Problem", "kine pro-BLAME", "No problem", "Kein Problem, versuchen wir es noch einmal!")
            ),
            grammarSeeds = listOf(
                GrammarSeed(
                    topic = "Verb-Second (V2) Word Order",
                    explanation = "In German main clauses, the conjugated verb always stays in the second grammatical position.",
                    exampleMistake = "Heute ich gehe ins Büro.",
                    exampleCorrection = "Heute gehe ich ins Büro.",
                    questionPrompt = "Choose the sentence with correct German word order:",
                    options = listOf("Morgen fahre ich nach Berlin.", "Morgen ich fahre nach Berlin.", "Ich morgen fahre nach Berlin."),
                    correctOptionIndex = 0
                )
            ),
            lessonTopicBank = mapOf(
                LearningGoal.DAILY_CONVERSATION to listOf("Begrüßung & Vorstellung", "Im Café bestellen", "Nach dem Weg fragen", "Einkaufen & Preise", "Freizeit & Wochenende", "Arztbesuch"),
                LearningGoal.PROFESSIONAL to listOf("Berufliche Vorstellung", "Meetings auf Deutsch", "Vorstellungsgespräch", "Höfliche Bitten (Könnten Sie...)", "Telefonate im Büro"),
                LearningGoal.ACCENT_TRAINING to listOf("Umlaute ä, ö, ü", "Ich-Laut vs Ach-Laut", "Sp/St und W/V", "Satzmelodie", "Flüssiges Sprechen"),
                LearningGoal.GENERAL_FLUENCY to listOf("Verb-Zweit-Position", "Perfekt (Vergangenheit)", "Modalverben", "Nebensätze mit weil/dass", "Freie Konversation")
            ),
            scenarios = listOf(
                ConversationScenario("de_bakery", "Ordering at a Bäckerei", "Ask for rolls and coffee politely with 'Ich hätte gern'.", LearningGoal.DAILY_CONVERSATION),
                ConversationScenario("de_office", "First Day at Office", "Introduce your team role in polite 'Sie' form.", LearningGoal.PROFESSIONAL, CefrLevel.A2)
            )
        ),
        LanguageConfig(
            code = "es",
            name = "Spanish",
            nativeName = "Español",
            badge = "ES",
            supportedAccents = listOf(
                AccentConfig("es-MX", "Latin American / Mexican Spanish", "es-MX", "Neutral Latin American 'seseo' pronunciation and warm rhythm"),
                AccentConfig("es-ES", "Castilian Spanish (Spain)", "es-ES", "Peninsular Spanish 'distinción' (z/c) and vosotros")
            ),
            pronunciationTips = listOf(
                "Keep all five Spanish vowels (a, e, i, o, u) crisp and pure without sliding.",
                "Tap single 'r' lightly once; trill double 'rr' steadily.",
                "Pronounce 'h' completely silent (hola, ahora)."
            ),
            vocabSeeds = listOf(
                VocabSeed("¡Mucho gusto!", "MOO-choh GOOS-toh", "Nice to meet you!", "Hola, soy Ana. ¡Mucho gusto!"),
                VocabSeed("Disculpe", "dees-KOOL-peh", "Excuse me (polite)", "Disculpe, ¿dónde está la parada?"),
                VocabSeed("¿Cuánto cuesta?", "KWAN-toh KWES-tah", "How much does it cost?", "¿Cuánto cuesta esta camisa?"),
                VocabSeed("Me gustaría...", "meh goos-tah-REE-ah", "I would like...", "Me gustaría un café con leche, por favor."),
                VocabSeed("¡Claro que sí!", "KLAH-roh keh see", "Of course!", "¡Claro que sí! Te ayudo ahora.")
            ),
            grammarSeeds = listOf(
                GrammarSeed(
                    topic = "Ser vs Estar (To Be)",
                    explanation = "Use 'ser' for identity, origin, and permanent traits; use 'estar' for location, feelings, and temporary states.",
                    exampleMistake = "Estoy de India y soy cansado.",
                    exampleCorrection = "Soy de India y estoy cansado.",
                    questionPrompt = "Which sentence correctly expresses location and feeling?",
                    options = listOf("Estoy en casa y estoy feliz.", "Soy en casa y soy feliz.", "Estoy en casa y soy cansado."),
                    correctOptionIndex = 0
                )
            ),
            lessonTopicBank = mapOf(
                LearningGoal.DAILY_CONVERSATION to listOf("Saludos y presentaciones", "Pedir en un café", "Preguntar direcciones", "De compras", "Planes de fin de semana", "Conversación cotidiana"),
                LearningGoal.PROFESSIONAL to listOf("Presentación laboral", "Entrevista de trabajo", "Reuniones en español", "Pedir favores con cortesía", "Comunicación con clientes"),
                LearningGoal.ACCENT_TRAINING to listOf("Vocales puras a-e-i-o-u", "R suave vs RR vibrante", "H muda y J/G", "Acentuación de palabras", "Ritmo conversacional"),
                LearningGoal.GENERAL_FLUENCY to listOf("Ser vs Estar", "Pretérito vs Imperfecto", "Por vs Para", "Expresar opiniones", "Conversación libre")
            ),
            scenarios = listOf(
                ConversationScenario("es_tacos", "Ordering Street Food", "Order tacos and ask which salsa is spicy.", LearningGoal.DAILY_CONVERSATION),
                ConversationScenario("es_hotel", "Checking into a Hotel", "Confirm your room and ask for breakfast hours.", LearningGoal.DAILY_CONVERSATION)
            )
        ),
        LanguageConfig(
            code = "ar",
            name = "Arabic",
            nativeName = "العربية",
            badge = "AR",
            isRtl = true,
            supportedAccents = listOf(
                AccentConfig("ar-SA", "Modern Standard Arabic (MSA)", "ar-SA", "Clear Modern Standard Arabic understood across the Arab world"),
                AccentConfig("ar-EG", "Egyptian Arabic", "ar-EG", "Natural Cairo everyday conversational Arabic"),
                AccentConfig("ar-AE", "Gulf Arabic (Khaleeji)", "ar-AE", "Polite Gulf dialect cadence and greetings")
            ),
            pronunciationTips = listOf(
                "Distinguish emphatic consonants (ص، ض، ط، ظ) with a deeper throat resonance.",
                "Practice pharyngeal sounds (ع and ح) gently without straining.",
                "Keep short vs long vowels clear (a vs aa) because length changes meaning."
            ),
            vocabSeeds = listOf(
                VocabSeed("مرحباً (Marhaban)", "mar-ha-ban", "Hello", "مرحباً! كيف حالك اليوم؟"),
                VocabSeed("شكراً جزيلاً", "shuk-ran ja-zee-lan", "Thank you very much", "شكراً جزيلاً على مساعدتك."),
                VocabSeed("من فضلك", "min fad-lak", "Please", "أريد كوب ماء، من فضلك."),
                VocabSeed("بكم هذا؟", "bi-kam ha-dha", "How much is this?", "عفواً، بكم هذا الكتاب؟"),
                VocabSeed("بكل سرور", "bi-kull su-roor", "With pleasure", "أهلاً بك، بكل سرور!")
            ),
            grammarSeeds = listOf(
                GrammarSeed(
                    topic = "Masculine & Feminine Agreement",
                    explanation = "Arabic adjectives and verbs match the gender of the person or noun (usually -ة for feminine).",
                    exampleMistake = "أنتِ طالب مجتهد.",
                    exampleCorrection = "أنتِ طالبة مجتهدة.",
                    questionPrompt = "Choose the accurate greeting when speaking to a woman:",
                    options = listOf("كيف حالكِ اليوم؟", "كيف حالكَ اليوم أنتم؟", "مرحباً هو جيد"),
                    correctOptionIndex = 0
                )
            ),
            lessonTopicBank = mapOf(
                LearningGoal.DAILY_CONVERSATION to listOf("التحية والتعارف", "الطلب في المقهى", "السؤال عن الطريق", "التسوق والأسعار", "الحديث عن اليوم", "خطط عطلة نهاية الأسبوع"),
                LearningGoal.PROFESSIONAL to listOf("التعريف المهني", "محادثات المكتب", "مقابلة العمل", "الاجتماعات الرسمية", "الردود المهذبة"),
                LearningGoal.ACCENT_TRAINING to listOf("الحروف المفخمة والمرققة", "مخرج العين والحاء", "المد الطويل والقصير", "إيقاع النطق العربي", "التحدث بطلاقة"),
                LearningGoal.GENERAL_FLUENCY to listOf("الجملة الاسمية والفعلية", "الماضي والمضارع", "الضمائر والمذكر والمؤنث", "التعبير عن الرأي", "محادثة مفتوحة")
            ),
            scenarios = listOf(
                ConversationScenario("ar_cafe", "Ordering Arabic Coffee", "Order coffee and dates politely in your chosen dialect.", LearningGoal.DAILY_CONVERSATION),
                ConversationScenario("ar_souk", "Shopping at the Market", "Ask the price and greet the shopkeeper warmly.", LearningGoal.DAILY_CONVERSATION)
            )
        )
    )

    val allOptions: List<LanguageOption> by lazy {
        allConfigs.map { it.toLanguageOption() }
    }

    fun getConfig(code: String?): LanguageConfig {
        return allConfigs.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: allConfigs.first { it.code == "en" }
    }

    fun getAccent(languageCode: String?, accentId: String?): AccentConfig {
        val config = getConfig(languageCode)
        return config.supportedAccents.firstOrNull { it.id == accentId } ?: config.defaultAccent
    }
}
