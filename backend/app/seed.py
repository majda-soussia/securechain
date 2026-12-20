"""Produits de demonstration enregistres dans la blockchain.

  PRD-001 : parcours complet et coherent           -> AUTHENTIQUE
  PRD-002 : etapes dans le desordre + long delai   -> A VERIFIER
  PRD-003 : seulement l'etape fabricant            -> parcours incomplet
  (tout autre identifiant, ex. FAKE-999, est INCONNU -> contrefacon possible)
"""
import time

DAY = 86400


def seed(chain) -> None:
    now = int(time.time())

    def product(pid, name, manufacturer, origin, steps):
        if chain.product_exists(pid):
            print(f"{pid} existe deja, ignore.")
            return
        chain.register_product(pid, name, manufacturer, origin)
        for role, actor, location, description, days_ago in steps:
            chain.add_step(pid, role, actor, location, description, now - days_ago * DAY)
        print(f"{pid} enregistre avec {len(steps)} etape(s).")

    product("PRD-001", "Huile d'olive extra vierge 1L", "Huilerie Zitouna", "Sfax, Tunisie", [
        (0, "Huilerie Zitouna", "Sfax", "Récolte et première pression à froid, lot L-2611", 20),
        (1, "Grossiste Agro Sud", "Sfax", "Mise en bouteille et contrôle qualité", 15),
        (2, "TransTunisie Logistique", "Sfax → Tunis", "Transport en camion à température contrôlée", 12),
        (3, "Magasin Carrefour La Marsa", "La Marsa, Tunis", "Réception et mise en rayon", 10),
    ])

    product("PRD-002", "Dattes Deglet Nour 500g", "Palmeraie Nefta", "Tozeur, Tunisie", [
        (0, "Palmeraie Nefta", "Tozeur", "Récolte et tri des dattes", 70),
        (2, "Express Sud Transport", "Tozeur → Sousse", "Transport vers l'entrepôt", 68),
        (1, "Grossiste inconnu SARL", "Sousse", "Reconditionnement des boîtes", 8),
        (3, "Épicerie Centrale", "Sousse", "Mise en vente", 7),
    ])

    product("PRD-003", "Harissa traditionnelle 200g", "Conserverie Cap Bon", "Nabeul, Tunisie", [
        (0, "Conserverie Cap Bon", "Nabeul", "Fabrication et mise en conserve", 5),
    ])


if __name__ == "__main__":
    # Utilisation : python -m app.seed   (avec RPC_URL dans .env -> Hardhat ou Amoy)
    from .blockchain import BlockchainService
    seed(BlockchainService())
