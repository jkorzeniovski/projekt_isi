package credit;

/**
 * FAKTY systemu ekspertowego.
 * Klasa przechowuje dane klienta, ktore silnik regul (Drools) analizuje.
 */
public class Client {

    // Dozwolone formy zatrudnienia (zwykle teksty - latwe do porownania w regulach)
    public static final String UMOWA_O_PRACE = "UMOWA_O_PRACE";
    public static final String DZIALALNOSC = "DZIALALNOSC";
    public static final String UMOWA_ZLECENIE = "UMOWA_ZLECENIE";
    public static final String EMERYTURA = "EMERYTURA";
    public static final String BEZROBOTNY = "BEZROBOTNY";

    private String name;            // imie i nazwisko (tylko do wyswietlania)
    private int age;                // wiek w latach
    private double monthlyIncome;   // miesieczny dochod netto w zl
    private String employmentType;  // forma zatrudnienia (jedna ze stalych powyzej)
    private int activeLoans;        // liczba aktywnych kredytow
    private int latePayments;       // liczba opoznien w splacie
    private double debtRatio;       // poziom zadluzenia w % (0 - 100)

    public Client(String name, int age, double monthlyIncome, String employmentType,
                  int activeLoans, int latePayments, double debtRatio) {
        this.name = name;
        this.age = age;
        this.monthlyIncome = monthlyIncome;
        this.employmentType = employmentType;
        this.activeLoans = activeLoans;
        this.latePayments = latePayments;
        this.debtRatio = debtRatio;
    }

    // Gettery - Drools korzysta z nich w regulach (np. "age" -> getAge())

    public String getName() {
        return name;
    }

    public int getAge() {
        return age;
    }

    public double getMonthlyIncome() {
        return monthlyIncome;
    }

    public String getEmploymentType() {
        return employmentType;
    }

    public int getActiveLoans() {
        return activeLoans;
    }

    public int getLatePayments() {
        return latePayments;
    }

    public double getDebtRatio() {
        return debtRatio;
    }

    @Override
    public String toString() {
        return name + " (wiek: " + age
                + ", dochod: " + monthlyIncome + " zl"
                + ", zatrudnienie: " + employmentType
                + ", kredyty: " + activeLoans
                + ", opoznienia: " + latePayments
                + ", zadluzenie: " + debtRatio + "%)";
    }
}
