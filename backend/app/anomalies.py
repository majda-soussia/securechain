"""Detection automatique des anomalies dans le parcours d'un produit.

Les regles sont simples et explicables (le LLM s'en sert ensuite pour repondre) :
  1. le parcours doit commencer par le fabricant
  2. les roles doivent suivre l'ordre Fabricant -> Fournisseur -> Transporteur -> Distributeur
  3. les dates doivent etre dans l'ordre chronologique
  4. aucune date dans le futur
  5. pas de delai anormalement long entre deux etapes
  6. toutes les etapes de la chaine doivent etre presentes
"""
import time

from .blockchain import ROLES

MAX_DAYS_BETWEEN_STEPS = 30


def detect_anomalies(product: dict) -> list:
    anomalies = []
    steps = product["steps"]

    def add(type_, severity, message):
        anomalies.append({"type": type_, "severity": severity, "message": message})

    if not steps:
        add("AUCUNE_ETAPE", "moyenne", "Aucune étape n'est enregistrée pour ce produit.")
        return anomalies

    if steps[0]["role_index"] != 0:
        add("DEBUT_INCORRECT", "haute",
            f"Le parcours commence par « {steps[0]['role']} » au lieu du fabricant.")

    now = int(time.time())
    for i, step in enumerate(steps):
        if step["event_time"] > now + 3600:
            add("DATE_FUTURE", "haute",
                f"L'étape {i + 1} ({step['role']}) a une date dans le futur.")

        if i == 0:
            continue
        prev = steps[i - 1]

        if step["role_index"] < prev["role_index"]:
            add("ORDRE_ROLES", "haute",
                f"Étape {i + 1} : « {step['role']} » arrive après « {prev['role']} », "
                f"ce qui n'est pas l'ordre normal de la chaîne.")

        if step["event_time"] < prev["event_time"]:
            add("CHRONOLOGIE", "haute",
                f"Étape {i + 1} ({step['role']}) est datée avant l'étape {i} ({prev['role']}).")
        else:
            days = (step["event_time"] - prev["event_time"]) / 86400
            if days > MAX_DAYS_BETWEEN_STEPS:
                add("DELAI_ANORMAL", "moyenne",
                    f"{int(days)} jours entre l'étape {i} ({prev['role']}) et "
                    f"l'étape {i + 1} ({step['role']}) : délai anormalement long.")

    present = {s["role_index"] for s in steps}
    missing = [ROLES[r] for r in range(len(ROLES)) if r not in present]
    if missing:
        add("ETAPES_MANQUANTES", "faible",
            "Étape(s) absente(s) du parcours : " + ", ".join(missing) + ".")

    return anomalies


def compute_status(product, anomalies) -> str:
    """Statut affiche dans l'application :
      INCONNU     -> produit absent de la blockchain (contrefacon possible)
      A_VERIFIER  -> anomalies graves ou moyennes dans le parcours
      INCOMPLET   -> parcours coherent mais des etapes manquent
      AUTHENTIQUE -> parcours complet et coherent
    """
    if product is None:
        return "INCONNU"
    if any(a["severity"] in ("haute", "moyenne") for a in anomalies):
        return "A_VERIFIER"
    if anomalies:
        return "INCOMPLET"
    return "AUTHENTIQUE"
