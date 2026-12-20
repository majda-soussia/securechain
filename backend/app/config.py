"""Configuration du backend, lue dans le fichier .env (ou les variables d'environnement)."""
import os
from dotenv import load_dotenv

load_dotenv()

# --- Blockchain ---------------------------------------------------------------
# RPC_URL vide  -> mode "simule" : une blockchain Ethereum est simulee en memoire
#                  dans le backend (ideal pour l'hebergement gratuit sur Render).
# RPC_URL=http://127.0.0.1:8545           -> blockchain locale Hardhat
# RPC_URL=https://rpc-amoy.polygon.technology -> testnet public Polygon Amoy
RPC_URL = os.getenv("RPC_URL", "").strip()

# Nom du reseau, utilise pour trouver l'adresse du contrat dans addresses.json
NETWORK_NAME = os.getenv("NETWORK_NAME", "localhost").strip()

# Adresse du contrat (optionnelle : sinon lue dans app/contract/addresses.json)
CONTRACT_ADDRESS = os.getenv("CONTRACT_ADDRESS", "").strip()

# Cle privee du compte qui signe les transactions.
# Par defaut : compte n°0 de Hardhat (cle publique, connue de tous, SANS valeur).
HARDHAT_ACCOUNT_0 = "0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80"
PRIVATE_KEY = os.getenv("PRIVATE_KEY", "").strip() or HARDHAT_ACCOUNT_0

# Ajouter les produits de demonstration au demarrage en mode simule
SEED_DEMO_DATA = os.getenv("SEED_DEMO_DATA", "true").lower() == "true"

# --- LLM (Groq, gratuit) --------------------------------------------------------
GROQ_API_KEY = os.getenv("GROQ_API_KEY", "").strip()
GROQ_MODEL = os.getenv("GROQ_MODEL", "llama-3.3-70b-versatile").strip()

# --- Securite -------------------------------------------------------------------
# Cle demandee par l'application pour ECRIRE dans la blockchain (espace acteurs)
ACTOR_KEY = os.getenv("ACTOR_KEY", "securechain2026").strip()

# Fuseau horaire pour afficher les dates
TIMEZONE = os.getenv("TIMEZONE", "Africa/Tunis").strip()
