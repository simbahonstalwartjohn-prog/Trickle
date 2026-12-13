import javax.swing.SwingUtilities;
import javax.swing.UIManager;

// This is where the program starts.
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                try {
                    UIManager.setLookAndFeel(
                            UIManager.getSystemLookAndFeelClassName());
                } catch (Exception e) {
                    // The default Java design will be used if this fails.
                }

                FinanceGUI window = new FinanceGUI();
                window.setVisible(true);
            }
        });
    }
}
