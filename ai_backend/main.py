from fastapi import FastAPI
from pydantic import BaseModel #defines the structure of information our API accepts.
from typing import Literal #- limits the language choices to English, Dari, and Pashto.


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
        "model_loaded": False
    }

class TranslationRequest(BaseModel): #defines the data our Android app must send.
    text: str
    source_language: Literal["English", "Dari", "Pashto"]
    target_language: Literal["English", "Dari", "Pashto"]


@app.post("/translate") #	Creates an endpoint that receives translation requests
def translate(request: TranslationRequest): #Defines the expected input data
    return {
        "status": "model_not_loaded", #Reports the current translation-engine state
        "source_language": request.source_language, #Reads the FROM language
        "target_language": request.target_language, #read To language
        "original_text": request.text, #Reads the sentence
        "translated_text": None #Indicates no translation was generated yet
    }

