// SPDX-License-Identifier: MIT
pragma solidity ^0.8.24;

/**
 * SecureChain - Smart contract de traçabilité des produits.
 *
 * Chaque produit possède un identifiant unique (celui encodé dans son QR code).
 * Chaque étape de la chaîne d'approvisionnement (fabricant, fournisseur,
 * transporteur, distributeur) est enregistrée dans la blockchain : elle ne peut
 * plus être modifiée ni supprimée, ce qui garantit l'authenticité de l'historique.
 */
contract SupplyChain {

    // Rôles des acteurs, dans l'ordre normal de la chaîne
    enum Role { Fabricant, Fournisseur, Transporteur, Distributeur }

    struct Product {
        string id;            // ex : "PRD-001"
        string name;          // ex : "Huile d'olive extra vierge"
        string manufacturer;  // ex : "Huilerie Zitouna"
        string origin;        // ex : "Sfax, Tunisie"
        uint256 createdAt;    // date d'enregistrement (timestamp du bloc)
        bool exists;
    }

    struct Step {
        Role role;
        string actorName;     // nom de l'acteur
        string location;      // lieu de l'étape
        string description;   // ce qui a été fait
        uint256 eventTime;    // date réelle de l'étape (fournie par l'acteur)
        uint256 recordedAt;   // date d'écriture dans la blockchain
        address recordedBy;   // adresse qui a signé la transaction
    }

    address public owner;
    mapping(address => bool) public authorizedActors;

    mapping(string => Product) private products;
    mapping(string => Step[]) private steps;
    string[] private productIds;

    event ActorAuthorized(address actor);
    event ProductRegistered(string productId, string name, address by);
    event StepAdded(string productId, Role role, string actorName, uint256 eventTime);

    modifier onlyOwner() {
        require(msg.sender == owner, "Seul le proprietaire peut faire cela");
        _;
    }

    modifier onlyAuthorized() {
        require(authorizedActors[msg.sender], "Acteur non autorise");
        _;
    }

    constructor() {
        owner = msg.sender;
        authorizedActors[msg.sender] = true;
        emit ActorAuthorized(msg.sender);
    }

    // ---------------------------------------------------------------- acteurs

    function authorizeActor(address actor) external onlyOwner {
        authorizedActors[actor] = true;
        emit ActorAuthorized(actor);
    }

    // --------------------------------------------------------------- produits

    function registerProduct(
        string calldata id,
        string calldata name,
        string calldata manufacturer,
        string calldata origin
    ) external onlyAuthorized {
        require(bytes(id).length > 0, "Identifiant vide");
        require(!products[id].exists, "Produit deja enregistre");

        products[id] = Product(id, name, manufacturer, origin, block.timestamp, true);
        productIds.push(id);
        emit ProductRegistered(id, name, msg.sender);
    }

    function productExists(string calldata id) external view returns (bool) {
        return products[id].exists;
    }

    function getProduct(string calldata id)
        external
        view
        returns (string memory, string memory, string memory, string memory, uint256)
    {
        require(products[id].exists, "Produit introuvable");
        Product storage p = products[id];
        return (p.id, p.name, p.manufacturer, p.origin, p.createdAt);
    }

    function getProductCount() external view returns (uint256) {
        return productIds.length;
    }

    function getProductIdAt(uint256 index) external view returns (string memory) {
        return productIds[index];
    }

    // ----------------------------------------------------------------- étapes

    function addStep(
        string calldata productId,
        Role role,
        string calldata actorName,
        string calldata location,
        string calldata description,
        uint256 eventTime
    ) external onlyAuthorized {
        require(products[productId].exists, "Produit introuvable");
        uint256 t = eventTime == 0 ? block.timestamp : eventTime;

        steps[productId].push(
            Step(role, actorName, location, description, t, block.timestamp, msg.sender)
        );
        emit StepAdded(productId, role, actorName, t);
    }

    function getStepCount(string calldata productId) external view returns (uint256) {
        return steps[productId].length;
    }

    function getStep(string calldata productId, uint256 index)
        external
        view
        returns (uint8, string memory, string memory, string memory, uint256, uint256, address)
    {
        Step storage s = steps[productId][index];
        return (uint8(s.role), s.actorName, s.location, s.description,
                s.eventTime, s.recordedAt, s.recordedBy);
    }
}
