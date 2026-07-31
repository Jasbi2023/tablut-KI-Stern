/*import java.io.*;
import java.net.*;

public class GameClient2 {

    static PrintWriter out;
    static BufferedReader in;
    static long zeitLimitMs = 5000;
    static boolean cutOff = true;

    // Speichert, ob wir Weiß (true) oder Schwarz (false) zugewiesen bekommen haben
    static boolean ichBinWeiss = false;

    // Die PST-Matrizen aus deinen hochgeladenen Bildern (9x9 von Reihe 0 bis 8)
    // indexiert als pst[row][col] -> Achtung: In Java ist Reihe 0 oben, Reihe 8 unten
    public static final int[][] PST_WHITE = {
            {0, 5, 2, 2, 2, 2, 2, 5, 0}, // Reihe 9 (oben im Bild -> Index 0)
            {5, 3, 1, 1, 1, 1, 1, 3, 5}, // Reihe 8
            {2, 1, 0, 0, 0, 0, 0, 1, 2}, // Reihe 7
            {2, 1, 0, -1, -2, -1, 0, 1, 2}, // Reihe 6
            {2, 1, 0, -2, 0, -2, 0, 1, 2}, // Reihe 5 (Mitte)
            {2, 1, 0, -1, -2, -1, 0, 1, 2}, // Reihe 4
            {2, 1, 0, 0, 0, 0, 0, 1, 2}, // Reihe 3
            {5, 3, 1, 1, 1, 1, 1, 3, 5}, // Reihe 2
            {0, 5, 2, 2, 2, 2, 2, 5, 0}  // Reihe 1 (unten im Bild -> Index 8)
    };

    public static final int[][] PST_BLACK = {
            {0, 10, 4, 2, 1, 2, 4, 10, 0}, // Reihe 9 (oben im Bild)
            {10, 6, 5, 3, 3, 3, 5, 6, 10}, // Reihe 8
            {4, 5, 4, 4, 4, 4, 4, 5, 4},   // Reihe 7
            {2, 3, 4, 5, 6, 5, 4, 3, 2},   // Reihe 6
            {1, 3, 4, 6, 0, 6, 4, 3, 1},   // Reihe 5 (Mitte)
            {2, 3, 4, 5, 6, 5, 4, 3, 2},   // Reihe 4
            {4, 5, 4, 4, 4, 4, 4, 5, 4},   // Reihe 3
            {10, 6, 5, 3, 3, 3, 5, 6, 10}, // Reihe 2
            {0, 10, 4, 2, 1, 2, 4, 10, 0}  // Reihe 1 (unten im Bild)
    };

    public static void main(String[] args) throws Exception {
        String host      = args.length > 0 ? args[0] : "127.0.0.1";
        int    port      = args.length > 1 ? Integer.parseInt(args[1]) : 8000;

        System.out.println("Verbinde mit " + host + ":" + port + "...");
        Socket socket = new Socket(host, port);
        out = new PrintWriter(socket.getOutputStream(), true);
        in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        System.out.println("Verbunden.");

        // Handshake
        send("gspy");
        expect("ok");

        // Registrieren & einloggen
        send("register");
        String token = in.readLine();
        System.out.println("Token erhalten: " + token);
        send("login " + token);
        expect("ok");

        // Lobby "Moin" erstellen
        send("create Moin");
        expect("ok");
        send("set game.type tablut");
        expect("ok");
        send("set min_players 2");
        expect("ok");
        send("set max_players 2");
        expect("ok");

        // Warten bis zweiter Client beigetreten ist
        waitForPlayers(2);

        send("start");
        expect("queued");

        // Warten auf Spielkonfiguration und unsere Rolle auslesen
        waitForConfig();

        // Spielschleife starten
        gameLoop();

        socket.close();
        System.out.println("Verbindung geschlossen.");
    }

    static void waitForPlayers(int needed) throws Exception {
        while (true) {
            send("ls");
            String response = in.readLine();
            System.out.println("Spieler in Lobby: " + response);
            long count = 0;
            if (!response.equals("[]") && !response.isEmpty()) {
                count = response.chars().filter(c -> c == ',').count() + 1;
            }
            if (count >= needed) return;
            System.out.println("Warte auf Spieler (" + count + "/" + needed + ")...");
            Thread.sleep(2000);
        }
    }

    static void waitForConfig() throws Exception {
        String line;
        while ((line = in.readLine()) != null) {
            System.out.println("<< " + line);

            // Ermitteln, welche Farbe uns der Server zuweist
            if (line.startsWith("set player ") || line.startsWith("set role ") || line.startsWith("set side ")) {
                String value = line.substring(line.lastIndexOf(' ') + 1).toLowerCase();
                if (value.equals("white") || value.equals("w") || value.equals("0")) {
                    ichBinWeiss = true;
                } else {
                    ichBinWeiss = false;
                }
            }

            if (line.equals("config")) {
                while ((line = in.readLine()) != null) {
                    System.out.println("<< " + line);
                    if (line.equals("ok")) {
                        send("ok");
                        System.out.println("Konfiguration abgeschlossen. Ich spiele: " + (ichBinWeiss ? "WEISS" : "SCHWARZ"));
                        return;
                    }
                }
            }
        }
    }

    static void gameLoop() throws Exception {
        // Hier nutzen wir jetzt deine echten Projektklassen!
        Board board = Board.initialBoard();
        int startPlayer = Piece.BLACK; // Laut eurem Code startet Schwarz standardmäßig
        GameState gameState = new GameState(board, startPlayer);

        String line;
        while ((line = in.readLine()) != null) {
            System.out.println("<< " + line);

            // FALL 1: Wir sind dran
            if (line.startsWith("time")) {
                double remaining = Double.parseDouble(line.substring(5).trim());
                zeitLimitMs = Math.max(500, (long)(remaining * 1000) - 500);

                System.out.println("KI denkt nach (" + zeitLimitMs + " ms)...");

                // Aufruf eurer echten Iterative-Deepening-Klasse mit Alpha-Beta
                Zug zug = IterativeDeepening.searchAlphaBeta(gameState, zeitLimitMs);

                if (zug == null) {
                    System.out.println("Kritischer Fehler: KI hat keinen gültigen Zug gefunden!");
                    break;
                }

                // Zug an den Server senden (Nutzt fromRow, fromCol, toRow, toCol)
                String moveStr = zug.fromRow + "," + zug.fromCol + "," + zug.toRow  + "," + zug.toCol;
                send("move " + moveStr);

                // Zug lokal spiegeln
                gameState.makeMove(zug);
                System.out.println("Mein Zug ausgeführt: " + moveStr);
                gameState.getBoard().printBoard();

                // FALL 2: Der Gegner hat gezogen
            } else if (line.startsWith("move")) {
                String[] parts = line.substring(5).split(",");
                int vr = Integer.parseInt(parts[0].trim());
                int vs = Integer.parseInt(parts[1].trim());
                int zr = Integer.parseInt(parts[2].trim());
                int zs = Integer.parseInt(parts[3].trim());

                Zug gegnerZug = new Zug(vr, vs, zr, zs);

                // Gegnerzug lokal auf unserem Board nachziehen
                gameState.makeMove(gegnerZug);
                System.out.println("Gegner zog: (" + vr + "," + vs + ") -> (" + zr + "," + zs + ")");
                gameState.getBoard().printBoard();

                // Dem Server den Erhalt bestätigen
                send("ok");

                // FALL 3: Das Spiel ist vorbei
            } else if (line.equals("over") || line.contains("end")) {
                System.out.println("Spiel beendet laut Server: " + line);
                break;
            }
        }
    }

    static void send(String msg) {
        System.out.println(">> " + msg);
        out.println(msg);
    }

    static void expect(String expected) throws Exception {
        String line = in.readLine();
        System.out.println("<< " + line);
        if (line == null || !line.equals(expected)) {
            throw new RuntimeException("Protokollfehler! Erwartet: " + expected + ", bekommen: " + line);
        }
    }
}*/

/*import java.io.*;
import java.net.*;

public class GameClient {

    static PrintWriter out;
    static BufferedReader in;

    // KI-Einstellungen
    static long zeitLimitMs = 5000; // 5 Sekunden (kann angepasst werden)
    static boolean cutOff = true;

    public static void main(String[] args) throws Exception {
        // Verbindung
        Socket socket = new Socket("127.0.0.1", 5000);
        out = new PrintWriter(socket.getOutputStream(), true);
        in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));

        // Handshake
        send("gspy");
        expect("ok");

        // Registrieren
        send("register");
        String token = in.readLine();
        System.out.println("Token: " + token);

// Einloggen mit dem Token!
        send("login " + token);
        expect("ok");

        send("create test1");
        expect("ok");

        send("set game.type tablut");
        expect("ok");

// Warten bis zweiter Spieler da ist
        System.out.println("Warte auf zweiten Spieler... (gameclient soll jetzt joinen)");
        Thread.sleep(10000); // 10 Sekunden warten

        send("start");
        expect("queued");

        System.out.println("Warte auf Spielstart...");

        // Warten auf Konfiguration vom Server
        boolean meineFarbe = waitForConfig();
        System.out.println("Spiele als: " + (meineFarbe ? "Weiß" : "Schwarz"));

        // Spielschleife
        gameLoop(meineFarbe);

        socket.close();
    }

    // Gibt zurück ob wir Weiß spielen
    static boolean waitForConfig() throws Exception {
        String line;
        boolean weiss = false;
        while ((line = in.readLine()) != null) {
            System.out.println("<< " + line);
            if (line.startsWith("set type")) {
                // Spieltyp bestätigt (tablut)
            } else if (line.equals("ok")) {
                send("ok");
                break;
            }
        }
        // Nächste Nachricht: Server teilt mit wer anfängt
        // Schwarz (Angreifer) beginnt laut deiner SpielZustand-Klasse
        // Der Server sagt uns per "time" wann wir dran sind
        return weiss;
    }

    static void gameLoop(boolean ichBinWeiss) throws Exception {
        KI ki = new KI();
        IterativeTiefensuche suche = new IterativeTiefensuche(ki);
        SpielZustand zustand = new SpielZustand();
        SpielRegeln regeln = new SpielRegeln();

        String line;
        while ((line = in.readLine()) != null) {
            System.out.println("<< " + line);

            if (line.startsWith("time")) {
                // Wir sind dran!
                boolean weissAmZug = zustand.isWeissAmZug();

                Zug zug = suche.search(
                        zustand.getSpielfeld(),
                        weissAmZug,
                        zeitLimitMs,
                        cutOff, true, false, false, false, false
                );

                if (zug == null) {
                    System.out.println("KI kann nicht ziehen!");
                    break;
                }

                // Zug ans Protokoll anpassen und senden
                String moveStr = zug.vonReihe + "," + zug.vonSpalte + ","
                        + zug.zuReihe  + "," + zug.zuSpalte;
                send("move " + moveStr);

                // Zug auch lokal anwenden
                zustand.applyMove(zug, regeln);
                System.out.println(zustand.getSpielfeld());

            } else if (line.startsWith("move")) {
                // Gegner hat gezogen – Zug parsen und lokal anwenden
                String[] parts = line.substring(5).split(",");
                int vr = Integer.parseInt(parts[0].trim());
                int vs = Integer.parseInt(parts[1].trim());
                int zr = Integer.parseInt(parts[2].trim());
                int zs = Integer.parseInt(parts[3].trim());
                Zug gegnerZug = new Zug(vr, vs, zr, zs);
                zustand.applyMove(gegnerZug, regeln);
                System.out.println("Gegner zog: " + gegnerZug);
                System.out.println(zustand.getSpielfeld());

            } else if (line.contains("gewonnen") || line.contains("over") || line.contains("end")) {
                System.out.println("Spiel beendet: " + line);
                break;
            }
        }
    }

    static void send(String msg) {
        System.out.println(">> " + msg);
        out.println(msg);
    }

    static void expect(String expected) throws Exception {
        String line = in.readLine();
        System.out.println("<< " + line);
        if (line == null || !line.equals(expected)) {
            throw new RuntimeException("Erwartet: " + expected + ", bekommen: " + line);
        }
    }
}*/

/*import java.io.*;
import java.net.*;

public class GameClient {

    static PrintWriter out;
    static BufferedReader in;

    static long zeitLimitMs = 5000;
    static boolean cutOff = true;

    public static void main(String[] args) throws Exception {
        // IP und Port aus Argumenten oder Standard
        String host = args.length > 0 ? args[0] : "127.0.0.1";
        int port    = args.length > 1 ? Integer.parseInt(args[1]) : 5000;
        String lobbyCmd  = args.length > 2 ? args[2] : "create"; // "create" oder "join"
        String lobbyName = args.length > 3 ? args[3] : "turnier";

        Socket socket = new Socket(host, port);
        out = new PrintWriter(socket.getOutputStream(), true);
        in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));

        // Handshake
        send("gspy");
        expect("ok");

        // Registrieren & einloggen
        send("register");
        String token = in.readLine();
        System.out.println("Token: " + token);
        send("login " + token);
        expect("ok");

        // Lobby erstellen oder beitreten
        if (lobbyCmd.equals("create")) {
            send("create " + lobbyName);
            expect("ok");
            send("set game.type tablut");
            expect("ok");
            send("set min_players 2");
            expect("ok");
            send("set max_players 2");
            expect("ok");

            // Warten bis 2 Spieler da sind
            waitForPlayers(lobbyName, 2);

            send("start");
            expect("queued");
        } else {
            send("join " + lobbyName);
            expect("ok");
            System.out.println("Lobby beigetreten. Warte auf Spielstart...");
        }

        // Warten auf Spielkonfiguration
        int myPlayer = waitForConfig();
        System.out.println("Spiele als: " + (myPlayer == 0 ? "Weiß" : "Schwarz"));

        // Spielschleife
        gameLoop(myPlayer);

        socket.close();
    }

    // Pollt ls bis genug Spieler da sind
    static void waitForPlayers(String lobbyName, int needed) throws Exception {
        while (true) {
            send("ls");
            String response = in.readLine();
            System.out.println("Spieler in Lobby: " + response);

            // Anzahl Spieler zählen
            long count = 0;
            if (!response.equals("[]")) {
                count = response.chars().filter(c -> c == ',').count() + 1;
            }
            if (count >= needed) return;

            System.out.println("Warte auf Spieler (" + count + "/" + needed + ")...");
            Thread.sleep(2000);
        }
    }

    // Gibt 0 für Weiß, 1 für Schwarz zurück
    static int waitForConfig() throws Exception {
        int playerIndex = 0;
        String line;
        while ((line = in.readLine()) != null) {
            System.out.println("<< " + line);

            if (line.equals("config")) {
                // Konfigurationsnachrichten lesen
                while ((line = in.readLine()) != null) {
                    System.out.println("<< " + line);
                    if (line.equals("ok")) {
                        send("ok");
                        break;
                    }
                    // Spielerindex aus Konfiguration lesen
                    if (line.startsWith("set player_index") || line.startsWith("set index")) {
                        try {
                            playerIndex = Integer.parseInt(line.substring(line.lastIndexOf(' ') + 1).trim());
                        } catch (NumberFormatException ignored) {}
                    }
                }
                return playerIndex; // 0 = Weiß, 1 = Schwarz
            }
        }
        return 0;
    }

    static void gameLoop(int myPlayer) throws Exception {
        KI ki = new KI();
        IterativeTiefensuche suche = new IterativeTiefensuche(ki);
        SpielZustand zustand = new SpielZustand();
        SpielRegeln regeln = new SpielRegeln();

        // Weiß = false in SpielZustand (weissAmZug startet mit false = Schwarz fängt an)
        // myPlayer 0 = Weiß, 1 = Schwarz

        String line;
        while ((line = in.readLine()) != null) {
            System.out.println("<< " + line);

            if (line.startsWith("time")) {
                // Wir sind dran
                double remaining = Double.parseDouble(line.substring(5).trim());
                zeitLimitMs = Math.max(500, (long)(remaining * 1000) - 500);

                boolean weissAmZug = zustand.isWeissAmZug();

                Zug zug = suche.search(
                        zustand.getSpielfeld(),
                        weissAmZug,
                        zeitLimitMs,
                        cutOff, true, false, false, false, false
                );

                if (zug == null) {
                    System.out.println("KI kann nicht ziehen!");
                    break;
                }

                String moveStr = zug.vonReihe + "," + zug.vonSpalte + ","
                        + zug.zuReihe  + "," + zug.zuSpalte;
                send("move " + moveStr);

                zustand.applyMove(zug, regeln);
                System.out.println(zustand.getSpielfeld());

            } else if (line.startsWith("move")) {
                // Gegnerzug
                String[] parts = line.substring(5).split(",");
                int vr = Integer.parseInt(parts[0].trim());
                int vs = Integer.parseInt(parts[1].trim());
                int zr = Integer.parseInt(parts[2].trim());
                int zs = Integer.parseInt(parts[3].trim());
                Zug gegnerZug = new Zug(vr, vs, zr, zs);
                zustand.applyMove(gegnerZug, regeln);
                System.out.println("Gegner zog: " + gegnerZug);
                System.out.println(zustand.getSpielfeld());
                send("ok"); // ← Bestätigung an Server

            } else if (line.equals("over") || line.contains("gewonnen") || line.contains("end")) {
                System.out.println("Spiel beendet: " + line);
                break;
            }
        }
    }

    static void send(String msg) {
        System.out.println(">> " + msg);
        out.println(msg);
    }

    static void expect(String expected) throws Exception {
        String line = in.readLine();
        System.out.println("<< " + line);
        if (line == null || !line.equals(expected)) {
            throw new RuntimeException("Erwartet: " + expected + ", bekommen: " + line);
        }
    }
}*/

import java.io.*;
import java.net.*;

public class GameClient2 {

    static PrintWriter out;
    static BufferedReader in;
    static long zeitLimitMs = 5000;
    static boolean cutOff = true;

    public static void main(String[] args) throws Exception {
        String host      = args.length > 0 ? args[0] : "127.0.0.1";
        int    port      = args.length > 1 ? Integer.parseInt(args[1]) : 5000;

        Socket socket = new Socket(host, port);
        out = new PrintWriter(socket.getOutputStream(), true);
        in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));

        // Handshake
        send("gspy");
        expect("ok");

        // Registrieren & einloggen
        send("register");
        String token = in.readLine();
        System.out.println("Token: " + token);
        send("login " + token);
        expect("ok");

        // Lobby "Moin" erstellen (Python-Gruppe joined diese)
        /*send("create Moin");
        expect("ok");
        send("set game.type tablut");
        expect("ok");
        send("set min_players 2");
        expect("ok");
        send("set max_players 2");
        expect("ok");*/

        send("join KIko2");
        expect("ok");
        System.out.println("lobby beigetreten ... warte auf spielstart");
        // Warten bis Python-Client beigetreten ist
        waitForPlayers(2);

        send("start");
        expect("queued");

        // Warten auf Spielkonfiguration
        waitForConfig();

        // Spielschleife
        gameLoop();

        socket.close();
    }

    static void waitForPlayers(int needed) throws Exception {
        while (true) {
            send("ls");
            String response = in.readLine();
            System.out.println("Spieler in Lobby: " + response);
            long count = 0;
            if (!response.equals("[]")) {
                count = response.chars().filter(c -> c == ',').count() + 1;
            }
            if (count >= needed) return;
            System.out.println("Warte auf Spieler (" + count + "/" + needed + ")...");
            Thread.sleep(2000);
        }
    }

    static void waitForConfig() throws Exception {
        String line;
        while ((line = in.readLine()) != null) {
            System.out.println("<< " + line);
            if (line.equals("config")) {
                while ((line = in.readLine()) != null) {
                    System.out.println("<< " + line);
                    if (line.equals("ok")) {
                        send("ok");
                        return;
                    }
                }
            }
        }
    }

    static void gameLoop() throws Exception {
        // Hier nutzen wir jetzt deine echten Projektklassen!
        Board board = Board.initialBoard();
        int startPlayer = Piece.BLACK; // Laut eurem Code startet Schwarz standardmäßig
        GameState gameState = new GameState(board, startPlayer);

        String line;
        while ((line = in.readLine()) != null) {
            System.out.println("<< " + line);

            // FALL 1: Wir sind dran
            if (line.startsWith("time")) {
                double remaining = Double.parseDouble(line.substring(5).trim());
                zeitLimitMs = Math.max(500, (long)(remaining * 1000) - 500);

                System.out.println("KI denkt nach (" + zeitLimitMs + " ms)...");

                // Aufruf eurer echten Iterative-Deepening-Klasse mit Alpha-Beta
                Zug zug = IterativeDeepening.searchAlphaBeta(gameState, zeitLimitMs);

                if (zug == null) {
                    System.out.println("Kritischer Fehler: KI hat keinen gültigen Zug gefunden!");
                    break;
                }

                // Zug an den Server senden (Nutzt fromRow, fromCol, toRow, toCol)
                String moveStr = zug.fromRow + "," + zug.fromCol + "," + zug.toRow  + "," + zug.toCol;
                send("move " + moveStr);

                // Zug lokal spiegeln
                gameState.makeMove(zug);
                System.out.println("Mein Zug ausgeführt: " + moveStr);
                gameState.getBoard().printBoard();

                // FALL 2: Der Gegner hat gezogen
            } else if (line.startsWith("move")) {
                String[] parts = line.substring(5).split(",");
                int vr = Integer.parseInt(parts[0].trim());
                int vs = Integer.parseInt(parts[1].trim());
                int zr = Integer.parseInt(parts[2].trim());
                int zs = Integer.parseInt(parts[3].trim());

                Zug gegnerZug = new Zug(vr, vs, zr, zs);

                // Gegnerzug lokal auf unserem Board nachziehen
                gameState.makeMove(gegnerZug);
                System.out.println("Gegner zog: (" + vr + "," + vs + ") -> (" + zr + "," + zs + ")");
                gameState.getBoard().printBoard();

                // Dem Server den Erhalt bestätigen
                send("ok");

                // FALL 3: Das Spiel ist vorbei
            } else if (line.equals("over") || line.contains("end")) {
                System.out.println("Spiel beendet laut Server: " + line);
                break;
            }
        }
    }


    static void send(String msg) {
        System.out.println(">> " + msg);
        out.println(msg);
    }

    static void expect(String expected) throws Exception {
        String line = in.readLine();
        System.out.println("<< " + line);
        if (line == null || !line.equals(expected)) {
            throw new RuntimeException("Erwartet: " + expected + ", bekommen: " + line);
        }
    }
}