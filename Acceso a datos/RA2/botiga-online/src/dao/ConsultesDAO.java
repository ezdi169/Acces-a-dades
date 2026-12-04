package dao;

import java.sql.*;

import util.Connexio;

/**
 * Consultes amb JOIN per a informes i llistats.
 * Els mètodes imprimeixen directament el resultat per consola.
 */
public class ConsultesDAO {
    /**
     * Llista les comandes d'un client amb les seves línies i productes.
     *
     * JOIN: Comandes -> Clients (qui compra)
     *       Comandes -> LiniesComanda (què compra)
     *       LiniesComanda -> Productes (nom del producte)
     *
     * Retorna el nombre de línies mostrades (0 = el client no té comandes).
     */
    public int llistarComandesClient(int clientId) throws SQLException {
        String sql =
                "SELECT c.id AS comanda_id, c.data, c.total, cl.nom AS client, " +
                "       p.nom AS producte, l.quantitat, l.preuUnitari, " +
                "       (l.quantitat * l.preuUnitari) AS subtotal " +
                "FROM Comandes c " +
                "JOIN Clients cl ON cl.id = c.client_id " +
                "JOIN LiniesComanda l ON l.comanda_id = c.id " +
                "JOIN Productes p ON p.id = l.producte_id " +
                "WHERE cl.id = ? " +
                "ORDER BY c.id, l.id";

        int files = 0;
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, clientId);
            try (ResultSet rs = pstmt.executeQuery()) {
                int comandaActual = -1;
                while (rs.next()) {
                    int comandaId = rs.getInt("comanda_id");
                    if (comandaId != comandaActual) {
                        // Capçalera de cada comanda nova
                        comandaActual = comandaId;
                        System.out.printf("%nComanda #%d  (%s)  Client: %s  -> Total final: %.2f €%n",
                                comandaId, rs.getTimestamp("data"), rs.getString("client"), rs.getDouble("total"));
                        System.out.printf("   %-20s %8s %12s %12s%n", "Producte", "Quant.", "Preu unit.", "Subtotal");
                    }
                    System.out.printf("   %-20s %8d %10.2f € %10.2f €%n",
                            rs.getString("producte"), rs.getInt("quantitat"),
                            rs.getDouble("preuUnitari"), rs.getDouble("subtotal"));
                    files++;
                }
            }
        }
        return files;
    }

    /**
     * Mostra el total de cada comanda: sense descomptes, final (amb descomptes) i estalvi.
     *
     * - "Sense descompte" = SUM(quantitat * preuUnitari) de les línies (GROUP BY).
     * - "Total final"     = Comandes.total (ja té els descomptes aplicats, si n'hi havia).
     *
     * Retorna el nombre de comandes mostrades.
     */
    public int mostrarTotalsComandes() throws SQLException {
        String sql =
                "SELECT c.id, cl.nom AS client, c.data, " +
                "       SUM(l.quantitat * l.preuUnitari) AS total_sense_descompte, " +
                "       c.total AS total_final, " +
                "       SUM(l.quantitat * l.preuUnitari) - c.total AS estalvi " +
                "FROM Comandes c " +
                "JOIN Clients cl ON cl.id = c.client_id " +
                "JOIN LiniesComanda l ON l.comanda_id = c.id " +
                "GROUP BY c.id, cl.nom, c.data, c.total " +
                "ORDER BY c.id";

        int files = 0;
        try (Connection conn = Connexio.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            System.out.printf("%n%-8s %-15s %-21s %14s %14s %10s%n",
                    "Comanda", "Client", "Data", "Sense descompte", "Total final", "Estalvi");
            while (rs.next()) {
                System.out.printf("%-8d %-15s %-21s %12.2f € %12.2f € %8.2f €%n",
                        rs.getInt("id"), rs.getString("client"), rs.getTimestamp("data"),
                        rs.getDouble("total_sense_descompte"), rs.getDouble("total_final"),
                        rs.getDouble("estalvi"));
                files++;
            }
        }
        return files;
    }
}
