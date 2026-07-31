public class PST {
    // PST für weiße Soldaten (nach deinem Bild)
    public static final int[][] pst_white = {
            { 0, 5, 2, 2, 2, 2, 2, 5, 0 },
            { 5, 3, 1, 1, 1, 1, 1, 3, 5 },
            { 2, 1, 0, 0, 0, 0, 0, 1, 2 },
            { 2, 1, 0,-1,-2,-1, 0, 1, 2 },
            { 2, 1, 0,-2, 0,-2, 0, 1, 2 },
            { 2, 1, 0,-1,-2,-1, 0, 1, 2 },
            { 2, 1, 0, 0, 0, 0, 0, 1, 2 },
            { 5, 3, 1, 1, 1, 1, 1, 3, 5 },
            { 0, 5, 2, 2, 2, 2, 2, 5, 0 }
    };

    // Für den König nutzt du eine andere Tabelle (die mit den 99ern in den Ecken)
    public static final int[][] pst_king = {
            {1000,  3,  3,  3,  3,  3,  3,  3, 1000}, // Reihe 9 (Oben)
            { 3, -1, -1, -1, -1, -1, -1, -1,  3 }, // Reihe 8
            { 3, -1, -1, -1, -1, -1, -1, -1,  3 }, // Reihe 7
            { 3, -1, -1, -1,  1, -1, -1, -1,  3 }, // Reihe 6
            { 3, -1, -1,  1,  2,  1, -1, -1,  3 }, // Reihe 5 (Thron in der Mitte)
            { 3, -1, -1, -1,  1, -1, -1, -1,  3 }, // Reihe 4
            { 3, -1, -1, -1, -1, -1, -1, -1,  3 }, // Reihe 3
            { 3, -1, -1, -1, -1, -1, -1, -1,  3 }, // Reihe 2
            {1000, 3,  3,  3,  3,  3,  3,  3, 1000}  // Reihe 1 (Unten)
    };

    public static final int[][] pst_black = {
            { 0, 10,  4,  2,  1,  2,  4, 10,  0 }, // Reihe 9
            {10,  6,  5,  3,  3,  3,  5,  6, 10 }, // Reihe 8
            { 4,  5,  4,  4,  4,  4,  4,  5,  4 }, // Reihe 7
            { 2,  3,  4,  5,  6,  5,  4,  3,  2 }, // Reihe 6
            { 1,  3,  4,  6,  0,  6,  4,  3,  1 }, // Reihe 5 (Zentrum/Thron)
            { 2,  3,  4,  5,  6,  5,  4,  3,  2 }, // Reihe 4
            { 4,  5,  4,  4,  4,  4,  4,  5,  4 }, // Reihe 3
            {10,  6,  5,  3,  3,  3,  5,  6, 10 }, // Reihe 2
            { 0, 10,  4,  2,  1,  2,  4, 10,  0 }  // Reihe 1
    };

}
