import java.io.*;
import java.net.Socket;

public class GameClient {

    /*
     * Fuer eure Gruppe:
     * - Gameserver laeuft lokal auf deinem Laptop: localhost:8000
     * - bore laeuft zusaetzlich fuer die andere Gruppe: bore.pub:<bore-port>
     *
     * Eure IntelliJ Program arguments:
     *   8000 TeamPink DEIN_TOKEN create lobby1
     *
     * Falls noch kein Token vorhanden:
     *   8000 TeamPink - create lobby1
     *
     * Andere Gruppe:
     *   bore.pub <bore-port> join lobby1
     */

    private static final String HOST = "127.0.0.1";
    private static final long TIME_BUFFER_MS = 500;

    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;

    private GameState gameState;
    private int myPlayer = -1;
    private double remainingSeconds = 60.0;

    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            printUsage();
            return;
        }

        int port = Integer.parseInt(args[0]);
        String username = args[1];
        String token = args[2].equals("-") ? null : args[2];
        String action = args[3].toLowerCase();
        String lobbyName = args.length >= 5 ? args[4] : "tablut";

        if (!action.equals("create") && !action.equals("join")) {
            System.out.println("Fehler: action muss create oder join sein.");
            printUsage();
            return;
        }

        GameClient client = new GameClient(HOST, port);
        client.run(username, token, action, lobbyName);
    }

    private static void printUsage() {
        System.out.println("Verwendung:");
        System.out.println("  java GameClient <port> <username> <token|-> <create|join> [lobby]");
        System.out.println();
        System.out.println("Beispiele:");
        System.out.println("  java GameClient 8000 TeamPink - create lobby1");
        System.out.println("  java GameClient 8000 TeamPink DEIN_TOKEN create lobby1");
        System.out.println();
        System.out.println("Server-IP ist fest im Code gesetzt: " + HOST);
    }

    public GameClient(String host, int port) throws IOException {
        System.out.println("Verbinde mit " + host + ":" + port);
        socket = new Socket(host, port);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
        System.out.println("Verbunden.");
    }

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
            System.out.println("Neuer Token: " + token);
            System.out.println("Diesen Token speichern und beim naechsten Start benutzen.");

            send("login " + token);
            expectOk("Login");
        } else {
            send("login " + token);
            expectOk("Login");
        }

        return token;
    }

    private void enterLobby(String action, String lobbyName) throws IOException {
        send(action + " " + lobbyName);
        expectOk(action + " lobby");

        if (action.equals("create")) {
            sendAndExpectOk("set game.type tablut");
            sendAndExpectOk("set scheduler random");
            sendAndExpectOk("set min_players 2");
            sendAndExpectOk("set max_players 2");

            System.out.println("Lobby erstellt. Warte auf zweiten Spieler...");
            waitForPlayers(2);

            send("start");
            String startResponse = recv();

            if (!startResponse.equals("ok") && !startResponse.equals("queued")) {
                throw new IOException("start fehlgeschlagen: " + startResponse);
            }
        } else {
            System.out.println("Lobby beigetreten. Warte auf Spielstart...");
        }
    }

    private void waitForPlayers(int needed) throws IOException {
        while (true) {
            send("ls");
            String response = recv();
            int count = countListElements(response);

            System.out.println("Spieler: " + response + " (" + count + "/" + needed + ")");

            if (count >= needed) {
                return;
            }

            sleep(2000);
        }
    }

    private int countListElements(String text) {
        text = text.trim();

        if (text.equals("[]") || text.isEmpty()) {
            return 0;
        }

        return text.split(",").length;
    }

    private void waitForGameStart() throws IOException {
        while (true) {
            String msg = recv();

            if (msg.equals("config")) {
                readConfig();
                send("ok");

                if (myPlayer == -1) {
                    myPlayer = Piece.BLACK;
                }

                gameState = new GameState(Board.initialBoard(), Piece.BLACK);

                System.out.println("Spiel startet. Ich spiele: " + playerName(myPlayer));
                gameState.getBoard().printBoard();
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

            if (cfg.startsWith("set player ") || cfg.startsWith("set role ") || cfg.startsWith("set side ")) {
                String value = lastWord(cfg).toLowerCase();

                if (value.equals("white") || value.equals("w") || value.equals("0")) {
                    myPlayer = Piece.WHITE;
                } else if (value.equals("black") || value.equals("b") || value.equals("1")) {
                    myPlayer = Piece.BLACK;
                }
            }

            if (cfg.startsWith("set player_index ") || cfg.startsWith("set index ")) {
                playerIndex = parseInt(lastWord(cfg), playerIndex);
            }

            if (cfg.startsWith("set time_account ") || cfg.startsWith("set game.time_account ")) {
                remainingSeconds = parseDouble(lastWord(cfg), remainingSeconds);
            }
        }

        if (myPlayer == -1 && playerIndex != -1) {
            myPlayer = (playerIndex == 0) ? Piece.WHITE : Piece.BLACK;
        }
    }

    private void playGame() throws IOException {
        while (!gameState.isTerminal()) {
            if (gameState.getCurrentPlayer() == myPlayer) {
                makeOwnMove();
            } else {
                readOpponentMove();
            }
        }

        printResult();
    }

    private void makeOwnMove() throws IOException {
        long thinkTimeMs = Math.max(500, (long) (remainingSeconds * 1000) - TIME_BUFFER_MS);

        System.out.println("Meine Runde (" + playerName(myPlayer) + "). KI denkt...");
        Zug move = IterativeDeepening.searchAlphaBeta(gameState, thinkTimeMs);

        if (move == null) {
            throw new IOException("KI hat keinen gueltigen Zug gefunden.");
        }

        gameState.makeMove(move);
        gameState.getBoard().printBoard();

        System.out.println("Mein Zug: " + moveToString(move)
                + " | Tiefe: " + IterativeDeepening.lastCompletedDepth
                + " | Knoten: " + IterativeDeepening.lastNodes);

        send("move " + move.fromRow + "," + move.fromCol + "," + move.toRow + "," + move.toCol);

        String answer = recv();

        if (answer.startsWith("time ")) {
            remainingSeconds = parseDouble(answer.substring(5).trim(), remainingSeconds);
            System.out.println("Restzeit: " + remainingSeconds + " s");
        } else if (answer.equals("over")) {
            System.out.println("Server meldet: Spiel vorbei.");
        } else if (answer.startsWith("err")) {
            throw new IOException("Server lehnt Zug ab: " + answer);
        } else {
            System.out.println("Unerwartete Serverantwort nach eigenem Zug: " + answer);
        }
    }

    private void readOpponentMove() throws IOException {
        System.out.println("Warte auf Gegnerzug...");
        String msg = recv();

        if (msg.equals("over")) {
            System.out.println("Server meldet: Spiel vorbei.");
            return;
        }

        if (!msg.startsWith("move ")) {
            System.out.println("Ignoriere Nachricht: " + msg);
            return;
        }

        Zug move = parseMove(msg.substring(5));
        gameState.makeMove(move);
        gameState.getBoard().printBoard();

        System.out.println("Gegnerzug: " + moveToString(move));
        send("ok");
    }

    private Zug parseMove(String text) throws IOException {
        String[] parts = text.trim().split(",");

        if (parts.length != 4) {
            throw new IOException("Ungueltiges Zugformat: " + text);
        }

        int fr = Integer.parseInt(parts[0].trim());
        int fc = Integer.parseInt(parts[1].trim());
        int tr = Integer.parseInt(parts[2].trim());
        int tc = Integer.parseInt(parts[3].trim());

        return new Zug(fr, fc, tr, tc);
    }

    private void sendAndExpectOk(String msg) throws IOException {
        send(msg);
        expectOk(msg);
    }

    private void expectOk(String context) throws IOException {
        String answer = recv();

        if (!answer.equals("ok")) {
            throw new IOException(context + " fehlgeschlagen: " + answer);
        }
    }

    private void send(String msg) {
        System.out.println("> " + msg);
        out.println(msg);
    }

    private String recv() throws IOException {
        String msg = in.readLine();

        if (msg == null) {
            throw new IOException("Verbindung wurde geschlossen.");
        }

        System.out.println("< " + msg);
        return msg.trim();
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
        return "(" + z.fromRow + "," + z.fromCol + ") -> (" + z.toRow + "," + z.toCol + ")";
    }

    private static String playerName(int player) {
        return player == Piece.WHITE ? "Weiss" : "Schwarz";
    }

    private void printResult() {
        if (gameState.whiteWins()) {
            System.out.println(myPlayer == Piece.WHITE ? "Gewonnen." : "Verloren.");
        } else if (gameState.blackWins()) {
            System.out.println(myPlayer == Piece.BLACK ? "Gewonnen." : "Verloren.");
        } else {
            System.out.println("Spiel beendet.");
        }
    }
}
