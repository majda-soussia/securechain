"""API REST de SecureChain (FastAPI).

Lancement local :  uvicorn app.main:app --host 0.0.0.0 --port 8000
Documentation interactive : http://localhost:8000/docs
"""
import io
from typing import Optional

import qrcode
from fastapi import FastAPI, Header, HTTPException
from fastapi.responses import Response
from pydantic import BaseModel, Field

from . import config
from .anomalies import compute_status, detect_anomalies
from .blockchain import ROLES, BlockchainService
from .llm import answer_question, generate_report
from .seed import seed

app = FastAPI(title="SecureChain API", version="1.0.0")

chain = BlockchainService()
if chain.mode == "simule" and config.SEED_DEMO_DATA:
    seed(chain)


# ------------------------------------------------------------------- modeles

class ProductIn(BaseModel):
    id: str = Field(..., min_length=1, max_length=64)
    name: str
    manufacturer: str
    origin: str


class StepIn(BaseModel):
    role: int = Field(..., ge=0, le=3, description="0=Fabricant 1=Fournisseur 2=Transporteur 3=Distributeur")
    actor_name: str
    location: str
    description: str
    event_time: int = 0   # 0 = maintenant


class QuestionIn(BaseModel):
    question: str = Field(..., min_length=1, max_length=500)


# ------------------------------------------------------------------- outils

def check_actor_key(key: Optional[str]):
    if key != config.ACTOR_KEY:
        raise HTTPException(status_code=401, detail="Clé acteur invalide")


def load_product(product_id: str) -> dict:
    product = chain.get_product(product_id)
    if product is None:
        raise HTTPException(
            status_code=404,
            detail="Produit introuvable dans la blockchain : il pourrait s'agir d'une contrefaçon.",
        )
    return product


# ------------------------------------------------------------------- routes

@app.get("/")
def home():
    return {
        "app": "SecureChain",
        "blockchain": chain.info(),
        "llm": f"groq:{config.GROQ_MODEL}" if config.GROQ_API_KEY else "hors-ligne (pas de GROQ_API_KEY)",
        "roles": ROLES,
    }


@app.get("/products")
def list_products():
    return {"products": chain.list_products()}


@app.get("/products/{product_id}")
def get_product(product_id: str):
    product = chain.get_product(product_id)
    if product is None:
        return {"id": product_id, "status": "INCONNU", "found": False,
                "message": "Produit introuvable dans la blockchain : il pourrait s'agir d'une contrefaçon."}
    anomalies = detect_anomalies(product)
    product.update({"found": True, "anomalies": anomalies, "status": compute_status(product, anomalies)})
    return product


@app.post("/products")
def register_product(body: ProductIn, x_actor_key: Optional[str] = Header(default=None)):
    check_actor_key(x_actor_key)
    if chain.product_exists(body.id):
        raise HTTPException(status_code=409, detail="Ce produit est déjà enregistré")
    tx = chain.register_product(body.id, body.name, body.manufacturer, body.origin)
    return {"message": "Produit enregistré dans la blockchain", "tx_hash": tx}


@app.post("/products/{product_id}/steps")
def add_step(product_id: str, body: StepIn, x_actor_key: Optional[str] = Header(default=None)):
    check_actor_key(x_actor_key)
    load_product(product_id)
    tx = chain.add_step(product_id, body.role, body.actor_name, body.location,
                        body.description, body.event_time)
    return {"message": f"Étape « {ROLES[body.role]} » enregistrée dans la blockchain", "tx_hash": tx}


@app.post("/products/{product_id}/ask")
def ask(product_id: str, body: QuestionIn):
    product = load_product(product_id)
    return answer_question(product, detect_anomalies(product), body.question)


@app.get("/products/{product_id}/report")
def report(product_id: str):
    product = load_product(product_id)
    anomalies = detect_anomalies(product)
    return generate_report(product, anomalies, compute_status(product, anomalies))


@app.get("/products/{product_id}/qrcode")
def qr_code(product_id: str):
    """Image PNG du QR code a coller sur le produit."""
    img = qrcode.make(f"securechain:{product_id}")
    buffer = io.BytesIO()
    img.save(buffer, format="PNG")
    return Response(content=buffer.getvalue(), media_type="image/png")
