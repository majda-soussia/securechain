"""Acces au smart contract SupplyChain avec web3.py.

Trois modes possibles (voir config.py) :
  - simule  : blockchain Ethereum en memoire (eth-tester), contrat deploye au demarrage
  - local   : blockchain Hardhat sur le PC (npm run node)
  - amoy    : testnet public Polygon Amoy
"""
import json
import time
from pathlib import Path

from web3 import Web3

from . import config

CONTRACT_DIR = Path(__file__).parent / "contract"

# Roles dans l'ordre normal de la chaine (meme ordre que l'enum Solidity)
ROLES = ["Fabricant", "Fournisseur", "Transporteur", "Distributeur"]


class BlockchainService:

    def __init__(self):
        artifact = json.loads((CONTRACT_DIR / "SupplyChain.json").read_text(encoding="utf-8"))
        self.abi = artifact["abi"]
        self.bytecode = artifact["bytecode"]

        if config.RPC_URL:
            self.mode = "amoy" if "amoy" in config.RPC_URL or config.NETWORK_NAME == "amoy" else "local"
            self.w3 = Web3(Web3.HTTPProvider(config.RPC_URL, request_kwargs={"timeout": 30}))
            self.account = self.w3.eth.account.from_key(config.PRIVATE_KEY)
            address = config.CONTRACT_ADDRESS or self._read_address()
            self.contract = self.w3.eth.contract(address=Web3.to_checksum_address(address), abi=self.abi)
        else:
            self.mode = "simule"
            self.w3 = Web3(Web3.EthereumTesterProvider())
            # premier compte de test du simulateur (deja rempli d'ETH de test)
            self.account = None
            self.w3.eth.default_account = self.w3.eth.accounts[0]
            self.contract = self._deploy_simulated()

    # ------------------------------------------------------------------ outils

    def _read_address(self) -> str:
        addr_file = CONTRACT_DIR / "addresses.json"
        if not addr_file.exists():
            raise RuntimeError(
                "Adresse du contrat inconnue : deploie le contrat (npm run deploy:local) "
                "ou renseigne CONTRACT_ADDRESS dans .env"
            )
        addresses = json.loads(addr_file.read_text(encoding="utf-8"))
        if config.NETWORK_NAME not in addresses:
            raise RuntimeError(f"Pas d'adresse pour le reseau '{config.NETWORK_NAME}' dans addresses.json")
        return addresses[config.NETWORK_NAME]

    def _deploy_simulated(self):
        factory = self.w3.eth.contract(abi=self.abi, bytecode=self.bytecode)
        tx_hash = factory.constructor().transact()
        receipt = self.w3.eth.wait_for_transaction_receipt(tx_hash)
        return self.w3.eth.contract(address=receipt.contractAddress, abi=self.abi)

    def _send(self, fn) -> str:
        """Envoie une transaction qui modifie la blockchain et attend sa validation."""
        if self.mode == "simule":
            tx_hash = fn.transact()
        else:
            tx = fn.build_transaction({
                "from": self.account.address,
                "nonce": self.w3.eth.get_transaction_count(self.account.address),
                "chainId": self.w3.eth.chain_id,
            })
            signed = self.account.sign_transaction(tx)
            tx_hash = self.w3.eth.send_raw_transaction(signed.raw_transaction)
        receipt = self.w3.eth.wait_for_transaction_receipt(tx_hash, timeout=120)
        if receipt.status != 1:
            raise RuntimeError("Transaction refusee par le smart contract")
        return Web3.to_hex(tx_hash)

    # --------------------------------------------------------------- lecture

    def info(self) -> dict:
        return {
            "mode": self.mode,
            "connected": self.w3.is_connected(),
            "chain_id": self.w3.eth.chain_id,
            "contract_address": self.contract.address,
            "block_number": self.w3.eth.block_number,
        }

    def product_exists(self, product_id: str) -> bool:
        return self.contract.functions.productExists(product_id).call()

    def get_product(self, product_id: str):
        """Retourne le produit et ses etapes, ou None s'il n'est pas dans la blockchain."""
        if not self.product_exists(product_id):
            return None
        pid, name, manufacturer, origin, created_at = \
            self.contract.functions.getProduct(product_id).call()

        steps = []
        count = self.contract.functions.getStepCount(product_id).call()
        for i in range(count):
            role, actor, location, description, event_time, recorded_at, recorded_by = \
                self.contract.functions.getStep(product_id, i).call()
            steps.append({
                "index": i,
                "role": ROLES[role],
                "role_index": role,
                "actor_name": actor,
                "location": location,
                "description": description,
                "event_time": event_time,
                "recorded_at": recorded_at,
                "recorded_by": recorded_by,
            })

        return {
            "id": pid,
            "name": name,
            "manufacturer": manufacturer,
            "origin": origin,
            "created_at": created_at,
            "steps": steps,
        }

    def list_products(self) -> list:
        result = []
        count = self.contract.functions.getProductCount().call()
        for i in range(count):
            pid = self.contract.functions.getProductIdAt(i).call()
            _, name, _, origin, _ = self.contract.functions.getProduct(pid).call()
            result.append({"id": pid, "name": name, "origin": origin})
        return result

    # --------------------------------------------------------------- ecriture

    def register_product(self, product_id, name, manufacturer, origin) -> str:
        fn = self.contract.functions.registerProduct(product_id, name, manufacturer, origin)
        return self._send(fn)

    def add_step(self, product_id, role_index, actor_name, location, description, event_time=0) -> str:
        fn = self.contract.functions.addStep(
            product_id, role_index, actor_name, location, description, int(event_time or 0)
        )
        return self._send(fn)


def now() -> int:
    return int(time.time())
