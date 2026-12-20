require("@nomicfoundation/hardhat-toolbox");
require("dotenv").config();

// Clé privée du portefeuille de TEST (MetaMask) : seulement pour Polygon Amoy.
// Ne jamais mettre une clé contenant de vrais fonds !
const AMOY_PRIVATE_KEY = process.env.AMOY_PRIVATE_KEY || "";

module.exports = {
  solidity: {
    version: "0.8.24",
    settings: {
      optimizer: { enabled: true, runs: 200 },
      evmVersion: "paris"   // compatible avec Hardhat, Polygon et le mode simulé du backend
    }
  },
  networks: {
    // Blockchain locale sur ton PC : "npm run node"
    localhost: {
      url: "http://127.0.0.1:8545"
    },
    // Testnet public et gratuit de Polygon
    amoy: {
      url: process.env.AMOY_RPC_URL || "https://rpc-amoy.polygon.technology",
      chainId: 80002,
      accounts: AMOY_PRIVATE_KEY ? [AMOY_PRIVATE_KEY] : []
    }
  }
};
