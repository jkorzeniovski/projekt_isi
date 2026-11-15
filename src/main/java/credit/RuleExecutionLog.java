package credit;

import java.util.ArrayList;
import java.util.List;

/**
 * Dziennik uruchomionych regul.
 * Kazda regula, ktora "odpali", dopisuje tu jedna linijke.
 * Na koncu dziennik jest wyswietlany jako uzasadnienie decyzji.
 */
public class RuleExecutionLog {

    private List<String> entries = new ArrayList<String>();

    public void add(String ruleName, int points, String description) {
        String sign = "";
        if (points > 0) {
            sign = "+";
        }
        entries.add("[" + sign + points + " pkt] " + ruleName + " - " + description);
    }

    // Wpis bez punktow (np. regula veto albo regula decyzyjna)
    public void addInfo(String ruleName, String description) {
        entries.add("[  info ] " + ruleName + " - " + description);
    }

    public List<String> getEntries() {
        return entries;
    }

    public int size() {
        return entries.size();
    }
}
