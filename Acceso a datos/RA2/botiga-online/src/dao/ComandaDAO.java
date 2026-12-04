package dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import util.Connexio;

/**
 * Creació de comandes amb TRANSACCIÓ (estoc) i SAVEPOINT (descomptes).
 *
 * Flux de crearComanda():
 *
 *   setAutoCommit(false)                      -> BEGIN
 *   1. Comprovar estoc (SELECT ... FOR UPDATE)
 *   2. Decrementar estoc
 *   3. INSERT a Comandes
 *   4. INSERT a LiniesComanda
 *   5. Calcular total i guardar-lo a Comandes
 *   setSavepoint("DespresLinies")
 *   6. Intentar aplicar els descomptes
 *        - OK     -> es manté el total amb descomptes
 *        - ERROR  -> rollback(savepoint): la comanda es guarda SENSE descompte
 *   commit()
 *
 *   Si QUALSEVOL pas 1-5 falla (p. ex. estoc insuficient) -> rollback() complet:
 *   no queda res a la BD (ni comanda, ni línies, ni estoc modificat).
 */
public class ComandaDAO {
    private static final String NOM_SAVEPOINT = "DespresLinies";

    /** Error de negoci (estoc insuficient, producte inexistent, client inexistent...). */
    public static class ComandaException extends Exception {
        private static final long serialVersionUID = 1L;

        public ComandaException(String missatge) {
            super(missatge);
        }
    }

    /** Resum del que ha passat en crear la comanda. */
    public static class ResultatComanda {
        public final int comandaId;
        public final BigDecimal totalSenseDescompte;
        public final BigDecimal totalFinal;
        public final boolean descompteAplicat;
        /** Si no s'ha pogut aplicar el descompte: motiu. Si no hi havia descomptes: també ho diu. */
        public final String motiu;

        ResultatComanda(int comandaId, BigDecimal totalSenseDescompte, BigDecimal totalFinal,
                        boolean descompteAplicat, String motiu) {
            this.comandaId = comandaId;
            this.totalSenseDescompte = totalSenseDescompte;
            this.totalFinal = totalFinal;
            this.descompteAplicat = descompteAplicat;
            this.motiu = motiu;
        }
    }

    /** Dades internes d'una línia mentre es construeix la comanda. */
    private static class Linia {
        final int producteId;
        final String nom;
        final int quantitat;
        final BigDecimal preu;   // preu del producte en el moment de la compra

        Linia(int producteId, String nom, int quantitat, BigDecimal preu) {
            this.producteId = producteId;
            this.nom = nom;
            this.quantitat = quantitat;
            this.preu = preu;
        }
    }

    /**
     * Crea una comanda.
     *
     * @param clientId  client que fa la comanda
     * @param productes mapa producteId -> quantitat
     */
    public ResultatComanda crearComanda(int clientId, Map<Integer, Integer> productes)
            throws SQLException, ComandaException {

        if (productes == null || productes.isEmpty()) {
            throw new ComandaException("La comanda ha de tenir almenys un producte.");
        }
        for (Map.Entry<Integer, Integer> e : productes.entrySet()) {
            if (e.getValue() == null || e.getValue() <= 0) {
                throw new ComandaException("La quantitat del producte " + e.getKey() + " ha de ser positiva.");
            }
        }

        try (Connection conn = Connexio.getConnection()) {
            conn.setAutoCommit(false);   // inici de la transacció
            try {
                comprovarClient(conn, clientId);

                // 1. Comprovar estoc. TreeMap = sempre bloquegem els productes en el mateix ordre
                //    (per id), així dues comandes simultànies no es poden bloquejar mútuament.
                List<Linia> linies = comprovarEstoc(conn, new TreeMap<>(productes));

                // 2. Decrementar estoc
                decrementarEstoc(conn, linies);

                // 3. Inserir la comanda
                int comandaId = inserirComanda(conn, clientId);

                // 4. Inserir les línies
                inserirLinies(conn, comandaId, linies);

                // 5. Calcular total (sense descomptes) i guardar-lo
                BigDecimal totalSense = calcularTotal(linies);
                actualitzarTotal(conn, comandaId, totalSense);

                // ---- SAVEPOINT: fins aquí la comanda ja és vàlida ----
                Savepoint sp = conn.setSavepoint(NOM_SAVEPOINT);

                BigDecimal totalFinal = totalSense;
                String motiu = null;
                try {
                    // 6. Intentar aplicar descomptes
                    totalFinal = aplicarDescomptes(conn, comandaId, linies);
                    if (totalFinal.compareTo(totalSense) == 0) {
                        motiu = "Cap dels productes de la comanda té descompte.";
                    }
                } catch (SQLException | IllegalStateException e) {
                    // Els descomptes han fallat: desfem NOMÉS el que s'ha fet després del savepoint.
                    // La comanda, les línies i l'estoc es mantenen.
                    conn.rollback(sp);
                    totalFinal = totalSense;
                    motiu = "No s'han pogut aplicar els descomptes (" + e.getMessage() + ").";
                }

                conn.commit();   // confirmem tota la transacció
                boolean aplicat = totalFinal.compareTo(totalSense) < 0;
                return new ResultatComanda(comandaId, totalSense, totalFinal, aplicat, motiu);

            } catch (SQLException | ComandaException | RuntimeException e) {
                // Qualsevol error abans del savepoint (o del commit): rollback COMPLET
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    e.addSuppressed(ex);
                }
                throw e;
            }
        }
    }

    // ------------------------------------------------------------------
    //  Passos de la transacció
    // ------------------------------------------------------------------

    private void comprovarClient(Connection conn, int clientId) throws SQLException, ComandaException {
        String sql = "SELECT id FROM Clients WHERE id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, clientId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) {
                    throw new ComandaException("No existeix cap client amb id " + clientId + ".");
                }
            }
        }
    }

    /** Pas 1: llegeix preu i estoc amb FOR UPDATE (bloqueja la fila fins al commit/rollback). */
    private List<Linia> comprovarEstoc(Connection conn, Map<Integer, Integer> productes)
            throws SQLException, ComandaException {

        List<Linia> linies = new ArrayList<>();
        String sql = "SELECT nom, preu, estoc FROM Productes WHERE id = ? FOR UPDATE";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (Map.Entry<Integer, Integer> e : productes.entrySet()) {
                int producteId = e.getKey();
                int quantitat = e.getValue();

                pstmt.setInt(1, producteId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new ComandaException("No existeix cap producte amb id " + producteId + ".");
                    }
                    String nom = rs.getString("nom");
                    int estoc = rs.getInt("estoc");
                    if (estoc < quantitat) {
                        throw new ComandaException(String.format(
                                "Estoc insuficient de '%s': demanat %d, disponible %d.", nom, quantitat, estoc));
                    }
                    linies.add(new Linia(producteId, nom, quantitat, rs.getBigDecimal("preu")));
                }
            }
        }
        return linies;
    }

    /** Pas 2: resta l'estoc. El "AND estoc >= ?" és una segona barrera de seguretat. */
    private void decrementarEstoc(Connection conn, List<Linia> linies) throws SQLException, ComandaException {
        String sql = "UPDATE Productes SET estoc = estoc - ? WHERE id = ? AND estoc >= ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (Linia l : linies) {
                pstmt.setInt(1, l.quantitat);
                pstmt.setInt(2, l.producteId);
                pstmt.setInt(3, l.quantitat);
                if (pstmt.executeUpdate() != 1) {
                    throw new ComandaException("No s'ha pogut decrementar l'estoc de '" + l.nom + "'.");
                }
            }
        }
    }

    /** Pas 3: insereix la capçalera de la comanda i retorna el seu id. */
    private int inserirComanda(Connection conn, int clientId) throws SQLException {
        String sql = "INSERT INTO Comandes (client_id) VALUES (?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, clientId);
            pstmt.executeUpdate();
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("No s'ha pogut obtenir l'id de la comanda creada.");
    }

    /** Pas 4: insereix les línies (el preu unitari és el del moment de la compra). */
    private void inserirLinies(Connection conn, int comandaId, List<Linia> linies) throws SQLException {
        String sql = "INSERT INTO LiniesComanda (comanda_id, producte_id, quantitat, preuUnitari) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (Linia l : linies) {
                pstmt.setInt(1, comandaId);
                pstmt.setInt(2, l.producteId);
                pstmt.setInt(3, l.quantitat);
                pstmt.setBigDecimal(4, l.preu);
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }

    /** Pas 5: suma preu x quantitat de totes les línies. */
    private BigDecimal calcularTotal(List<Linia> linies) {
        BigDecimal total = BigDecimal.ZERO;
        for (Linia l : linies) {
            total = total.add(l.preu.multiply(BigDecimal.valueOf(l.quantitat)));
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private void actualitzarTotal(Connection conn, int comandaId, BigDecimal total) throws SQLException {
        String sql = "UPDATE Comandes SET total = ? WHERE id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setBigDecimal(1, total);
            pstmt.setInt(2, comandaId);
            pstmt.executeUpdate();
        }
    }

    // ------------------------------------------------------------------
    //  Descomptes (després del savepoint)
    // ------------------------------------------------------------------

    /**
     * Aplica els descomptes de la taula Descomptes i guarda el total final a Comandes.
     * Regles:
     *  - Si un producte té diversos descomptes, s'aplica el MILLOR (no s'acumulen).
     *  - Un descompte '€' es resta del preu de CADA unitat.
     *  - Un descompte invàlid (valor <= 0, % > 100, € major que el preu, tipus desconegut)
     *    llança IllegalStateException => el cridant fa rollback(savepoint).
     *
     * @return el total final (amb descomptes)
     */
    private BigDecimal aplicarDescomptes(Connection conn, int comandaId, List<Linia> linies) throws SQLException {
        String sql = "SELECT tipus, valor FROM Descomptes WHERE producte_id = ?";
        BigDecimal totalFinal = BigDecimal.ZERO;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (Linia l : linies) {
                BigDecimal millorPreu = l.preu;

                pstmt.setInt(1, l.producteId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        BigDecimal preuAmbDescompte =
                                preuAmbDescompte(l, rs.getString("tipus"), rs.getBigDecimal("valor"));
                        if (preuAmbDescompte.compareTo(millorPreu) < 0) {
                            millorPreu = preuAmbDescompte;
                        }
                    }
                }
                totalFinal = totalFinal.add(millorPreu.multiply(BigDecimal.valueOf(l.quantitat)));
            }
        }

        totalFinal = totalFinal.setScale(2, RoundingMode.HALF_UP);
        actualitzarTotal(conn, comandaId, totalFinal);
        return totalFinal;
    }

    private BigDecimal preuAmbDescompte(Linia l, String tipus, BigDecimal valor) {
        if (valor == null || valor.signum() <= 0) {
            throw new IllegalStateException("descompte amb valor no vàlid al producte '" + l.nom + "'");
        }
        if ("%".equals(tipus)) {
            if (valor.compareTo(BigDecimal.valueOf(100)) > 0) {
                throw new IllegalStateException("descompte superior al 100% al producte '" + l.nom + "'");
            }
            BigDecimal factor = BigDecimal.valueOf(100).subtract(valor).divide(BigDecimal.valueOf(100));
            return l.preu.multiply(factor).setScale(2, RoundingMode.HALF_UP);
        }
        if ("€".equals(tipus)) {
            if (valor.compareTo(l.preu) > 0) {
                throw new IllegalStateException("descompte en € superior al preu del producte '" + l.nom + "'");
            }
            return l.preu.subtract(valor).setScale(2, RoundingMode.HALF_UP);
        }
        throw new IllegalStateException("tipus de descompte desconegut: " + tipus);
    }
}
