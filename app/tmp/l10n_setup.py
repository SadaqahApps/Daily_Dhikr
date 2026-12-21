import glob
import json
import re


def extract_dhikr_items(paths):
    items = []
    for path in sorted(paths):
        text = open(path, encoding="utf-8").read()
        blocks = re.split(r"DhikrItem\s*\(", text)[1:]
        for b in blocks:
            def field(name):
                m = re.search(rf'\b{name}\s*=\s*"((?:\\.|[^"\\])*)"', b)
                if not m:
                    return None
                return m.group(1).replace('\\"', '"').replace('\\n', '\n')
            did = field("id")
            if not did:
                continue
            items.append({
                "id": did,
                "title": field("title") or "",
                "translation": field("translation") or "",
                "benefits": field("benefits") or "",
            })
    return items


paths = ["app/src/main/java/com/example/data/model/BuiltInAfterSalah.kt"] + sorted(
    glob.glob("app/src/main/java/com/example/data/model/BuiltInHisnulPart*.kt")
)
items = extract_dhikr_items(paths)
all_paths = sorted(glob.glob("app/src/main/java/com/example/data/model/BuiltIn*.kt")) + [
    "app/src/main/java/com/example/data/model/QuranTexts.kt"
]
all_wbw = set()
for path in all_paths:
    text = open(path, encoding="utf-8").read()
    for wm in re.finditer(
        r'WordMeaning\s*\(\s*"((?:\\.|[^"\\])*)"\s*,\s*"((?:\\.|[^"\\])*)"\s*,\s*"((?:\\.|[^"\\])*)"',
        text,
    ):
        m_str = wm.group(3).replace('\\"', '"')
        if m_str.strip():
            all_wbw.add(m_str)

fr_wbw = json.load(open("app/src/main/assets/translations/wbw/fr.json", encoding="utf-8"))
missing_wbw = sorted(all_wbw - set(fr_wbw.keys()))
with open("/tmp/translation_extract.json", "w", encoding="utf-8") as f:
    json.dump({"items": items, "missing_wbw": missing_wbw}, f, ensure_ascii=False, indent=2)

helper = '''import json

SALAH_CANON = {
    "s_tahlil_mukhlishin": "tahlil_mukhlishin",
    "s_three_quls_1": "three_quls_once",
    "s_three_quls_3": "three_quls_three",
    "s_tahlil_yuhyi_yumit_10": "tahlil_yuhyi_yumit",
    "s_ajirni_minan_nar_7": "ajirni_minan_nar",
    "s_ilman_nafian_fajr": "ilman_nafian_fajr",
}

def get_todo():
    extract = json.load(open("/tmp/translation_extract.json", encoding="utf-8"))
    return [x for x in extract["items"] if x["id"].startswith("h_") or x["id"] in SALAH_CANON]

def apply_lang(lang, titles_map, trans_map, benefits_map, wbw_map):
    extract = json.load(open("/tmp/translation_extract.json", encoding="utf-8"))
    todo = get_todo()
    assert len(todo) == 129, f"Unexpected todo len {len(todo)}"
    wbw_keys = extract["missing_wbw"]
    pack_path = f"app/src/main/assets/translations/{lang}.json"
    pack = json.load(open(pack_path, encoding="utf-8"))
    tq = pack["translations"].get("three_quls", "")
    if lang != "ar":
        assert tq, f"{lang} missing three_quls"
    for x in todo:
        did = x["id"]
        ckey = SALAH_CANON.get(did, did)
        assert did in titles_map and titles_map[did].strip(), f"{lang} missing title for {did}"
        assert did in benefits_map and benefits_map[did].strip(), f"{lang} missing benefit for {did}"
        assert titles_map[did] != x["title"], f"{lang} untranslated title for {did}"
        assert benefits_map[did] != x["benefits"], f"{lang} untranslated benefit for {did}"
        pack["titles"][ckey] = titles_map[did]
        pack["benefits"][did] = benefits_map[did]
        if lang != "ar":
            if ckey in ("three_quls_once", "three_quls_three"):
                pack["translations"][ckey] = tq
            else:
                assert did in trans_map and trans_map[did].strip(), f"{lang} missing trans for {did}"
                assert trans_map[did] != x["translation"], f"{lang} untranslated trans for {did}"
                pack["translations"][ckey] = trans_map[did]
    with open(pack_path, "w", encoding="utf-8") as f:
        json.dump(pack, f, ensure_ascii=False, indent=2)
    if lang != "ar":
        wbw_path = f"app/src/main/assets/translations/wbw/{lang}.json"
        wbw = json.load(open(wbw_path, encoding="utf-8"))
        for k in wbw_keys:
            assert k in wbw_map and wbw_map[k].strip(), f"{lang} missing wbw for {k!r}"
            assert wbw_map[k] != k, f"{lang} untranslated wbw for {k!r}"
            wbw[k] = wbw_map[k]
        with open(wbw_path, "w", encoding="utf-8") as f:
            json.dump(wbw, f, ensure_ascii=False, indent=2)
        print("OK %s: ui=%d, titles=%d, trans=%d, ben=%d, wbw=%d" % (lang, len(pack["ui"]), len(pack["titles"]), len(pack["translations"]), len(pack["benefits"]), len(wbw)))
    else:
        print("OK %s: ui=%d, titles=%d, trans=%d, ben=%d" % (lang, len(pack["ui"]), len(pack["titles"]), len(pack["translations"]), len(pack["benefits"])))
'''
with open("/tmp/l10n_helper.py", "w", encoding="utf-8") as f:
    f.write(helper)

ui_updates = {
    "ar": {
        "hisnul_count_fmt": "{0} ذكرًا",
        "salah_fajr": "الفجر",
        "salah_dhuhr": "الظهر",
        "salah_asr": "العصر",
        "salah_maghrib": "المغرب",
        "salah_isha": "العشاء",
        "default_order_restored": "تمت استعادة الترتيب الافتراضي",
        "audio_err_no_session": "لا تتوفر تسجيلات OpenDua لهذه الجلسة.",
        "audio_err_no_recording": "لا يتوفر تسجيل بصوت محمد جمعة لهذا الذكر.",
        "audio_err_offline": "يبدو أنك غير متصل بالإنترنت وهذا التسجيل غير محفوظ بعد.",
        "audio_err_focus": "تعذر الحصول على تركيز الصوت.",
        "audio_err_failed": "تعذر تشغيل الصوت. يُرجى المحاولة مجددًا.",
    },
    "fr": {
        "hisnul_count_fmt": "{0} invocations",
        "salah_fajr": "Fajr",
        "salah_dhuhr": "Dhouhr",
        "salah_asr": "Asr",
        "salah_maghrib": "Maghrib",
        "salah_isha": "Icha",
        "default_order_restored": "Ordre par défaut restauré",
        "audio_err_no_session": "Aucun enregistrement OpenDua pour cette session.",
        "audio_err_no_recording": "Aucun enregistrement de Muhammad Jumah pour ce dhikr.",
        "audio_err_offline": "Vous semblez hors ligne et cet enregistrement n’est pas encore téléchargé.",
        "audio_err_focus": "Impossible d’obtenir le focus audio.",
        "audio_err_failed": "Impossible de lire l’audio. Veuillez réessayer.",
    },
    "es": {
        "hisnul_count_fmt": "{0} súplicas",
        "salah_fajr": "Fajr",
        "salah_dhuhr": "Dhuhr",
        "salah_asr": "Asr",
        "salah_maghrib": "Maghrib",
        "salah_isha": "Isha",
        "default_order_restored": "Orden predeterminado restaurado",
        "audio_err_no_session": "No hay grabaciones de OpenDua para esta sesión.",
        "audio_err_no_recording": "No hay grabación de Muhammad Jumah para este dhikr.",
        "audio_err_offline": "Parece que estás sin conexión y esta grabación aún no está guardada.",
        "audio_err_focus": "No se pudo obtener el enfoque de audio.",
        "audio_err_failed": "No se pudo reproducir el audio. Inténtalo de nuevo.",
    },
    "de": {
        "hisnul_count_fmt": "{0} Bittgebete",
        "salah_fajr": "Fadschr",
        "salah_dhuhr": "Dhuhr",
        "salah_asr": "Asr",
        "salah_maghrib": "Maghrib",
        "salah_isha": "Ischa",
        "default_order_restored": "Standardreihenfolge wiederhergestellt",
        "audio_err_no_session": "Keine OpenDua-Aufnahmen für diese Sitzung.",
        "audio_err_no_recording": "Keine Aufnahme von Muhammad Jumah für dieses Dhikr.",
        "audio_err_offline": "Du bist offenbar offline und diese Aufnahme ist noch nicht gespeichert.",
        "audio_err_focus": "Audiofokus konnte nicht abgerufen werden.",
        "audio_err_failed": "Audio konnte nicht abgespielt werden. Bitte erneut versuchen.",
    },
    "tr": {
        "hisnul_count_fmt": "{0} zikir",
        "salah_fajr": "Sabah",
        "salah_dhuhr": "Öğle",
        "salah_asr": "İkindi",
        "salah_maghrib": "Akşam",
        "salah_isha": "Yatsı",
        "default_order_restored": "Varsayılan sıra geri yüklendi",
        "audio_err_no_session": "Bu oturum için OpenDua kaydı yok.",
        "audio_err_no_recording": "Bu zikir için Muhammed Cuma kaydı bulunmuyor.",
        "audio_err_offline": "Çevrimdışı görünüyorsunuz ve bu kayıt henüz indirilmedi.",
        "audio_err_focus": "Ses odağı alınamadı.",
        "audio_err_failed": "Ses oynatılamadı. Lütfen tekrar deneyin.",
    },
    "bs": {
        "hisnul_count_fmt": "{0} zikrova",
        "salah_fajr": "Sabah",
        "salah_dhuhr": "Podne",
        "salah_asr": "Ikindija",
        "salah_maghrib": "Akšam",
        "salah_isha": "Jacija",
        "default_order_restored": "Vraćen je zadani redoslijed",
        "audio_err_no_session": "Nema OpenDua snimaka za ovu sesiju.",
        "audio_err_no_recording": "Nema snimka Muhammada Jumaha za ovaj zikr.",
        "audio_err_offline": "Izgleda da ste van mreže i ovaj snimak još nije preuzet.",
        "audio_err_focus": "Nije moguće dobiti audio fokus.",
        "audio_err_failed": "Nije moguće pustiti zvuk. Pokušajte ponovo.",
    },
    "pl": {
        "hisnul_count_fmt": "{0} adkarów",
        "salah_fajr": "Fadżr",
        "salah_dhuhr": "Zuhr",
        "salah_asr": "Asr",
        "salah_maghrib": "Maghrib",
        "salah_isha": "Isza",
        "default_order_restored": "Przywrócono domyślną kolejność",
        "audio_err_no_session": "Brak nagrań OpenDua dla tej sesji.",
        "audio_err_no_recording": "Brak nagrania Muhammada Jumaha dla tego dhikr.",
        "audio_err_offline": "Wygląda na to, że jesteś offline, a to nagranie nie zostało jeszcze pobrane.",
        "audio_err_focus": "Nie udało się uzyskać fokusu audio.",
        "audio_err_failed": "Nie udało się odtworzyć dźwięku. Spróbuj ponownie.",
    },
    "ru": {
        "hisnul_count_fmt": "{0} азкаров",
        "salah_fajr": "Фаджр",
        "salah_dhuhr": "Зухр",
        "salah_asr": "Аср",
        "salah_maghrib": "Магриб",
        "salah_isha": "Иша",
        "default_order_restored": "Порядок по умолчанию восстановлен",
        "audio_err_no_session": "Нет записей OpenDua для этой сессии.",
        "audio_err_no_recording": "Нет записи Мухаммада Джумы для этого зикра.",
        "audio_err_offline": "Похоже, вы не в сети, и эта запись ещё не загружена.",
        "audio_err_focus": "Не удалось получить аудиофокус.",
        "audio_err_failed": "Не удалось воспроизвести аудио. Попробуйте снова.",
    },
    "ur": {
        "hisnul_count_fmt": "{0} اذکار",
        "salah_fajr": "فجر",
        "salah_dhuhr": "ظہر",
        "salah_asr": "عصر",
        "salah_maghrib": "مغرب",
        "salah_isha": "عشاء",
        "default_order_restored": "طے شدہ ترتیب بحال کر دی گئی",
        "audio_err_no_session": "اس سیشن کے لیے OpenDua ریکارڈنگ موجود نہیں۔",
        "audio_err_no_recording": "اس ذکر کے لیے محمد جمعہ کی ریکارڈنگ دستیاب نہیں۔",
        "audio_err_offline": "آپ آف لائن معلوم ہوتے ہیں اور یہ ریکارڈنگ ابھی محفوظ نہیں ہے۔",
        "audio_err_focus": "آڈیو فوکس حاصل نہیں ہو سکا۔",
        "audio_err_failed": "آڈیو چلایا نہیں جا سکا۔ براہ کرم دوبارہ کوشش کریں۔",
    },
    "fa": {
        "hisnul_count_fmt": "{0} ذکر",
        "salah_fajr": "صبح",
        "salah_dhuhr": "ظهر",
        "salah_asr": "عصر",
        "salah_maghrib": "مغرب",
        "salah_isha": "عشاء",
        "default_order_restored": "ترتیب پیش‌فرض بازیابی شد",
        "audio_err_no_session": "ضبط OpenDua برای این بخش موجود نیست.",
        "audio_err_no_recording": "ضبطی از محمد جمعه برای این ذکر موجود نیست.",
        "audio_err_offline": "به نظر می‌رسد آفلاین هستید و این صدا هنوز ذخیره نشده است.",
        "audio_err_focus": "دسترسی به تمرکز صدا امکان‌پذیر نشد.",
        "audio_err_failed": "پخش صدا ممکن نشد. لطفاً دوباره تلاش کنید.",
    },
    "ps": {
        "hisnul_count_fmt": "{0} اذکار",
        "salah_fajr": "سهار",
        "salah_dhuhr": "ماسپښین",
        "salah_asr": "مازدیګر",
        "salah_maghrib": "ماښام",
        "salah_isha": "ماخوستن",
        "default_order_restored": "اصلي ترتیب بېرته راوستل شو",
        "audio_err_no_session": "د دې برخې لپاره د OpenDua غږ نشته.",
        "audio_err_no_recording": "د دې ذکر لپاره د محمد جمعه ثبت شوی غږ نشته.",
        "audio_err_offline": "تاسو آفلاین ښکارئ او دا غږ لا نه دی خوندي شوی.",
        "audio_err_focus": "د غږ تمرکز ترلاسه نه شو.",
        "audio_err_failed": "غږ ونه غږېد. مهرباني وکړئ بیا هڅه وکړئ.",
    },
    "bn": {
        "hisnul_count_fmt": "{0}টি জিকির",
        "salah_fajr": "ফজর",
        "salah_dhuhr": "জোহর",
        "salah_asr": "আসর",
        "salah_maghrib": "মাগরিব",
        "salah_isha": "এশা",
        "default_order_restored": "ডিফল্ট ক্রম পুনরুদ্ধার করা হয়েছে",
        "audio_err_no_session": "এই সেশনের জন্য কোনো OpenDua রেকর্ডিং নেই।",
        "audio_err_no_recording": "এই জিকিরের জন্য মুহাম্মাদ জুমার কোনো রেকর্ডিং নেই।",
        "audio_err_offline": "আপনি অফলাইনে আছেন এবং এই রেকর্ডিংটি এখনো ডাউনলোড করা হয়নি।",
        "audio_err_focus": "অডিও ফোকাস পাওয়া যায়নি।",
        "audio_err_failed": "অডিও চালানো যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।",
    },
    "ha": {
        "hisnul_count_fmt": "Zikirai {0}",
        "salah_fajr": "Asuba",
        "salah_dhuhr": "Azahar",
        "salah_asr": "La’asar",
        "salah_maghrib": "Magriba",
        "salah_isha": "Isha’i",
        "default_order_restored": "An dawo da tsarin asali",
        "audio_err_no_session": "Babu sautin OpenDua don wannan sashin.",
        "audio_err_no_recording": "Babu karatun Muhammad Jumah na wannan zikiri.",
        "audio_err_offline": "Ba ka kan yanar gizo kuma ba a sauke wannan sautin ba tukuna.",
        "audio_err_focus": "Ba a iya samun ikon sauti ba.",
        "audio_err_failed": "Ba a iya kunna sautin ba. Da fatan a sake gwadawa.",
    },
    "so": {
        "hisnul_count_fmt": "{0} dikri",
        "salah_fajr": "Subax",
        "salah_dhuhr": "Duhur",
        "salah_asr": "Casar",
        "salah_maghrib": "Maqrib",
        "salah_isha": "Cishaa",
        "default_order_restored": "Waxaa la soo celiyay habkii hore",
        "audio_err_no_session": "Ma jiraan codad OpenDua ah qaybtan.",
        "audio_err_no_recording": "Ma jiro cod uu duubay Muxammad Jumah dikrigan.",
        "audio_err_offline": "Waxaad u muuqataa inaadan internet lahayn codkanna weli lama keydin.",
        "audio_err_focus": "Lama heli karin maamulka codka.",
        "audio_err_failed": "Codka lama shidi karin. Fadlan mar kale isku day.",
    },
}

for lang, umap in ui_updates.items():
    path = f"app/src/main/assets/translations/{lang}.json"
    p = json.load(open(path, encoding="utf-8"))
    p["ui"].update(umap)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(p, f, ensure_ascii=False, indent=2)
    print("UI updated %s: %d" % (lang, len(p["ui"])))
