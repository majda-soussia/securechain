"""Questions/reponses et rapport de tracabilite avec un LLM (Groq + Llama, gratuit).

Si aucune cle GROQ_API_KEY n'est configuree (ou si Groq ne repond pas),
le backend repond quand meme avec des reponses generees a partir des donnees
de la blockchain : la demo ne tombe jamais en panne.
"""
from datetime import datetime
from zoneinfo import ZoneInfo

import httpx

from . import config

GROQ_URL = "https://api.groq.com/openai/v1/chat/completions"

SYSTEM_PROMPT = (
    "Tu es l'assistant de SecureChain, une application qui vérifie l'authenticité "
    "des produits grâce à la blockchain. Tu réponds en français, de façon claire et "
    "courte, à un consommateur. Tu t'appuies UNIQUEMENT sur les données de traçabilité "
    "fournies (elles viennent de la blockchain et ne peuvent pas être falsifiées) et "
    "sur la liste des anomalies détectées. Si une information n'est pas dans les données, "
    "dis-le. N'invente jamais d'étape ni d'acteur."
)


TZ = ZoneInfo(config.TIMEZONE)


def fmt_date(ts: int) -> str:
    return datetime.fromtimestamp(ts, TZ).strftime("%d/%m/%Y %H:%M")


def build_context(product: dict, anomalies: list) -> str:
    lines = [
        f"Produit : {product['name']} (identifiant {product['id']})",
        f"Fabricant déclaré : {product['manufacturer']}",
        f"Origine : {product['origin']}",
        "Historique enregistré dans la blockchain :",
    ]
    for i, s in enumerate(product["steps"], start=1):
        lines.append(
            f"  {i}. [{s['role']}] {s['actor_name']} - {s['location']} - "
            f"{fmt_date(s['event_time'])} - {s['description']}"
        )
    if not product["steps"]:
        lines.append("  (aucune étape)")
    lines.append("Anomalies détectées automatiquement :")
    if anomalies:
        for a in anomalies:
            lines.append(f"  - ({a['severity']}) {a['message']}")
    else:
        lines.append("  - aucune")
    return "\n".join(lines)


def _call_groq(messages: list, max_tokens: int = 600) -> str:
    response = httpx.post(
        GROQ_URL,
        headers={"Authorization": f"Bearer {config.GROQ_API_KEY}"},
        json={
            "model": config.GROQ_MODEL,
            "messages": messages,
            "temperature": 0.3,
            "max_tokens": max_tokens,
        },
        timeout=45,
    )
    response.raise_for_status()
    return response.json()["choices"][0]["message"]["content"].strip()


# ------------------------------------------------------------------ questions

def answer_question(product: dict, anomalies: list, question: str) -> dict:
    context = build_context(product, anomalies)
    if config.GROQ_API_KEY:
        try:
            answer = _call_groq([
                {"role": "system", "content": SYSTEM_PROMPT},
                {"role": "user", "content": f"Données :\n{context}\n\nQuestion du consommateur : {question}"},
            ])
            return {"answer": answer, "source": f"groq:{config.GROQ_MODEL}"}
        except Exception as e:  # pas d'Internet, quota depasse, cle invalide...
            print("Erreur Groq :", e)
    return {"answer": _offline_answer(product, anomalies, question), "source": "hors-ligne"}


def _offline_answer(product, anomalies, question) -> str:
    q = question.lower()
    if "origine" in q or "vient" in q or "provenance" in q:
        return (f"Ce produit ({product['name']}) a été fabriqué par {product['manufacturer']}, "
                f"origine : {product['origin']}. Ces informations sont enregistrées dans la blockchain.")
    if "anomal" in q or "probl" in q or "suspect" in q:
        if not anomalies:
            return "Aucune anomalie n'a été détectée : le parcours de ce produit est cohérent."
        return "Anomalies détectées :\n" + "\n".join("• " + a["message"] for a in anomalies)
    return _summary(product, anomalies)


def _summary(product, anomalies) -> str:
    parts = [f"{product['name']} — fabriqué par {product['manufacturer']} ({product['origin']})."]
    for i, s in enumerate(product["steps"], start=1):
        parts.append(f"{i}. {s['role']} : {s['actor_name']}, {s['location']}, le {fmt_date(s['event_time'])}.")
    parts.append("Aucune anomalie détectée." if not anomalies
                 else f"{len(anomalies)} anomalie(s) détectée(s).")
    return "\n".join(parts)


# --------------------------------------------------------------------- rapport

def generate_report(product: dict, anomalies: list, status: str) -> dict:
    context = build_context(product, anomalies)
    if config.GROQ_API_KEY:
        try:
            text = _call_groq([
                {"role": "system", "content": SYSTEM_PROMPT},
                {"role": "user", "content":
                    f"Données :\n{context}\n\nStatut de vérification : {status}\n\n"
                    "Rédige un rapport explicatif de traçabilité destiné au consommateur, "
                    "en texte simple (pas de markdown), avec ces parties : "
                    "1) Identification du produit, 2) Parcours étape par étape, "
                    "3) Anomalies et points de vigilance, 4) Conclusion sur l'authenticité."},
            ], max_tokens=1000)
            return {"report": text, "source": f"groq:{config.GROQ_MODEL}"}
        except Exception as e:
            print("Erreur Groq :", e)
    return {"report": _offline_report(product, anomalies, status), "source": "hors-ligne"}


def _offline_report(product, anomalies, status) -> str:
    lines = [
        "RAPPORT DE TRAÇABILITÉ — SECURECHAIN",
        f"Généré le {datetime.now(TZ).strftime('%d/%m/%Y %H:%M')}",
        "",
        "1) Identification du produit",
        f"Nom : {product['name']}",
        f"Identifiant : {product['id']}",
        f"Fabricant : {product['manufacturer']}",
        f"Origine : {product['origin']}",
        "",
        "2) Parcours étape par étape",
    ]
    for i, s in enumerate(product["steps"], start=1):
        lines.append(f"{i}. {s['role']} — {s['actor_name']} ({s['location']}), "
                     f"le {fmt_date(s['event_time'])} : {s['description']}")
    lines += ["", "3) Anomalies et points de vigilance"]
    lines += ["• " + a["message"] for a in anomalies] or ["Aucune anomalie détectée."]
    lines += ["", "4) Conclusion"]
    lines.append({
        "AUTHENTIQUE": "Le parcours est complet et cohérent : le produit peut être considéré comme authentique.",
        "A_VERIFIER": "Le produit est bien enregistré, mais son parcours présente des anomalies : à vérifier.",
        "INCOMPLET": "Le produit est bien enregistré, mais son parcours est encore incomplet.",
    }.get(status, "Statut inconnu."))
    return "\n".join(lines)
