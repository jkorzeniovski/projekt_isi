package credit;

/**
 * WYNIK systemu ekspertowego.
 * Przechowuje: wynik scoringowy, decyzje oraz uzasadnienie.
 * Obiekt jest wstawiany do silnika regul razem z klientem,
 * a reguly zmieniaja jego stan.
 */
public class CreditDecision {

    public static final String APPROVED = "APPROVED";
    public static final String MANUAL_REVIEW = "MANUAL_REVIEW";
    public static final String REJECTED = "REJECTED";

    private int score = 0;                  // suma punktow ze wszystkich regul
    private String decision = null;         // APPROVED / MANUAL_REVIEW / REJECTED
    private String reason = "";             // krotkie uzasadnienie decyzji
    private boolean vetoed = false;         // czy zadzialala regula blokujaca (veto)
    private boolean scoringFinished = false; // czy etap liczenia punktow sie zakonczyl
    private RuleExecutionLog log = new RuleExecutionLog();

    /**
     * Wywolywane przez reguly scoringowe: dodaje (lub odejmuje) punkty
     * i zapisuje w dzienniku, ktora regula to zrobila.
     */
    public void addPoints(String ruleName, int points, String description) {
        score = score + points;
        log.add(ruleName, points, description);
    }

    public int getScore() {
        return score;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public boolean isVetoed() {
        return vetoed;
    }

    public void setVetoed(boolean vetoed) {
        this.vetoed = vetoed;
    }

    public boolean isScoringFinished() {
        return scoringFinished;
    }

    public void setScoringFinished(boolean scoringFinished) {
        this.scoringFinished = scoringFinished;
    }

    public RuleExecutionLog getLog() {
        return log;
    }
}
