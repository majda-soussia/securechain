// Déploie le contrat SupplyChain puis écrit son adresse et son ABI
// dans backend/app/contract/ pour que le backend FastAPI puisse l'utiliser.
const hre = require("hardhat");
const fs = require("fs");
const path = require("path");

async function main() {
  const [deployer] = await hre.ethers.getSigners();
  console.log("Déploiement avec le compte :", deployer.address);

  const SupplyChain = await hre.ethers.getContractFactory("SupplyChain");
  const contract = await SupplyChain.deploy();
  await contract.waitForDeployment();
  const address = await contract.getAddress();
  console.log("SupplyChain déployé à l'adresse :", address);

  const artifact = await hre.artifacts.readArtifact("SupplyChain");
  const outDir = path.join(__dirname, "..", "..", "backend", "app", "contract");
  fs.mkdirSync(outDir, { recursive: true });

  // ABI + bytecode (le bytecode sert aussi au mode "simulé" du backend)
  fs.writeFileSync(
    path.join(outDir, "SupplyChain.json"),
    JSON.stringify({ abi: artifact.abi, bytecode: artifact.bytecode }, null, 2)
  );
  // Adresse par réseau (localhost, amoy...)
  const addrFile = path.join(outDir, "addresses.json");
  const addresses = fs.existsSync(addrFile) ? JSON.parse(fs.readFileSync(addrFile)) : {};
  addresses[hre.network.name] = address;
  fs.writeFileSync(addrFile, JSON.stringify(addresses, null, 2));

  console.log("Fichiers écrits dans backend/app/contract/");
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
