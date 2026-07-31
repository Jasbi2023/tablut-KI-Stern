package client;

import KI.IterativeDeepening;
import tablut.Board;
import tablut.GameState;
import tablut.Piece;
import tablut.Zug;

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
