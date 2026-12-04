package dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import model.Descompte;
import util.Connexio;

/** CRUD de Descomptes (cada descompte està associat a un producte). */
public class DescompteDAO {
    // CREATE
    // tipus ha de ser "%" o "€" (l'ENUM de la BD rebutja qualsevol altra cosa).
    public void inserir(Descompte d) throws SQLException {
        String sql = "INSERT INTO Descomptes (producte_id, tipus, valor) VALUES (?, ?, ?)";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setInt(1, d.getProducteId());
            pstmt.setString(2, d.getTipus());
            pstmt.setDouble(3, d.getValor());
            pstmt.executeUpdate();

            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    d.setId(keys.getInt(1));
                }
            }
        }
    }

    // READ (tots)
    public List<Descompte> llistar() throws SQLException {
        List<Descompte> descomptes = new ArrayList<>();
        String sql = "SELECT id, producte_id, tipus, valor FROM Descomptes ORDER BY id";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                descomptes.add(new Descompte(
                        rs.getInt("id"),
                        rs.getInt("producte_id"),
                        rs.getString("tipus"),
                        rs.getDouble("valor")));
            }
        }
        return descomptes;
    }

    // READ (els d'un producte)
    public List<Descompte> llistarPerProducte(int producteId) throws SQLException {
        List<Descompte> descomptes = new ArrayList<>();
        String sql = "SELECT id, producte_id, tipus, valor FROM Descomptes WHERE producte_id = ? ORDER BY id";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, producteId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    descomptes.add(new Descompte(
                            rs.getInt("id"),
                            rs.getInt("producte_id"),
                            rs.getString("tipus"),
                            rs.getDouble("valor")));
                }
            }
        }
        return descomptes;
    }

    // UPDATE
    public boolean actualitzar(Descompte d) throws SQLException {
        String sql = "UPDATE Descomptes SET producte_id = ?, tipus = ?, valor = ? WHERE id = ?";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, d.getProducteId());
            pstmt.setString(2, d.getTipus());
            pstmt.setDouble(3, d.getValor());
            pstmt.setInt(4, d.getId());
            return pstmt.executeUpdate() > 0;
        }
    }

    // DELETE
    public boolean eliminar(int id) throws SQLException {
        String sql = "DELETE FROM Descomptes WHERE id = ?";
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        }
    }
}
