-- Paramètres du centre modifiables depuis l'espace administrateur
-- (coordonnées affichées dans la fenêtre « Contact » de la page d'accueil).

CREATE TABLE IF NOT EXISTS parametres (
    cle VARCHAR(80) PRIMARY KEY,
    valeur TEXT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
