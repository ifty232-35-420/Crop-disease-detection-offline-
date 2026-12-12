#!/usr/bin/env python3
"""Build the Crop Doctor BD knowledge base assets.

Reads the existing diseases.json (names, crops, short symptoms/treatment/
prevention) and adds structured, actionable sections for every class:
  cause, cultural, chemical  (+ Bangla)
Then writes:
  - diseases.json           (expanded library data)
  - brief_treatments.json   (same sections, keyed by disease id, used by the
                             detailed result card and text-to-speech)
  - planting_guide.json     (crop-specific Rabi / Kharif-1 / Kharif-2 advice)

Run from the project root:  python3 tools/build_knowledge_base.py
"""

import json
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets"

# ---------------------------------------------------------------------------
# Structured treatment sections.  Keys must cover every id in diseases.json.
# ---------------------------------------------------------------------------
EXTRA = {
    "rice_blast": {
        "cause": "Fungus Magnaporthe oryzae. Long leaf wetness, high humidity, cool nights and excess nitrogen make blast severe.",
        "causeBn": "ছত্রাক ম্যাগনাপোর্টে ওরিজা। দীর্ঘ সময় পাতা ভেজা থাকা, বেশি আর্দ্রতা, ঠান্ডা রাত ও অতিরিক্ত নাইট্রোজেন ব্লাস্ট বাড়ায়।",
        "cultural": "Stop nitrogen top-dressing, keep a uniform 2-5 cm water layer, remove infected stubble and avoid walking through the field while leaves are wet.",
        "culturalBn": "নাইট্রোজেন সার বন্ধ করুন, জমিতে সমান ২-৫ সেমি পানি রাখুন, আক্রান্ত খড় সরিয়ে ফেলুন এবং পাতা ভেজা অবস্থায় মাঠে চলাচল করবেন না।",
        "chemical": "Spray tricyclazole 75% WP at 0.6 g/L or isoprothiolane 40% EC at 1.5 mL/L at the first diamond-shaped spots. Repeat after 7-10 days; maximum 2 sprays per season. Organic option: Pseudomonas fluorescens 5 g/L at 7-day intervals. Wear gloves and a mask, do not spray before rain, and observe a 21-day pre-harvest interval.",
        "chemicalBn": "প্রথম হীরকাকৃতি দাগ দেখামাত্র ট্রাইসাইক্লাজল ৭৫% ডব্লিউপি ০.৬ গ্রাম/লিটার বা আইসোপ্রোথিওলেন ৪০% ইসি ১.৫ মিলি/লিটার স্প্রে করুন। ৭-১০ দিন পর পুনরায়, মৌসুমে সর্বোচ্চ ২ বার। জৈব বিকল্প: সিউডোমোনাস ফ্লোরেসেন্স ৫ গ্রাম/লিটার ৭ দিন পরপর। গ্লাভস ও মাস্ক পরুন, বৃষ্টির আগে স্প্রে করবেন না এবং ফসল তোলার ২১ দিন আগে স্প্রে বন্ধ করুন।",
    },
    "rice_bacterial_leaf_blight": {
        "cause": "Bacterium Xanthomonas oryzae pv. oryzae, spread by wind-driven rain, wounds and standing water. Excess nitrogen and clipping seedling tips increase risk.",
        "causeBn": "ব্যাকটেরিয়া জ্যান্থোমোনাস অরিজি পিভি অরিজি। বাতাসের সাথে বৃষ্টি, ক্ষত ও জমে থাকা পানি দিয়ে ছড়ায়। অতিরিক্ত নাইট্রোজেন ও চারার ডগা ছাঁটা ঝুঁকি বাড়ায়।",
        "cultural": "Drain the field for 2-3 days, stop nitrogen, remove badly infected leaves and avoid moving through the crop when foliage is wet. Do not clip seedling tips at transplanting.",
        "culturalBn": "২-৩ দিন জমির পানি নিষ্কাশন করুন, নাইট্রোজেন বন্ধ করুন, মারাত্মক আক্রান্ত পাতা সরান এবং পাতা ভেজা থাকলে ফসলের ভেতর চলাচল করবেন না। রোপণের সময় চারার ডগা ছাঁটবেন না।",
        "chemical": "No complete cure. If severe, spray copper oxychloride 50% WP at 2.5 g/L (or copper hydroxide 2 g/L); repeat after 10 days, maximum 2 sprays. Where available, add streptocycline 0.3 g/L to the copper spray. Organic option: copper-based sprays only; avoid excess use. Wear PPE, avoid spraying in wind, and observe a 15-day pre-harvest interval.",
        "chemicalBn": "সম্পূর্ণ নিরাময় নেই। তীব্র হলে কপার অক্সিক্লোরাইড ৫০% ডব্লিউপি ২.৫ গ্রাম/লিটার (বা কপার হাইড্রোক্সাইড ২ গ্রাম/লিটার) স্প্রে করুন; ১০ দিন পর পুনরায়, সর্বোচ্চ ২ বার। যেখানে পাওয়া যায়, কপারের সাথে স্ট্রেপটোসাইক্লিন ০.৩ গ্রাম/লিটার মেশান। জৈব বিকল্প: শুধু তামাভিত্তিক স্প্রে, অতিরিক্ত ব্যবহার এড়িয়ে চলুন। সুরক্ষা সরঞ্জাম পরুন, বাতাসে স্প্রে করবেন না এবং ফসল তোলার ১৫ দিন আগে বন্ধ করুন।",
    },
    "rice_brown_spot": {
        "cause": "Fungus Bipolaris oryzae. It attacks nutrient-poor fields, especially where potassium is low, and spreads from infected seed and straw.",
        "causeBn": "ছত্রাক বাইপোলারিস অরিজি। পুষ্টিহীন জমি, বিশেষ করে পটাশ কম থাকলে আক্রমণ করে এবং আক্রান্ত বীজ ও খড় থেকে ছড়ায়।",
        "cultural": "Apply potassium fertilizer, keep the field moist but not flooded, remove infected straw and avoid drought stress at tillering.",
        "culturalBn": "পটাশ সার দিন, জমি আর্দ্র রাখুন তবে পানিতে ডুবিয়ে রাখবেন না, আক্রান্ত খড় সরান এবং কুশি পর্যায়ে খরা চাপ এড়িয়ে চলুন।",
        "chemical": "Spray carbendazim 50% WP at 1 g/L or mancozeb 80% WP at 2 g/L when spots appear. Repeat after 10-14 days; maximum 2 sprays. Organic option: Trichoderma-based spray 5 g/L. Wear a mask and gloves, avoid spraying before rain, and observe a 14-day pre-harvest interval.",
        "chemicalBn": "দাগ দেখা দিলে কার্বেন্ডাজিম ৫০% ডব্লিউপি ১ গ্রাম/লিটার বা ম্যানকোজেব ৮০% ডব্লিউপি ২ গ্রাম/লিটার স্প্রে করুন। ১০-১৪ দিন পর পুনরায়, সর্বোচ্চ ২ বার। জৈব বিকল্প: ট্রাইকোডার্মা ভিত্তিক স্প্রে ৫ গ্রাম/লিটার। মাস্ক ও গ্লাভস পরুন, বৃষ্টির আগে স্প্রে করবেন না এবং ফসল তোলার ১৪ দিন আগে বন্ধ করুন।",
    },
    "rice_healthy": {
        "cause": "No pathogen detected. The leaf is healthy.",
        "causeBn": "কোনো রোগজীবাণু পাওয়া যায়নি। পাতা সুস্থ।",
        "cultural": "Maintain a 2-5 cm water layer, remove weeds early and keep the field bunds clean.",
        "culturalBn": "২-৫ সেমি পানি রাখুন, আগাছা দ্রুত পরিষ্কার করুন এবং আইল পরিষ্কার রাখুন।",
        "chemical": "No chemical treatment is needed. Avoid unnecessary preventive sprays, which waste money and can cause resistance.",
        "chemicalBn": "কোনো রাসায়নিক চিকিৎসার প্রয়োজন নেই। অপ্রয়োজনীয় প্রতিরোধমূলক স্প্রে করবেন না; এতে খরচ বাড়ে ও প্রতিরোধ ক্ষমতা তৈরি হয়।",
    },
    "jute_stem_rot": {
        "cause": "Soil-borne fungi (Macrophomina phaseolina and related species) favoured by waterlogging, dense sowing and high soil temperature.",
        "causeBn": "মাটিবাহিত ছত্রাক (ম্যাক্রোফোমিনা ফেসিওলিনা ও সংশ্লিষ্ট)। পানি জমা, ঘন বপন ও বেশি মাটির তাপমাত্রায় বাড়ে।",
        "cultural": "Uproot and destroy wilted plants with their roots, open drainage channels, thin dense stands and rotate jute with cereals for at least one season.",
        "culturalBn": "নুয়ে পড়া গাছ শিকড়সহ তুলে নষ্ট করুন, নিষ্কাশন নালা খুলুন, ঘন বপন পাতলা করুন এবং অন্তত এক মৌসুম পাটের সাথে দানাদার ফসল আবর্তন করুন।",
        "chemical": "Drench the base with carbendazim 50% WP at 1 g/L or mancozeb 80% WP at 2 g/L, using about 200 mL solution per plant. Repeat after 10-12 days if wilting continues. Organic option: Trichoderma harzianum 5 g/L soil drench. Wear gloves, keep children away, and observe a 14-day pre-harvest interval.",
        "chemicalBn": "গোড়ায় কার্বেন্ডাজিম ৫০% ডব্লিউপি ১ গ্রাম/লিটার বা ম্যানকোজেব ৮০% ডব্লিউপি ২ গ্রাম/লিটার দ্রবণ (প্রতি গাছে প্রায় ২০০ মিলি) ঢালুন। নুয়ে পড়া চললে ১০-১২ দিন পর পুনরায়। জৈব বিকল্প: ট্রাইকোডার্মা হারজিয়ানাম ৫ গ্রাম/লিটার মাটিতে ঢালুন। গ্লাভস পরুন, শিশুদের দূরে রাখুন এবং ফসল তোলার ১৪ দিন আগে বন্ধ করুন।",
    },
    "jute_cercospora_leaf_spot": {
        "cause": "Fungus Cercospora corchori. Warm, humid weather, dense sowing and infected crop debris drive the disease.",
        "causeBn": "ছত্রাক সার্কোস্পোরা করকোরি। উষ্ণ-আর্দ্র আবহাওয়া, ঘন বপন ও আক্রান্ত ফসলের অবশিষ্টাংশ রোগ বাড়ায়।",
        "cultural": "Remove lower infected leaves, widen plant spacing, avoid overhead irrigation and plough in or destroy crop debris after harvest.",
        "culturalBn": "নিচের আক্রান্ত পাতা সরান, গাছের দূরত্ব বাড়ান, উপর থেকে পানি দেওয়া এড়িয়ে চলুন এবং ফসল তোলার পর অবশিষ্টাংশ মাটিতে মিশিয়ে বা নষ্ট করে ফেলুন।",
        "chemical": "Spray carbendazim 50% WP at 1 g/L or copper oxychloride 50% WP at 2.5 g/L at the first spots. Repeat after 10-14 days; maximum 2 sprays. Organic option: neem oil 5 mL/L plus a sticker. Wear PPE, avoid spraying in strong wind, and observe a 14-day pre-harvest interval.",
        "chemicalBn": "প্রথম দাগ দেখামাত্র কার্বেন্ডাজিম ৫০% ডব্লিউপি ১ গ্রাম/লিটার বা কপার অক্সিক্লোরাইড ৫০% ডব্লিউপি ২.৫ গ্রাম/লিটার স্প্রে করুন। ১০-১৪ দিন পর পুনরায়, সর্বোচ্চ ২ বার। জৈব বিকল্প: নিম তেল ৫ মিলি/লিটার সাথে স্টিকার। সুরক্ষা সরঞ্জাম পরুন, জোরে বাতাসে স্প্রে করবেন না এবং ফসল তোলার ১৪ দিন আগে বন্ধ করুন।",
    },
    "jute_golden_mosaic": {
        "cause": "Jute golden mosaic virus, transmitted by whitefly and carried in infected planting material and weed hosts.",
        "causeBn": "পাট গোল্ডেন মোজাইক ভাইরাস, সাদা মাছি দ্বারা ছড়ায় এবং আক্রান্ত বীজ ও আগাছা থেকে আসে।",
        "cultural": "Rogue out infected plants as soon as yellow mosaic appears, control weed hosts, use yellow sticky traps and avoid dense sowing.",
        "culturalBn": "হলুদ মোজাইক দেখা মাত্র আক্রান্ত গাছ তুলে ফেলুন, আগাছা দমন করুন, হলুদ স্টিকি ট্র্যাপ ব্যবহার করুন এবং ঘন বপন এড়িয়ে চলুন।",
        "chemical": "There is no direct cure for the virus. Control whitefly with imidacloprid 17.8% SL at 0.3 mL/L or azadirachtin 1% at 3 mL/L; repeat after 7-10 days, maximum 2 sprays, and do not spray during flowering to protect bees. Organic option: neem oil 5 mL/L. Wear PPE and observe a 14-day pre-harvest interval.",
        "chemicalBn": "ভাইরাসের সরাসরি চিকিৎসা নেই। সাদা মাছি দমনে ইমিডাক্লোপ্রিড ১৭.৮% এসএল ০.৩ মিলি/লিটার বা অ্যাজাডিরাকটিন ১% ৩ মিলি/লিটার স্প্রে করুন; ৭-১০ দিন পর, সর্বোচ্চ ২ বার; ফুলের সময় মৌমাছি রক্ষায় স্প্রে করবেন না। জৈব বিকল্প: নিম তেল ৫ মিলি/লিটার। সুরক্ষা সরঞ্জাম পরুন এবং ফসল তোলার ১৪ দিন আগে বন্ধ করুন।",
    },
    "jute_healthy": {
        "cause": "No pathogen detected. The plant is healthy.",
        "causeBn": "কোনো রোগজীবাণু পাওয়া যায়নি। গাছ সুস্থ।",
        "cultural": "Keep drainage channels open, weed twice and maintain 20-25 cm spacing.",
        "culturalBn": "নিষ্কাশন নালা খোলা রাখুন, দুইবার আগাছা পরিষ্কার করুন এবং ২০-২৫ সেমি দূরত্ব রাখুন।",
        "chemical": "No chemical treatment is needed. Avoid unnecessary sprays.",
        "chemicalBn": "কোনো রাসায়নিক চিকিৎসার প্রয়োজন নেই। অপ্রয়োজনীয় স্প্রে এড়িয়ে চলুন।",
    },
    "potato_late_blight": {
        "cause": "Oomycete Phytophthora infestans. Cool (15-22°C), foggy, humid weather with long leaf wetness drives explosive spread.",
        "causeBn": "ওমাইসিট ফাইটোফথোরা ইনফেস্টানস। ঠান্ডা (১৫-২২°সে), কুয়াশা ও আর্দ্র আবহাওয়ায় পাতা দীর্ঘ সময় ভেজা থাকলে দ্রুত ছড়ায়।",
        "cultural": "Remove and destroy infected plants immediately, avoid overhead irrigation, earth up ridges and never dump cull potatoes near the field.",
        "culturalBn": "আক্রান্ত গাছ সাথে সাথে তুলে নষ্ট করুন, উপর থেকে পানি দেওয়া এড়িয়ে চলুন, আইল উঁচু করুন এবং বাতিল আলু মাঠের কাছে ফেলবেন না।",
        "chemical": "Spray metalaxyl 8% + mancozeb 64% at 2.5 g/L or cymoxanil 8% + mancozeb 64% at 2.5 g/L before foggy or rainy spells. Repeat every 5-7 days in wet weather, alternating products; maximum 3 sprays of the same group. Organic option: copper hydroxide 2 g/L. Wear full PPE, do not spray in wind, and observe a 7-day pre-harvest interval.",
        "chemicalBn": "কুয়াশা বা বৃষ্টির আগে মেটালাক্সিল ৮% + ম্যানকোজেব ৬৪% ২.৫ গ্রাম/লিটার বা সাইমোক্সানিল ৮% + ম্যানকোজেব ৬৪% ২.৫ গ্রাম/লিটার স্প্রে করুন। ভেজা আবহাওয়ায় প্রতি ৫-৭ দিন পর, ওষুধ পরিবর্তন করে; একই গ্রুপ সর্বোচ্চ ৩ বার। জৈব বিকল্প: কপার হাইড্রোক্সাইড ২ গ্রাম/লিটার। সম্পূর্ণ সুরক্ষা সরঞ্জাম পরুন, বাতাসে স্প্রে করবেন না এবং ফসল তোলার ৭ দিন আগে বন্ধ করুন।",
    },
    "potato_early_blight": {
        "cause": "Fungus Alternaria solani. Warm, humid weather, poor nutrition and older lower leaves favour infection.",
        "causeBn": "ছত্রাক আল্টারনারিয়া সোলানি। উষ্ণ-আর্দ্র আবহাওয়া, পুষ্টির অভাব ও নিচের পুরনো পাতা আক্রমণ বাড়ায়।",
        "cultural": "Remove lower infected leaves, keep foliage dry, apply balanced nitrogen and potassium, and avoid overhead irrigation.",
        "culturalBn": "নিচের আক্রান্ত পাতা সরান, পাতা শুকনো রাখুন, সুষম নাইট্রোজেন ও পটাশ দিন এবং উপর থেকে পানি দেওয়া এড়িয়ে চলুন।",
        "chemical": "Spray chlorothalonil 75% WP at 2 g/L or mancozeb 80% WP at 2.5 g/L at the first brown spots. Repeat after 7-10 days; maximum 3 sprays. Organic option: copper oxychloride 2.5 g/L. Wear PPE, avoid spraying before rain, and observe a 7-day pre-harvest interval.",
        "chemicalBn": "প্রথম বাদামি দাগে ক্লোরোথ্যালোনিল ৭৫% ডব্লিউপি ২ গ্রাম/লিটার বা ম্যানকোজেব ৮০% ডব্লিউপি ২.৫ গ্রাম/লিটার স্প্রে করুন। ৭-১০ দিন পর, সর্বোচ্চ ৩ বার। জৈব বিকল্প: কপার অক্সিক্লোরাইড ২.৫ গ্রাম/লিটার। সুরক্ষা সরঞ্জাম পরুন, বৃষ্টির আগে স্প্রে করবেন না এবং ফসল তোলার ৭ দিন আগে বন্ধ করুন।",
    },
    "potato_healthy": {
        "cause": "No pathogen detected. The plant is healthy.",
        "causeBn": "কোনো রোগজীবাণু পাওয়া যায়নি। গাছ সুস্থ।",
        "cultural": "Keep ridges well formed, irrigate lightly and avoid waterlogging.",
        "culturalBn": "আইল ঠিকভাবে উঁচু রাখুন, হালকা সেচ দিন এবং পানি জমতে দেবেন না।",
        "chemical": "No chemical treatment is needed. Avoid unnecessary sprays.",
        "chemicalBn": "কোনো রাসায়নিক চিকিৎসার প্রয়োজন নেই। অপ্রয়োজনীয় স্প্রে এড়িয়ে চলুন।",
    },
    "tomato_early_blight": {
        "cause": "Fungus Alternaria solani. Warm humid weather, rain splash, low leaves and poor airflow increase infection.",
        "causeBn": "ছত্রাক আল্টারনারিয়া সোলানি। উষ্ণ-আর্দ্র আবহাওয়া, বৃষ্টির ছিটা, নিচের পাতা ও বাতাস চলাচলের অভাব আক্রমণ বাড়ায়।",
        "cultural": "Prune lower leaves, stake plants, mulch the soil, use drip irrigation and remove infected debris from the field.",
        "culturalBn": "নিচের পাতা ছাঁটুন, গাছে খুঁটি দিন, মাটিতে মালচ দিন, ড্রিপ সেচ ব্যবহার করুন এবং আক্রান্ত অবশিষ্টাংশ মাঠ থেকে সরান।",
        "chemical": "Spray chlorothalonil 75% WP at 2 g/L or mancozeb 80% WP at 2 g/L at the first spots. Repeat after 7-10 days; maximum 3 sprays. Organic option: copper oxychloride 2.5 g/L. Wear PPE, avoid overhead spraying before rain, and observe a 7-day pre-harvest interval.",
        "chemicalBn": "প্রথম দাগে ক্লোরোথ্যালোনিল ৭৫% ডব্লিউপি ২ গ্রাম/লিটার বা ম্যানকোজেব ৮০% ডব্লিউপি ২ গ্রাম/লিটার স্প্রে করুন। ৭-১০ দিন পর, সর্বোচ্চ ৩ বার। জৈব বিকল্প: কপার অক্সিক্লোরাইড ২.৫ গ্রাম/লিটার। সুরক্ষা সরঞ্জাম পরুন, বৃষ্টির আগে উপর থেকে স্প্রে করবেন না এবং ফসল তোলার ৭ দিন আগে বন্ধ করুন।",
    },
    "tomato_late_blight": {
        "cause": "Oomycete Phytophthora infestans. Cool, wet, foggy weather and dense planting cause rapid spread.",
        "causeBn": "ওমাইসিট ফাইটোফথোরা ইনফেস্টানস। ঠান্ডা, ভেজা, কুয়াশাচ্ছন্ন আবহাওয়া ও ঘন রোপণে দ্রুত ছড়ায়।",
        "cultural": "Remove infected plants immediately, avoid overhead watering, improve airflow and destroy all crop debris after harvest.",
        "culturalBn": "আক্রান্ত গাছ সাথে সাথে সরান, উপর থেকে পানি দেওয়া এড়িয়ে চলুন, বাতাস চলাচল বাড়ান এবং ফসল তোলার পর সব অবশিষ্টাংশ নষ্ট করুন।",
        "chemical": "Spray metalaxyl 8% + mancozeb 64% at 2.5 g/L or cymoxanil 8% + mancozeb 64% at 2.5 g/L immediately. Repeat every 5-7 days in wet weather, alternating products; maximum 3 sprays of the same group. Organic option: copper hydroxide 2 g/L. Wear full PPE, avoid spraying in wind, and observe a 7-day pre-harvest interval.",
        "chemicalBn": "দ্রুত মেটালাক্সিল ৮% + ম্যানকোজেব ৬৪% ২.৫ গ্রাম/লিটার বা সাইমোক্সানিল ৮% + ম্যানকোজেব ৬৪% ২.৫ গ্রাম/লিটার স্প্রে করুন। ভেজা আবহাওয়ায় প্রতি ৫-৭ দিন পর, ওষুধ পরিবর্তন করে; একই গ্রুপ সর্বোচ্চ ৩ বার। জৈব বিকল্প: কপার হাইড্রোক্সাইড ২ গ্রাম/লিটার। সম্পূর্ণ সুরক্ষা সরঞ্জাম পরুন, বাতাসে স্প্রে করবেন না এবং ফসল তোলার ৭ দিন আগে বন্ধ করুন।",
    },
    "tomato_healthy": {
        "cause": "No pathogen detected. The plant is healthy.",
        "causeBn": "কোনো রোগজীবাণু পাওয়া যায়নি। গাছ সুস্থ।",
        "cultural": "Stake plants, prune lower leaves for airflow and water at the base.",
        "culturalBn": "গাছে খুঁটি দিন, বাতাস চলাচলের জন্য নিচের পাতা ছাঁটুন এবং গোড়ায় পানি দিন।",
        "chemical": "No chemical treatment is needed. Avoid unnecessary sprays.",
        "chemicalBn": "কোনো রাসায়নিক চিকিৎসার প্রয়োজন নেই। অপ্রয়োজনীয় স্প্রে এড়িয়ে চলুন।",
    },
    "chili_healthy": {
        "cause": "No pathogen detected. The plant is healthy.",
        "causeBn": "কোনো রোগজীবাণু পাওয়া যায়নি। গাছ সুস্থ।",
        "cultural": "Water at the base, keep 45-60 cm spacing and remove weeds around the bed.",
        "culturalBn": "গোড়ায় পানি দিন, ৪৫-৬০ সেমি দূরত্ব রাখুন এবং বেডের চারপাশের আগাছা পরিষ্কার করুন।",
        "chemical": "No chemical treatment is needed. Avoid unnecessary sprays.",
        "chemicalBn": "কোনো রাসায়নিক চিকিৎসার প্রয়োজন নেই। অপ্রয়োজনীয় স্প্রে এড়িয়ে চলুন।",
    },
    "chili_powdery_mildew": {
        "cause": "Fungus Leveillula taurica. Dry warm days, cool nights, low humidity and poor airflow favour powdery mildew.",
        "causeBn": "ছত্রাক লেভেইলুলা টরিকা। শুষ্ক উষ্ণ দিন, ঠান্ডা রাত, কম আর্দ্রতা ও বাতাস চলাচলের অভাব পাউডারি মিলডিউ বাড়ায়।",
        "cultural": "Prune crowded branches, improve airflow, avoid excess nitrogen, remove infected leaves and water only at the base.",
        "culturalBn": "ঘন ডাল ছাঁটুন, বাতাস চলাচল বাড়ান, অতিরিক্ত নাইট্রোজেন এড়িয়ে চলুন, আক্রান্ত পাতা সরান এবং শুধু গোড়ায় পানি দিন।",
        "chemical": "Spray wettable sulfur 80% WP at 2 g/L or potassium bicarbonate at 5 g/L at the first white patches. Repeat after 7-10 days; maximum 3 sprays. Do not apply sulfur above 30°C or within 2 weeks of an oil spray. Organic option: neem oil 5 mL/L. Wear a mask and gloves and observe a 7-day pre-harvest interval.",
        "chemicalBn": "প্রথম সাদা দাগে ভেজা সালফার ৮০% ডব্লিউপি ২ গ্রাম/লিটার বা পটাশিয়াম বাইকার্বোনেট ৫ গ্রাম/লিটার স্প্রে করুন। ৭-১০ দিন পর, সর্বোচ্চ ৩ বার। ৩০°সে-এর বেশি তাপে বা তেল স্প্রের ২ সপ্তাহের মধ্যে সালফার দেবেন না। জৈব বিকল্প: নিম তেল ৫ মিলি/লিটার। মাস্ক ও গ্লাভস পরুন এবং ফসল তোলার ৭ দিন আগে বন্ধ করুন।",
    },
    "chili_cercospora_leaf_spot": {
        "cause": "Fungus Cercospora capsici. Warm, humid weather, rain splash and infected seed or debris spread the spots.",
        "causeBn": "ছত্রাক সার্কোস্পোরা ক্যাপসিসি। উষ্ণ-আর্দ্র আবহাওয়া, বৃষ্টির ছিটা ও আক্রান্ত বীজ বা অবশিষ্টাংশ থেকে দাগ ছড়ায়।",
        "cultural": "Remove infected leaves, stake plants, avoid overhead watering and rotate away from chili and tomato for 2 years.",
        "culturalBn": "আক্রান্ত পাতা সরান, গাছে খুঁটি দিন, উপর থেকে পানি দেওয়া এড়িয়ে চলুন এবং ২ বছর মরিচ ও টমেটো ছাড়া ফসল আবর্তন করুন।",
        "chemical": "Spray carbendazim 50% WP at 1 g/L or copper oxychloride 50% WP at 2.5 g/L at the first spots. Repeat after 10-14 days; maximum 2 sprays. Organic option: copper hydroxide 2 g/L. Wear PPE, avoid spraying before rain, and observe a 14-day pre-harvest interval.",
        "chemicalBn": "প্রথম দাগে কার্বেন্ডাজিম ৫০% ডব্লিউপি ১ গ্রাম/লিটার বা কপার অক্সিক্লোরাইড ৫০% ডব্লিউপি ২.৫ গ্রাম/লিটার স্প্রে করুন। ১০-১৪ দিন পর, সর্বোচ্চ ২ বার। জৈব বিকল্প: কপার হাইড্রোক্সাইড ২ গ্রাম/লিটার। সুরক্ষা সরঞ্জাম পরুন, বৃষ্টির আগে স্প্রে করবেন না এবং ফসল তোলার ১৪ দিন আগে বন্ধ করুন।",
    },
    "banana_healthy": {
        "cause": "No pathogen detected. The plant is healthy.",
        "causeBn": "কোনো রোগজীবাণু পাওয়া যায়নি। গাছ সুস্থ।",
        "cultural": "Remove old leaves, keep the basin weed-free and maintain even soil moisture.",
        "culturalBn": "পুরনো পাতা সরান, গোড়ার চারপাশ আগাছামুক্ত রাখুন এবং মাটিতে সমান আর্দ্রতা রাখুন।",
        "chemical": "No chemical treatment is needed. Avoid unnecessary sprays.",
        "chemicalBn": "কোনো রাসায়নিক চিকিৎসার প্রয়োজন নেই। অপ্রয়োজনীয় স্প্রে এড়িয়ে চলুন।",
    },
    "banana_sigatoka": {
        "cause": "Fungus Pseudocercospora fijiensis (black sigatoka). High humidity, long leaf wetness and dense plants accelerate spread.",
        "causeBn": "ছত্রাক সিউডোসার্কোস্পোরা ফিজিয়েনসিস (ব্ল্যাক সিগাটোকা)। বেশি আর্দ্রতা, দীর্ঘ সময় পাতা ভেজা থাকা ও ঘন গাছ ছড়ানো বাড়ায়।",
        "cultural": "Remove and destroy infected leaves, de-sucker, widen spacing, avoid overhead irrigation and keep good airflow between plants.",
        "culturalBn": "আক্রান্ত পাতা সরিয়ে নষ্ট করুন, অতিরিক্ত সুকার কাটুন, গাছের দূরত্ব বাড়ান, উপর থেকে পানি দেওয়া এড়িয়ে চলুন এবং গাছের মধ্যে বাতাস চলাচল রাখুন।",
        "chemical": "Spray propiconazole 25% EC at 1 mL/L or mancozeb 80% WP at 2.5 g/L at the first streaks. Repeat after 14-21 days, alternating products; maximum 3 sprays per season. Organic option: neem oil 5 mL/L plus sticker. Wear PPE, avoid spraying before rain, and observe a 14-day pre-harvest interval.",
        "chemicalBn": "প্রথম ডোরা দেখা মাত্র প্রোপিকোনাজল ২৫% ইসি ১ মিলি/লিটার বা ম্যানকোজেব ৮০% ডব্লিউপি ২.৫ গ্রাম/লিটার স্প্রে করুন। ১৪-২১ দিন পর, ওষুধ পরিবর্তন করে; মৌসুমে সর্বোচ্চ ৩ বার। জৈব বিকল্প: নিম তেল ৫ মিলি/লিটার সাথে স্টিকার। সুরক্ষা সরঞ্জাম পরুন, বৃষ্টির আগে স্প্রে করবেন না এবং ফসল তোলার ১৪ দিন আগে বন্ধ করুন।",
    },
    "mango_anthracnose": {
        "cause": "Fungus Colletotrichum gloeosporioides. Humid weather, rain splash during flowering and infected twigs or mummified fruit spread the disease.",
        "causeBn": "ছত্রাক কলেটোট্রিকাম গ্লিওস্পোরিওডিস। ফুলের সময় আর্দ্র আবহাওয়া, বৃষ্টির ছিটা এবং আক্রান্ত ডাল বা শুকনো ফল থেকে ছড়ায়।",
        "cultural": "Prune dead twigs and branches, remove mummified fruit, improve airflow and avoid overhead irrigation during flowering.",
        "culturalBn": "মরা ডাল ও শাখা ছাঁটুন, শুকনো ফল সরান, বাতাস চলাচল বাড়ান এবং ফুলের সময় উপর থেকে সেচ এড়িয়ে চলুন।",
        "chemical": "Spray carbendazim 50% WP at 1 g/L or copper oxychloride 50% WP at 2.5 g/L at panicle emergence and again 15 days later. Repeat after fruit set if rain continues; maximum 3 sprays. Organic option: copper hydroxide 2 g/L. Wear PPE, avoid spraying during bee activity, and observe a 15-day pre-harvest interval.",
        "chemicalBn": "মুকুল আসার সময় কার্বেন্ডাজিম ৫০% ডব্লিউপি ১ গ্রাম/লিটার বা কপার অক্সিক্লোরাইড ৫০% ডব্লিউপি ২.৫ গ্রাম/লিটার স্প্রে করুন এবং ১৫ দিন পর পুনরায়। বৃষ্টি চললে ফল ধরার পর আবার; সর্বোচ্চ ৩ বার। জৈব বিকল্প: কপার হাইড্রোক্সাইড ২ গ্রাম/লিটার। সুরক্ষা সরঞ্জাম পরুন, মৌমাছির বিচরণকালে স্প্রে করবেন না এবং ফসল তোলার ১৫ দিন আগে বন্ধ করুন।",
    },
    "mango_healthy": {
        "cause": "No pathogen detected. The plant is healthy.",
        "causeBn": "কোনো রোগজীবাণু পাওয়া যায়নি। গাছ সুস্থ।",
        "cultural": "Prune for airflow, remove fallen leaves and keep the basin clean.",
        "culturalBn": "বাতাস চলাচলের জন্য ছাঁটাই করুন, পড়ে যাওয়া পাতা সরান এবং গোড়ার চারপাশ পরিষ্কার রাখুন।",
        "chemical": "No chemical treatment is needed. Avoid unnecessary sprays.",
        "chemicalBn": "কোনো রাসায়নিক চিকিৎসার প্রয়োজন নেই। অপ্রয়োজনীয় স্প্রে এড়িয়ে চলুন।",
    },
}

# ---------------------------------------------------------------------------
# Crop-specific season guidance (Bangladesh: Rabi Nov-Feb, Kharif-1 Mar-Jun,
# Kharif-2 Jul-Oct). status: ideal / moderate / off
# ---------------------------------------------------------------------------
SEASONS = {
    "Rice": {
        "cropBn": "ধান",
        "seasons": {
            "rabi": {
                "status": "ideal",
                "window": "Boro rice: sow nursery in Nov-Dec, transplant Dec-Jan, harvest Apr-May.",
                "windowBn": "বোরো ধান: নভেম্বর-ডিসেম্বরে বীজতলা, ডিসেম্বর-জানুয়ারিতে রোপণ, এপ্রিল-মে কর্তন।",
                "care": "Keep a 2-5 cm water layer, apply urea in three splits and protect seedlings from cold fog.",
                "careBn": "২-৫ সেমি পানি রাখুন, ইউরিয়া তিন কিস্তিতে দিন এবং ঠান্ডা কুয়াশা থেকে চারা রক্ষা করুন।",
                "risk": "Cold fog and high humidity favour blast; avoid late-evening irrigation.",
                "riskBn": "ঠান্ডা কুয়াশা ও বেশি আর্দ্রতায় ব্লাস্ট বাড়ে; রাতের শেষে সেচ এড়িয়ে চলুন।",
            },
            "kharif1": {
                "status": "moderate",
                "window": "Aus rice: sow Mar-Apr, transplant Apr-May, harvest Jul-Aug.",
                "windowBn": "আউশ ধান: মার্চ-এপ্রিল বপন, এপ্রিল-মে রোপণ, জুলাই-আগস্ট কর্তন।",
                "care": "Use short-duration Aus varieties, prepare drainage before the monsoon and avoid excess nitrogen.",
                "careBn": "স্বল্পমেয়াদি আউশ জাত ব্যবহার করুন, বর্ষার আগে নিষ্কাশন তৈরি করুন এবং অতিরিক্ত নাইট্রোজেন এড়িয়ে চলুন।",
                "risk": "Heat stress at flowering and pre-monsoon storms raise blast and stem borer risk.",
                "riskBn": "ফুলের সময় তাপজনিত চাপ ও বর্ষা-পূর্ব ঝড়ে ব্লাস্ট ও কাণ্ড পোকার ঝুঁকি বাড়ে।",
            },
            "kharif2": {
                "status": "ideal",
                "window": "Aman rice: sow nursery Jun-Jul, transplant Jul-Aug, harvest Nov-Dec.",
                "windowBn": "আমন ধান: জুন-জুলাই বীজতলা, জুলাই-আগস্ট রোপণ, নভেম্বর-ডিসেম্বরে কর্তন।",
                "care": "Transplant in standing water, keep drainage channels open and monitor bacterial blight after storms.",
                "careBn": "পানি জমা অবস্থায় রোপণ করুন, নিষ্কাশন নালা খোলা রাখুন এবং ঝড়ের পর ব্যাকটেরিয়াল ব্লাইটে নজর রাখুন।",
                "risk": "Heavy rain and wind spread bacterial leaf blight; low fields risk flooding.",
                "riskBn": "ভারী বৃষ্টি ও বাতাস ব্যাকটেরিয়াল পাতা ঝলসানো রোগ ছড়ায়; নিচু জমিতে বন্যার ঝুঁকি।",
            },
        },
    },
    "Jute": {
        "cropBn": "পাট",
        "seasons": {
            "rabi": {
                "status": "off",
                "window": "Not a jute season. Use this time to prepare seed and land.",
                "windowBn": "পাটের মৌসুম নয়। এই সময়ে বীজ ও জমি প্রস্তুত করুন।",
                "care": "Test seed germination, add organic matter and plan rotation with cereals.",
                "careBn": "বীজের অঙ্কুরোদগম পরীক্ষা করুন, জৈব পদার্থ দিন এবং দানাদার ফসলের সাথে আবর্তনের পরিকল্পনা করুন।",
                "risk": "Cool, dry weather is unsuitable for sowing; seed may rot in cold soil.",
                "riskBn": "ঠান্ডা-শুষ্ক আবহাওয়া বপনের উপযোগী নয়; ঠান্ডা মাটিতে বীজ পচতে পারে।",
            },
            "kharif1": {
                "status": "ideal",
                "window": "Sow Mar-Apr after early rain; harvest Jun-Jul.",
                "windowBn": "প্রথম বৃষ্টির পর মার্চ-এপ্রিলে বপন; জুন-জুলাই কর্তন।",
                "care": "Keep 20-25 cm spacing, thin at 15 days, weed twice and open drainage channels.",
                "careBn": "২০-২৫ সেমি দূরত্ব রাখুন, ১৫ দিনে পাতলা করুন, দুইবার আগাছা পরিষ্কার করুন এবং নিষ্কাশন নালা খুলুন।",
                "risk": "Early drought after sowing and stem rot in waterlogged patches.",
                "riskBn": "বপনের পর প্রথম খরা এবং পানি জমা জায়গায় কাণ্ড পচা।",
            },
            "kharif2": {
                "status": "moderate",
                "window": "Late jute can be sown in Jul with lower yield; harvest Sep-Oct.",
                "windowBn": "জুলাইয়ে দেরিতে পাট বপন করা যায়, ফলন কম হয়; সেপ্টেম্বর-অক্টোবরে কর্তন।",
                "care": "Use a short-duration variety, keep drainage open and harvest before waterlogging.",
                "careBn": "স্বল্পমেয়াদি জাত ব্যবহার করুন, নিষ্কাশন খোলা রাখুন এবং পানি জমার আগে কর্তন করুন।",
                "risk": "Monsoon waterlogging causes stem rot and poor fibre retting.",
                "riskBn": "বর্ষায় পানি জমলে কাণ্ড পচা ও আঁশ পচন খারাপ হয়।",
            },
        },
    },
    "Potato": {
        "cropBn": "আলু",
        "seasons": {
            "rabi": {
                "status": "ideal",
                "window": "Plant Oct-Nov; harvest Jan-Feb.",
                "windowBn": "অক্টোবর-নভেম্বরে রোপণ; জানুয়ারি-ফেব্রুয়ারিতে কর্তন।",
                "care": "Use certified seed, earth up 25-30 days after planting and keep soil moist but not wet.",
                "careBn": "প্রত্যয়িত বীজ ব্যবহার করুন, রোপণের ২৫-৩০ দিন পর মাটি তুলুন এবং মাটি আর্দ্র রাখুন, ভেজা নয়।",
                "risk": "Fog and cool humidity favour late blight; spray protectively before foggy spells.",
                "riskBn": "কুয়াশা ও ঠান্ডা আর্দ্রতায় নাবি ধসা বাড়ে; কুয়াশার আগে প্রতিরোধমূলক স্প্রে করুন।",
            },
            "kharif1": {
                "status": "off",
                "window": "Not recommended: too hot for reliable tuber set.",
                "windowBn": "সুপারিশ করা হয় না: কন্দ ধরার জন্য অতিরিক্ত গরম।",
                "care": "Grow green manure or maize instead and store seed potatoes in cool shade.",
                "careBn": "পরিবর্তে সবুজ সার বা ভুট্টা চাষ করুন এবং বীজ আলু ঠান্ডা ছায়ায় রাখুন।",
                "risk": "High temperature and aphids reduce yield and seed quality.",
                "riskBn": "বেশি তাপমাত্রা ও জাব পোকা ফলন ও বীজের গুণমান কমায়।",
            },
            "kharif2": {
                "status": "off",
                "window": "Not recommended: monsoon heat and waterlogging damage tubers.",
                "windowBn": "সুপারিশ করা হয় না: বর্ষার গরম ও পানি জমা কন্দের ক্ষতি করে।",
                "care": "Prepare land and arrange certified seed for the coming Rabi season.",
                "careBn": "আসন্ন রবি মৌসুমের জন্য জমি প্রস্তুত করুন ও প্রত্যয়িত বীজের ব্যবস্থা করুন।",
                "risk": "Waterlogging and late blight in early-planted fields.",
                "riskBn": "আগাম রোপণে পানি জমা ও নাবি ধসার ঝুঁকি।",
            },
        },
    },
    "Tomato": {
        "cropBn": "টমেটো",
        "seasons": {
            "rabi": {
                "status": "ideal",
                "window": "Transplant Oct-Nov; harvest Jan-Mar.",
                "windowBn": "অক্টোবর-নভেম্বরে চারা রোপণ; জানুয়ারি-মার্চ কর্তন।",
                "care": "Stake plants, prune lower leaves, mulch and use drip irrigation.",
                "careBn": "গাছে খুঁটি দিন, নিচের পাতা ছাঁটুন, মালচ দিন এবং ড্রিপ সেচ ব্যবহার করুন।",
                "risk": "Cool humid nights favour late blight; avoid overhead watering.",
                "riskBn": "ঠান্ডা আর্দ্র রাতে নাবি ধসা বাড়ে; উপর থেকে পানি দেওয়া এড়িয়ে চলুন।",
            },
            "kharif1": {
                "status": "moderate",
                "window": "Transplant Feb-Mar with heat-tolerant varieties; harvest May-Jun.",
                "windowBn": "ফেব্রুয়ারি-মার্চে তাপসহনশীল জাতের চারা রোপণ; মে-জুন কর্তন।",
                "care": "Use shade net at establishment, mulch heavily and keep good airflow.",
                "careBn": "চারা প্রতিষ্ঠার সময় শেড নেট ব্যবহার করুন, বেশি মালচ দিন এবং বাতাস চলাচল রাখুন।",
                "risk": "Heat stress, fruit borer and early blight are common.",
                "riskBn": "তাপজনিত চাপ, ফল ছিদ্রকারী পোকা ও আগাম ধসা সাধারণ।",
            },
            "kharif2": {
                "status": "off",
                "window": "Open-field planting is not recommended; use raised beds or a plastic tunnel if needed.",
                "windowBn": "খোলা মাঠে রোপণ সুপারিশ করা হয় না; প্রয়োজনে উঁচু বেড বা প্লাস্টিক টানেল ব্যবহার করুন।",
                "care": "Prepare the nursery for Rabi and solarize soil to reduce disease.",
                "careBn": "রবির জন্য বীজতলা প্রস্তুত করুন এবং রোগ কমাতে মাটি সোলারাইজ করুন।",
                "risk": "Excess rain causes root rot, fruit cracking and late blight.",
                "riskBn": "অতিরিক্ত বৃষ্টিতে শিকড় পচা, ফল ফাটা ও নাবি ধসা হয়।",
            },
        },
    },
    "Chili": {
        "cropBn": "মরিচ",
        "seasons": {
            "rabi": {
                "status": "ideal",
                "window": "Transplant Sep-Oct; harvest Dec-Mar.",
                "windowBn": "সেপ্টেম্বর-অক্টোবরে চারা রোপণ; ডিসেম্বর-মার্চ কর্তন।",
                "care": "Keep 45-60 cm spacing, stake plants, mulch and avoid overhead irrigation.",
                "careBn": "৪৫-৬০ সেমি দূরত্ব রাখুন, খুঁটি দিন, মালচ দিন এবং উপর থেকে সেচ এড়িয়ে চলুন।",
                "risk": "Cool humid weather favours powdery mildew and anthracnose.",
                "riskBn": "ঠান্ডা আর্দ্র আবহাওয়ায় পাউডারি মিলডিউ ও অ্যানথ্রাকনোজ বাড়ে।",
            },
            "kharif1": {
                "status": "moderate",
                "window": "Transplant Feb-Mar; harvest May-Jul.",
                "windowBn": "ফেব্রুয়ারি-মার্চে রোপণ; মে-জুলাই কর্তন।",
                "care": "Use heat-tolerant varieties, shade net at establishment and good drainage.",
                "careBn": "তাপসহনশীল জাত, চারা অবস্থায় শেড নেট এবং ভালো নিষ্কাশন রাখুন।",
                "risk": "Heat, thrips and mites; powdery mildew in dry spells.",
                "riskBn": "গরম, থ্রিপস ও মাইট; শুষ্ক সময়ে পাউডারি মিলডিউ।",
            },
            "kharif2": {
                "status": "moderate",
                "window": "Transplant Jul-Aug on raised beds; harvest Oct-Dec.",
                "windowBn": "জুলাই-আগস্টে উঁচু বেডে রোপণ; অক্টোবর-ডিসেম্বরে কর্তন।",
                "care": "Use raised beds, open drainage channels and avoid dense planting.",
                "careBn": "উঁচু বেড, খোলা নিষ্কাশন নালা ব্যবহার করুন এবং ঘন রোপণ এড়িয়ে চলুন।",
                "risk": "Waterlogging and Cercospora leaf spot in humid weather.",
                "riskBn": "পানি জমা এবং আর্দ্র আবহাওয়ায় সার্কোস্পোরা পাতার দাগ।",
            },
        },
    },
    "Banana": {
        "cropBn": "কলা",
        "seasons": {
            "rabi": {
                "status": "moderate",
                "window": "Plant suckers Nov-Feb with irrigation; harvest 11-12 months later.",
                "windowBn": "নভেম্বর-ফেব্রুয়ারিতে সেচ দিয়ে সুকার রোপণ; ১১-১২ মাস পর কর্তন।",
                "care": "Irrigate every 7-10 days, mulch heavily and protect young plants from cold wind.",
                "careBn": "৭-১০ দিন পরপর সেচ দিন, বেশি মালচ দিন এবং ঠান্ডা বাতাস থেকে ছোট গাছ রক্ষা করুন।",
                "risk": "Cold slows growth; dry soil and wind damage young leaves.",
                "riskBn": "ঠান্ডায় বৃদ্ধি ধীর হয়; শুকনো মাটি ও বাতাসে ছোট পাতা ক্ষতিগ্রস্ত হয়।",
            },
            "kharif1": {
                "status": "ideal",
                "window": "Plant Feb-Apr at monsoon onset; harvest the following year.",
                "windowBn": "ফেব্রুয়ারি-এপ্রিলে বর্ষার শুরুতে রোপণ; পরের বছর কর্তন।",
                "care": "Keep 2-2.5 m spacing, stake plants, de-sucker and irrigate in the basin.",
                "careBn": "২-২.৫ মিটার দূরত্ব রাখুন, খুঁটি দিন, অতিরিক্ত সুকার কাটুন এবং গোড়ায় সেচ দিন।",
                "risk": "Heat and strong pre-monsoon wind shred leaves.",
                "riskBn": "গরম ও বর্ষা-পূর্ব জোরে বাতাসে পাতা ছিঁড়ে যায়।",
            },
            "kharif2": {
                "status": "moderate",
                "window": "Plant Jun-Aug; make sure drainage is ready before planting.",
                "windowBn": "জুন-আগস্টে রোপণ; রোপণের আগে নিষ্কাশন প্রস্তুত করুন।",
                "care": "Use raised planting pits, open drainage channels and stake plants.",
                "careBn": "উঁচু রোপণ গর্ত, খোলা নিষ্কাশন নালা ব্যবহার করুন এবং গাছে খুঁটি দিন।",
                "risk": "Waterlogging and sigatoka in prolonged humid weather.",
                "riskBn": "দীর্ঘ আর্দ্র আবহাওয়ায় পানি জমা ও সিগাটোকা।",
            },
        },
    },
    "Mango": {
        "cropBn": "আম",
        "seasons": {
            "rabi": {
                "status": "moderate",
                "window": "Flowering Dec-Feb; do not plant now. Plant grafts Jun-Aug.",
                "windowBn": "ডিসেম্বর-ফেব্রুয়ারিতে ফুল; এখন রোপণ নয়। জুন-আগস্টে কলম রোপণ করুন।",
                "care": "Stop irrigation during flowering, protect panicles and monitor anthracnose.",
                "careBn": "ফুলের সময় সেচ বন্ধ রাখুন, মুকুল রক্ষা করুন এবং অ্যানথ্রাকনোজে নজর রাখুন।",
                "risk": "Fog and humidity at flowering favour anthracnose and powdery mildew.",
                "riskBn": "ফুলের সময় কুয়াশা ও আর্দ্রতায় অ্যানথ্রাকনোজ ও পাউডারি মিলডিউ বাড়ে।",
            },
            "kharif1": {
                "status": "moderate",
                "window": "Harvest Apr-Jun; planting can start with pre-monsoon rain.",
                "windowBn": "এপ্রিল-জুন কর্তন; বর্ষা-পূর্ব বৃষ্টির সাথে রোপণ শুরু করা যায়।",
                "care": "Harvest carefully, prune after harvest and apply well-rotted manure.",
                "careBn": "সাবধানে কর্তন করুন, কর্তনের পর ছাঁটাই করুন এবং পচা গোবর সার দিন।",
                "risk": "Heat and fruit fly; rain at harvest causes fruit rot.",
                "riskBn": "গরম ও ফল মাছি; কর্তনের সময় বৃষ্টিতে ফল পচে যায়।",
            },
            "kharif2": {
                "status": "ideal",
                "window": "Plant grafts Jun-Aug; they establish before the next dry season.",
                "windowBn": "জুন-আগস্টে কলম রোপণ; পরের শুষ্ক মৌসুমের আগে গাছ প্রতিষ্ঠিত হয়।",
                "care": "Plant in raised pits, stake, keep 8-10 m spacing and mulch the basin.",
                "careBn": "উঁচু গর্তে রোপণ করুন, খুঁটি দিন, ৮-১০ মিটার দূরত্ব রাখুন এবং গোড়ায় মালচ দিন।",
                "risk": "Waterlogging and anthracnose in wet weather.",
                "riskBn": "ভেজা আবহাওয়ায় পানি জমা ও অ্যানথ্রাকনোজ।",
            },
        },
    },
}

# ---------------------------------------------------------------------------
# Step-by-step pre-planting setup for the Home screen planting flow.
# This is intentionally separate from the post-scan treatment content:
# it covers land/soil/spacing, planting material, watering and fertilizer,
# and season/weather precautions. English + Bangla.
# ---------------------------------------------------------------------------
SETUPS = {
    "Rice": {
        "land": "Puddle and level the field 2-3 times and keep 5-7 cm of water. Use 20 x 15 cm spacing with 2-3 seedlings per hill and leave a drainage channel beside the plot.",
        "landBn": "জমি ২-৩ বার কাদা করে সমান করুন এবং ৫-৭ সেমি পানি রাখুন। প্রতি গোছায় ২-৩টি চারা দিয়ে ২০ x ১৫ সেমি দূরত্ব রাখুন এবং জমির পাশে নিষ্কাশন নালা রাখুন।",
        "seed": "Use certified, season-matched seed: Boro BRRI dhan28/29/58, Aus BRRI dhan48/82, Aman BRRI dhan49/87. Soak 24 hours, incubate 48 hours and treat with carbendazim 2 g/kg before sowing a wet nursery.",
        "seedBn": "মৌসুম অনুযায়ী প্রত্যয়িত বীজ নিন: বোরো ব্রি ধান২৮/২৯/৫৮, আউশ ব্রি ধান৪৮/৮২, আমন ব্রি ধান৪৯/৮৭। ২৪ ঘণ্টা ভিজিয়ে ৪৮ ঘণ্টা অঙ্কুরিত করুন এবং ভেজা বীজতলায় বপনের আগে কার্বেন্ডাজিম ২ গ্রাম/কেজি দিয়ে বীজ শোধন করুন।",
        "water": "Keep the field saturated for the first 10 days, then maintain a 2-5 cm water layer. Stop irrigation 10-14 days before harvest; alternate wetting and drying saves water in Aus and Aman.",
        "waterBn": "প্রথম ১০ দিন জমি সম্পৃক্ত রাখুন, পরে ২-৫ সেমি পানি ধরে রাখুন। কর্তনের ১০-১৪ দিন আগে সেচ বন্ধ করুন; আউশ ও আমনে ভিজানো-শুকানো পদ্ধতিতে পানি সাশ্রয় হয়।",
        "fertilizer": "Per decimal: cow dung 40-60 kg before puddling; urea 0.8-1 kg in three splits, TSP 0.35 kg and MoP 0.25 kg as basal. Add 10-15 g zinc if leaves show bronzing.",
        "fertilizerBn": "প্রতি শতাংশে: কাদা করার আগে গোবর ৪০-৬০ কেজি; ইউরিয়া ০.৮-১ কেজি তিন কিস্তিতে, টিএসপি ০.৩৫ কেজি ও এমওপি ০.২৫ কেজি প্রাথমিকভাবে। পাতায় ব্রোঞ্জিং দেখলে ১০-১৫ গ্রাম জিংক দিন।",
        "precautions": "Boro: protect the nursery from cold fog and delay transplanting if night temperature is below 15 C. Aman: clear drains before heavy rain and check for bacterial blight after storms. Avoid excess nitrogen before storms.",
        "precautionsBn": "বোরো: ঠান্ডা কুয়াশা থেকে বীজতলা রক্ষা করুন এবং রাতের তাপমাত্রা ১৫ ডিগ্রির নিচে হলে রোপণ পিছিয়ে দিন। আমন: ভারী বৃষ্টির আগে নালা পরিষ্কার করুন এবং ঝড়ের পর ব্যাকটেরিয়াল ব্লাইট দেখুন। ঝড়ের আগে অতিরিক্ত ইউরিয়া এড়িয়ে চলুন।",
    },
    "Jute": {
        "land": "Plough 3-4 times to 15-20 cm and level the field; jute needs well-drained loam. Keep 25-30 cm between rows and 8-10 cm between plants, with shallow drains every 3-4 m.",
        "landBn": "১৫-২০ সেমি গভীরে ৩-৪ বার চাষ দিয়ে জমি সমান করুন; পাটের জন্য ভালো নিষ্কাশিত দোআঁশ মাটি দরকার। সারির মধ্যে ২৫-৩০ সেমি ও গাছের মধ্যে ৮-১০ সেমি দূরত্ব রাখুন, প্রতি ৩-৪ মিটারে অগভীর নালা রাখুন।",
        "seed": "Use certified tossa seed such as BJRI Tossa pat-8 or 9, or a local deshi variety for early sowing. Treat seed with carbendazim 2 g/kg and sow 2-3 kg per acre at 1-2 cm depth after early rain.",
        "seedBn": "প্রত্যয়িত তোষা বীজ যেমন বিজেআরআই তোষা পাট-৮ বা ৯, অথবা আগাম বপনের জন্য স্থানীয় দেশি জাত নিন। কার্বেন্ডাজিম ২ গ্রাম/কেজি দিয়ে বীজ শোধন করে প্রথম বৃষ্টির পর একরপ্রতি ২-৩ কেজি বীজ ১-২ সেমি গভীরে বপন করুন।",
        "water": "Jute tolerates a short dry spell but not waterlogging. Irrigate at 25-30 days if the soil cracks, open drains before the monsoon and remove standing water within 24 hours.",
        "waterBn": "পাট অল্প খরা সহ্য করে, কিন্তু পানি জমা সহ্য করে না। ২৫-৩০ দিনে মাটি ফাটলে সেচ দিন, বর্ষার আগে নালা খুলুন এবং ২৪ ঘণ্টার মধ্যে জমা পানি সরান।",
        "fertilizer": "Per decimal: cow dung 30-40 kg, urea 0.5 kg, TSP 0.2 kg and MoP 0.2 kg at final land preparation; top-dress 0.2 kg urea at 20-25 days. Excess nitrogen weakens the fibre.",
        "fertilizerBn": "প্রতি শতাংশে: শেষ জমি প্রস্তুতিতে গোবর ৩০-৪০ কেজি, ইউরিয়া ০.৫ কেজি, টিএসপি ০.২ কেজি ও এমওপি ০.২ কেজি; ২০-২৫ দিনে ০.২ কেজি ইউরিয়া টপ-ড্রেস করুন। অতিরিক্ত নাইট্রোজেন আঁশ দুর্বল করে।",
        "precautions": "Sow with pre-monsoon rain; give light irrigation if drought follows. In waterlogged patches remove affected plants and keep drains open to prevent stem rot. Harvest at the early pod stage for the best fibre.",
        "precautionsBn": "বর্ষা-পূর্ব বৃষ্টির সাথে বপন করুন; এরপর খরা হলে হালকা সেচ দিন। পানি জমা জায়গায় আক্রান্ত গাছ সরান এবং কাণ্ড পচা ঠেকাতে নালা খোলা রাখুন। সেরা আঁশের জন্য আগাম ফল ধরার সময় কর্তন করুন।",
    },
    "Potato": {
        "land": "Plough to 25-30 cm and make 20-25 cm high ridges in well-drained sandy loam. Plant tubers 5-7 cm deep, 20-25 cm apart, with 60 cm between rows.",
        "landBn": "২৫-৩০ সেমি গভীরে চাষ করে ভালো নিষ্কাশিত বালু-দোআঁশে ২০-২৫ সেমি উঁচু আইল তৈরি করুন। কন্দ ৫-৭ সেমি গভীরে, ২০-২৫ সেমি দূরত্বে এবং সারির মধ্যে ৬০ সেমি রেখে রোপণ করুন।",
        "seed": "Use certified disease-free seed tubers of Cardinal, Diamond, Granola or BARI Alu-25/29, 30-45 g each with 2-3 sprouts. Dip in mancozeb 2.5 g/L for 10 minutes and shade-dry before planting.",
        "seedBn": "কার্ডিনাল, ডায়মন্ড, গ্রানোলা বা বারি আলু-২৫/২৯-এর প্রত্যয়িত রোগমুক্ত বীজ আলু নিন, প্রতিটি ৩০-৪৫ গ্রাম ও ২-৩টি অঙ্কুরযুক্ত। রোপণের আগে ১০ মিনিট ম্যানকোজেব ২.৫ গ্রাম/লিটারে ডুবিয়ে ছায়ায় শুকান।",
        "water": "Keep the soil moist but never waterlogged. Irrigate at planting, at 25-30 days after earthing up and at tuber bulking; stop 10 days before harvest to avoid rot.",
        "waterBn": "মাটি আর্দ্র রাখুন, তবে কখনো পানি জমতে দেবেন না। রোপণের সময়, মাটি তোলার ২৫-৩০ দিন পর এবং কন্দ বড় হওয়ার সময় সেচ দিন; পচা এড়াতে কর্তনের ১০ দিন আগে সেচ বন্ধ করুন।",
        "fertilizer": "Per decimal: cow dung 40 kg, urea 0.3 kg, TSP 0.25 kg, MoP 0.3 kg and gypsum 0.2 kg at planting; top-dress 0.15 kg urea at earthing up. Potassium improves tuber quality.",
        "fertilizerBn": "প্রতি শতাংশে: রোপণে গোবর ৪০ কেজি, ইউরিয়া ০.৩ কেজি, টিএসপি ০.২৫ কেজি, এমওপি ০.৩ কেজি ও জিপসাম ০.২ কেজি; মাটি তোলার সময় ০.১৫ কেজি ইউরিয়া টপ-ড্রেস করুন। পটাশিয়াম কন্দের গুণ বাড়ায়।",
        "precautions": "Rabi is the only reliable season; avoid planting when soil is above 30 C or waterlogged. Start protective mancozeb spray before foggy spells for late blight and earth up well so tubers are not exposed to light.",
        "precautionsBn": "রবি মৌসুমই নির্ভরযোগ্য; মাটির তাপমাত্রা ৩০ ডিগ্রির বেশি বা পানি জমা থাকলে রোপণ করবেন না। নাবি ধসা ঠেকাতে কুয়াশার আগে প্রতিরোধমূলক ম্যানকোজেব স্প্রে শুরু করুন এবং কন্দ আলোতে না পড়ে ভালোভাবে মাটি তুলুন।",
    },
    "Tomato": {
        "land": "Prepare raised beds 15-20 cm high and 1 m wide in well-drained loam. Transplant 45-60 cm apart in rows 60-70 cm apart and provide stakes or a trellis.",
        "landBn": "ভালো নিষ্কাশিত দোআঁশে ১৫-২০ সেমি উঁচু ও ১ মিটার চওড়া বেড তৈরি করুন। সারিতে ৬০-৭০ সেমি ও গাছের মধ্যে ৪৫-৬০ সেমি দূরত্বে চারা রোপণ করুন এবং খুঁটি বা মাচা দিন।",
        "seed": "Raise seedlings in a protected nursery using certified hybrid or BARI Tomato-2/14/15 seed treated with thiram 2 g/kg. Transplant 25-30 day old seedlings with 4-5 true leaves in the afternoon.",
        "seedBn": "প্রত্যয়িত হাইব্রিড বা বারি টমেটো-২/১৪/১৫ বীজ থাইরাম ২ গ্রাম/কেজি দিয়ে শোধন করে সুরক্ষিত বীজতলায় চারা করুন। ৪-৫টি সত্যিকারের পাতা হওয়া ২৫-৩০ দিনের চারা বিকেলে রোপণ করুন।",
        "water": "Water gently at transplanting and every 3-4 days. Drip irrigation with mulch is best; avoid overhead watering to reduce leaf blight and keep moisture even during flowering and fruit set.",
        "waterBn": "রোপণের সময় এবং প্রতি ৩-৪ দিনে হালকা পানি দিন। মালচসহ ড্রিপ সেচ সবচেয়ে ভালো; পাতা ঝলসানো কমাতে উপর থেকে পানি দেওয়া এড়িয়ে চলুন এবং ফুল ও ফল ধরার সময় আর্দ্রতা সমান রাখুন।",
        "fertilizer": "Per decimal: cow dung 60 kg, urea 0.35 kg, TSP 0.3 kg and MoP 0.25 kg as basal; top-dress 0.15 kg urea at flowering and again at first fruit set. Add 10 g borax if fruit cracks.",
        "fertilizerBn": "প্রতি শতাংশে: গোবর ৬০ কেজি, ইউরিয়া ০.৩৫ কেজি, টিএসপি ০.৩ কেজি ও এমওপি ০.২৫ কেজি প্রাথমিকভাবে; ফুলের সময় ও প্রথম ফল ধরার সময় ০.১৫ কেজি ইউরিয়া টপ-ড্রেস করুন। ফল ফাটলে ১০ গ্রাম বোরাক্স দিন।",
        "precautions": "Rabi is the best season; avoid transplanting in heavy rain or heat above 35 C. Stake plants, prune lower leaves for airflow and remove late-blight infected leaves early on cool humid nights.",
        "precautionsBn": "রবি সেরা মৌসুম; ভারী বৃষ্টি বা ৩৫ ডিগ্রির বেশি গরমে চারা রোপণ করবেন না। গাছে খুঁটি দিন, বাতাস চলাচলের জন্য নিচের পাতা ছাঁটুন এবং ঠান্ডা আর্দ্র রাতে নাবি ধসার আক্রান্ত পাতা দ্রুত সরান।",
    },
    "Chili": {
        "land": "Make raised beds 15-20 cm high in well-drained sandy loam. Transplant on ridges with 45-50 cm between plants and 60 cm between rows; avoid low spots that hold water.",
        "landBn": "ভালো নিষ্কাশিত বালু-দোআঁশে ১৫-২০ সেমি উঁচু বেড তৈরি করুন। আইলে গাছের মধ্যে ৪৫-৫০ সেমি ও সারির মধ্যে ৬০ সেমি দূরত্বে রোপণ করুন; পানি জমে এমন নিচু জায়গা এড়িয়ে চলুন।",
        "seed": "Use certified seed of BARI Morich-2/3 or a high-yielding local variety treated with thiram 2 g/kg. Raise seedlings in a sunny nursery and transplant 30-35 day old seedlings.",
        "seedBn": "বারি মরিচ-২/৩ বা উচ্চফলনশীল স্থানীয় জাতের প্রত্যয়িত বীজ থাইরাম ২ গ্রাম/কেজি দিয়ে শোধন করুন। রোদযুক্ত বীজতলায় চারা করে ৩০-৩৫ দিনের চারা রোপণ করুন।",
        "water": "Water lightly every 3-4 days; chili is sensitive to waterlogging and root rot. Use drip or furrow irrigation, stop watering during heavy rain and keep drains open.",
        "waterBn": "প্রতি ৩-৪ দিনে হালকা পানি দিন; মরিচ পানি জমা ও শিকড় পচায় সংবেদনশীল। ড্রিপ বা নালা সেচ ব্যবহার করুন, ভারী বৃষ্টির সময় পানি দেওয়া বন্ধ রাখুন এবং নালা খোলা রাখুন।",
        "fertilizer": "Per decimal: cow dung 40 kg, urea 0.3 kg, TSP 0.25 kg and MoP 0.2 kg as basal; top-dress 0.1 kg urea at 30 days and again at flowering. Excess nitrogen gives leaves instead of fruit.",
        "fertilizerBn": "প্রতি শতাংশে: গোবর ৪০ কেজি, ইউরিয়া ০.৩ কেজি, টিএসপি ০.২৫ কেজি ও এমওপি ০.২ কেজি প্রাথমিকভাবে; ৩০ দিনে ও ফুলের সময় ০.১ কেজি ইউরিয়া টপ-ড্রেস করুন। অতিরিক্ত নাইট্রোজেনে ফল কম, পাতা বেশি হয়।",
        "precautions": "Rabi gives the highest yield; Kharif crops need raised beds and open drainage. Mulch to suppress weeds and conserve moisture, and remove thrips-damaged shoots and anthracnose-infected fruits in humid weather.",
        "precautionsBn": "রবিতে সর্বোচ্চ ফলন হয়; খরিফে উঁচু বেড ও খোলা নিষ্কাশন দরকার। আগাছা দমন ও আর্দ্রতা ধরে রাখতে মালচ দিন, এবং আর্দ্র আবহাওয়ায় থ্রিপসে ক্ষতিগ্রস্ত ডগা ও অ্যানথ্রাকনোজে আক্রান্ত ফল সরান।",
    },
    "Banana": {
        "land": "Dig pits 45 x 45 x 45 cm at 2 x 2 m spacing and fill with topsoil, cow dung and compost. Choose a sunny, wind-sheltered field with free drainage.",
        "landBn": "২ x ২ মিটার দূরত্বে ৪৫ x ৪৫ x ৪৫ সেমি গর্ত খুঁড়ে উপরের মাটি, গোবর ও কম্পোস্ট দিয়ে ভরুন। রোদযুক্ত, বাতাস থেকে সুরক্ষিত ও ভালো নিষ্কাশনযুক্ত জমি বাছুন।",
        "seed": "Plant healthy sword suckers or tissue-culture plantlets of Sabri, Chini Champa or BARI Kola-1/2, 1-1.5 kg each with 2-3 healthy shoots. Trim damaged roots and plant within 3-4 days.",
        "seedBn": "সবরি, চিনি চাম্পা বা বারি কলা-১/২-এর সুস্থ কাঁটা চারা বা টিস্যু কালচার চারা নিন, প্রতিটি ১-১.৫ কেজি ও ২-৩টি সুস্থ কোঁড়। ক্ষতিগ্রস্ত শিকড় ছেঁটে ৩-৪ দিনের মধ্যে রোপণ করুন।",
        "water": "Irrigate immediately after planting, then every 7-10 days in dry weather. Banana needs about 1,200-1,500 mm water; mulch the basin and never let water stand at the base.",
        "waterBn": "রোপণের পরপরই সেচ দিন, শুষ্ক আবহাওয়ায় প্রতি ৭-১০ দিনে দিন। কলার প্রায় ১,২০০-১,৫০০ মিমি পানি দরকার; গোড়ায় মালচ দিন এবং গোড়ায় পানি জমতে দেবেন না।",
        "fertilizer": "Per plant per year: cow dung 10-15 kg, urea 250 g, TSP 200 g and MoP 300 g in 4-6 splits, with more potassium at bunch emergence. Apply 30-40 cm from the pseudostem and cover with soil.",
        "fertilizerBn": "প্রতি গাছে বছরে: গোবর ১০-১৫ কেজি, ইউরিয়া ২৫০ গ্রাম, টিএসপি ২০০ গ্রাম ও এমওপি ৩০০ গ্রাম ৪-৬ কিস্তিতে; থোড় বের হওয়ার সময় পটাশিয়াম বাড়ান। গোড়া থেকে ৩০-৪০ সেমি দূরে দিয়ে মাটি চাপা দিন।",
        "precautions": "Kharif-1 planting uses monsoon rain but needs drainage. Stake plants and prop bunches on windy sites, remove extra suckers to keep 1-2 per mat, and watch Panama wilt and sigatoka in humid weather.",
        "precautionsBn": "খরিফ-১-এ বর্ষার পানি কাজে লাগে, তবে নিষ্কাশন দরকার। বাতাসযুক্ত জায়গায় গাছে খুঁটি ও থোড়ে ঠেকনা দিন, প্রতি গোছায় ১-২টি কোঁড় রেখে বাকি সরান, এবং আর্দ্র আবহাওয়ায় পানামা উইল্ট ও সিগাটোকায় নজর রাখুন।",
    },
    "Mango": {
        "land": "Dig pits 60 x 60 x 60 cm at 8 x 8 m spacing, or 5 x 5 m for dwarf types, and fill with topsoil, cow dung and bone meal. Plant on a mound in well-drained soil to prevent collar rot.",
        "landBn": "৮ x ৮ মিটার দূরত্বে, বামন জাতের জন্য ৫ x ৫ মিটারে ৬০ x ৬০ x ৬০ সেমি গর্ত খুঁড়ে উপরের মাটি, গোবর ও হাড়ের গুঁড়ো দিয়ে ভরুন। গোড়া পচা ঠেকাতে ভালো নিষ্কাশিত মাটিতে টিলার উপর রোপণ করুন।",
        "seed": "Use 1-2 year old healthy grafts of BARI Aam-3/4, Langra, Himsagar or Amrapali on a vigorous rootstock. Keep the graft union 10-15 cm above soil level and stake the plant.",
        "seedBn": "সবল রুটস্টকে বারি আম-৩/৪, ল্যাংড়া, হিমসাগর বা আম্রপালির ১-২ বছরের সুস্থ কলম নিন। কলমের জোড় মাটির ১০-১৫ সেমি উপরে রাখুন এবং গাছে খুঁটি দিন।",
        "water": "Water every 7-10 days in the first year, then fortnightly. Stop irrigation 2-3 months before flowering to encourage bloom, resume after fruit set and keep water away from the collar.",
        "waterBn": "প্রথম বছরে প্রতি ৭-১০ দিনে এবং পরে প্রতি পনেরো দিনে পানি দিন। ফুল আসার ২-৩ মাস আগে সেচ বন্ধ করে ফুল ফোটানো উৎসাহিত করুন, ফল ধরার পর আবার সেচ শুরু করুন এবং গোড়া থেকে পানি দূরে রাখুন।",
        "fertilizer": "Per mature tree per year: cow dung 40-60 kg, urea 1-1.5 kg, TSP 0.5-1 kg and MoP 0.5-1 kg in two splits before the monsoon and after harvest. Apply in a ring at the drip line and water in.",
        "fertilizerBn": "প্রতি পূর্ণবয়স্ক গাছে বছরে: গোবর ৪০-৬০ কেজি, ইউরিয়া ১-১.৫ কেজি, টিএসপি ০.৫-১ কেজি ও এমওপি ০.৫-১ কেজি বর্ষার আগে ও কর্তনের পর দুই কিস্তিতে দিন। গাছের ছায়ার প্রান্তে বৃত্তাকারে দিয়ে পানি দিন।",
        "precautions": "Kharif-2 planting uses monsoon moisture; make sure the mound drains freely. Protect flowers from rain and hail, and watch anthracnose and fruit fly from flowering onward.",
        "precautionsBn": "খরিফ-২-এ বর্ষার আর্দ্রতা কাজে লাগে; টিলার নিষ্কাশন নিশ্চিত করুন। বৃষ্টি ও শিলা থেকে ফুল রক্ষা করুন, এবং ফুল আসার পর থেকে অ্যানথ্রাকনোজ ও ফল মাছিতে নজর রাখুন।",
    },
}


def main():
    diseases_path = ASSETS / "diseases.json"
    diseases = json.loads(diseases_path.read_text(encoding="utf-8"))

    missing = [d["id"] for d in diseases if d["id"] not in EXTRA]
    if missing:
        raise SystemExit(f"Missing treatment content for: {missing}")
    extra_ids = set(EXTRA) - {d["id"] for d in diseases}
    if extra_ids:
        raise SystemExit(f"Unknown ids in EXTRA: {sorted(extra_ids)}")

    expanded = []
    brief = []
    for d in diseases:
        e = EXTRA[d["id"]]
        item = {}
        for key in ("id", "modelLabel", "crop", "cropBn", "name", "nameBn"):
            item[key] = d[key]
        item["symptoms"] = d["symptoms"]
        item["symptomsBn"] = d["symptomsBn"]
        item["cause"] = e["cause"]
        item["causeBn"] = e["causeBn"]
        item["cultural"] = e["cultural"]
        item["culturalBn"] = e["culturalBn"]
        item["chemical"] = e["chemical"]
        item["chemicalBn"] = e["chemicalBn"]
        # Keep the short fields for older clients / compact list views.
        item["treatment"] = d["treatment"]
        item["treatmentBn"] = d["treatmentBn"]
        item["prevention"] = d["prevention"]
        item["preventionBn"] = d["preventionBn"]
        item["healthy"] = d.get("healthy", False)
        expanded.append(item)
        brief.append(
            {
                "id": d["id"],
                "symptoms": d["symptoms"],
                "symptomsBn": d["symptomsBn"],
                "cause": e["cause"],
                "causeBn": e["causeBn"],
                "cultural": e["cultural"],
                "culturalBn": e["culturalBn"],
                "chemical": e["chemical"],
                "chemicalBn": e["chemicalBn"],
                "prevention": d["prevention"],
                "preventionBn": d["preventionBn"],
            }
        )

    diseases_path.write_text(
        json.dumps(expanded, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    (ASSETS / "brief_treatments.json").write_text(
        json.dumps(brief, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )

    # Best planting season per crop (the window that gives the strongest,
    # most reliable crop). English + Bangla, surfaced as a first-class field.
    best_seasons = {
        "Rice": ("Rabi (Boro)", "রবি (বোরো)"),
        "Jute": ("Kharif-1", "খরিফ-১"),
        "Potato": ("Rabi", "রবি"),
        "Tomato": ("Rabi", "রবি"),
        "Chili": ("Rabi", "রবি"),
        "Banana": ("Kharif-1", "খরিফ-১"),
        "Mango": ("Kharif-2", "খরিফ-২"),
    }

    planting = []
    for crop, data in SEASONS.items():
        best_en, best_bn = best_seasons[crop]
        planting.append(
            {
                "crop": crop,
                "cropBn": data["cropBn"],
                "best_season": best_en,
                "best_season_bn": best_bn,
                "seasons": data["seasons"],
                "setup": SETUPS[crop],
            }
        )
    (ASSETS / "planting_guide.json").write_text(
        json.dumps(planting, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )

    print(
        f"Wrote {len(expanded)} diseases, {len(brief)} treatment plans, "
        f"{len(planting)} crop season guides."
    )


if __name__ == "__main__":
    main()
