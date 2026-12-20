"""Genere les QR codes des produits de demonstration dans le dossier qrcodes/.
Affiche-les sur l'ecran du PC (ou imprime-les) puis scanne-les avec le telephone.

Utilisation : python generate_qrcodes.py
"""
from pathlib import Path

import qrcode

PRODUCTS = ["PRD-001", "PRD-002", "PRD-003", "FAKE-999"]

out = Path(__file__).parent / "qrcodes"
out.mkdir(exist_ok=True)
for pid in PRODUCTS:
    qrcode.make(f"securechain:{pid}").save(out / f"{pid}.png")
    print("QR code cree :", out / f"{pid}.png")
