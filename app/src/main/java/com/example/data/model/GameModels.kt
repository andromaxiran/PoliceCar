package com.example.data.model

enum class EnvironmentType(
    val titleFa: String,
    val highwaySignText: String,
    val highwaySigns: List<String>,
    val roadTintHex: Long,
    val shoulderTintHex: Long,
) {
    TEHRAN_HIGHWAY(
        titleFa = "بزرگراه همت - تهران",
        highwaySignText = "تهران • همت شرق",
        highwaySigns = listOf(
            "تهران • همت شرق | خروجی کردستان",
            "بزرگراه نیایش • برج میلاد ۲ کیلومتر",
            "میدان آزادی • کنترل سرعت ۱۱۰",
            "پلیس بزرگراه • بستن کمربند الزامی است",
        ),
        roadTintHex = 0xFF282D38,
        shoulderTintHex = 0xFF3E4552,
    ),
    KARAJ_HIGHWAY(
        titleFa = "اتوبان تهران - کرج",
        highwaySignText = "کرج • ۱۵ کیلومتر",
        highwaySigns = listOf(
            "کرج • ۱۵ کیلومتر | عوارضی ۲ کیلومتر",
            "تهران • آزادراه کرج | لاین سبقت",
            "چیتگر • گرمدره | سرعت مجاز ۱۲۰",
            "واحد گشت راهور • فاصله ایمنی را رعایت کنید",
        ),
        roadTintHex = 0xFF2B303A,
        shoulderTintHex = 0xFF474E5A,
    ),
    NORTH_FOREST_FOG(
        titleFa = "جاده چالوس و شمال",
        highwaySignText = "چالوس • جاده جنگلی",
        highwaySigns = listOf(
            "چالوس • پیچ‌های خطرناک | احتیاط",
            "مرزن‌آباد • جاده جنگلی مه آلود",
            "تونل کندوان • روشن کردن چراغ الزامی",
            "رشت • نوشهر | با دنده سنگین برانید",
        ),
        roadTintHex = 0xFF232B2E,
        shoulderTintHex = 0xFF294635,
    ),
    DESERT_HIGHWAY(
        titleFa = "جاده کویر مرکزی",
        highwaySignText = "یزد • کاشان",
        highwaySigns = listOf(
            "یزد • شهر بادگیرها | ۳۵ کیلومتر",
            "کاشان • استراحتگاه کاروانسرا ۵ کیلومتر",
            "جاده کویر مرکزی • طوفان شن محتمل",
            "سمنان • نائین | سوخت‌گیری پیش رو",
        ),
        roadTintHex = 0xFF342E28,
        shoulderTintHex = 0xFF9C7A4D,
    ),
    ISFAHAN_BOULEVARD(
        titleFa = "بزرگراه زاینده‌رود اصفهان",
        highwaySignText = "اصفهان • پل خواجو",
        highwaySigns = listOf(
            "اصفهان • پل خواجو | سی‌وسه‌پل",
            "میدان نقش جهان • بلوار چهارباغ",
            "کنارگذر زاینده‌رود • سرعت مجاز ۹۰",
            "اصفهان نصف جهان • خوش آمدید",
        ),
        roadTintHex = 0xFF2C3038,
        shoulderTintHex = 0xFF6B5C49,
    ),
}

enum class WeatherType(val titleFa: String) {
    DAY("روز آفتابی"),
    SUNSET("غروب طلایی"),
    NIGHT("شب بزرگراه"),
    RAINY("بارانی و لغزنده"),
}

enum class MissionType(val titleFa: String) {
    BANK_ROBBER("سرقت مسلحانه از بانک"),
    STREET_RACER("مسابقه‌دهنده غیرمجاز"),
    STOLEN_VEHICLE("تعقیب خودروی مسروقه"),
    ILLEGAL_CARGO("محموله قاچاق"),
    GANG_LEADER("رئیس باند فراری"),
    NIGHT_PURSUIT("تعقیب شبانه"),
    RAINY_PURSUIT("عملیات در جاده بارانی"),
    FINAL_BOSS("تعقیب نهایی سردسته"),
}

enum class CivilianCarType(
    val titleFa: String,
    val lengthScale: Float,
    val widthScale: Float,
    val heightScale: Float,
) {
    PEYKAN("پیکان کلاسیک", 0.96f, 0.92f, 0.95f),
    PRIDE("پراید شهری", 0.88f, 0.86f, 0.90f),
    PEUGEOT_206("پژو ۲۰۶ هاچ‌بک", 0.89f, 0.91f, 0.92f),
    SAMAND("سمند سدان", 1.04f, 0.98f, 0.98f),
    PEUGEOT_405("پژو ۴۰۵", 1.00f, 0.96f, 0.94f),
    PEUGEOT_PARS("پژو پارس", 1.03f, 0.98f, 0.95f),
    DENA("دنا اسپرت", 1.06f, 1.00f, 0.93f),
    VANET_PICKUP("وانت نیسان آبی", 1.16f, 1.04f, 1.15f),
    CARGO_TRUCK("کامیونت باری", 1.50f, 1.15f, 1.55f),
}

enum class GraphicsQuality(val titleFa: String) {
    LOW("کم (پرفورمنس بالا)"),
    MEDIUM("متوسط (متعادل)"),
    HIGH("بالا (حداکثر جزئیات)"),
}

enum class ControlMode(val titleFa: String) {
    BUTTONS("دکمه‌های لمسی چپ و راست"),
    TILT("سنسور ژیروسکوپ + پدال"),
}

enum class SpeakerRole(val titleFa: String) {
    OFFICER("سروان کیانی"),
    DISPATCH("مرکز پیام ۱۱۰"),
    PARTNER("استوار رضایی"),
    SUSPECT("مظنون فراری"),
}

data class DialogueCue(
    val id: String,
    val speaker: SpeakerRole,
    val textFa: String,
    val voiceAssetKey: String, // Voice-over ready asset mapping key
)

data class PoliceVehicleDef(
    val id: String,
    val nameFa: String,
    val subtitleFa: String,
    val descriptionFa: String,
    val baseSpeed: Int,          // 1..100
    val baseAcceleration: Int,   // 1..100
    val baseHandling: Int,       // 1..100
    val baseDurability: Int,     // 1..100
    val baseNitro: Int,          // 1..100
    val unlockPrice: Int,
    val isPremiumPack: Boolean = false,
    val primaryColorHex: Int,
    val accentColorHex: Int,
)

data class LiveryOption(
    val id: String,
    val nameFa: String,
    val price: Int,
    val bodyHex: Int,
    val stripeHex: Int,
)

data class StoreBundle(
    val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val coinBonus: Int,
    val unlocksVehicleId: String? = null,
    val unlocksLiveryId: String? = null,
    val unlockCoinCost: Int,
    val isDailyReward: Boolean = false,
)

data class MissionDef(
    val number: Int,
    val titleFa: String,
    val suspectNameFa: String,
    val criminalCarNameFa: String,
    val criminalCarType: CivilianCarType,
    val criminalCarColorHex: Int,
    val missionType: MissionType,
    val environment: EnvironmentType,
    val weather: WeatherType,
    val timeLimitSeconds: Int,
    val suspectMaxHp: Float,
    val suspectBaseSpeedKmh: Float,
    val trafficDensity: Float, // 0.3f .. 1.0f
    val curveIntensity: Float, // 0.2f .. 1.0f
    val rewardCoins: Int,
    val briefingCue: DialogueCue,
    val chaseCues: List<DialogueCue>,
    val ramCue: DialogueCue,
    val victoryCue: DialogueCue,
    val failCue: DialogueCue,
)

object GameCatalog {
    val policeVehicles: List<PoliceVehicleDef> = listOf(
        PoliceVehicleDef(
            id = "samand_saaegheh",
            nameFa = "سمند LX صاعقه پلیس",
            subtitleFa = "خودروی ملی گشت بزرگراه",
            descriptionFa = "سمند پلیس راه با طراحی بدنه سفید و سرمه‌ای، جلوپنجره اختصاصی و استحکام بالا برای اتوبان‌های تهران و کرج.",
            baseSpeed = 60,
            baseAcceleration = 56,
            baseHandling = 65,
            baseDurability = 72,
            baseNitro = 58,
            unlockPrice = 0,
            primaryColorHex = 0xFFF4F7FC.toInt(),
            accentColorHex = 0xFF0E2C6E.toInt(),
        ),
        PoliceVehicleDef(
            id = "benz_elegance_police",
            nameFa = "بنز E240 الگانس پلیس",
            subtitleFa = "سدان تشریفاتی و رهگیر راهوار",
            descriptionFa = "مرسدس بنز الگانس افسانه‌ای بزرگراه‌های ایران با جلوپنجره کرومی کلاسیک، چراغ‌های دوبل، پایداری فوق‌العاده و کوبش سنگین.",
            baseSpeed = 76,
            baseAcceleration = 72,
            baseHandling = 78,
            baseDurability = 82,
            baseNitro = 72,
            unlockPrice = 600,
            primaryColorHex = 0xFFF7F9FC.toInt(),
            accentColorHex = 0xFF0A4D3C.toInt(),
        ),
        PoliceVehicleDef(
            id = "peugeot_405_shabah",
            nameFa = "پژو ۴۰۵ شبح رهگیر",
            subtitleFa = "رهگیر کلاسیک اتوبان",
            descriptionFa = "شتاب تند و فرمان‌پذیری تیز در لایی‌کشی بین ترافیک سنگین؛ محبوب افسران قدیمی بزرگراه.",
            baseSpeed = 68,
            baseAcceleration = 68,
            baseHandling = 72,
            baseDurability = 64,
            baseNitro = 66,
            unlockPrice = 1200,
            primaryColorHex = 0xFFEDF2FA.toInt(),
            accentColorHex = 0xFF0A47A9.toInt(),
        ),
        PoliceVehicleDef(
            id = "dena_plus_turbo_rs",
            nameFa = "دنا پلاس توربو RS",
            subtitleFa = "سدان اسپرت پلیس مدرن",
            descriptionFa = "مجهز به توربوشارژ تقویت‌شده، سیستم نیترو دوقلو و سپر ضربه‌گیر ضدتصادف.",
            baseSpeed = 81,
            baseAcceleration = 79,
            baseHandling = 82,
            baseDurability = 80,
            baseNitro = 80,
            unlockPrice = 3200,
            primaryColorHex = 0xFFE3ECFF.toInt(),
            accentColorHex = 0xFFD32F2F.toInt(),
        ),
        PoliceVehicleDef(
            id = "raad_kavir_gt",
            nameFa = "رعد کویر GT",
            subtitleFa = "کوپه تعقیب و گریز پرسرعت",
            descriptionFa = "طراحی آیرودینامیک ویژه تعقیب مسابقه‌دهندگان خیابانی با حداکثر سرعت فوق‌العاده.",
            baseSpeed = 90,
            baseAcceleration = 88,
            baseHandling = 86,
            baseDurability = 82,
            baseNitro = 88,
            unlockPrice = 6500,
            isPremiumPack = true,
            primaryColorHex = 0xFF1B243B.toInt(),
            accentColorHex = 0xFF00E5FF.toInt(),
        ),
        PoliceVehicleDef(
            id = "simorgh_phantom_x",
            nameFa = "سوپرخودرو سیمرغ فانتوم X",
            subtitleFa = "ابرخودروی فوق‌پیشرفته واحد ویژه",
            descriptionFa = "پرچمدار ناوگان تعقیب داغ؛ قدرت کوبش بی‌رقیب، شتاب فضایی و ظرفیت نیتروی فوق‌العاده.",
            baseSpeed = 98,
            baseAcceleration = 96,
            baseHandling = 94,
            baseDurability = 95,
            baseNitro = 96,
            unlockPrice = 11500,
            isPremiumPack = true,
            primaryColorHex = 0xFF0F1629.toInt(),
            accentColorHex = 0xFFFFB300.toInt(),
        ),
    )

    val liveries: List<LiveryOption> = listOf(
        LiveryOption("classic_white", "رنگ رسمی سفید و سرمه‌ای", 0, 0xFFF4F7FC.toInt(), 0xFF0E2C6E.toInt()),
        LiveryOption("rahvar_emerald", "رنگ پلیس راهوار (سفید و سبز)", 300, 0xFFF8FAFC.toInt(), 0xFF00695C.toInt()),
        LiveryOption("night_stealth", "مشکی شبانه سایه", 600, 0xFF182032.toInt(), 0xFF00E5FF.toInt()),
        LiveryOption("crimson_interceptor", "قرمز و سفید رهگیر ویژه", 900, 0xFFECEFF4.toInt(), 0xFFE53935.toInt()),
        LiveryOption("desert_gold", "طلایی کویر و سرمه‌ای", 1400, 0xFFFFC107.toInt(), 0xFF1A237E.toInt()),
        LiveryOption("emerald_north", "سبز یشمی جنگل شمال", 1200, 0xFF1B5E20.toInt(), 0xFFB9F6CA.toInt()),
    )

    val storeBundles: List<StoreBundle> = listOf(
        StoreBundle(
            id = "daily_patrol_bonus",
            titleFa = "پاداش گشت روزانه",
            subtitleFa = "دریافت ۳۵۰ سکه تشویقی فرماندهی (بدون نیاز به اینترنت)",
            coinBonus = 350,
            unlockCoinCost = 0,
            isDailyReward = true,
        ),
        StoreBundle(
            id = "livery_pack_stealth",
            titleFa = "پک بدنه سایه شبانه",
            subtitleFa = "باز کردن پوشش مشکی سایه با نوار نئون فیروزه‌ای + ۲۰۰ سکه",
            coinBonus = 200,
            unlocksLiveryId = "night_stealth",
            unlockCoinCost = 500,
        ),
        StoreBundle(
            id = "pack_raad_gt",
            titleFa = "بسته ویژه رعد کویر GT",
            subtitleFa = "دسترسی فوری به خودروی رعد کویر GT + ۸۰۰ سکه",
            coinBonus = 800,
            unlocksVehicleId = "raad_kavir_gt",
            unlockCoinCost = 6200,
        ),
        StoreBundle(
            id = "pack_simorgh_x",
            titleFa = "پک افسانه‌ای سیمرغ فانتوم X",
            subtitleFa = "قدرتمندترین ابرخودروی پلیس + ۱٬۵۰۰ سکه تشویقی",
            coinBonus = 1500,
            unlocksVehicleId = "simorgh_phantom_x",
            unlockCoinCost = 11000,
        ),
    )

    val genericChaseQuips: List<DialogueCue> = listOf(
        DialogueCue("quip_1", SpeakerRole.OFFICER, "آقا وایسا! این اتوبان ارث بابات نیست!", "vo_officer_quip_1"),
        DialogueCue("quip_2", SpeakerRole.PARTNER, "گازشو گرفته که انگار قسط ماشینشو نداده!", "vo_partner_quip_2"),
        DialogueCue("quip_3", SpeakerRole.OFFICER, "بزن کنار داداش، شاممون سرد شد!", "vo_officer_quip_3"),
        DialogueCue("quip_4", SpeakerRole.PARTNER, "این یکی دیگه فکر کرده تو فیلم هالیوودیه!", "vo_partner_quip_4"),
        DialogueCue("quip_5", SpeakerRole.OFFICER, "مرکز! مظنون داره با سرعت فضایی فرار می‌کنه!", "vo_officer_quip_5"),
        DialogueCue("quip_6", SpeakerRole.DISPATCH, "واحد تعقیب! از نیترو استفاده کنید و راه رو ببندید.", "vo_dispatch_quip_6"),
        DialogueCue("quip_7", SpeakerRole.PARTNER, "چرا اینقدر لایی می‌کشه؟ انگار امتحان گواهینامه داره!", "vo_partner_quip_7"),
        DialogueCue("quip_8", SpeakerRole.OFFICER, "الان یه ضربه جانانه به سپرش می‌زنم تا یادش بیاد قانون چیه!", "vo_officer_quip_8"),
    )
}
