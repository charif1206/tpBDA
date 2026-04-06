import javax.swing.SwingUtilities;

/**
 * Application entry point.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                DashboardUI dashboardUI = new DashboardUI();
                dashboardUI.setVisible(true);
            }
        });
    }
}
