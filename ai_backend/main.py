from fastapi import FastAPI     #defines the structure of information our API accepts.
from pydantic import BaseModel   #- limits the language choices to English, Dari, and Pashto.
from typing import Literal
from translation_engine import translate_text



app = FastAPI(title="Smart AI Translator API")

#create an address for welcome message , appear in web
@app.get("/")
def home(): #define the function to respond to address
    return {
        "message": "Welcome to Smart AI Translator API"
    }


@app.get("/health") #create address, is server is working or not
def health():
    return {
        "status": "ok",
        "model_loaded": True
    }

class TranslationRequest(BaseModel): #defines the data our Android app must send.
    text: str
    source_language: Literal["English", "Dari", "Pashto"]
    target_language: Literal["English", "Dari", "Pashto"]



@app.post("/translate")
def translate(request: TranslationRequest):

    # Send the sentence to our real NLLB AI model.
    translated_text = translate_text(
        request.text,
        request.source_language,
        request.target_language
    )

    # Return the real AI translation.
    return {
        "status": "success",
        "source_language": request.source_language,
        "target_language": request.target_language,
        "original_text": request.text,
        "translated_text": translated_text
    }


