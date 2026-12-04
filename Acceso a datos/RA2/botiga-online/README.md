# Botiga Online (Java + JDBC + MySQL)

Aplicació de consola que gestiona una botiga online amb JDBC:

- **CRUD** de productes, clients i descomptes (sempre amb `PreparedStatement`).
- **Comandes amb transacció**: comprova l'estoc, el decrementa, insereix la comanda i les línies i calcula el total. Si alguna cosa falla (p. ex. estoc insuficient) es fa `rollback()` i no queda res guardat.
- **Descomptes amb savepoint**: després d'inserir les línies es crea el savepoint `DespresLinies` i s'intenten aplicar els descomptes. Si fallen, es fa `rollback(savepoint)` i la comanda es guarda **sense descompte**.
- **Consultes amb JOIN**: comandes d'un client amb línies i productes, i total de cada comanda (sense descomptes, final i estalvi).

## Requisits

- JDK 11 o superior
- MySQL 8 (o MariaDB) en marxa
- Driver JDBC de MySQL: `mysql-connector-j-<versió>.jar` (descarrega'l de <https://dev.mysql.com/downloads/connector/j/> i deixa'l a una carpeta `lib/`)

## 1. Crear la base de dades

> ATENCIO. Si ja tens una BD `botiga` de la sessió de teoria (amb la taula `productes`), esborra-la abans:
> `DROP DATABASE botiga;`  
> A Linux, MySQL distingeix majúscules/minúscules als noms de taula; aquest projecte fa servir `Clients`, `Productes`, `Comandes`, `LiniesComanda` i `Descomptes` (amb majúscula inicial).

```bash mysql --default-character-set=utf8mb4 -u root -p < sql/schema.sql```

El `--default-character-set=utf8mb4` és important: sense ell, el símbol `€` de la taula `Descomptes` i els accents (`Ratolí`) es poden guardar malament. Si l'importes des de MySQL Workbench, no cal fer res.

## 2. Configurar la connexió

Edita `src/util/Connexio.java` i canvia `USER` i `PASSWORD` pels teus, o bé defineix variables d'entorn (sense recompilar):

```bash export DB_USER=root export DB_PASSWORD=la_meva_contrasenya```
# opcional: export DB_URL="jdbc:mysql://localhost:3306/botiga?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8"

## 3. Compilar i executar

**Linux / macOS**

```bash mkdir -p out javac -encoding UTF-8 -d out $(find src -name "*.java") java -cp "out:lib/mysql-connector-j-8.4.0.jar" App```

**Windows (cmd)**

```bat mkdir out dir /s /b src\*.java > sources.txt javac -encoding UTF-8 -d out @sources.txt java -cp "outlib\mysql-connector-j-8.4.0.jar" App```

**IDE (IntelliJ, Eclipse, NetBeans):** marca la carpeta `src` com a *Sources* i afegeix el `.jar` del connector com a llibreria del projecte. La classe principal és `App`.

## Estructura

```
botiga-online/
├── sql/schema.sql            Script de la BD i dades de prova
├── src/
│   ├── App.java              Menú principal
│   ├── util/Connexio.java    Connexió a la BD (DriverManager)
│   ├── model/                POJOs: Client, Producte, Comanda, LiniaComanda, Descompte
│   └── dao/
│       ├── ClientDAO.java        CRUD de clients
│       ├── ProducteDAO.java      CRUD de productes
│       ├── DescompteDAO.java     CRUD de descomptes
│       ├── ComandaDAO.java       Comandes amb transacció + savepoint de descomptes
│       └── ConsultesDAO.java     Consultes amb JOIN
└── README.md
```

## Com funciona la creació d'una comanda (`ComandaDAO.crearComanda`)

```
setAutoCommit(false)
 1. SELECT ... FOR UPDATE  -> comprova estoc (i bloqueja les files)
 2. UPDATE Productes       -> decrementa estoc
 3. INSERT Comandes
 4. INSERT LiniesComanda
 5. Calcula el total i l'actualitza a Comandes
 setSavepoint("DespresLinies")
 6. Aplica descomptes
      OK     -> total amb descomptes
      ERROR  -> rollback(savepoint): total sense descomptes
 commit()

Qualsevol error dels passos 1-5  ->  rollback() complet
```

### Regles dels descomptes

- Si un producte té més d'un descompte, s'aplica el **millor** (no s'acumulen).
- Un descompte en `€` es resta del preu de **cada unitat** (p. ex. 3 pantalles amb 20 € de descompte = 60 € menys).
- Un descompte invàlid (valor ≤ 0, % superior a 100, € superior al preu del producte, o tipus desconegut) provoca el `rollback(savepoint)`: la comanda es guarda sense descompte i el programa n'explica el motiu.
- `LiniesComanda.preuUnitari` guarda sempre el preu **original** del moment de la compra; `Comandes.total` guarda el total **final** (amb descomptes). La consulta del menú (opció 6) mostra ambdós i la diferència.

## Proves manuals suggerides

1. Crea una comanda amb 2 Ratolins + 1 Pantalla → s'apliquen els dos descomptes.
2. Demana més unitats de les que hi ha a l'estoc → `rollback`, no es crea res.
3. Afegeix un descompte invàlid (p. ex. 150 %) a un producte i fes una comanda amb ell → es guarda sense descompte (savepoint).
4. Intenta esborrar un client que té comandes → error de clau forana controlat.
5. Opcions 5 i 6 del menú per veure els JOIN.