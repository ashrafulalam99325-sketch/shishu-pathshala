from typing import Literal
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

app = FastAPI(title="Shishu Pathshala API", version="0.1.0")
app.add_middleware(CORSMiddleware, allow_origins=["*"], allow_credentials=False, allow_methods=["GET", "POST"], allow_headers=["Content-Type", "Authorization"])

class AnswerRequest(BaseModel):
    subject: Literal["bangla", "english", "arabic", "math", "general_knowledge"]
    prompt: str = Field(min_length=1, max_length=500)
    answer: str = Field(min_length=1, max_length=300)

LESSONS = {
    "bangla": [{"title": "স্বরবর্ণ পরিচয়", "items": ["অ", "আ", "ই", "ঈ"]}],
    "english": [{"title": "Alphabet", "items": ["A", "B", "C", "D"]}],
    "arabic": [{"title": "আরবি হরফ পরিচিতি", "items": ["ا", "ب", "ت", "ث"]}],
    "math": [{"title": "সংখ্যা পরিচয়", "items": ["১", "২", "৩", "৪"]}],
    "general_knowledge": [{"title": "আমাদের চারপাশ", "items": ["সূর্য", "চাঁদ", "পানি", "গাছ"]}],
}

@app.get("/")
def root():
    return {"name": "Shishu Pathshala API", "version": "0.1.0", "status": "running"}

@app.get("/health")
def health():
    return {"status": "ok", "version": "0.1.0"}

@app.get("/v1/subjects")
def subjects():
    return [{"id": k, "name_bn": v} for k, v in [("bangla", "বাংলা"), ("english", "ইংরেজি"), ("arabic", "আরবি"), ("math", "গণিত"), ("general_knowledge", "সাধারণ জ্ঞান")]]

@app.get("/v1/lessons/{subject}")
def lessons(subject: str):
    if subject not in LESSONS:
        return {"error": "subject_not_found"}
    return {"subject": subject, "lessons": LESSONS[subject]}

@app.post("/v1/check-answer")
def check_answer(req: AnswerRequest):
    correct = req.answer.strip().casefold() == req.prompt.strip().casefold()
    if correct:
        return {"correct": True, "feedback_bn": "দারুণ মুজাহিদ বাবা! তোমার উত্তর ঠিক হয়েছে।", "feedback_en": "Great work! Your answer is correct."}
    return {"correct": False, "feedback_bn": "মুজাহিদ বাবা, আবার চেষ্টা করি।", "feedback_en": "Let's try that one again."}

# Speech, tajweed and makhraj scoring are intentionally not claimed here.
# They require provider integration, licensed audio and qualified expert validation.
