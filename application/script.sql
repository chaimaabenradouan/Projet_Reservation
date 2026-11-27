CREATE DATABASE IF NOT EXISTS ReservationDB;
USE ReservationDB;

CREATE TABLE Utilisateur(
  id INT AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(50), email VARCHAR(80) UNIQUE,
  motDePasse VARCHAR(50), role VARCHAR(10));

CREATE TABLE Salle(
  id INT AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(50), type VARCHAR(30),
  capacite INT, disponible BOOLEAN DEFAULT TRUE);

CREATE TABLE Reservation(
  id INT AUTO_INCREMENT PRIMARY KEY,
  idUtilisateur INT, idSalle INT,
  date DATE, heureDebut TIME, heureFin TIME,
  motif VARCHAR(100), statut VARCHAR(15) DEFAULT 'CONFIRMEE',
  FOREIGN KEY (idUtilisateur) REFERENCES Utilisateur(id),
  FOREIGN KEY (idSalle) REFERENCES Salle(id) ON DELETE CASCADE);

INSERT INTO Utilisateur(nom,email,motDePasse,role) VALUES
 ('Admin','admin@test.com','admin123','ADMIN'),
 ('Sara','sara@test.com','1234','USER'),
 ('Ali','ali@test.com','1234','USER');

INSERT INTO Salle(nom,type,capacite,disponible) VALUES
 ('Salle A1','Cours',30,TRUE),
 ('Labo Info','Laboratoire',20,TRUE),
 ('Amphi 1','Amphi',200,TRUE);