package credit;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/**
 * Proste okienko (Swing): wpisujemy dane klienta, klikamy WYLICZ
 * i dostajemy wynik scoringowy oraz decyzje kredytowa.
 */
public class CreditGui {

    private DecisionService service = new DecisionService();

    // Pola formularza
    private JTextField ageField = new JTextField("");
    private JTextField incomeField = new JTextField("");
    private JComboBox<String> employmentBox = new JComboBox<String>(new String[] {
            Client.UMOWA_O_PRACE,
            Client.DZIALALNOSC,
            Client.UMOWA_ZLECENIE,
            Client.EMERYTURA,
            Client.BEZROBOTNY
    });
    private JTextField loansField = new JTextField("");
    private JTextField lateField = new JTextField("");
    private JTextField debtField = new JTextField("");

    // Wyniki
    private JLabel scoreLabel = new JLabel("-");
    private JLabel decisionLabel = new JLabel("-");
    private JTextArea rulesArea = new JTextArea(10, 100);

    public static void main(String[] args) {
        CreditGui gui = new CreditGui();
        gui.show();
    }

    private void show() {
        // --- Formularz z danymi klienta ---
        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("Wiek:"));
        form.add(ageField);
        form.add(new JLabel("Miesieczny dochod (zl):"));
        form.add(incomeField);
        form.add(new JLabel("Forma zatrudnienia:"));
        form.add(employmentBox);
        form.add(new JLabel("Liczba aktywnych kredytow:"));
        form.add(loansField);
        form.add(new JLabel("Liczba opoznien w splacie:"));
        form.add(lateField);
        form.add(new JLabel("Poziom zadluzenia (%):"));
        form.add(debtField);

        JButton button = new JButton("WYLICZ");
        // Po kliknieciu przycisku wywolywana jest metoda calculate()
        button.addActionListener(e -> calculate());
        form.add(new JLabel());
        form.add(button);

        form.add(new JLabel("Wynik scoringowy:"));
        form.add(scoreLabel);
        form.add(new JLabel("Decyzja:"));
        form.add(decisionLabel);

        decisionLabel.setFont(decisionLabel.getFont().deriveFont(Font.BOLD, 16f));
        scoreLabel.setFont(scoreLabel.getFont().deriveFont(Font.BOLD, 16f));

        // --- Pole z uzasadnieniem (lista uruchomionych regul) ---
        rulesArea.setEditable(false);
        rulesArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JFrame frame = new JFrame("Ocena zdolnosci kredytowej");
        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        main.add(form, BorderLayout.NORTH);
        main.add(new JScrollPane(rulesArea), BorderLayout.CENTER);

        frame.add(main);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.pack();
        frame.setLocationRelativeTo(null); // okno na srodku ekranu
        frame.setVisible(true);
    }

    private void calculate() {
        int age;
        double income;
        int loans;
        int late;
        double debt;

        // Odczyt liczb z pol tekstowych (przecinek zamieniamy na kropke)
        try {
            age = Integer.parseInt(ageField.getText().trim());
            income = Double.parseDouble(incomeField.getText().trim().replace(",", "."));
            loans = Integer.parseInt(loansField.getText().trim());
            late = Integer.parseInt(lateField.getText().trim());
            debt = Double.parseDouble(debtField.getText().trim().replace(",", "."));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(null,
                    "Wpisz poprawne liczby we wszystkich polach.",
                    "Blad danych", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String employment = (String) employmentBox.getSelectedItem();
        Client client = new Client("Klient", age, income, employment, loans, late, debt);

        // Cala ocena odbywa sie w silniku regul (credit-rules.drl)
        CreditDecision decision;
        try {
            decision = service.evaluate(client);
        } catch (Throwable ex) {
            // Gdy silnik regul zglosi blad, pokazujemy go w oknie (a nie tylko w konsoli)
            ex.printStackTrace();
            String text = "BLAD SILNIKA REGUL:\n" + ex + "\n";
            Throwable cause = ex.getCause();
            while (cause != null) {
                text = text + "Przyczyna: " + cause + "\n";
                cause = cause.getCause();
            }
            scoreLabel.setText("-");
            decisionLabel.setText("BLAD");
            decisionLabel.setForeground(Color.RED);
            rulesArea.setText(text);
            return;
        }

        scoreLabel.setText(decision.getScore() + " pkt");
        decisionLabel.setText(decision.getDecision());

        if (decision.getDecision().equals(CreditDecision.APPROVED)) {
            decisionLabel.setForeground(new Color(0, 130, 0));
        } else if (decision.getDecision().equals(CreditDecision.MANUAL_REVIEW)) {
            decisionLabel.setForeground(new Color(200, 120, 0));
        } else {
            decisionLabel.setForeground(Color.RED);
        }

        // Uzasadnienie: uruchomione reguly + powod decyzji
        String text = "";
        for (String entry : decision.getLog().getEntries()) {
            text = text + entry + "\n";
        }
        text = text + "\nUzasadnienie: " + decision.getReason();
        rulesArea.setText(text);
        rulesArea.setCaretPosition(0);
    }
}
