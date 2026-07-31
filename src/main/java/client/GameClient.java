package client;

import KI.IterativeDeepening;
import spielregeln.SchlagRegeln;
import tablut.Board;
import tablut.GameState;
import tablut.Piece;
import tablut.Zug;

import java.io.*;
import java.net.Socket;

public class GameClient {

    private static final long MAX_MOVE_TIME_MS = 5000;
    private static final long TIME_BUFFER_MS   = 500;

    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;

    /*
     * serverBoard ist unser lokales Brett.
     * Es wird immer mit den Server-Zügen synchron gehalten.
     */
    private Board serverBoard;

    /*
     * Tablut: Schwarz beginnt.
     * Diese Variable sagt, welche Farbe laut Zugreihenfolge gerade dran ist.
     */
    private boolean schwarzAmZug = true;

    /*
     * myPlayer bleibt am Anfang unbekannt.
     * Wichtig: NICHT direkt auf Schwarz setzen.
     * Sonst denken beide Clients, sie seien Schwarz.
     */
    private int myPlayer = -1;

    private double restZeitSek = 3000.0;

    private final SchlagRegeln schlagRegeln = new SchlagRegeln();

    // ---------------------------------------------------------------
    // main
    // ---------------------------------------------------------------
    public static void main(String[] args) throws Exception {
        if (args.length < 5) {
            printUsage();
            return;
        }

        String host      = args[0];
        int port         = Integer.parseInt(args[1]);
        String username  = args[2];
        String token     = args[3].equals("-") ? null : args[3];
        String action    = args[4].toLowerCase();
        String lobbyName = args.length >= 6 ? args[5] : "tablut";

        if (!action.equals("create") && !action.equals("join")) {
            System.out.println("Fehler: action muss 'create' oder 'join' sein.");
            printUsage();
            return;
        }

        new GameClient(host, port).run(username, token, action, lobbyName);
    }

    private static void printUsage() {
        System.out.println("Verwendung:");
        System.out.println("  java GameClient <host> <port> <username> <token|-> <create|join> [lobby]");
        System.out.println();
        System.out.println("Beispiele:");
        System.out.println("  java GameClient bore.pub 31742 TeamA - join 14");
        System.out.println("  java GameClient bore.pub 31742 TeamB - create 14");
    }

    // ---------------------------------------------------------------
    // Konstruktor
    // ---------------------------------------------------------------
    public GameClient(String host, int port) throws IOException {
        System.out.println("Verbinde mit " + host + ":" + port + " ...");
        socket = new Socket(host, port);
        in     = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out    = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
        System.out.println("Verbunden.");
    }

    // ---------------------------------------------------------------
    // Protokoll-Ablauf
    // ---------------------------------------------------------------
    private void run(String username, String token, String action, String lobbyName) throws IOException {
        handshake();
        token = authenticate(token);
        enterLobby(action, lobbyName);
        waitForGameStart();
        playGame();
        socket.close();
    }

    private void handshake() throws IOException {
        send("gspy");
        expectOk("Handshake");
    }

    private String authenticate(String token) throws IOException {
        if (token == null) {
            send("register");
            token = recv();
            System.out.println("==> Neuer Token: " + token);
            System.out.println("    Diesen Token speichern und beim nächsten Start benutzen!");
        }

        send("login " + token);
        expectOk("Login");

        return token;
    }

    private void enterLobby(String action, String lobbyName) throws IOException {
        send(action + " " + lobbyName);
        expectOk(action + " lobby");

        if (action.equals("create")) {
            sendAndExpectOk("set game.type tablut");
            sendAndExpectOk("set scheduler random");
            sendAndExpectOk("set game.time_account 60.0");
            sendAndExpectOk("set min_players 2");
            sendAndExpectOk("set max_players 2");

            System.out.println("Lobby erstellt. Warte auf zweiten Spieler...");
            waitForPlayers(2);

            send("start");
            String resp = recv();

            if (!resp.equals("ok") && !resp.equals("queued") && !resp.startsWith("queue")) {
                throw new IOException("start fehlgeschlagen: " + resp);
            }

        } else {
            System.out.println("Lobby beigetreten. Warte auf Spielstart...");
        }
    }

    private void waitForPlayers(int needed) throws IOException {
        while (true) {
            send("ls");
            String resp = recv();
            int count = countList(resp);

            System.out.println("Spieler: " + resp + " (" + count + "/" + needed + ")");

            if (count >= needed) {
                return;
            }

            sleep(2000);
        }
    }

    // ---------------------------------------------------------------
    // Spielstart / Config
    // ---------------------------------------------------------------
    private void waitForGameStart() throws IOException {
        while (true) {
            String msg = recv();

            if (msg.equals("config")) {
                readConfig();
                send("ok");

                /*
                 * Wichtig:
                 * Hier myPlayer NICHT automatisch auf Schwarz setzen.
                 * Die Farbe erkennen wir danach über:
                 * - start  -> Schwarz
                 * - wait   -> Weiß
                 * - move   -> Weiß, falls noch unbekannt
                 */
                serverBoard = Board.initialBoard();
                schwarzAmZug = true;

                System.out.println("Spiel startet. Farbe noch unbekannt.");
                serverBoard.printBoard();
                return;
            }

            if (msg.startsWith("err")) {
                throw new IOException("Serverfehler: " + msg);
            }
        }
    }

    private void readConfig() throws IOException {
        int playerIndex = -1;

        while (true) {
            String cfg = recv();

            if (cfg.equals("ok")) {
                break;
            }

            if (cfg.startsWith("set player") ||
                    cfg.startsWith("set role") ||
                    cfg.startsWith("set side")) {

                String val = lastWord(cfg).toLowerCase();

                if (val.equals("white") || val.equals("w") || val.equals("0")) {
                    myPlayer = Piece.WHITE;
                } else if (val.equals("black") || val.equals("b") || val.equals("1")) {
                    myPlayer = Piece.BLACK;
                }
            }

            if (cfg.startsWith("set player_index") || cfg.startsWith("set index")) {
                playerIndex = parseInt(lastWord(cfg), playerIndex);
            }

            if (cfg.startsWith("set time_account") || cfg.startsWith("set game.time_account")) {
                restZeitSek = parseDouble(lastWord(cfg), restZeitSek);
            }
        }

        /*
         * Nur dann aus playerIndex ableiten, wenn der Server wirklich einen Index sendet.
         * Bei euch kam bisher kein player_index, deshalb bleibt myPlayer erstmal -1.
         */
        if (myPlayer == -1 && playerIndex != -1) {
            myPlayer = (playerIndex == 0) ? Piece.WHITE : Piece.BLACK;
        }
    }

    // ---------------------------------------------------------------
    // Spielschleife
    // ---------------------------------------------------------------
    private void playGame() throws IOException {
        String msg;

        while ((msg = recv()) != null) {

            if (msg.equals("start")) {
                System.out.println("Spiel beginnt!");

                /*
                 * Der Client, der direkt "start" bekommt und den ersten Zug machen soll,
                 * ist Schwarz, weil Schwarz bei Tablut beginnt.
                 */
                if (myPlayer == -1) {
                    myPlayer = Piece.BLACK;
                    System.out.println("Ich spiele: " + playerName(myPlayer));
                }

                if (myPlayer == Piece.BLACK) {
                    makeOwnMove();
                }

            } else if (msg.equals("wait")) {
                /*
                 * Der Client, der zuerst warten muss, ist Weiß.
                 */
                if (myPlayer == -1) {
                    myPlayer = Piece.WHITE;
                    System.out.println("Ich spiele: " + playerName(myPlayer));
                }

                System.out.println("Server signalisiert Wartezustand...");

            } else if (msg.startsWith("time ")) {
                restZeitSek = parseDouble(msg.substring(5).trim(), restZeitSek);
                System.out.println("Restzeit: " + restZeitSek + " s");

            } else if (msg.startsWith("move ")) {
                /*
                 * Wenn der erste echte Zug vom Server kommt, dann hat der Gegner Schwarz gezogen.
                 * Also sind wir Weiß, falls unsere Farbe noch unbekannt ist.
                 */
                if (myPlayer == -1) {
                    myPlayer = Piece.WHITE;
                    System.out.println("Ich spiele: " + playerName(myPlayer));
                }

                Zug serverZug = parseMove(msg.substring(5));

                int werHatGezogen = schwarzAmZug ? Piece.BLACK : Piece.WHITE;

                schlagRegeln.applyMove(serverBoard, serverZug, werHatGezogen);
                schwarzAmZug = !schwarzAmZug;

                serverBoard.printBoard();
                System.out.println("Gezogen wurde: " + moveToString(serverZug));

                /*
                 * Wenn nicht wir gezogen haben, dann sind wir danach dran.
                 */
                if (werHatGezogen != myPlayer) {
                    GameState gameState = new GameState(serverBoard.clone(), myPlayer);

                    if (gameState.isTerminal()) {
                        System.out.println("Spiel vorbei.");
                        return;
                    }

                    makeOwnMove();
                }

            } else if (msg.equals("over")) {
                System.out.println("Spiel vorbei.");
                break;

            } else if (msg.startsWith("err")) {
                throw new IOException("Serverfehler: " + msg);

            } else {
                System.out.println("Ignoriere unbekannte Servernachricht: " + msg);
            }
        }

        printResult();
    }

    // ---------------------------------------------------------------
    // Eigenen Zug berechnen und senden
    // ---------------------------------------------------------------
    private void makeOwnMove() throws IOException {
        long denkZeitMs = Math.min(MAX_MOVE_TIME_MS, (long) (restZeitSek * 1000 / 20));
        denkZeitMs = Math.max(500, denkZeitMs);

        System.out.println("Meine Runde (" + playerName(myPlayer) + "). KI denkt...");

        GameState searchState = new GameState(serverBoard.clone(), myPlayer);
        Zug zug = IterativeDeepening.searchAlphaBeta(searchState, denkZeitMs);

        if (zug == null) {
            System.out.println("Kein Zug gefunden. Ich kann nicht ziehen.");
            return;
        }

        schlagRegeln.applyMove(serverBoard, zug, myPlayer);
        schwarzAmZug = !schwarzAmZug;

        serverBoard.printBoard();
        System.out.println("Mein Zug: " + moveToString(zug));

        // NEU: Zeile,Spalte
        int serverFromRow = 8 - zug.fromRow;
        int serverFromCol = zug.fromCol;
        int serverToRow   = 8 - zug.toRow;
        int serverToCol   = zug.toCol;

        send("move " + serverFromRow + "," + serverFromCol + "," + serverToRow + "," + serverToCol);
    }

    private Zug parseMove(String text) throws IOException {
        String[] parts = text.trim().split(",");

        if (parts.length != 4) {
            throw new IOException("Ungültiges Zugformat: " + text);
        }

        // NEU: Zeile,Spalte vom Server
        int serverFromRow = Integer.parseInt(parts[0].trim());
        int serverFromCol = Integer.parseInt(parts[1].trim());
        int serverToRow   = Integer.parseInt(parts[2].trim());
        int serverToCol   = Integer.parseInt(parts[3].trim());

        int kiFromRow = 8 - serverFromRow;
        int kiFromCol = serverFromCol;
        int kiToRow   = 8 - serverToRow;
        int kiToCol   = serverToCol;

        return new Zug(kiFromRow, kiFromCol, kiToRow, kiToCol);
    }

    // ---------------------------------------------------------------
    // Hilfsmethoden
    // ---------------------------------------------------------------
    private void sendAndExpectOk(String msg) throws IOException {
        send(msg);
        expectOk(msg);
    }

    private void expectOk(String kontext) throws IOException {
        String antwort = recv();

        if (!antwort.equals("ok")) {
            throw new IOException(kontext + " fehlgeschlagen: " + antwort);
        }
    }

    private void send(String msg) {
        System.out.println("> " + msg);
        out.println(msg);
    }

    private String recv() throws IOException {
        String msg = in.readLine();

        if (msg == null) {
            throw new IOException("Verbindung vom Server getrennt.");
        }

        System.out.println("< " + msg);
        return msg.trim();
    }

    private void printResult() {
        if (serverBoard == null) {
            System.out.println("Spiel beendet.");
            return;
        }

        GameState endState = new GameState(serverBoard, myPlayer);

        if (endState.whiteWins()) {
            System.out.println(myPlayer == Piece.WHITE ? "Gewonnen! (Weiß)" : "Verloren. (Weiß hat gewonnen)");
        } else if (endState.blackWins()) {
            System.out.println(myPlayer == Piece.BLACK ? "Gewonnen! (Schwarz)" : "Verloren. (Schwarz hat gewonnen)");
        } else {
            System.out.println("Spiel beendet.");
        }
    }

    private static int countList(String text) {
        text = text.trim();

        if (text.equals("[]") || text.isEmpty()) {
            return 0;
        }

        return text.split(",").length;
    }

    private static String lastWord(String text) {
        text = text.trim();
        return text.substring(text.lastIndexOf(' ') + 1);
    }

    private static int parseInt(String text, int fallback) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static double parseDouble(String text, double fallback) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static String moveToString(Zug z) {
        char fromColChar = (char) ('A' + z.fromCol);
        char toColChar   = (char) ('A' + z.toCol);

        int fromRowDisplay = z.fromRow + 1;
        int toRowDisplay   = z.toRow + 1;

        return "(" + fromColChar + fromRowDisplay + ") -> (" + toColChar + toRowDisplay + ")";
    }

    private static String playerName(int player) {
        if (player == Piece.WHITE) {
            return "WEISS";
        }

        if (player == Piece.BLACK) {
            return "SCHWARZ";
        }

        return "UNBEKANNT";
    }
}
