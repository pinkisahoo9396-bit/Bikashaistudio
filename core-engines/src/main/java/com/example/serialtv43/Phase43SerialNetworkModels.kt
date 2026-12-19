package com.example.serialtv43

enum class SerialGenre(val code: String, val displayEnglish: String, val displayHindi: String) {
    FAMILY_DRAMA("FAMILY_DRAMA", "Family Drama", "पारिवारिक ड्रामा"),
    CINEMATIC_EPIC("CINEMATIC_EPIC", "Cinematic Epic", "सिनेमैटिक महाकाव्य"),
    SCIENCE_FICTION("SCIENCE_FICTION", "Science Fiction", "साइंस फिक्शन"),
    FANTASY("FANTASY", "Fantasy", "फैंटेसी"),
    FUTURISTIC("FUTURISTIC", "Futuristic", "भविष्यवादी"),
    THRILLER("THRILLER", "Thriller", "थ्रिलर व सस्पेंस"),
    ACTION("ACTION", "Action", "एक्शन"),
    ROMANCE("ROMANCE", "Romance", "रोमांस"),
    COMEDY("COMEDY", "Comedy", "कॉमेडी"),
    HISTORICAL("HISTORICAL", "Historical", "ऐतिहासिक"),
    REALISTIC("REALISTIC", "Realistic", "यथार्थवादी"),
    ORIGINAL_ENTERTAINMENT("ORIGINAL_ENTERTAINMENT", "Original Entertainment", "मौलिक मनोरंजन")
}

enum class SerialProductionStage(val orderIndex: Int, val code: String, val labelEnglish: String, val labelHindi: String) {
    STORY(1, "STORY", "Story", "कहानी"),
    SCREENPLAY(2, "SCREENPLAY", "Screenplay", "पटकथा"),
    CHARACTERS(3, "CHARACTERS", "Characters & DNA", "किरदार व DNA"),
    STORYBOARD(4, "STORYBOARD", "Storyboard", "स्टोरीबोर्ड"),
    SCENE_GENERATION(5, "SCENE_GENERATION", "Scene Generation", "दृश्य निर्माण"),
    VIDEO_GENERATION(6, "VIDEO_GENERATION", "Video Generation", "वीडियो जनरेशन"),
    VOICE_AND_MUSIC(7, "VOICE_AND_MUSIC", "Voice & Music", "आवाज़ व संगीत"),
    EDITING(8, "EDITING", "Editing", "एडिटिंग"),
    QUALITY_CONTROL(9, "QUALITY_CONTROL", "7-Point Quality Control", "7-पॉइंट QC जाँच"),
    LANGUAGE_VERSIONS(10, "LANGUAGE_VERSIONS", "Language Versions", "बहुभाषी डबिंग"),
    APPROVED_RELEASE(11, "APPROVED_RELEASE", "Approved Release", "स्वीकृत रिलीज़"),
    PAABXSTREEM_STREAMING(12, "PAABXSTREEM_STREAMING", "PaAbXstreem Streaming", "PaAbXstreem प्रसारण")
}

data class SerialNetworkLanguageSpec(
    val code: String,
    val nameEnglish: String,
    val nativeLabel: String,
    val defaultRegionalSlotIst: String
)

data class StreamingInfraLayerSpec(
    val number: Int,
    val nameEnglish: String,
    val nameHindi: String,
    val honestStatusTag: String, // IMPLEMENTED, TESTED, LIVE AND VERIFIED, SIMULATED, NOT CONNECTED, PENDING
    val hindiExplanation: String
)

data class SerialMonetizationModelSpec(
    val code: String,
    val titleEnglish: String,
    val titleHindi: String,
    val honestStatusTag: String,
    val hindiNote: String
)

data class SerialNetworkActionResult<T>(
    val success: Boolean,
    val data: T? = null,
    val messageEnglish: String,
    val messageHindi: String,
    val requiresOwnerApproval: Boolean = false
)

object Phase43SerialNetworkCatalog {

    const val DEFAULT_TIMEZONE_IST = "Asia/Kolkata"
    const val DEFAULT_EPISODE_MINUTES = 10
    const val MAX_EPISODES_PER_SERIAL = 1000
    const val SLOTS_PER_24H_DAY = 144 // 24 hours * 6 ten-minute slots per hour
    const val BUSINESS_CONTACT_EMAIL = "partnership.bikashaistudio@gmail.com"

    const val HONEST_24X7_TECHNICAL_NOTICE_HINDI =
        "ईमानदार तकनीकी स्थिति: सुबह 6:00 बजे IST से 24×7 हर 10 मिनट पर असली वीडियो स्ट्रीम चलाने के लिए क्लाउड GPU वीडियो जनरेशन, क्लाउड स्टोरेज, 24×7 बैकएंड सर्वर और ग्लोबल HLS/DASH CDN जोड़ना आवश्यक है। केवल मोबाइल ऐप खुला रहने से वास्तविक 24 घंटे का प्रसारण नहीं चलेगा। ऐप के भीतर 1,000-एपिसोड डेटाबेस, कंटिन्यूटी इंजन, IST EPG शेड्यूलर और बैकअप सुरक्षा प्रणाली पूरी तरह लागू व सत्यापित है।"

    val SUPPORTED_DURATIONS_MINUTES: List<Int> = listOf(10, 15, 20, 30, 45)

    val ALL_14_LANGUAGES: List<SerialNetworkLanguageSpec> = listOf(
        SerialNetworkLanguageSpec("hi", "Hindi", "हिन्दी", "06:00 IST"),
        SerialNetworkLanguageSpec("en", "English", "English", "06:10 IST"),
        SerialNetworkLanguageSpec("or", "Odia", "ଓଡ଼ିଆ", "06:20 IST"),
        SerialNetworkLanguageSpec("bn", "Bengali", "বাংলা", "06:30 IST"),
        SerialNetworkLanguageSpec("ta", "Tamil", "தமிழ்", "06:40 IST"),
        SerialNetworkLanguageSpec("te", "Telugu", "తెలుగు", "06:50 IST"),
        SerialNetworkLanguageSpec("ml", "Malayalam", "മലയാളം", "07:00 IST"),
        SerialNetworkLanguageSpec("kn", "Kannada", "ಕನ್ನಡ", "07:10 IST"),
        SerialNetworkLanguageSpec("mr", "Marathi", "मराठी", "07:20 IST"),
        SerialNetworkLanguageSpec("es", "Spanish", "Español", "07:30 IST"),
        SerialNetworkLanguageSpec("fr", "French", "Français", "07:40 IST"),
        SerialNetworkLanguageSpec("ar", "Arabic", "العربية", "07:50 IST"),
        SerialNetworkLanguageSpec("ja", "Japanese", "日本語", "08:00 IST"),
        SerialNetworkLanguageSpec("ko", "Korean", "한국어", "08:10 IST")
    )

    val ALL_18_LANGUAGES: List<SerialNetworkLanguageSpec> = ALL_14_LANGUAGES + listOf(
        SerialNetworkLanguageSpec("pa", "Punjabi", "ਪੰਜਾਬੀ", "08:20 IST"),
        SerialNetworkLanguageSpec("gu", "Gujarati", "ગુજરાતી", "08:30 IST"),
        SerialNetworkLanguageSpec("de", "German", "Deutsch", "08:40 IST"),
        SerialNetworkLanguageSpec("pt", "Portuguese", "Português", "08:50 IST")
    )

    val ALL_10_STREAMING_INFRA_LAYERS: List<StreamingInfraLayerSpec> = listOf(
        StreamingInfraLayerSpec(1, "Secure Video Storage", "सुरक्षित क्लाउड वीडियो स्टोरेज", "NOT CONNECTED", "क्लाउड ऑब्जेक्ट स्टोरेज बकेट (GCS/S3) अभी जुड़ा नहीं है; लोकल मेटाडेटा रेफरेंस तैयार है।"),
        StreamingInfraLayerSpec(2, "Video Transcoding (4K/1080p/480p)", "वीडियो ट्रांसकोडिंग पाइपलाइन", "NOT CONNECTED", "सर्वर-साइड FFmpeg/Cloud Transcoder प्रोविजनिंग शेष है।"),
        StreamingInfraLayerSpec(3, "HLS / DASH Streaming", "HLS/DASH लाइव स्ट्रीमिंग", "NOT CONNECTED", "ऐप में Media3 प्लेयर समर्थन है, पर लाइव HLS/DASH मैनिफेस्ट सर्वर अभी कनेक्ट नहीं है।"),
        StreamingInfraLayerSpec(4, "Adaptive Bitrate (ABR)", "एडैप्टिव बिटरेट (कम नेटवर्क पर भी स्पष्ट)", "PENDING", "ट्रांसकोडर और CDN जुड़ने के बाद स्वचालित बिटरेट स्विचिंग लाइव होगी।"),
        StreamingInfraLayerSpec(5, "Global CDN Integration", "ग्लोबल CDN नेटवर्क", "NOT CONNECTED", "दुनिया भर के दर्शकों हेतु Cloudflare/Cloud CDN अकाउंट जोड़ना आवश्यक है।"),
        StreamingInfraLayerSpec(6, "Playback & Asset Verification Gate", "प्रसारण से पहले एसेट सत्यापन लॉक", "TESTED", "शेड्यूलर बिना सत्यापित वीडियो एसेट के किसी भी एपिसोड को लाइव नहीं होने देता।"),
        StreamingInfraLayerSpec(7, "Subtitle Delivery (14+ Languages)", "सबटाइटल वितरण", "IMPLEMENTED", "14 भाषाओं का सबटाइटल सत्यापन गेट ऐप में कार्यरत है।"),
        StreamingInfraLayerSpec(8, "Multi-Audio Track Selection", "मल्टी-ऑडियो भाषा चयन", "IMPLEMENTED", "ऑडियो-ट्रैक मेटाडेटा व भाषा चयन ढाँचा तैयार है; बाहरी वॉइस डबिंग API शेष है।"),
        StreamingInfraLayerSpec(9, "Streaming Recovery & Auto-Retry", "विफल एपिसोड रिकवरी व रीशेड्यूल", "TESTED", "अधूरे या फेल एपिसोड का पता लगाकर कतार में ऑटो-रीट्राई व रिपोर्ट करता है।"),
        StreamingInfraLayerSpec(10, "Owner-Approved Backup Program", "मालिक-स्वीकृत बैकअप प्रोग्राम", "TESTED", "यदि निर्धारित एपिसोड तैयार न हो, तो स्वतः सुरक्षित बैकअप प्रोग्राम स्लॉट में लगता है।")
    )

    val ALL_6_MONETIZATION_MODELS: List<SerialMonetizationModelSpec> = listOf(
        SerialMonetizationModelSpec("AVOD", "Advertising-Supported Viewing", "विज्ञापन-आधारित मुफ्त स्ट्रीमिंग", "PENDING", "विज्ञापन नेटवर्क SDK व मालिक स्वीकृति के बाद सक्रिय होगा।"),
        SerialMonetizationModelSpec("PREMIUM", "Premium Memberships", "प्रीमियम विज्ञापन-मुक्त सदस्यता", "PENDING", "Google Play Billing / Razorpay KYC के बाद लाइव होगा (सत्यापित आय: INR 0.00)।"),
        SerialMonetizationModelSpec("SVOD", "Monthly / Yearly Subscriptions", "मासिक / वार्षिक OTT सब्सक्रिप्शन", "IMPLEMENTED", "INR व USD प्लान ढाँचा तैयार; वास्तविक बिलिंग लॉक है।"),
        SerialMonetizationModelSpec("SPONSORED", "Sponsored Productions", "प्रायोजित सीरियल प्रोडक्शन", "PENDING", "partnership.bikashaistudio@gmail.com पर मालिक की कानूनी स्वीकृति अनिवार्य।"),
        SerialMonetizationModelSpec("PPV", "Pay-Per-View Premieres", "पे-पर-व्यू प्रीमियर", "PENDING", "मर्चेंट गेटवे व कॉपीराइट सत्यापन के बाद।"),
        SerialMonetizationModelSpec("PARTNERSHIPS", "Authorized Partnerships", "अधिकृत ग्लोबल पार्टनरशिप", "IMPLEMENTED", "सभी अनुबंध मालिक के हस्ताक्षर के बिना लागू नहीं होंगे।")
    )
}
