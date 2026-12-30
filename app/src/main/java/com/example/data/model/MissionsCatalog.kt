package com.example.data.model

object MissionsCatalog {

    private data class MissionTemplate(
        val titleFa: String,
        val suspectNameFa: String,
        val carNameFa: String,
        val carType: CivilianCarType,
        val carColorHex: Int,
        val type: MissionType,
        val env: EnvironmentType,
        val weather: WeatherType,
        val briefing: String,
        val chase1: String,
        val chase2: String,
        val ram: String,
        val victory: String,
        val fail: String,
    )

    private val templates = listOf(
        MissionTemplate(
            "سرقت از شعبه همت", "رضا کلاش", "پراید هاچ‌بک قرمز", CivilianCarType.PRIDE, 0xFFD32F2F.toInt(),
            MissionType.BANK_ROBBER, EnvironmentType.TEHRAN_HIGHWAY, WeatherType.DAY,
            "مظنون با کیسه اسکناس از بانک خیابان گاندی زده بیرون و وارد همت شده!",
            "آقا وایسا! این اتوبان ارث بابات نیست!",
            "گازشو گرفته که انگار قسط ماشینشو نداده!",
            "بگیرش سروان! سپرش داغون شد!",
            "دمت گرم سروان! پول‌های بانک برگشت سر جاش.",
            "از خروجی یادگار پیچید و گم شد!"
        ),
        MissionTemplate(
            "دزد خودروی کلاسیک", "حسین پیچی", "پیکان جوانان نارنجی", CivilianCarType.PEYKAN, 0xFFFF6D00.toInt(),
            MissionType.STOLEN_VEHICLE, EnvironmentType.TEHRAN_HIGHWAY, WeatherType.DAY,
            "یه پیکان کلکسیونی رو از نمایشگاه دزدیده و تو بزرگراه نیایش تخته گاز میره.",
            "بزن کنار داداش، شاممون سرد شد!",
            "عجب پیکانیه، صداش از جت بیشتره!",
            "یه ضربه دیگه، دیگه موتور نداره فرار کنه!",
            "پیکان کلکسیونی صحیح و سالم تحویل صاحبش شد!",
            "ترافیک رو پیچوند و فرار کرد!"
        ),
        MissionTemplate(
            "شرط‌بندی در اتوبان کرج", "امیر توربو", "پژو ۴۰۵ نقره‌ای", CivilianCarType.PEUGEOT_405, 0xFFB0BEC5.toInt(),
            MissionType.STREET_RACER, EnvironmentType.KARAJ_HIGHWAY, WeatherType.DAY,
            "مسابقه‌دهنده غیرمجاز با سرعت خطرناک بین ماشین‌های اتوبان کرج لایی می‌کشه!",
            "این یکی دیگه فکر کرده تو فیلم هالیوودیه!",
            "مرکز! مظنون داره با سرعت فضایی فرار می‌کنه!",
            "تق! ببین چطور لرزید ماشینش!",
            "مسابقه‌دهنده نقره‌داغ شد و گواهینامه‌ش ضبط شد.",
            "به عوارضی کرج رسید و ناپدید شد!"
        ),
        MissionTemplate(
            "کامیون قطعات قاچاق", "ممد سنگین", "کامیونت باری زرد", CivilianCarType.CARGO_TRUCK, 0xFFFBC02D.toInt(),
            MissionType.ILLEGAL_CARGO, EnvironmentType.KARAJ_HIGHWAY, WeatherType.SUNSET,
            "کامیونت حامل قطعات خودروی قاچاق از ایست بازرسی رد شده!",
            "بار سنگین داره، ولی عجب فراری می‌کنه!",
            "بزن کنار دیگه، ترافیکو قفل کردی!",
            "عجب ضربه‌ای! بدنه کامیونت قر شد!",
            "محموله قاچاق توقیف شد. آفرین افسر!",
            "وارد جاده قدیم شد و دستمون بهش نرسید!"
        ),
        MissionTemplate(
            "فرار در غروب چالوس", "فرهاد مه‌شکن", "سمند مشکی", CivilianCarType.SAMAND, 0xFF263238.toInt(),
            MissionType.STOLEN_VEHICLE, EnvironmentType.NORTH_FOREST_FOG, WeatherType.SUNSET,
            "مظنون تو پیچ‌وخم مه‌آلود جاده شمال داره به سمت مرزن‌آباد فرار می‌کنه.",
            "تو این مه هم ول‌کن نیست! چراغارو روشن کن!",
            "آقا سرعتو کم کن، اینجا جاده چالوسه نه پیست آزادی!",
            "گرفتیمش! بدجور کوبیدیم به گلگیرش!",
            "تو دل مه دستگیر شد! عملیات عالی بود.",
            "تو مه غلیظ ناپدید شد!"
        ),
        MissionTemplate(
            "کورس شبانه همت", "شایان نئون", "دنا پلاس آبی", CivilianCarType.DENA, 0xFF00B0FF.toInt(),
            MissionType.NIGHT_PURSUIT, EnvironmentType.TEHRAN_HIGHWAY, WeatherType.NIGHT,
            "نیمه‌شب تو بزرگراه همت با نوربالا و اگزوز پرصدا مردم رو کلافه کرده!",
            "آژیر رو بزن سروان، حالشو بگیریم!",
            "نوربالای ما قوی‌تره داداش، راه فرار نداری!",
            "بوم! صدای تق‌وتوق اگزوزش قطع شد!",
            "خیابان‌های شبانه تهران دوباره آروم شد.",
            "چراغاشو خاموش کرد و از دید محو شد!"
        ),
        MissionTemplate(
            "سرقت طلا در اصفهان", "سهراب زاینده", "پژو پارس سفید", CivilianCarType.PEUGEOT_PARS, 0xFFF5F5F5.toInt(),
            MissionType.BANK_ROBBER, EnvironmentType.ISFAHAN_BOULEVARD, WeatherType.DAY,
            "از طلافروشی نزدیک سی‌وسه‌پل سرقت کرده و تو بزرگراه کمربندی میره!",
            "این پارس سفیده مثل برق میره، نیترو یادت نره!",
            "بزن کنار عمو، پل خواجو منتظر ما نیست!",
            "ضربه عالی! سپر عقبش افتاد!",
            "طلاها قبل از خروج از اصفهان پس گرفته شد!",
            "از کمربندی جنوب خارج شد!"
        ),
        MissionTemplate(
            "بارانی در جاده رشت", "کیوان بارونی", "پژو ۴۰۵ زرشکی", CivilianCarType.PEUGEOT_405, 0xFF880E4F.toInt(),
            MissionType.RAINY_PURSUIT, EnvironmentType.NORTH_FOREST_FOG, WeatherType.RAINY,
            "زیر بارون شدید شمال داره فرار می‌کنه. جاده لیزه، مواظب سر خوردن باش!",
            "اسفالت خیسه سروان، سر پیچ‌ها گازو کنترل کن!",
            "فکر کرده تو بارون نمی‌تونیم بگیریمش!",
            "آفرین! یه ضربه جانانه به درِ شاگرد!",
            "در سخت‌ترین شرایط جوی هم قانون پیروز شد!",
            "زیر بارون شدید از دستمون در رفت!"
        ),
        MissionTemplate(
            "شبح کویر یزد", "ناصرتوفان", "سمند طلایی", CivilianCarType.SAMAND, 0xFFFFB300.toInt(),
            MissionType.ILLEGAL_CARGO, EnvironmentType.DESERT_HIGHWAY, WeatherType.DAY,
            "حامل گنجینه باستانی دزدیده‌شده تو اتوبان مستقیم کویر به سمت کاشانه!",
            "تو این گرمای کویر تهویه ما خنکه، ولی اعصابمون داغه!",
            "گازشو بگیر، مسیر صافه و وقت طلا!",
            "ضربه محکم! لاستیک عقبش پنچر شد!",
            "میراث فرهنگی نجات پیدا کرد! دست مریزاد!",
            "تو گردوخاک جاده کویر گم شد!"
        ),
        MissionTemplate(
            "سردسته باند اول: عقرب کرج", "بهرام عقرب", "دنا اسپرت مشکی", CivilianCarType.DENA, 0xFF1C1C24.toInt(),
            MissionType.GANG_LEADER, EnvironmentType.KARAJ_HIGHWAY, WeatherType.NIGHT,
            "رهبر باند سرقت خودروهای لوکس شخصاً پشت فرمانه! خیلی زرنگ و خشنه.",
            "خودش بود! عقرب کرج تو تور افتاده، ولش نکن!",
            "آقا وایسا! دیگه ته خطته!",
            "ضربه سنگین! کاپوتش دود کرده!",
            "باند اول متلاشی شد! ترفیع در راهه سروان!",
            "عقرب کرج این بار هم از چنگمون در رفت!"
        ),
        MissionTemplate(
            "تعقیب در اتوبان یادگار", "مانی سرعت", "پژو پارس مشکی", CivilianCarType.PEUGEOT_PARS, 0xFF212121.toInt(),
            MissionType.STREET_RACER, EnvironmentType.TEHRAN_HIGHWAY, WeatherType.SUNSET,
            "در ترافیک غروب تهران با تغییر لاین ناگهانی همه رو به دردسر انداخته!",
            "لایی کشیدن تو غروب همت کار بچه‌گانه است!",
            "بزن کنار، الان ترافیکو رد می‌کنیم و می‌گیریمت!",
            "بنگ! از لاین کنار هلش دادیم!",
            "ترافیک غروب نجات پیدا کرد!",
            "تو شلوغی تونل نیایش گم شد!"
        ),
        MissionTemplate(
            "محموله شبانه کویر", "قاسم بیابونی", "کامیونت باری سفید", CivilianCarType.CARGO_TRUCK, 0xFFE0E0E0.toInt(),
            MissionType.NIGHT_PURSUIT, EnvironmentType.DESERT_HIGHWAY, WeatherType.NIGHT,
            "در تاریکی مطلق جاده کویر چراغ‌هاشو خاموش کرده و بار قاچاق می‌بره.",
            "نوربالای پلیسی بزن ببینیم کجا قایم شده!",
            "مرکز! یه کامیونت بی‌چراغ با سرعت ۱۴۰ تا می‌ره!",
            "ضربه محکم به سپر عقب کامیون!",
            "کامیون متوقف و راننده دستگیر شد.",
            "از جاده خاکی فرار کرد!"
        ),
        MissionTemplate(
            "باران شبانه اصفهان", "نیما طوفان", "پژو ۴۰۵ سبز یشمی", CivilianCarType.PEUGEOT_405, 0xFF1B5E20.toInt(),
            MissionType.RAINY_PURSUIT, EnvironmentType.ISFAHAN_BOULEVARD, WeatherType.RAINY,
            "در شب بارانی اصفهان با خودروی مسروقه به سمت پل شهرستان فرار می‌کنه.",
            "زمین خیسه، اما نیتروی ما خشک و آماده است!",
            "بزن کنار داداش، بارون بهونه‌ت نشه!",
            "کوبیدیم بهش! کنترلش رو از دست داد!",
            "مظنون تو حاشیه زاینده‌رود تسلیم شد!",
            "به سمت جاده شیراز گریخت!"
        ),
        MissionTemplate(
            "سرقت دیجیتال تهران", "سعید هکر", "دنا پلاس نقره‌ای", CivilianCarType.DENA, 0xFF90A4AE.toInt(),
            MissionType.BANK_ROBBER, EnvironmentType.TEHRAN_HIGHWAY, WeatherType.NIGHT,
            "سرورهای بانکی رو سرقت کرده و از بزرگراه حکیم به سمت شرق فرار می‌کنه.",
            "این یکی با لپ‌تاپ تو ماشین داره می‌تازه!",
            "گازشو گرفته که انگار وای‌فاش داره قطع میشه!",
            "تق! سرورها افتادن کف ماشینش!",
            "اطلاعات بانکی ایمن شد. خسته نباشید!",
            "سرعتش بیشتر از ما بود!"
        ),
        MissionTemplate(
            "غرش در جنگل‌های گیلان", "یاشار گیلانی", "پیکان استیشن آبی", CivilianCarType.PEYKAN, 0xFF1976D2.toInt(),
            MissionType.ILLEGAL_CARGO, EnvironmentType.NORTH_FOREST_FOG, WeatherType.DAY,
            "پیکان تقویت‌شده با موتور توربو! گول ظاهرش رو نخور سروان.",
            "یا ابلفضل! این پیکانه یا جت جنگنده؟!",
            "آقا وایسا ببینم زیر کاپوتت چی بستی!",
            "بالاخره گرفتیمش! چه ضربه تمیزی!",
            "موتور دست‌سازش توقیف شد!",
            "تو جاده فرعی جنگلی محو شد!"
        ),
        MissionTemplate(
            "آتش در غروب کویر", "حامد آتیشی", "پژو پارس نارنجی", CivilianCarType.PEUGEOT_PARS, 0xFFE65100.toInt(),
            MissionType.STREET_RACER, EnvironmentType.DESERT_HIGHWAY, WeatherType.SUNSET,
            "رکوردشکنی غیرقانونی سرعت در اتوبان مستقیم کاشان.",
            "گرمای غروب کویر با آژیر ما داغ‌تر هم میشه!",
            "نیترو رو نگه دار برای ضربه نهایی!",
            "کوبیدیم به گلگیرش! دیگه راه نمیره!",
            "رکوردش شکسته شد، ولی با برگه جریمه!",
            "مثل سراب ناپدید شد!"
        ),
        MissionTemplate(
            "تعقیب در اتوبان آزادگان", "کریم تندرو", "سمند سرمه‌ای", CivilianCarType.SAMAND, 0xFF1A237E.toInt(),
            MissionType.STOLEN_VEHICLE, EnvironmentType.TEHRAN_HIGHWAY, WeatherType.RAINY,
            "تو شلوغی بارانی آزادگان بین کامیون‌ها زیگزاگ می‌ره!",
            "مواظب کامیون‌ها باش افسر، این بابا کله‌خره!",
            "این یکی دیگه فکر کرده تو فیلم هالیوودیه!",
            "ضربه عالی وسط لاین سوم!",
            "سمند مسروقه سالم برگشت!",
            "از خروجی بهشت زهرا در رفت!"
        ),
        MissionTemplate(
            "مسابقه مرگ در کرج", "پارسا نیترو", "دنا پلاس قرمز", CivilianCarType.DENA, 0xFFC62828.toInt(),
            MissionType.STREET_RACER, EnvironmentType.KARAJ_HIGHWAY, WeatherType.SUNSET,
            "با سیستم نیتروی دست‌ساز داره کل لاین سبقت کرج رو قرق می‌کنه!",
            "منم نیترو دارم داداش! الان بهت می‌رسم!",
            "مرکز! مظنون داره با سرعت فضایی فرار می‌کنه!",
            "یه ضربه از بغل! دود از کاپوتش بلند شد!",
            "سلطان نیتروی کرج زمین‌گیر شد!",
            "با آخرین قطره نیترو فرار کرد!"
        ),
        MissionTemplate(
            "توفان در اصفهان", "فریدون نقره‌ای", "پژو ۴۰۵ سفید", CivilianCarType.PEUGEOT_405, 0xFFECEFF1.toInt(),
            MissionType.BANK_ROBBER, EnvironmentType.ISFAHAN_BOULEVARD, WeatherType.SUNSET,
            "باند خزانه شهر رو زده و تو غروب سرخ اصفهان تخته‌گاز میره.",
            "بزن کنار داداش، شاممون سرد شد!",
            "آژیر رو قطع نکن، مردم راه رو باز کنن!",
            "بوم! در صندوق عقبش پرید هوا!",
            "خزانه شهر سالم برگردانده شد!",
            "تو پیچ‌وخم شهر گم شد!"
        ),
        MissionTemplate(
            "سردسته باند دوم: گرگ شمال", "تیمور گرگ", "دنا توربو زرد", CivilianCarType.DENA, 0xFFF9A825.toInt(),
            MissionType.GANG_LEADER, EnvironmentType.NORTH_FOREST_FOG, WeatherType.RAINY,
            "دومین سردسته بزرگ جاده‌ها؛ در جاده بارانی و مه‌آلود شمال بی‌رحمانه می‌راند.",
            "گرگ شمال افتاده جلو! چشم از جاده برندار!",
            "بارون و مه هم جلودار ماشین پلیس ما نیست!",
            "ضربه سنگین! سپرش کنده شد!",
            "گرگ شمال دست‌بند به دست تحویل بازداشتگاه شد!",
            "گرگ شمال تو جنگل‌های شمال فرار کرد!"
        ),
        MissionTemplate(
            "کامیون زرهی کویر", "اسدآهنین", "کامیونت باری قرمز", CivilianCarType.CARGO_TRUCK, 0xFFB71C1C.toInt(),
            MissionType.ILLEGAL_CARGO, EnvironmentType.DESERT_HIGHWAY, WeatherType.DAY,
            "کامیونت تقویت‌شده با بدنه فولادی! باید چند بار محکم بهش بکوبی.",
            "بدنش خیلی سفته، با نیترو بهش ضربه بزن!",
            "گازشو گرفته که انگار قسط ماشینشو نداده!",
            "چند تا ضربه دیگه و تسلیم میشه!",
            "حتی بدنه فولادی هم جلوی پلیس دوام نیاورد!",
            "به مرز استان رسید و از دست رفت!"
        ),
        MissionTemplate(
            "تعقیب نیمه‌شب صدر", "ارشیا شبح", "پژو پارس آبی متالیک", CivilianCarType.PEUGEOT_PARS, 0xFF1565C0.toInt(),
            MissionType.NIGHT_PURSUIT, EnvironmentType.TEHRAN_HIGHWAY, WeatherType.NIGHT,
            "تو بزرگراه دوطبقه صدر با سرعت بالای ۲۰۰ کیلومتر در حال فراره.",
            "آقا وایسا! این اتوبان ارث بابات نیست!",
            "نور آژیر کل تونل و پل صدر رو روشن کرده!",
            "ضربه برق‌آسا! کنترلش رو از دست داد!",
            "شبح صدر دستگیر شد!",
            "از رمپ خروجی فرار کرد!"
        ),
        MissionTemplate(
            "ماجراجویی در مه چالوس", "دارا مه‌پیما", "پراید سفید تقویت", CivilianCarType.PRIDE, 0xFFFAFAFA.toInt(),
            MissionType.STOLEN_VEHICLE, EnvironmentType.NORTH_FOREST_FOG, WeatherType.NIGHT,
            "یه پراید تقویت‌شده عجیب تو شب و مه جاده شمال!",
            "این پراید چطور اینقدر سریع می‌ره؟!",
            "بزن کنار، الان موتور کوچیکت منفجر میشه!",
            "ضربه تمیز! وایساد کنار جاده!",
            "معمای پراید جادویی حل شد!",
            "تو تاریکی جاده چالوس ناپدید شد!"
        ),
        MissionTemplate(
            "عملیات بارانی کرج", "سپهر طوفانی", "سمند زرشکی", CivilianCarType.SAMAND, 0xFFAD1457.toInt(),
            MissionType.RAINY_PURSUIT, EnvironmentType.KARAJ_HIGHWAY, WeatherType.RAINY,
            "در رگبار شدید اتوبان کرج با لاستیک‌های صاف در حال فرار خطرناکه.",
            "سرعتش زیاده و جاده خیسه، الان می‌لغزه!",
            "چراغ‌های آژیر تو بارون خیلی باحاله، ولی حواست به ترافیک باشه!",
            "تق! پیچید تو شانه خاکی!",
            "مظنون قبل از تصادف با مردم متوقف شد!",
            "از خروجی مهرشهر در رفت!"
        ),
        MissionTemplate(
            "خورشید داغ اصفهان", "مهران شاهین", "دنا پلاس سفید", CivilianCarType.DENA, 0xFFF5F7FA.toInt(),
            MissionType.STREET_RACER, EnvironmentType.ISFAHAN_BOULEVARD, WeatherType.DAY,
            "در روز روشن اصفهان کل بلوار رو تبدیل به پیست دریفت کرده.",
            "اینجا بلوار شهره داداش، پیست تختی نیست!",
            "مرکز! مظنون داره با سرعت فضایی فرار می‌کنه!",
            "ضربه جانانه! سپر جلو و عقبش قاطی شد!",
            "نمایش خیابانی با دستبند تموم شد!",
            "مسیرش رو به سمت نائین کج کرد!"
        ),
        MissionTemplate(
            "شکار شبانه کویر", "فرزاد افعی", "پژو ۴۰۵ مشکی", CivilianCarType.PEUGEOT_405, 0xFF121218.toInt(),
            MissionType.NIGHT_PURSUIT, EnvironmentType.DESERT_HIGHWAY, WeatherType.NIGHT,
            "تاریک‌ترین شب کویر و سریع‌ترین ۴۰۵ استان!",
            "ستاره‌ها هم تعجب کردن از سرعت این دوتا ماشین!",
            "با نیترو خودتو برسون و ضربه بزن!",
            "عجب جرقه‌ای پرید! بدجور ضربه خورد!",
            "افعی کویر اسیر شد!",
            "تو جاده فرعی معدن گم شد!"
        ),
        MissionTemplate(
            "سرقت الماس تهران", "کیان الماس", "دنا اسپرت بنفش", CivilianCarType.DENA, 0xFF6A1B9A.toInt(),
            MissionType.BANK_ROBBER, EnvironmentType.TEHRAN_HIGHWAY, WeatherType.SUNSET,
            "از موزه جواهرات سرقت کرده و از بزرگراه نیایش به سمت غرب فرار می‌کنه!",
            "الماس‌ها مال موزه است عمو، برگردونشون!",
            "گازشو گرفته که انگار قسط ماشینشو نداده!",
            "ضربه عالی! در ماشینش باز نمیشه دیگه!",
            "الماس‌ها صحیح و سالم تحویل موزه شد!",
            "از خط ویژه فرار کرد!"
        ),
        MissionTemplate(
            "پیکان افسانه‌ای باران", "پرویز تهرونی", "پیکان آلبالویی", CivilianCarType.PEYKAN, 0xFF8E0000.toInt(),
            MissionType.RAINY_PURSUIT, EnvironmentType.TEHRAN_HIGHWAY, WeatherType.RAINY,
            "پرویز با پیکان آلبالویی قدیمی اما فوق‌العاده تقویت‌شده، کل واحدها رو جا گذاشته!",
            "این پیکان دیگه تاریخیه، حیف نیست تو بارون بکوبیم بهش؟",
            "بزن کنار عمو پرویز، زمان بازنشستگی رسیده!",
            "آخ! یه ضربه آروم ولی کاری!",
            "عمو پرویز با لبخند تسلیم شد!",
            "باز هم تو کوچه پس‌کوچه‌های تهران غیب شد!"
        ),
        MissionTemplate(
            "معاون باند: ببر اصفهان", "سیاوش ببر", "پژو پارس طلایی", CivilianCarType.PEUGEOT_PARS, 0xFFFF8F00.toInt(),
            MissionType.GANG_LEADER, EnvironmentType.ISFAHAN_BOULEVARD, WeatherType.NIGHT,
            "معاون اول سردسته بزرگ! آخرین مانع قبل از دستگیری رئیس اصلی.",
            "این دیگه شوخی نداره! تمام مهارت رانندگیت رو نشون بده.",
            "این یکی دیگه فکر کرده تو فیلم هالیوودیه!",
            "ضربه کوبنده! سیستم سوختش قطع شد!",
            "ببر اصفهان دستگیر شد! حالا فقط رئیس مونده!",
            "تو شب اصفهان فرار کرد!"
        ),
        MissionTemplate(
            "عملیات نهایی: شبح بزرگراه", "رئیس کل (مراد شبح)", "دنا سوپر توربو مشکی-طلایی", CivilianCarType.DENA, 0xFF0E1320.toInt(),
            MissionType.FINAL_BOSS, EnvironmentType.TEHRAN_HIGHWAY, WeatherType.RAINY,
            "مأموریت آخر! رئیس کل سندیکای فراری‌ها تو شب بارانی همت با ابرخودروی زرهی در حال فراره!",
            "مرکز به تمام واحدها! شبح بزرگراه رو محاصره کنید، این نبرد نهاییه!",
            "آقا وایسا! دیگه ته خطه، کل شهر محاصره‌ست!",
            "بوم!! ضربه تاریخی سروان! خودروی رئیس از کار افتاد!",
            "تبریک قهرمان بزرگراه! سندیکای فراری‌ها برای همیشه متلاشی شد!",
            "شبح بزرگراه به مویی فرار کرد! دوباره به تعقیبش برگرد!"
        ),
    )

    val allMissions: List<MissionDef> = templates.mapIndexed { index, t ->
        val num = index + 1
        val difficultyFactor = index / 29f // 0.0 .. 1.0
        MissionDef(
            number = num,
            titleFa = t.titleFa,
            suspectNameFa = t.suspectNameFa,
            criminalCarNameFa = t.carNameFa,
            criminalCarType = t.carType,
            criminalCarColorHex = t.carColorHex,
            missionType = t.type,
            environment = t.env,
            weather = t.weather,
            timeLimitSeconds = (68 + (num % 4) * 6 - (difficultyFactor * 10).toInt()).coerceIn(55, 90),
            suspectMaxHp = 100f + difficultyFactor * 160f + if (t.type == MissionType.GANG_LEADER || t.type == MissionType.FINAL_BOSS) 55f else 0f,
            suspectBaseSpeedKmh = 138f + difficultyFactor * 88f,
            trafficDensity = (0.38f + difficultyFactor * 0.52f).coerceIn(0.35f, 0.92f),
            curveIntensity = (0.28f + difficultyFactor * 0.65f).coerceIn(0.25f, 0.95f),
            rewardCoins = 220 + num * 45 + if (t.type == MissionType.FINAL_BOSS) 1500 else if (t.type == MissionType.GANG_LEADER) 400 else 0,
            briefingCue = DialogueCue("m${num}_brief", SpeakerRole.DISPATCH, t.briefing, "vo_m${num}_brief"),
            chaseCues = listOf(
                DialogueCue("m${num}_c1", SpeakerRole.OFFICER, t.chase1, "vo_m${num}_c1"),
                DialogueCue("m${num}_c2", SpeakerRole.PARTNER, t.chase2, "vo_m${num}_c2"),
            ),
            ramCue = DialogueCue("m${num}_ram", SpeakerRole.PARTNER, t.ram, "vo_m${num}_ram"),
            victoryCue = DialogueCue("m${num}_win", SpeakerRole.DISPATCH, t.victory, "vo_m${num}_win"),
            failCue = DialogueCue("m${num}_fail", SpeakerRole.DISPATCH, t.fail, "vo_m${num}_fail"),
        )
    }

    fun getMission(number: Int): MissionDef =
        allMissions.getOrElse((number - 1).coerceIn(0, allMissions.lastIndex)) { allMissions.first() }
}
