CREATE TABLE IF NOT EXISTS produit (id INT AUTO_INCREMENT PRIMARY KEY, nom VARCHAR(120) NOT NULL, description TEXT, prix DECIMAL(10,2) NOT NULL, categorie VARCHAR(80) NOT NULL, stock INT NOT NULL);
CREATE TABLE IF NOT EXISTS client (id INT AUTO_INCREMENT PRIMARY KEY, nom VARCHAR(120) NOT NULL, email VARCHAR(180) NOT NULL);
CREATE TABLE IF NOT EXISTS commande (id INT AUTO_INCREMENT PRIMARY KEY, client_id INT NOT NULL REFERENCES client(id), montant_total DECIMAL(10,2) NOT NULL, statut VARCHAR(30) DEFAULT 'EN_ATTENTE');
CREATE TABLE IF NOT EXISTS lignecommande (commande_id INT NOT NULL REFERENCES commande(id), produit_id INT NOT NULL REFERENCES produit(id), quantite INT NOT NULL, prix_unitaire DECIMAL(10,2) NOT NULL, PRIMARY KEY(commande_id, produit_id));
INSERT INTO produit (id, nom, description, prix, categorie, stock) SELECT 1, 'Souris de test', 'Produit isolé', 50.00, 'Accessoires', 5 WHERE NOT EXISTS (SELECT 1 FROM produit WHERE id=1);
