package pk.techtonic.slidetwin.data

import pk.techtonic.slidetwin.model.Deck
import pk.techtonic.slidetwin.model.DeckLang
import pk.techtonic.slidetwin.model.Layout
import pk.techtonic.slidetwin.model.Slide
import pk.techtonic.slidetwin.model.SlideTheme

/**
 * The Suthra Punjab sample decks from slidetwin-v1.4.html
 * (sampleDeck() / sampleDeckEn()) — text copied exactly.
 * Figures are from official statements and newspapers (Nov 2026).
 */
object SampleDecks {

    fun urdu(): Deck = Deck(
        title = "ستھرا پنجاب",
        lang = DeckLang.URDU,
        theme = SlideTheme.GREEN,
        slides = mutableListOf(
            Slide(
                layout = Layout.TITLE,
                title = "ستھرا پنجاب",
                body = "صاف پنجاب، صحت مند پنجاب\nحکومتِ پنجاب کا صوبہ گیر صفائی پروگرام"
            ),
            Slide(
                layout = Layout.TEXT,
                title = "پروگرام کا تعارف",
                body = "ستھرا پنجاب دسمبر 2024 میں وزیرِ اعلیٰ مریم نواز شریف کی قیادت میں شروع ہوا۔\nمقصد: پنجاب کے 36 اضلاع اور 141 تحصیلوں میں گھر گھر کچرا اٹھانا، گلیاں صاف رکھنا اور نالیوں کی صفائی۔"
            ),
            Slide(
                layout = Layout.BULLETS,
                title = "اہم خدمات",
                body = "گھر گھر کچرا اٹھانا\nگلیوں اور سڑکوں کی صفائی\nنالیوں کی صفائی (ڈی سلٹنگ)\nکچرے کو جدید لینڈ فل سائٹس تک پہنچانا"
            ),
            Slide(
                layout = Layout.BULLETS,
                title = "پیمانہ اور افرادی قوت",
                body = "36 اضلاع، 141 تحصیلیں\nروزانہ تقریباً 50,000 ٹن کچرا اٹھایا جاتا ہے\nتقریباً 150,000 کارکن اور ہزاروں گاڑیاں\nشکایات کے لیے ستھرا پنجاب ایپ اور ہیلپ لائن 1139"
            ),
            Slide(
                layout = Layout.TEXT,
                title = "نگرانی اور شفافیت",
                body = "ڈیجیٹل نگرانی، پرفارمنس ڈیش بورڈ اور QR کوڈ کے ذریعے ہر علاقے کی صفائی کی جانچ کی جاتی ہے۔\n2026 میں پروگرام اپنے اصلاحی مرحلے میں ہے — خامیوں کو دور کر کے خدمت مزید بہتر بنائی جا رہی ہے۔"
            ),
            Slide(
                layout = Layout.TITLE,
                title = "شکریہ",
                body = "صاف پنجاب — ہم سب کی ذمہ داری"
            )
        )
    )

    fun english(): Deck = Deck(
        title = "Suthra Punjab",
        lang = DeckLang.ENGLISH,
        theme = SlideTheme.GREEN,
        slides = mutableListOf(
            Slide(
                layout = Layout.TITLE,
                title = "Suthra Punjab",
                body = "A clean Punjab, a healthy Punjab\nA province-wide cleanliness programme of the Government of Punjab"
            ),
            Slide(
                layout = Layout.TEXT,
                title = "About the programme",
                body = "Suthra Punjab began in December 2024 under Chief Minister Maryam Nawaz Sharif.\nGoal: door-to-door waste collection, clean streets and drain cleaning in all 36 districts and 141 tehsils of Punjab."
            ),
            Slide(
                layout = Layout.BULLETS,
                title = "Key services",
                body = "Door-to-door waste collection\nStreet and road cleaning\nDrain cleaning (desilting)\nTransporting waste to modern landfill sites"
            ),
            Slide(
                layout = Layout.BULLETS,
                title = "Scale and workforce",
                body = "36 districts, 141 tehsils\nAbout 50,000 tons of waste collected every day\nAbout 150,000 workers and thousands of vehicles\nComplaints: Suthra Punjab App and helpline 1139"
            ),
            Slide(
                layout = Layout.TEXT,
                title = "Monitoring and transparency",
                body = "Digital monitoring, performance dashboards and QR codes check the cleanliness of every area.\nIn 2026 the programme is in its correction phase — fixing gaps to make the service even better."
            ),
            Slide(
                layout = Layout.TITLE,
                title = "Thank you",
                body = "A clean Punjab is everyone\u2019s responsibility"
            )
        )
    )
}
