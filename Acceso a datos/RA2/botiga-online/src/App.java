import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

import dao.ClientDAO;
import dao.ComandaDAO;
import dao.ComandaDAO.ComandaException;
import dao.ComandaDAO.ResultatComanda;
import dao.ConsultesDAO;
import dao.DescompteDAO;
import dao.ProducteDAO;
import model.Client;
import model.Descompte;
import model.Producte;

/** Classe principal: menú per provar CRUD, comandes, descomptes i consultes. */
public class App {
    private static final Scanner sc = new Scanner(System.in);

    private static final ProducteDAO producteDAO = new ProducteDAO();
    private static final ClientDAO clientDAO = new ClientDAO();
    private static final DescompteDAO descompteDAO = new DescompteDAO();
    private static final ComandaDAO comandaDAO = new ComandaDAO();
    private static final ConsultesDAO consultesDAO = new ConsultesDAO();

    public static void main(String[] args) {
        int opcio;
        do {
            System.out.println("\n===== BOTIGA ONLINE =====");
            System.out.println("1. Gestionar Productes");
            System.out.println("2. Gestionar Clients");
            System.out.println("3. Gestionar Descomptes");
            System.out.println("4. Crear Comanda");
            System.out.println("5. Llistar Comandes d'un client");
            System.out.println("6. Totals de totes les comandes");
            System.out.println("0. Sortir");
            opcio = llegirInt("Opció: ");

            try {
                switch (opcio) {
                    case 1: menuProductes(); break;
                    case 2: menuClients(); break;
                    case 3: menuDescomptes(); break;
                    case 4: crearComanda(); break;
                    case 5: llistarComandesClient(); break;
                    case 6: consultesDAO.mostrarTotalsComandes(); break;
                    case 0: System.out.println("Adéu!"); break;
                    default: System.out.println("Opció no vàlida.");
                }
            } catch (SQLException e) {
                mostrarError(e);
            }
        } while (opcio != 0);
        sc.close();
    }

    // ------------------------------------------------------------------
    //  Productes
    // ------------------------------------------------------------------
    private static void menuProductes() throws SQLException {
        System.out.println("\n--- PRODUCTES ---");
        System.out.println("1. Llistar  2. Afegir  3. Modificar  4. Eliminar  0. Tornar");
        switch (llegirInt("Opció: ")) {
            case 1:
                llistaProductes();
                break;
            case 2: {
                Producte p = new Producte();
                p.setNom(llegirText("Nom: "));
                p.setPreu(llegirDouble("Preu: "));
                p.setEstoc(llegirInt("Estoc: "));
                producteDAO.inserir(p);
                System.out.println("Producte afegit amb id " + p.getId());
                break;
            }
            case 3: {
                Producte p = producteDAO.trobarPerId(llegirInt("Id del producte a modificar: "));
                if (p == null) {
                    System.out.println("⚠️ No existeix aquest producte.");
                    break;
                }
                System.out.println("Actual: " + p);
                p.setNom(llegirText("Nou nom: "));
                p.setPreu(llegirDouble("Nou preu: "));
                p.setEstoc(llegirInt("Nou estoc: "));
                System.out.println(producteDAO.actualitzar(p) ? "Producte actualitzat." : "No s'ha modificat res.");
                break;
            }
            case 4: {
                int id = llegirInt("Id del producte a eliminar: ");
                System.out.println(producteDAO.eliminar(id) ? "Producte eliminat." : "No existeix aquest producte.");
                break;
            }
            default:
        }
    }

    private static void llistaProductes() throws SQLException {
        List<Producte> productes = producteDAO.llistar();
        if (productes.isEmpty()) {
            System.out.println("(no hi ha productes)");
        }
        productes.forEach(System.out::println);
    }

    // ------------------------------------------------------------------
    //  Clients
    // ------------------------------------------------------------------
    private static void menuClients() throws SQLException {
        System.out.println("\n--- CLIENTS ---");
        System.out.println("1. Llistar  2. Afegir  3. Modificar  4. Eliminar  0. Tornar");
        switch (llegirInt("Opció: ")) {
            case 1:
                llistaClients();
                break;
            case 2: {
                Client c = new Client();
                c.setNom(llegirText("Nom: "));
                c.setCorreu(llegirText("Correu: "));
                clientDAO.inserir(c);
                System.out.println("Client afegit amb id " + c.getId());
                break;
            }
            case 3: {
                Client c = clientDAO.trobarPerId(llegirInt("Id del client a modificar: "));
                if (c == null) {
                    System.out.println("No existeix aquest client.");
                    break;
                }
                System.out.println("Actual: " + c);
                c.setNom(llegirText("Nou nom: "));
                c.setCorreu(llegirText("Nou correu: "));
                System.out.println(clientDAO.actualitzar(c) ? "Client actualitzat." : "No s'ha modificat res.");
                break;
            }
            case 4: {
                int id = llegirInt("Id del client a eliminar: ");
                System.out.println(clientDAO.eliminar(id) ? "Client eliminat." : "No existeix aquest client.");
                break;
            }
            default:
        }
    }

    private static void llistaClients() throws SQLException {
        List<Client> clients = clientDAO.llistar();
        if (clients.isEmpty()) {
            System.out.println("(no hi ha clients)");
        }
        clients.forEach(System.out::println);
    }

    // ------------------------------------------------------------------
    //  Descomptes
    // ------------------------------------------------------------------
    private static void menuDescomptes() throws SQLException {
        System.out.println("\n--- DESCOMPTES ---");
        System.out.println("1. Llistar  2. Afegir  3. Modificar  4. Eliminar  0. Tornar");
        switch (llegirInt("Opció: ")) {
            case 1: {
                List<Descompte> descomptes = descompteDAO.llistar();
                if (descomptes.isEmpty()) {
                    System.out.println("(no hi ha descomptes)");
                }
                descomptes.forEach(System.out::println);
                break;
            }
            case 2: {
                Descompte d = new Descompte();
                d.setProducteId(llegirInt("Id del producte: "));
                d.setTipus(llegirTipusDescompte());
                d.setValor(llegirDouble("Valor: "));
                descompteDAO.inserir(d);
                System.out.println("Descompte afegit amb id " + d.getId());
                break;
            }
            case 3: {
                Descompte d = new Descompte();
                d.setId(llegirInt("Id del descompte a modificar: "));
                d.setProducteId(llegirInt("Nou id de producte: "));
                d.setTipus(llegirTipusDescompte());
                d.setValor(llegirDouble("Nou valor: "));
                System.out.println(descompteDAO.actualitzar(d) ? "Descompte actualitzat." : "No existeix aquest descompte.");
                break;
            }
            case 4: {
                int id = llegirInt("Id del descompte a eliminar: ");
                System.out.println(descompteDAO.eliminar(id) ? "Descompte eliminat." : "No existeix aquest descompte.");
                break;
            }
            default:
        }
    }

    private static String llegirTipusDescompte() {
        while (true) {
            String t = llegirText("Tipus (% o €): ");
            if (t.equals("%") || t.equals("€")) {
                return t;
            }
            System.out.println("El tipus ha de ser % o €.");
        }
    }

    // ------------------------------------------------------------------
    //  Comandes
    // ------------------------------------------------------------------
    private static void crearComanda() throws SQLException {
        System.out.println("\n--- NOVA COMANDA ---");
        llistaClients();
        int clientId = llegirInt("Id del client: ");

        System.out.println("\nProductes disponibles:");
        llistaProductes();

        // producteId -> quantitat (si repeteixes un producte, se sumen les quantitats)
        Map<Integer, Integer> productes = new LinkedHashMap<>();
        System.out.println("\nAfegeix productes a la comanda (id de producte 0 per acabar):");
        while (true) {
            int producteId = llegirInt("Id del producte (0 = acabar): ");
            if (producteId == 0) {
                break;
            }
            int quantitat = llegirInt("Quantitat: ");
            productes.merge(producteId, quantitat, Integer::sum);
        }

        try {
            ResultatComanda r = comandaDAO.crearComanda(clientId, productes);
            System.out.println("\nComanda #" + r.comandaId + " creada correctament.");
            System.out.printf("   Total sense descomptes: %.2f €%n", r.totalSenseDescompte);
            if (r.descompteAplicat) {
                System.out.printf("   Total amb descomptes:   %.2f €  (estalvies %.2f €)%n",
                        r.totalFinal, r.totalSenseDescompte.subtract(r.totalFinal));
            } else {
                System.out.printf("   Total final:            %.2f €%n", r.totalFinal);
                System.out.println("   ℹ️ " + r.motiu);
            }
        } catch (ComandaException e) {
            // Error de negoci (p. ex. estoc insuficient): s'ha fet rollback, no s'ha guardat res.
            System.out.println("Comanda cancel·lada (rollback): " + e.getMessage());
        }
    }

    private static void llistarComandesClient() throws SQLException {
        llistaClients();
        int clientId = llegirInt("Id del client: ");
        if (consultesDAO.llistarComandesClient(clientId) == 0) {
            System.out.println("Aquest client no té comandes.");
        }
    }

    // ------------------------------------------------------------------
    //  Utilitats de lectura i errors
    // ------------------------------------------------------------------
    private static void mostrarError(SQLException e) {
        // Aprofitem els mètodes de SQLException de la teoria
        switch (e.getErrorCode()) {
            case 1062:
                System.out.println("Aquest valor ja existeix (clau duplicada): " + e.getMessage());
                break;
            case 1451:
                System.out.println("No es pot esborrar: hi ha dades que en depenen (comandes, línies o descomptes).");
                break;
            case 1452:
                System.out.println("Referència incorrecta: no existeix el client o producte indicat.");
                break;
            default:
                System.out.printf("Error de BD: %s (SQLState %s, codi %d)%n",
                        e.getMessage(), e.getSQLState(), e.getErrorCode());
        }
    }

    private static String llegirText(String missatge) {
        System.out.print(missatge);
        return sc.nextLine().trim();
    }

    private static int llegirInt(String missatge) {
        while (true) {
            try {
                return Integer.parseInt(llegirText(missatge));
            } catch (NumberFormatException e) {
                System.out.println("Introdueix un número enter.");
            }
        }
    }

    private static double llegirDouble(String missatge) {
        while (true) {
            try {
                return Double.parseDouble(llegirText(missatge).replace(',', '.'));
            } catch (NumberFormatException e) {
                System.out.println("Introdueix un número (ex: 19.99).");
            }
        }
    }
}
