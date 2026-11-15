package credit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Testy jednostkowe systemu ekspertowego.
 * Kazdy test tworzy klienta, uruchamia reguly i sprawdza wynik.
 */
public class DecisionServiceTest {

    private DecisionService service = new DecisionService();

    @Test
    public void idealnyKlientDostajeKredyt() {
        Client client = new Client("Idealny", 35, 12000, Client.UMOWA_O_PRACE, 0, 0, 20);

        CreditDecision decision = service.evaluate(client);

        // 20 (brak opoznien) + 15 (niskie zadluzenie) + 25 (wysoki dochod) + 10 (stabilny profil)
        // + 15 (umowa o prace) + 10 (brak kredytow) + 10 (wiek) = 105
        assertEquals(105, decision.getScore());
        assertEquals(CreditDecision.APPROVED, decision.getDecision());
    }

    @Test
    public void klientPosredniTrafiaDoAnalityka() {
        Client client = new Client("Posredni", 42, 6000, Client.DZIALALNOSC, 2, 1, 25);

        CreditDecision decision = service.evaluate(client);

        // -10 + 15 + 15 + 5 + 10 = 35
        assertEquals(35, decision.getScore());
        assertEquals(CreditDecision.MANUAL_REVIEW, decision.getDecision());
    }

    @Test
    public void ryzykownyKlientJestOdrzucany() {
        Client client = new Client("Ryzykowny", 23, 2500, Client.UMOWA_ZLECENIE, 3, 4, 60);

        CreditDecision decision = service.evaluate(client);

        assertTrue(decision.getScore() < 20);
        assertEquals(CreditDecision.REJECTED, decision.getDecision());
        assertFalse(decision.isVetoed());
    }

    @Test
    public void vetoDlaNiepelnoletniego() {
        Client client = new Client("Nastolatek", 16, 1500, Client.UMOWA_ZLECENIE, 0, 0, 0);

        CreditDecision decision = service.evaluate(client);

        assertTrue(decision.isVetoed());
        assertEquals(CreditDecision.REJECTED, decision.getDecision());
        // Po veto zadna regula punktowa nie powinna sie wykonac
        assertEquals(0, decision.getScore());
    }

    @Test
    public void vetoDlaPonad12Opoznien() {
        // Klient ma bardzo dobre pozostale cechy, ale veto i tak go odrzuca
        Client client = new Client("Dluznik", 30, 20000, Client.UMOWA_O_PRACE, 0, 13, 10);

        CreditDecision decision = service.evaluate(client);

        assertTrue(decision.isVetoed());
        assertEquals(CreditDecision.REJECTED, decision.getDecision());
        assertEquals(0, decision.getScore());
    }

    @Test
    public void vetoDlaZadluzeniaPowyzej95() {
        Client client = new Client("Zadluzony", 40, 9000, Client.UMOWA_O_PRACE, 2, 0, 96);

        CreditDecision decision = service.evaluate(client);

        assertTrue(decision.isVetoed());
        assertEquals(CreditDecision.REJECTED, decision.getDecision());
    }

    @Test
    public void vetoDlaBrakuDochodu() {
        Client client = new Client("Bez dochodu", 40, 0, Client.BEZROBOTNY, 0, 0, 0);

        CreditDecision decision = service.evaluate(client);

        assertTrue(decision.isVetoed());
        assertEquals(CreditDecision.REJECTED, decision.getDecision());
    }

    @Test
    public void wysokiDochodNieRekompensujeOpoznien() {
        // Konflikt regul: wysoki dochod (+25) kontra czeste opoznienia (-30) i regula konfliktowa (-20)
        Client client = new Client("Konflikt", 45, 15000, Client.UMOWA_O_PRACE, 1, 5, 35);

        CreditDecision decision = service.evaluate(client);

        // -30 - 20 - 5 + 25 + 15 + 10 = -5
        assertEquals(-5, decision.getScore());
        assertEquals(CreditDecision.REJECTED, decision.getDecision());
    }

    @Test
    public void wynikRownyProgowiDajeAkceptacje() {
        Client client = new Client("Emeryt", 67, 4000, Client.EMERYTURA, 0, 0, 10);

        CreditDecision decision = service.evaluate(client);

        // 20 + 15 + 5 + 10 + 10 = 60 -> dokladnie prog APPROVED
        assertEquals(60, decision.getScore());
        assertEquals(CreditDecision.APPROVED, decision.getDecision());
    }

    @Test
    public void uzasadnienieZawieraUruchomioneReguly() {
        Client client = new Client("Idealny", 35, 12000, Client.UMOWA_O_PRACE, 0, 0, 20);

        CreditDecision decision = service.evaluate(client);

        // 7 regul punktowych + 1 regula decyzyjna
        assertEquals(8, decision.getLog().size());
        assertTrue(decision.getReason().length() > 0);
    }

    @Test
    public void kazdyKlientDostajeDokladnieJednaDecyzje() {
        Client client = new Client("Ktokolwiek", 50, 3500, Client.UMOWA_ZLECENIE, 1, 2, 45);

        CreditDecision decision = service.evaluate(client);

        String d = decision.getDecision();
        assertTrue(d.equals(CreditDecision.APPROVED)
                || d.equals(CreditDecision.MANUAL_REVIEW)
                || d.equals(CreditDecision.REJECTED));
    }
}
