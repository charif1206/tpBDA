import javax.swing.JPasswordField;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Centralizes MySQL connection configuration and connection creation.
 */
public final class DatabaseConnection {

    private static final String HOST = configOrDefault("DB_HOST", "db.host", "localhost");
    private static final String PORT = configOrDefault("DB_PORT", "db.port", "3308");
    private static final String DATABASE = configOrDefault("DB_NAME", "db.name", "world");
    private static final String USER = configOrDefault("DB_USER", "db.user", "root");
    private static final String PASSWORD = configOrDefault("DB_PASSWORD", "db.password", "");
    private static final String URL = "jdbc:mysql://" + HOST + ":" + PORT + "/" + DATABASE
            + "?allowPublicKeyRetrieval=true&useSSL=false";
    private static volatile String runtimePassword = PASSWORD;

    static {
        try {
            // Explicit driver load keeps compatibility with older JDBC setups.
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException(
                    "MySQL JDBC driver not found. Add mysql-connector-j to your classpath.",
                    exception
            );
        }
    }

    private DatabaseConnection() {
        // Utility class.
    }

    private static String configOrDefault(String envKey, String propertyKey, String fallback) {
        String value = System.getProperty(propertyKey);
        if (value == null || value.trim().isEmpty()) {
            value = System.getenv(envKey);
        }
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
    }

    public static Connection getConnection() throws SQLException {
        try {
            return DriverManager.getConnection(URL, USER, runtimePassword);
        } catch (SQLException firstException) {
            // MySQL error 1045 means access denied; ask for password once and retry.
            if (firstException.getErrorCode() == 1045) {
                String promptedPassword = promptForPassword();
                if (promptedPassword != null && !promptedPassword.trim().isEmpty()) {
                    runtimePassword = promptedPassword.trim();
                    return DriverManager.getConnection(URL, USER, runtimePassword);
                }
            }

            throw new SQLException(
                    "Unable to connect to MySQL at " + HOST + ":" + PORT + " / db=" + DATABASE
                            + " / user=" + USER + ". "
                            + "Set DB_PASSWORD (or -Ddb.password) to your Workbench password. "
                            + "Cause: " + firstException.getMessage(),
                    firstException.getSQLState(),
                    firstException.getErrorCode(),
                    firstException
            );
        }
    }

    private static String promptForPassword() {
        if (GraphicsEnvironment.isHeadless()) {
            return null;
        }

        final String[] passwordHolder = new String[1];

        Runnable task = new Runnable() {
            @Override
            public void run() {
                JPasswordField passwordField = new JPasswordField();
                int option = JOptionPane.showConfirmDialog(
                        null,
                        passwordField,
                        "Enter MySQL password for user " + USER,
                        JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.PLAIN_MESSAGE
                );
                if (option == JOptionPane.OK_OPTION) {
                    passwordHolder[0] = new String(passwordField.getPassword());
                }
            }
        };

        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(task);
            } catch (Exception exception) {
                return null;
            }
        }

        return passwordHolder[0];
    }
}
