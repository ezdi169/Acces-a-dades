package dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import model.Producte;
import util.Connexio;

/** CRUD de Productes. Sempre amb PreparedStatement. */
public class ProducteDAO {
    // CREATE
    public void inserir(Producte p) throws SQLException {
        String sql = "INSERT INTO Productes (nom, preu, estoc) VALUES (?, ?, ?)";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, p.getNom());
            pstmt.setDouble(2, p.getPreu());
            pstmt.setInt(3, p.getEstoc());
            pstmt.executeUpdate();

            // Recuperem l'id que ha generat l'AUTO_INCREMENT
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setId(keys.getInt(1));
                }
            }
        }
    }

    // READ (tots)
    public List<Producte> llistar() throws SQLException {
        List<Producte> productes = new ArrayList<>();
        String sql = "SELECT id, nom, preu, estoc FROM Productes ORDER BY id";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                productes.add(new Producte(
                        rs.getInt("id"),
                        rs.getString("nom"),
                        rs.getDouble("preu"),
                        rs.getInt("estoc")));
            }
        }
        return productes;
    }

    // READ (un per id). Retorna null si no existeix.
    public Producte trobarPerId(int id) throws SQLException {
        String sql = "SELECT id, nom, preu, estoc FROM Productes WHERE id = ?";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new Producte(
                            rs.getInt("id"),
                            rs.getString("nom"),
                            rs.getDouble("preu"),
                            rs.getInt("estoc"));
                }
            }
        }
        return null;
    }

    // UPDATE. Retorna true si s'ha modificat alguna fila.
    public boolean actualitzar(Producte p) throws SQLException {
        String sql = "UPDATE Productes SET nom = ?, preu = ?, estoc = ? WHERE id = ?";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, p.getNom());
            pstmt.setDouble(2, p.getPreu());
            pstmt.setInt(3, p.getEstoc());
            pstmt.setInt(4, p.getId());
            return pstmt.executeUpdate() > 0;
        }
    }

    // DELETE. Retorna true si s'ha esborrat alguna fila.
    // Si el producte surt en alguna línia de comanda o descompte, MySQL llança
    // una SQLException per la clau forana (errorCode 1451).
    public boolean eliminar(int id) throws SQLException {
        String sql = "DELETE FROM Productes WHERE id = ?";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        }
    }
}
