package credit;

import org.drools.model.codegen.ExecutableModelProject;
import org.kie.api.KieServices;
import org.kie.api.builder.KieBuilder;
import org.kie.api.builder.KieFileSystem;
import org.kie.api.builder.Message;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;

/**
 * Uruchamia SILNIK WNIOSKUJACY (Drools).
 * Odpowiada za: utworzenie sesji, zaladowanie regul,
 * przekazanie obiektow do silnika i wykonanie fireAllRules().
 *
 * Uwaga: w tej klasie NIE MA zadnej logiki biznesowej (zadnych if-else
 * dotyczacych klienta). Cala wiedza ekspercka jest w pliku credit-rules.drl.
 */
public class DecisionService {

    private KieContainer kieContainer;

    public DecisionService() {
        KieServices kieServices = KieServices.Factory.get();

        // 1. Wczytanie konfiguracji (kmodule.xml) i bazy wiedzy (plik .drl) z projektu
        KieFileSystem files = kieServices.newKieFileSystem();
        files.write("src/main/resources/META-INF/kmodule.xml",
                kieServices.getResources().newClassPathResource("META-INF/kmodule.xml"));
        files.write("src/main/resources/rules/credit-rules.drl",
                kieServices.getResources().newClassPathResource("rules/credit-rules.drl"));

        // 2. Kompilacja regul.
        //    ExecutableModelProject = kompilator regul dostepny w bibliotece drools-engine.
        //    Dzieki temu reguly dzialaja zarowno z Mavena, jak i po uruchomieniu z IDE.
        KieBuilder builder = kieServices.newKieBuilder(files);
        builder.buildAll(ExecutableModelProject.class);

        // 3. Jesli w regulach jest blad - zatrzymujemy program z czytelnym komunikatem
        if (builder.getResults().hasMessages(Message.Level.ERROR)) {
            throw new RuntimeException("Bledy w pliku regul:\n" + builder.getResults().getMessages());
        }

        kieContainer = kieServices.newKieContainer(kieServices.getRepository().getDefaultReleaseId());
    }

    public CreditDecision evaluate(Client client) {
        CreditDecision decision = new CreditDecision();

        // 1. Utworzenie sesji (nazwa sesji pochodzi z kmodule.xml)
        KieSession session = kieContainer.newKieSession("creditKSession");

        try {
            // 2. Przekazanie faktow do silnika
            session.insert(client);
            session.insert(decision);

            // 3. Wnioskowanie - silnik uruchamia wszystkie pasujace reguly
            session.fireAllRules();
        } finally {
            // 4. Zamkniecie sesji (zwolnienie pamieci)
            session.dispose();
        }

        return decision;
    }
}
