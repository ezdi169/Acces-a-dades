package dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import model.Client;
import util.Connexio;


public class ClientDAO {
    // CREATE
    // Si el correu ja existeix, MySQL llança SQLException (UNIQUE, errorCode 1062).
    public void inserir(Client c) throws SQLException {
        String sql = "INSERT INTO Clients (nom, correu) VALUES (?, ?)";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, c.getNom());
            pstmt.setString(2, c.getCorreu());
            pstmt.executeUpdate();

            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    c.setId(keys.getInt(1));
                }
            }
        }
    }

    // READ (tots)
    public List<Client> llistar() throws SQLException {
        List<Client> clients = new ArrayList<>();
        String sql = "SELECT id, nom, correu FROM Clients ORDER BY id";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                clients.add(new Client(
                        rs.getInt("id"),
                        rs.getString("nom"),
                        rs.getString("correu")));
            }
        }
        return clients;
    }

    // READ (un per id). Retorna null si no existeix.
    public Client trobarPerId(int id) throws SQLException {
        String sql = "SELECT id, nom, correu FROM Clients WHERE id = ?";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new Client(
                            rs.getInt("id"),
                            rs.getString("nom"),
                            rs.getString("correu"));
                }
            }
        }
        return null;
    }

    // UPDATE. Retorna true si s'ha modificat alguna fila.
    public boolean actualitzar(Client c) throws SQLException {
        String sql = "UPDATE Clients SET nom = ?, correu = ? WHERE id = ?";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, c.getNom());
            pstmt.setString(2, c.getCorreu());
            pstmt.setInt(3, c.getId());
            return pstmt.executeUpdate() > 0;
        }
    }

    // DELETE. Retorna true si s'ha esborrat alguna fila.
    // Si el client té comandes, MySQL llança SQLException per la clau forana (errorCode 1451).
    public boolean eliminar(int id) throws SQLException {
        String sql = "DELETE FROM Clients WHERE id = ?";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        }
    }
}
