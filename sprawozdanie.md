# Sprawozdanie: System ekspertowy oceny zdolności kredytowej (Drools)

## 1. Diagram architektury systemu

```
 ┌──────────────────────┐
 │  FAKTY               │   credit.Client          – dane klienta
 │                      │   credit.CreditDecision  – pusty obiekt wyniku
 └──────────┬───────────┘
            │ session.insert(...)
            ▼
 ┌──────────────────────┐
 │  BAZA WIEDZY         │   rules/credit-rules.drl – 34 reguły IF-THEN
 │  (reguły)            │   (ładowane przez META-INF/kmodule.xml)
 └──────────┬───────────┘
            │
            ▼
 ┌──────────────────────┐
 │  SILNIK WNIOSKUJĄCY  │   Drools (KieSession), uruchamiany w
 │                      │   credit.DecisionService → fireAllRules()
 └──────────┬───────────┘
            │ reguły zmieniają obiekt CreditDecision
            ▼
 ┌──────────────────────┐
 │  DECYZJA             │   CreditDecision: wynik, decyzja, uzasadnienie
 │  + UZASADNIENIE      │   RuleExecutionLog: lista uruchomionych reguł
 └──────────────────────┘
```

Kolejność działania programu (`Main` → `DecisionService`):
utworzenie klienta → utworzenie sesji Drools → `insert(client)`, `insert(decision)` → `fireAllRules()` → odczyt wyniku → wydruk.

## 2. Rola elementów systemu ekspertowego (Etap 1)

| Pytanie | Odpowiedź |
|---|---|
| Która klasa odpowiada za fakty? | `Client` – wiek, dochód, forma zatrudnienia, liczba kredytów, liczba opóźnień, zadłużenie (%). |
| Gdzie znajduje się baza wiedzy? | `src/main/resources/rules/credit-rules.drl` |
| Co pełni rolę silnika wnioskującego? | Drools – sesja `KieSession` tworzona w `DecisionService` na podstawie `kmodule.xml`. |
| Gdzie przechowywana jest decyzja? | `CreditDecision` (pola `score`, `decision`, `reason`) oraz `RuleExecutionLog` (lista uruchomionych reguł). |

Pozostałe klasy:
- `DecisionService` – nie zawiera żadnej logiki biznesowej, tylko obsługuje silnik (sesja, wstawienie faktów, `fireAllRules()`, zamknięcie sesji).
- `Main` – tworzy 7 klientów testowych i wyświetla wyniki w konsoli.
- `CreditGui` – proste okno do ręcznego wprowadzania danych klienta (opis w rozdziale 10).
- `RuleExecutionLog` – dziennik: każda reguła dopisuje nazwę, liczbę punktów i opis.

Uwaga techniczna: klasy Javy zostały umieszczone w pakiecie `credit`. Drools generuje kod reguł w pakiecie (`rules`), a w Javie z pakietu nazwanego nie da się odwołać do klas z pakietu domyślnego – bez tego reguły się nie kompilują. Konfiguracja projektu (`pom.xml`, `kmodule.xml`) nie była zmieniana.

Druga uwaga: biblioteka `drools-engine` z `pom.xml` zakłada, że reguły są kompilowane przez wtyczkę `kie-maven-plugin` podczas budowania Mavenem. Przy uruchamianiu z IDE ten krok się nie odbywa, dlatego `DecisionService` sam kompiluje plik `.drl` i `kmodule.xml` w trakcie startu (`KieBuilder` + `ExecutableModelProject`). Dzięki temu system działa tak samo z Mavena i z IDE.

## 3. Analiza przykładowej reguły (Etap 2)

```
rule "Brak opoznien w splacie"
    salience 50
    when
        Client(latePayments == 0)
        $d : CreditDecision(vetoed == false, scoringFinished == false)
    then
        $d.addPoints("Brak opoznien w splacie", 20, "idealna historia splat");
end
```

- **Dane:** liczba opóźnień w spłacie (`latePayments`) oraz stan obiektu decyzji.
- **Warunek:** klient nie ma żadnych opóźnień, nie zadziałało veto i punkty są jeszcze liczone.
- **Efekt:** dodaje 20 pkt do wyniku i zapisuje wpis w dzienniku reguł.
- **Wpływ na ocenę:** największa pojedyncza premia za historię spłat; razem z kilkoma innymi pozytywnymi cechami pozwala osiągnąć próg akceptacji (60 pkt).

## 4. Zestaw wszystkich reguł (Etap 3)

Łącznie **34 reguły** (wymagane minimum: 20).

| # | Reguła | Salience | Warunek | Efekt |
|---|---|---|---|---|
| 1 | VETO – klient niepełnoletni | 100 | wiek < 18 | REJECTED (veto) |
| 2 | VETO – ponad 12 opóźnień | 100 | opóźnienia > 12 | REJECTED (veto) |
| 3 | VETO – zadłużenie powyżej 95% | 100 | zadłużenie > 95% | REJECTED (veto) |
| 4 | VETO – brak dochodu | 100 | dochód ≤ 0 | REJECTED (veto) |
| 5 | Brak opóźnień w spłacie | 50 | opóźnienia = 0 | +20 |
| 6 | Pojedyncze opóźnienia | 50 | 1–2 | −10 |
| 7 | Częste opóźnienia | 50 | 3–6 | −30 |
| 8 | Bardzo liczne opóźnienia | 50 | 7–12 | −50 |
| 9 | Konflikt – wysoki dochód, ale zła historia | 45 | dochód ≥ 10 000 i opóźnienia ≥ 3 | −20 |
| 10 | Konflikt – niski dochód, wysokie zadłużenie | 45 | dochód < 3 000 i zadłużenie ≥ 50% | −15 |
| 11 | Niskie zadłużenie | 40 | < 30% | +15 |
| 12 | Umiarkowane zadłużenie | 40 | 30–50% | −5 |
| 13 | Wysokie zadłużenie | 40 | 50–70% | −15 |
| 14 | Bardzo wysokie zadłużenie | 40 | 70–95% | −35 |
| 15 | Wysoki dochód | 30 | ≥ 10 000 zł | +25 |
| 16 | Średni dochód | 30 | 5 000–10 000 zł | +15 |
| 17 | Przeciętny dochód | 30 | 3 000–5 000 zł | +5 |
| 18 | Niski dochód | 30 | 0–3 000 zł | −15 |
| 19 | Stabilny profil klienta | 25 | umowa o pracę, 0 opóźnień, zadłużenie < 30% | +10 |
| 20 | Umowa o pracę | 20 | UMOWA_O_PRACE | +15 |
| 21 | Emerytura | 20 | EMERYTURA | +10 |
| 22 | Działalność gospodarcza | 20 | DZIALALNOSC | +5 |
| 23 | Umowa zlecenie | 20 | UMOWA_ZLECENIE | −5 |
| 24 | Bezrobotny | 20 | BEZROBOTNY | −30 |
| 25 | Brak innych kredytów | 15 | 0 kredytów | +10 |
| 26 | Kilka kredytów | 15 | 3–4 kredyty | −15 |
| 27 | Bardzo dużo kredytów | 15 | ≥ 5 kredytów | −30 |
| 28 | Młody klient | 10 | wiek 18–24 | −5 |
| 29 | Wiek produkcyjny | 10 | wiek 25–60 | +10 |
| 30 | Zaawansowany wiek | 10 | wiek > 70 | −15 |
| 31 | Zakończenie scoringu | −100 | zawsze (gdy brak veto) | zamyka etap liczenia punktów |
| 32–34 | Decyzja APPROVED / MANUAL_REVIEW / REJECTED | −200 | progi punktowe (pkt 6) | ustawia decyzję i uzasadnienie |


Wykorzystane cechy: dochód, wiek, historia spłat, zadłużenie, liczba zobowiązań oraz forma zatrudnienia.

## 5. Opis scoringu (Etap 4)

Każda reguła punktowa dodaje albo odejmuje punkty (metoda `CreditDecision.addPoints`). Wynik końcowy to suma punktów wszystkich uruchomionych reguł. Maksymalny możliwy wynik to 105 pkt, minimalny ok. −190 pkt.

Uzasadnienie wag:
- **Historia spłat ma największe wagi (+20 … −50)** – to najlepszy wskaźnik, czy klient odda pieniądze. Kary rosną szybciej niż premia, bo pojedynczy brak spłaty jest dla banku bardziej kosztowny niż korzyść z dobrego klienta.
- **Zadłużenie (+15 … −35)** – wysokie zadłużenie oznacza mały zapas na nową ratę.
- **Dochód (+25 … −15)** – wysoki dochód zwiększa wiarygodność, ale nie jest decydujący, jeśli klient nie spłaca zobowiązań (reguła konfliktowa).
- **Zatrudnienie (+15 … −30)** – umowa o pracę i emerytura dają stały dochód; brak pracy to wysokie ryzyko.
- **Liczba kredytów (+10 … −30)** – wiele zobowiązań zwiększa ryzyko, że klient nie poradzi sobie z kolejnym.
- **Wiek (+10 … −15)** – najmniejsza waga; bardzo młodzi mają krótką historię, starsi – ryzyko przy długim okresie spłaty.

## 6. Sposób podejmowania decyzji (Etapy 5–7)

**Progi decyzyjne:**

| Wynik | Decyzja | Uzasadnienie progu |
|---|---|---|
| ≥ 60 pkt | APPROVED | Wymaga kilku mocnych cech naraz (np. dobra historia + niskie zadłużenie + dochód + stabilne zatrudnienie). Ok. 57% maksymalnego wyniku. |
| 20–59 pkt | MANUAL_REVIEW | Klient ma przewagę cech pozytywnych, ale nie na tyle, by system sam przyznał kredyt – decyzję podejmuje analityk. |
| < 20 pkt | REJECTED | Cechy negatywne równoważą lub przeważają pozytywne. |

**Kolejność wnioskowania (salience):**
1. **Veto (100)** – sprawdzane jako pierwsze. Reguła veto ustawia `vetoed = true` i decyzję REJECTED przez `modify`, przez co silnik usuwa z agendy wszystkie reguły punktowe (mają warunek `vetoed == false`). Klient z veto ma 0 pkt i nie jest dalej oceniany.
2. **Reguły punktowe (50 → 10)** – od najważniejszych (historia spłat) do najmniej ważnych (wiek).
3. **Konflikty reguł (45)** – gdy wysoki dochód „walczy” z licznymi opóźnieniami, reguła konfliktowa o wyższym priorytecie niż reguły dochodu nakłada dodatkową karę, więc wygrywa ocena ryzyka.
4. **Zakończenie scoringu (−100)** – ustawia `scoringFinished = true` przez `modify`, co informuje silnik, że wynik jest gotowy.
5. **Decyzja (−200)** – dokładnie jedna z trzech reguł progowych pasuje do końcowego wyniku i ustawia decyzję.

**Uzasadnienie (Etap 8):** każda reguła zapisuje w `RuleExecutionLog` swoją nazwę, liczbę punktów i opis. Program wypisuje listę uruchomionych reguł, wynik końcowy, decyzję oraz tekst wyjaśniający, dlaczego ją podjęto.

## 7. Wyniki dla klientów testowych

| Klient | Wiek | Dochód | Zatrudnienie | Kredyty | Opóźnienia | Zadłużenie | Wynik | Decyzja |
|---|---|---|---|---|---|---|---|---|
| Anna Kowalska | 35 | 12 000 | umowa o pracę | 0 | 0 | 20% | 105 | **APPROVED** |
| Piotr Nowak | 42 | 6 000 | działalność | 2 | 1 | 25% | 35 | **MANUAL_REVIEW** |
| Marek Wiśniewski | 23 | 2 500 | zlecenie | 3 | 4 | 60% | −100 | **REJECTED** |
| Jan Zieliński | 16 | 1 500 | zlecenie | 0 | 0 | 0% | 0 | **REJECTED (veto)** |
| Tomasz Lewandowski | 45 | 15 000 | umowa o pracę | 1 | 5 | 35% | −5 | **REJECTED** |
| Krystyna Wójcik | 67 | 4 000 | emerytura | 0 | 0 | 10% | 60 | **APPROVED** |
| Ewa Kamińska | 30 | 8 000 | umowa o pracę | 1 | 15 | 40% | 0 | **REJECTED (veto)** |

Przykład uzasadnienia (wydruk programu):

```
Klient:   Tomasz Lewandowski (wiek: 45, dochod: 15000.0 zl, zatrudnienie: UMOWA_O_PRACE, kredyty: 1, opoznienia: 5, zadluzenie: 35.0%)
Uruchomione reguly:
   [-30 pkt] Czeste opoznienia - 3-6 opoznien w splacie - podwyzszone ryzyko
   [-20 pkt] Konflikt - wysoki dochod ale zla historia splat - wysoki dochod nie rekompensuje czestych opoznien
   [-5 pkt] Umiarkowane zadluzenie - zadluzenie 30-50%
   [+25 pkt] Wysoki dochod - dochod co najmniej 10 000 zl
   [+15 pkt] Umowa o prace - najbardziej stabilna forma zatrudnienia
   [+10 pkt] Wiek produkcyjny - wiek 25-60 - stabilny okres zawodowy
   [  info ] Decyzja - REJECTED - wynik -5 pkt < 20 pkt
Wynik scoringowy: -5 pkt
DECYZJA:          REJECTED
```

Kolejność wpisów odpowiada priorytetom (salience): najpierw historia spłat, potem konflikt, zadłużenie, dochód, zatrudnienie, wiek.

## 8. Wpływ zmian w regułach na decyzję systemu

Przeprowadzono eksperymenty na kopii pliku reguł (bez zmian w kodzie Javy):

| Zmiana w bazie wiedzy | Skutek |
|---|---|
| **A. Usunięcie veto dla wieku < 18** | Jan Zieliński (16 lat): REJECTED → **MANUAL_REVIEW (25 pkt)**. Nastolatek bez kredytów i zadłużenia zbiera punkty jak dorosły – pokazuje, że niektórych warunków nie da się wyrazić punktami, potrzebne jest veto. |
| **B. Podniesienie progu APPROVED z 60 do 70 pkt** | Krystyna Wójcik (60 pkt): APPROVED → **MANUAL_REVIEW**. Sama zmiana progu, bez ruszania reguł punktowych, zmienia politykę banku na ostrożniejszą. |
| **C. Usunięcie reguły konfliktowej i złagodzenie kary za 3–6 opóźnień (−30 → −10)** | Tomasz Lewandowski: REJECTED (−5) → **MANUAL_REVIEW (35 pkt)**. Wysoki dochód zaczyna „przykrywać” złą historię spłat. |
| D. (analiza ręczna) Usunięcie veto dla > 12 opóźnień | Ewa Kamińska nie pasuje do żadnej reguły opóźnień (zakres 7–12) i dostałaby 35 pkt → MANUAL_REVIEW mimo 15 opóźnień. |

Wniosek: zmiana jednej reguły lub jednego progu w pliku `.drl` zmienia decyzje systemu bez kompilowania i modyfikowania kodu aplikacji.

## 9. Testy jednostkowe (JUnit 5)

Plik `src/test/java/credit/DecisionServiceTest.java` – 11 testów:
klient idealny (APPROVED, 105 pkt), klient pośredni (MANUAL_REVIEW), klient ryzykowny (REJECTED), 4 testy reguł veto, konflikt wysoki dochód / opóźnienia, wynik równy progowi (60 pkt → APPROVED), obecność uzasadnienia, jedna poprawna decyzja dla dowolnego klienta. Wszystkie testy przechodzą (uruchamianie: `mvn test` lub z poziomu IDE).

## 10. Interfejs graficzny (GUI)

Oprócz programu konsolowego (`Main`) system ma proste okno w bibliotece Swing – klasa `credit.CreditGui`. Pozwala ręcznie sprawdzić dowolnego klienta bez zmieniania kodu.

**Budowa okna (jeden ekran, bez zakładek):**
- pola do wpisania danych: wiek, miesięczny dochód, liczba aktywnych kredytów, liczba opóźnień w spłacie, poziom zadłużenia (%),
- lista rozwijana z formą zatrudnienia (umowa o pracę, działalność, umowa zlecenie, emerytura, bezrobotny),
- przycisk **WYLICZ**,
- wynik scoringowy w punktach i decyzja wyróżniona kolorem (zielony – APPROVED, pomarańczowy – MANUAL_REVIEW, czerwony – REJECTED),
- pole tekstowe z uzasadnieniem: lista uruchomionych reguł z punktami oraz powód decyzji.

**Działanie:** po kliknięciu WYLICZ okno odczytuje liczby z pól, tworzy obiekt `Client` i przekazuje go do tego samego `DecisionService`, którego używa `Main`. GUI nie zawiera żadnej logiki oceny – cała decyzja pochodzi z reguł w `credit-rules.drl`. Jeśli w polu wpisano coś, co nie jest liczbą, pojawia się komunikat „Wpisz poprawne liczby we wszystkich polach”.

**Uruchomienie:** w VS Code otworzyć `src/main/java/credit/CreditGui.java` i kliknąć *Run* nad metodą `main`.

### Przykłady działania

Okno po uruchomieniu (wartości przykładowe, przed kliknięciem WYLICZ):

![Okno po uruchomieniu](img/gui-start.png)

Klient z dobrą historią, wysokim dochodem i umową o pracę – **APPROVED (105 pkt)**:

![APPROVED](img/gui-approved.png)

Klient prowadzący działalność, z jednym opóźnieniem – **MANUAL_REVIEW (35 pkt)**, decyzję podejmuje analityk:

![MANUAL_REVIEW](img/gui-manual-review.png)

Konflikt reguł – wysoki dochód (15 000 zł), ale 5 opóźnień – **REJECTED (−5 pkt)**. Widać, że reguły historii spłat i reguła konfliktowa (wyższe salience) odpalają przed regułą dochodu:

![REJECTED](img/gui-rejected.png)

Reguła veto – klient 16-letni – **REJECTED (0 pkt)**. Po veto nie uruchamia się żadna reguła punktowa:

![VETO](img/gui-veto.png)

## 11. Wnioski

Projekt pokazał, że w systemie ekspertowym wiedzę można całkowicie oddzielić od kodu: cała logika oceny znajduje się w pliku `.drl`, a klasy Javy jedynie przechowują dane i uruchamiają silnik, nie zawierając ani jednego warunku dotyczącego klienta. Decyzja nie jest wynikiem pojedynczej reguły, lecz złożenia wielu drobnych ocen, co przypomina sposób rozumowania eksperta – wyjątkiem są jedynie reguły veto, które rozstrzygają samodzielnie. Kolejność tego wnioskowania porządkuje mechanizm salience: reguły veto uruchamiane są przed scoringiem i mogą go zablokować, natomiast reguły progowe działają dopiero po zebraniu wszystkich punktów. Obecność reguł veto okazała się przy tym konieczna, ponieważ eksperyment A wykazał, że bez nich system mógłby skierować osobę niepełnoletnią do akceptacji przez analityka. Istotną zaletą podejścia regułowego jest również wyjaśnialność – dziennik odpalonych reguł pozwala dokładnie wskazać, dlaczego klient otrzymał daną decyzję, czego nie zapewniają modele typu czarna skrzynka.

**Odpowiedź na pytanie badawcze:** wiedza ekspercka zapisana w regułach bezpośrednio wyznacza decyzję systemu – wagi punktowe określają, jak ważna jest każda cecha klienta, progi określają politykę ryzyka banku, priorytety rozstrzygają konflikty, a reguły veto wyrażają warunki bezwzględne. Zmiana tej wiedzy (eksperymenty A–D) zmienia decyzje bez zmiany kodu, więc jakość systemu zależy wprost od jakości i kompletności bazy wiedzy.