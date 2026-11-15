package credit;

import java.util.ArrayList;
import java.util.List;

/**
 * Program testowy: tworzy klientow, wywoluje DecisionService
 * i wyswietla wynik razem z uzasadnieniem.
 */
public class Main {

    public static void main(String[] args) {
        DecisionService service = new DecisionService();

        List<Client> clients = new ArrayList<Client>();
        //                    imie                  wiek  dochod  zatrudnienie            kredyty opoznienia zadluzenie%
        clients.add(new Client("Anna Kowalska",        35, 12000, Client.UMOWA_O_PRACE,   0,      0,         20));
        clients.add(new Client("Piotr Nowak",          42,  6000, Client.DZIALALNOSC,     2,      1,         25));
        clients.add(new Client("Marek Wisniewski",     23,  2500, Client.UMOWA_ZLECENIE,  3,      4,         60));
        clients.add(new Client("Jan Zielinski",        16,  1500, Client.UMOWA_ZLECENIE,  0,      0,          0));
        clients.add(new Client("Tomasz Lewandowski",   45, 15000, Client.UMOWA_O_PRACE,   1,      5,         35));
        clients.add(new Client("Krystyna Wojcik",      67,  4000, Client.EMERYTURA,       0,      0,         10));
        clients.add(new Client("Ewa Kaminska",         30,  8000, Client.UMOWA_O_PRACE,   1,     15,         40));

        for (Client client : clients) {
            CreditDecision decision = service.evaluate(client);
            printResult(client, decision);
        }
    }

    private static void printResult(Client client, CreditDecision decision) {
        System.out.println("==============================================================");
        System.out.println("Klient:   " + client);
        System.out.println("--------------------------------------------------------------");
        System.out.println("Uruchomione reguly:");
        for (String entry : decision.getLog().getEntries()) {
            System.out.println("   " + entry);
        }
        System.out.println("--------------------------------------------------------------");
        System.out.println("Wynik scoringowy: " + decision.getScore() + " pkt");
        System.out.println("DECYZJA:          " + decision.getDecision());
        System.out.println("Uzasadnienie:     " + decision.getReason());
        System.out.println();
    }
}
