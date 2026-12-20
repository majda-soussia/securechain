# SecureChain — Application mobile de vérification de l'authenticité des produits

Projet de Développement Mobile (II3-GL, ENSI). Tout est **gratuit**.

Le consommateur **scanne le QR code** d'un produit avec son téléphone. Il voit alors :

- **l'historique** du produit : fabricant, fournisseur, transporteur, distributeur. Chaque étape est enregistrée dans une **blockchain Ethereum** par un smart contract Solidity ;
- un **statut d'authenticité** et les **anomalies** détectées dans le parcours ;
- un **assistant IA** (Llama 3 via Groq) qui répond à ses questions ;
- un **rapport de traçabilité** qu'il peut sauvegarder ou partager.

```
 ┌───────────────────────┐   HTTP/JSON    ┌───────────────────────┐   web3.py   ┌─────────────────────────┐
 │  Appli Android Kotlin │ ─────────────► │  Backend Python       │ ──────────► │ Smart contract Solidity │
 │  (téléphone)          │                │  FastAPI              │             │ SupplyChain.sol         │
 │  - scanner QR (ZXing) │ ◄───────────── │  - détection anomalies│             │ (Hardhat / Polygon Amoy │
 │  - SQLite, SharedPref │                │  - QR codes           │ ──────────► │  / simulé)              │
 └───────────────────────┘                │                       │   HTTPS     ┌─────────────────────────┐
                                          │                       │ ──────────► │ LLM Llama 3 (Groq)      │
                                          └───────────────────────┘             └─────────────────────────┘
```

## Contenu du dossier

| Dossier | Contenu |
|---|---|
| `blockchain/` | Projet **Hardhat** : smart contract `contracts/SupplyChain.sol`, script de déploiement, tests |
| `backend/` | API **FastAPI** (Python) : lecture/écriture dans la blockchain, anomalies, LLM Groq, QR codes |
| `android/app/` | Fichiers de l'appli **Android Kotlin**, à copier dans un nouveau projet Android Studio |
| `qrcodes_demo/` | QR codes des produits de démo, prêts à scanner |
| `render.yaml` | Configuration pour mettre le backend en ligne gratuitement sur Render |

## Produits de démonstration

| QR code | Produit | Résultat attendu |
|---|---|---|
| `PRD-001` | Huile d'olive extra vierge (Sfax) | ✅ **Authentique** : parcours complet et cohérent |
| `PRD-002` | Dattes Deglet Nour (Tozeur) | ⚠️ **À vérifier** : étapes dans le désordre et délai de 60 jours |
| `PRD-003` | Harissa traditionnelle (Nabeul) | 🕓 **Incomplet** : seule l'étape Fabricant est enregistrée |
| `FAKE-999` | — | ❌ **Inconnu** : absent de la blockchain, contrefaçon possible |

---

## 0. Ce qu'il faut installer (une seule fois, gratuit)

1. **Android Studio** (déjà installé).
2. **Python 3.12 ou 3.13** : https://www.python.org/downloads/. Coche **« Add python.exe to PATH »** pendant l'installation.
3. **Node.js LTS** : https://nodejs.org (seulement pour la blockchain Hardhat).
4. **Une clé Groq gratuite** : crée un compte sur https://console.groq.com, puis va dans **API Keys → Create API Key** et copie la clé (`gsk_...`).

> Sans clé Groq, l'application fonctionne quand même : les réponses sont alors générées « hors-ligne » à partir des données de la blockchain. Avec la clé, c'est le LLM Llama qui répond.

---

## 1. Le backend FastAPI

Ouvre un terminal (**cmd**) dans le dossier `backend` :

```bat
python -m venv venv
venv\Scripts\activate
pip install -r requirements.txt
copy .env.example .env
```

Ouvre `.env` avec le Bloc-notes et colle ta clé : `GROQ_API_KEY=gsk_...`

---

## 2. La blockchain : choisis UN mode

### Mode A — Blockchain locale Hardhat (recommandé pour la démo)

C'est une vraie blockchain Ethereum qui tourne sur ton PC.

**Terminal 1**, dans le dossier `blockchain`, à laisser ouvert pendant toute la démo :

```bat
npm install
npm run node
```

**Terminal 2**, dans le dossier `blockchain` :

```bat
npm run deploy:local
```

Cette commande compile et déploie le smart contract. Son adresse est écrite automatiquement dans `backend/app/contract/`.

Ensuite, dans le dossier `backend` (venv activé), ajoute les produits de démo dans la blockchain :

```bat
python -m app.seed
```

Dans `.env`, garde `RPC_URL=http://127.0.0.1:8545` et `NETWORK_NAME=localhost`.

> ⚠️ Chaque fois que tu fermes `npm run node`, la blockchain locale est effacée. Il faut alors refaire `npm run deploy:local` puis `python -m app.seed`.

Pour lancer les tests du smart contract : `npm test`.

### Mode B — Blockchain simulée (zéro installation)

Dans `.env`, laisse **`RPC_URL=` vide**. Le backend crée une blockchain Ethereum simulée en mémoire, y déploie le même contrat `SupplyChain.sol`, puis ajoute les produits de démo au démarrage. Node.js n'est pas nécessaire. C'est ce mode qui est utilisé en ligne sur Render.

### Mode C — Testnet public Polygon Amoy (optionnel)

1. Installe MetaMask et crée un portefeuille **de test** (jamais un portefeuille avec de vrais fonds).
2. Récupère des POL de test gratuits sur https://faucet.polygon.technology (réseau Amoy).
3. Dans `blockchain`, fais `copy .env.example .env`, mets ta clé privée de test dans `AMOY_PRIVATE_KEY`, puis lance `npm run deploy:amoy`.
4. Dans `backend/.env` : `RPC_URL=https://rpc-amoy.polygon.technology`, `NETWORK_NAME=amoy`, `PRIVATE_KEY=<la même clé de test>`.
5. Lance `python -m app.seed`. Les transactions sont visibles sur https://amoy.polygonscan.com.

---

## 3. Lancer le backend

Dans `backend`, venv activé :

```bat
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

Tu peux aussi double-cliquer sur `start_backend.bat`.

- Sur le PC, ouvre http://localhost:8000/docs : toutes les routes de l'API sont testables dans le navigateur.
- Trouve l'**adresse IP du PC** avec `ipconfig` (ligne « Adresse IPv4 », par exemple `192.168.1.15`).
- Si Windows demande l'autorisation du pare-feu pour Python, clique sur **Autoriser** (réseaux privés).
- **Test depuis le téléphone**, connecté au **même Wi-Fi** : ouvre `http://192.168.1.15:8000` dans Chrome. Tu dois voir du JSON.

> Si le Wi-Fi de l'école bloque les connexions entre appareils, active le **partage de connexion du téléphone** et connecte le PC dessus. Refais ensuite `ipconfig`, car l'IP change.

### Mettre le backend en ligne (gratuit, Render)

L'application marche alors partout, sans le PC.

1. Crée un dépôt GitHub et pousse tout le dossier `securechain`.
2. Sur https://render.com (compte gratuit), choisis **New → Blueprint** et sélectionne le dépôt. Render lit `render.yaml`.
3. Dans **Environment**, renseigne `GROQ_API_KEY`.
4. Render te donne une adresse `https://securechain-api-xxxx.onrender.com` : c'est elle qu'il faut mettre dans l'appli.

> Sur l'offre gratuite, le serveur s'endort après 15 minutes sans visite, et il met environ 1 minute à se réveiller. Ouvre l'adresse dans un navigateur juste avant la démo. En mode simulé, les produits ajoutés depuis l'appli disparaissent au redémarrage ; les produits de démo sont recréés automatiquement.

---

## 4. L'application Android (Kotlin)

### 4.1 Créer le projet

Dans Android Studio, va dans *File → New → New Project → **Empty Views Activity***, avec :

- Name : **`SecureChain`** (ce nom donne le thème `Theme.SecureChain` utilisé par le manifeste)
- Package name : **`com.example.securechain`**
- Language : **Kotlin**, Minimum SDK : **API 24**

### 4.2 Ajouter le scanner de QR code

Ouvre *Gradle Scripts → build.gradle.kts (Module :app)*. Dans le bloc `dependencies { ... }`, ajoute la ligne suivante, puis clique sur **Sync Now** :

```kotlin
implementation("com.journeyapps:zxing-android-embedded:4.3.0")
```

### 4.3 Copier les fichiers

Copie le contenu de `android/app/src/main/` dans le dossier `app/src/main/` de ton projet, et accepte de remplacer les fichiers existants. Tu peux le faire dans l'explorateur Windows, dans `C:\Users\<toi>\AndroidStudioProjects\SecureChain\app\src\main\`.

| Fichier | Rôle |
|---|---|
| `AndroidManifest.xml` | Les 7 activités, et les permissions Internet et caméra |
| `java/com/example/securechain/*.kt` | Le code Kotlin (9 fichiers) |
| `res/layout/*.xml` | Les 8 interfaces |
| `res/values/strings.xml`, `colors.xml` | Les textes et les couleurs |

Ensuite, fais *Build → Rebuild Project*. Si des fichiers apparaissent en rouge, fais *File → Sync Project with Gradle Files*.

### 4.4 Installer sur le téléphone (obligatoire pour la validation)

1. Sur le téléphone : *Paramètres → À propos → Numéro de build* (appuie 7 fois), puis *Options pour les développeurs → Débogage USB* (Atelier 1).
2. Branche le téléphone (ou appaire-le en Wi-Fi), choisis-le en haut d'Android Studio, puis clique sur **Run ▶**.
3. Dans l'appli, ouvre **Paramètres** et saisis l'adresse du serveur : `http://192.168.1.15:8000` (ton IP) ou l'adresse Render. Clique ensuite sur **Tester la connexion** : tu dois voir ✅.

Pour garder l'appli sur le téléphone : *Build → Generate Signed App Bundle / APK → APK* (Atelier 1).

---

## 5. Scénario de démo (≈ 5 minutes)

Affiche `qrcodes_demo/planche_qrcodes.png` sur l'écran du PC, ou imprime-la.

1. **Scanner `PRD-001`** → ✅ Produit authentique, avec les 4 étapes de l'historique lues dans la blockchain.
2. **Poser une question à l'IA** → « Quelle est l'origine de ce produit ? ».
3. **Scanner `PRD-002`** → ⚠️ Anomalies. Demande à l'IA « Est-ce que son parcours présente des anomalies ? ».
4. **Rapport de traçabilité** → **Sauvegarder** (fichier) puis **Partager** (WhatsApp ou Gmail).
5. **Scanner `FAKE-999`** → ❌ Produit inconnu, contrefaçon possible.
6. **Espace acteurs** :
   - enregistre `PRD-004` (le QR code s'affiche), puis ajoute l'étape *Fabricant* : une transaction est écrite dans la blockchain ;
   - scanne `PRD-004` : le nouveau produit et son étape apparaissent.
7. **Historique des scans** : la liste est lue dans la base SQLite du téléphone.

Clé acteur par défaut : `securechain2026` (variable `ACTOR_KEY` du backend, et écran Paramètres de l'appli).

---

## 6. Correspondance avec les ateliers du cours

| Notion des ateliers | Où dans SecureChain |
|---|---|
| Layouts XML, `LinearLayout`, poids `0dp` + `layout_weight` (Atelier 2.2) | Toutes les interfaces : champ + bouton, 3 boutons de même largeur dans le rapport |
| Ressources `strings.xml`, `colors.xml` (Atelier 2.1) | Tous les textes de l'interface et les couleurs des statuts |
| `findViewById`, écouteurs : lambdas et références de méthodes `this::onXxxClick` (Atelier 4) | Toutes les activités |
| Intents explicites + `putExtra` / `getStringExtra` (Atelier 5 - Intents) | Main → Product → Chat / Report |
| Intent implicite (Atelier 5 - Intents) | Bouton **Partager** du rapport (`ACTION_SEND`) |
| `ActivityResultLauncher` / `registerForActivityResult` (Atelier 5 - Intents) | Scanner QR (`ScanContract`) |
| `onSaveInstanceState` / `onRestoreInstanceState` (Atelier 5 partie 1) | La conversation de l'IA est gardée lors d'une rotation |
| `SharedPreferences` (Atelier 5 partie 1) | `SettingsActivity` : adresse du serveur et clé acteur |
| Fichiers `openFileOutput` (Atelier 5 partie 2) | Sauvegarde du rapport `rapport_PRD-001.txt` |
| SQLite `SQLiteOpenHelper`, `Cursor` (Atelier 5 partie 2) | `HistoryDbHelper` : historique des scans |
| `AlertDialog` (Atelier 5 partie 2) | Messages de confirmation et d'erreur |

## 7. Routes de l'API

| Méthode | Route | Rôle |
|---|---|---|
| GET | `/` | État du serveur, mode blockchain, LLM |
| GET | `/products` | Liste des produits enregistrés |
| GET | `/products/{id}` | Produit + historique + anomalies + statut |
| POST | `/products` | Enregistrer un produit (en-tête `X-Actor-Key`) |
| POST | `/products/{id}/steps` | Ajouter une étape (en-tête `X-Actor-Key`) |
| POST | `/products/{id}/ask` | Question au LLM `{"question": "..."}` |
| GET | `/products/{id}/report` | Rapport de traçabilité |
| GET | `/products/{id}/qrcode` | Image PNG du QR code |

**Anomalies détectées :**

- le parcours ne commence pas par le fabricant ;
- les rôles ne sont pas dans l'ordre (Fabricant → Fournisseur → Transporteur → Distributeur) ;
- les dates ne sont pas chronologiques, ou une date est dans le futur ;
- plus de 30 jours séparent deux étapes ;
- une étape manque.

## 8. Dépannage

| Problème | Solution |
|---|---|
| « Serveur injoignable » dans l'appli | Le backend est-il lancé avec `--host 0.0.0.0` ? Le téléphone est-il sur le même Wi-Fi ? L'IP est-elle juste ? Le pare-feu autorise-t-il Python ? Teste d'abord l'adresse dans Chrome sur le téléphone. |
| `Adresse du contrat inconnue` au démarrage du backend | Fais `npm run deploy:local` (mode A), ou vide `RPC_URL` (mode B). |
| Erreurs après un redémarrage de `npm run node` | La blockchain locale a été effacée : refais `npm run deploy:local` puis `python -m app.seed`. |
| `pip install` échoue sur `py-evm` / `eth-tester` | Utilise Python 3.12 ou 3.13. Ces paquets ne servent qu'au mode B (simulé). |
| Réponses « mode hors-ligne » | Vérifie `GROQ_API_KEY` dans `.env` et relance le backend. |
| Le scanner ne s'ouvre pas | Accepte la permission caméra (*Paramètres du téléphone → Applis → SecureChain → Autorisations*). |
| `Clé acteur invalide` | La clé saisie dans Paramètres doit être la même que `ACTOR_KEY` dans `.env`. |
