const { expect } = require("chai");
const { ethers } = require("hardhat");

describe("SupplyChain", function () {
  let contract, owner, other;

  beforeEach(async function () {
    [owner, other] = await ethers.getSigners();
    const SupplyChain = await ethers.getContractFactory("SupplyChain");
    contract = await SupplyChain.deploy();
  });

  it("enregistre un produit", async function () {
    await contract.registerProduct("PRD-001", "Huile d'olive", "Huilerie Zitouna", "Sfax");
    expect(await contract.productExists("PRD-001")).to.equal(true);
    const p = await contract.getProduct("PRD-001");
    expect(p[1]).to.equal("Huile d'olive");
  });

  it("refuse un produit en double", async function () {
    await contract.registerProduct("PRD-001", "A", "B", "C");
    await expect(contract.registerProduct("PRD-001", "A", "B", "C"))
      .to.be.revertedWith("Produit deja enregistre");
  });

  it("ajoute des étapes à l'historique", async function () {
    await contract.registerProduct("PRD-001", "A", "B", "C");
    await contract.addStep("PRD-001", 0, "Huilerie Zitouna", "Sfax", "Production", 0);
    await contract.addStep("PRD-001", 2, "TransTunisie", "Sfax -> Tunis", "Transport", 0);
    expect(await contract.getStepCount("PRD-001")).to.equal(2n);
    const s = await contract.getStep("PRD-001", 1);
    expect(s[0]).to.equal(2n);
    expect(s[1]).to.equal("TransTunisie");
  });

  it("refuse un acteur non autorisé", async function () {
    await contract.registerProduct("PRD-001", "A", "B", "C");
    await expect(contract.connect(other).addStep("PRD-001", 0, "X", "Y", "Z", 0))
      .to.be.revertedWith("Acteur non autorise");
  });
});
