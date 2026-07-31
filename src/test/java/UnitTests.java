import fen.TablutFEN;
import org.junit.jupiter.api.Test;
import spielregeln.Zuggenerator;
import tablut.Board;
import tablut.Piece;

import static org.junit.jupiter.api.Assertions.*;

public class UnitTests {

    @Test
    void testGruppeA1(){
        Board b = TablutFEN.fromFEN("x7x/9/9/9/9/9/3s5/1k7/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b, Piece.WHITE).size();
        assertEquals(16,zuege);
    }

    @Test
    void testGruppeA2(){
        Board b = TablutFEN.fromFEN("x7x/9/9/2s6/2w1k4/s8/9/9/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.BLACK).size();
        assertEquals(25,zuege);
    }

    @Test
    void testGruppeAC1(){
        Board b = TablutFEN.fromFEN("x7x/9/7k1/9/3s5/9/9/9/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.BLACK).size();
        assertEquals(15,zuege);
    }

    @Test
    void testGruppeAC2(){
        Board b = TablutFEN.fromFEN("x7x/4s4/k8/4w4/9/9/4s4/9/x7x ");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.BLACK).size();
        assertEquals(21,zuege);
    }


    @Test
    void testGruppeAJ1(){
        Board b = TablutFEN.fromFEN("x7x/s2s5/9/5ww2/9/1s7/1ks6/5w3/x6sx");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.WHITE).size();
        assertEquals(36,zuege);
    }

    @Test
    void testGruppeAJ2(){
        Board b = TablutFEN.fromFEN("xs6x/9/5s3/9/9/9/3w5/2k5s/xs2s3x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.BLACK).size();
        assertEquals(61,zuege);
    }

    @Test
    void testGruppeB41(){
        Board b = TablutFEN.fromFEN("x7x/4s4/3wsw3/2w1s1w2/3sks3/2w3w2/3wsw3/4s4/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.BLACK).size();
        assertEquals(31,zuege); //fehler bei der Gruppe -> nachschauen verifiziert
    }

    @Test
    void testGruppeB42(){
        Board b = TablutFEN.fromFEN("x7x/2s3s2/3w1w3/4k4/3w1w3/2s3s2/9/4w4/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.WHITE).size();
        assertEquals(54,zuege); //fehler bei der Gruppe -> nachschauen verifiziert
    }
    @Test
    void testGruppeF1(){
        Board b = TablutFEN.fromFEN("x3s3x/9/9/4w4/3sks3/4s4/9/9/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.BLACK).size();
        assertEquals(41,zuege);
    }

    @Test
    void testGruppeK1(){
        Board b = TablutFEN.fromFEN("x7x/4ws3/9/4s4/3skw2s/4ss3/9/9/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.WHITE).size();
        assertEquals(10,zuege);
    }

    @Test
    void testGruppeK2(){
        Board b = TablutFEN.fromFEN("x6sx/w8/9/9/9/k8/9/1s7/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.BLACK).size();
        assertEquals(30,zuege);
    }

    @Test
    void testGruppeQ1(){
        Board b = TablutFEN.fromFEN("x7x/9/9/9/4t4/9/5wwww/5wwkw/4wsw1s");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.BLACK).size();
        assertEquals(1,zuege);
    }

    @Test
    void testGruppeT2(){
        Board b = TablutFEN.fromFEN("xw5sx/4k4/s7s/s7s/9/3w5/sws6/9/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.WHITE).size();
        assertEquals(48,zuege);
    }

    @Test
    void testGruppeU1(){
        Board b = TablutFEN.fromFEN("x2ss3x/2s6/4w4/s3ws2s/s2w2w1s/1w1w1s3/3w3s1/1sk3w2/x1s3s1x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.WHITE).size();
        assertEquals(63,zuege);
    }

    @Test
    void testGruppeU2(){
        Board b = TablutFEN.fromFEN("x3ss2x/6s2/3s1w3/2s1wks2/2sw1s3/1sw1w1s2/2swws2s/4s4/x2ss3x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.BLACK).size();
        assertEquals(88,zuege);
    }

    @Test
    void testGruppeV1(){
        Board b = TablutFEN.fromFEN("x7x/2w2s3/2kws1s2/2w6/9/9/5w3/9/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.BLACK).size();
        assertEquals(29,zuege);
    }

    @Test
    void testGruppeV2(){
        Board b = TablutFEN.fromFEN("x2w4x/3s5/1sk2s3/w2s5/9/9/9/9/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.WHITE).size();
        assertEquals(24,zuege);
    }

    @Test
    void testGruppeW2(){
        Board b = TablutFEN.fromFEN("x7x/9/9/2w6/9/9/8k/ws7/x1s5x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.WHITE).size();
        assertEquals(35,zuege);  //fehler bei der Gruppe -> nachschauen verifiziert
    }

    @Test
    void testGruppeX(){
        Board b = TablutFEN.fromFEN("x7x/2s3s2/3w1w3/4k4/3w1w3/2s3s2/9/4w4/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.WHITE).size();
        assertEquals(54,zuege); //fehler bei der Gruppe -> nachschauen verifiziert
    }

    @Test
    void testGruppeX1(){
        Board b = TablutFEN.fromFEN("x3ss2x/3ss3s/4w4/s3w4/sswwkwwss/s3w3s/6w2/4s4/x2sss2x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.WHITE).size();
        assertEquals(57,zuege);
    }

    @Test
    void testGruppeX2(){
        Board b = TablutFEN.fromFEN("x3ssw1x/3ss3s/4w4/ss2w4/s1wwkw1ss/s3w3s/2w6/7s1/x2sss2x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.WHITE).size();
        assertEquals(60,zuege); //fehler bei der Gruppe -> nachschauen verifiziert
    }

    @Test
    void testGruppeZ1(){
        Board b = TablutFEN.fromFEN("x2ss3x/4s4/5w3/s1w1ws2s/ss1wkw1ws/4w3s/5w3/4s4/x2ss3x ");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.WHITE).size();
        assertEquals(59,zuege);
    }

    @Test
    void testGruppeZ2(){
        Board b = TablutFEN.fromFEN("x2sss2x/9/3w5/8s/ss7/s1w1ww3/4w3s/4skws1/x4ss1x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.BLACK).size();
        assertEquals(69,zuege);
    }

    /*
    @Test
    void testGruppeAD1(){
        Board b = TablutFEN.fromFEN("x6kx/6s1s/2w3s2/9/3st4/9/1s1s5/9/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.WHITE).size();
        assertEquals(29,zuege);
    }

    @Test
    void testGruppeAD2(){
        Board b = TablutFEN.fromFEN("x6kx/6s1s/2w3s2/9/3st4/9/1s1s5/9/x7x");
        Zuggenerator gen = new Zuggenerator();
        int zuege = gen.generateMoves(b,Piece.BLACK).size();
        assertEquals(57,zuege);
    }

     */
}
