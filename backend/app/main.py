from typing import Literal
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

app = FastAPI(title="Shishu Pathshala API", version="0.2.0")
app.add_middleware(CORSMiddleware, allow_origins=["*"], allow_credentials=False, allow_methods=["GET", "POST"], allow_headers=["Content-Type", "Authorization"])

class AnswerRequest(BaseModel):
    subject: Literal["bangla", "english", "arabic", "math", "general_knowledge"]
    prompt: str = Field(min_length=1, max_length=500)
    answer: str = Field(min_length=1, max_length=300)

LESSONS = {
    "bangla": [
        {"title": "স্বরবর্ণ", "items": list("অআইঈউঊঋএঐওঔ")},
        {"title": "ব্যঞ্জনবর্ণ (প্রথম ভাগ)", "items": list("কখগঘঙচছজঝঞ")},
        {"title": "ব্যঞ্জনবর্ণ (দ্বিতীয় ভাগ)", "items": list("টঠডঢণতথদধন")},
        {"title": "ব্যঞ্জনবর্ণ (তৃতীয় ভাগ)", "items": list("পফবভমযরলশষসহ")},
        {"title": "বিশেষ বর্ণ", "items": ["ড়", "ঢ়", "য়", "ৎ", "ং", "ঃ", "ঁ"]}
    ],
    "english": [
        {"title": "English Alphabet A–Z", "items": list("ABCDEFGHIJKLMNOPQRSTUVWXYZ")},
        {"title": "Small Letters a–z", "items": list("abcdefghijklmnopqrstuvwxyz")}
    ],
    "arabic": [
        {"title": "আরবি হরফ পরিচিতি", "items": ["ا","ب","ت","ث","ج","ح","خ","د","ذ","ر","ز","س","ش","ص","ض","ط","ظ","ع","غ","ف","ق","ك","ل","م","ن","ه","و","ي"]}
    ],
    "math": [
        {"title": "বাংলা সংখ্যা ০–২০", "items": ["০","১","২","৩","৪","৫","৬","৭","৮","৯","১০","১১","১২","১৩","১৪","১৫","১৬","১৭","১৮","১৯","২০"]},
        {"title": "যোগের উদাহরণ", "items": ["১ + ১ = ২","২ + ১ = ৩","২ + ২ = ৪","৩ + ২ = ৫"]},
        {"title": "বিয়োগের উদাহরণ", "items": ["২ − ১ = ১","৩ − ১ = ২","৪ − ২ = ২","৫ − ২ = ৩"]}
    ],
    "general_knowledge": [
        {"title": "আমাদের চারপাশ", "items": ["সূর্য","চাঁদ","পানি","গাছ","আকাশ","মাটি"]},
        {"title": "রং পরিচিতি", "items": ["লাল","নীল","সবুজ","হলুদ","সাদা","কালো"]},
        {"title": "প্রাণী পরিচিতি", "items": ["বিড়াল","কুকুর","গরু","ছাগল","পাখি","মাছ"]},
        {"title": "শরীরের অঙ্গ", "items": ["চোখ","কান","নাক","মুখ","হাত","পা"]}
    ],
}

@app.get("/")
def root():
    return {"name": "Shishu Pathshala API", "version": "0.2.0", "status": "running"}

@app.get("/health")
def health():
    return {"status": "ok", "version": "0.2.0"}

@app.get("/v1/subjects")
def subjects():
    return [{"id": k, "name_bn": v} for k, v in [("bangla", "বাংলা"), ("english", "ইংরেজি"), ("arabic", "আরবি"), ("math", "গণিত"), ("general_knowledge", "সাধারণ জ্ঞান")]]

@app.get("/v1/lessons/{subject}")
def lessons(subject: str):
    if subject not in LESSONS:
        raise HTTPException(status_code=404, detail="subject_not_found")
    return {"subject": subject, "lessons": LESSONS[subject]}

@app.post("/v1/check-answer")
def check_answer(req: AnswerRequest):
    correct = req.answer.strip().casefold() == req.prompt.strip().casefold()
    if correct:
        return {"correct": True, "feedback_bn": "দারুণ! তোমার উত্তর ঠিক হয়েছে।", "feedback_en": "Great work! Your answer is correct."}
    return {"correct": False, "feedback_bn": "আবার চেষ্টা করি। তুমি পারবে!", "feedback_en": "Let's try again. You can do it!"}

# Quran audio, tajweed, makhraj scoring and AI neural voices are not enabled
# until licensed audio, qualified review and provider credentials are available.
