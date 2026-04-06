import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Main Swing window that renders query buttons and result table.
 */
public class DashboardUI extends JFrame {

    private final QueryService queryService;
    private final JTable resultsTable;
    private final JLabel loadingLabel;
    private final JLabel queryDescriptionLabel;
    private final List<JButton> queryButtons;

    public DashboardUI() {
        this.queryService = new QueryService();
        this.resultsTable = new JTable();
        this.loadingLabel = new JLabel("", SwingConstants.CENTER);
        this.queryDescriptionLabel = new JLabel("Choose a query from the left panel.");
        this.queryButtons = new ArrayList<JButton>();

        initializeWindow();
        initializeLayout();
    }

    private void initializeWindow() {
        setTitle("Question 5 Dashboard Interface");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 650);
        setLocationRelativeTo(null);
    }

    private void initializeLayout() {
        setLayout(new BorderLayout());

        add(buildHeaderPanel(), BorderLayout.NORTH);
        add(buildLeftPanel(), BorderLayout.WEST);
        add(buildMainPanel(), BorderLayout.CENTER);
    }

    private JPanel buildHeaderPanel() {
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBorder(new EmptyBorder(12, 18, 12, 18));

        JLabel titleLabel = new JLabel("Database Dashboard");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 24));

        headerPanel.add(titleLabel, BorderLayout.WEST);
        return headerPanel;
    }

    private JPanel buildLeftPanel() {
        JPanel leftPanel = new JPanel();
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
        leftPanel.setPreferredSize(new Dimension(300, 0));
        leftPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel sectionTitle = new JLabel("Predefined Queries");
        sectionTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        sectionTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        leftPanel.add(sectionTitle);
        leftPanel.add(Box.createVerticalStrut(10));

        for (QueryService.QueryDefinition queryDefinition : queryService.getPredefinedQueries()) {
            JButton queryButton = new JButton(queryDefinition.getName());
            queryButton.setAlignmentX(Component.LEFT_ALIGNMENT);
            queryButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            queryButton.setToolTipText(queryDefinition.getDescription());
            queryButton.addActionListener(event -> runQuery(queryDefinition));

            queryButtons.add(queryButton);
            leftPanel.add(queryButton);
            leftPanel.add(Box.createVerticalStrut(8));
        }

        return leftPanel;
    }

    private JPanel buildMainPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        queryDescriptionLabel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        queryDescriptionLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));

        resultsTable.setFillsViewportHeight(true);
        resultsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        JScrollPane scrollPane = new JScrollPane(resultsTable);

        loadingLabel.setFont(new Font("SansSerif", Font.ITALIC, 14));

        mainPanel.add(queryDescriptionLabel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(loadingLabel, BorderLayout.SOUTH);

        return mainPanel;
    }

    private void runQuery(QueryService.QueryDefinition queryDefinition) {
        queryDescriptionLabel.setText(queryDefinition.getDescription());
        setLoading(true);

        // Run JDBC request off the EDT to keep Swing responsive.
        SwingWorker<QueryService.QueryResult, Void> worker = new SwingWorker<QueryService.QueryResult, Void>() {
            @Override
            protected QueryService.QueryResult doInBackground() throws Exception {
                return queryService.executeQuery(queryDefinition);
            }

            @Override
            protected void done() {
                try {
                    QueryService.QueryResult queryResult = get();
                    resultsTable.setModel(toTableModel(queryResult));
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Query execution was interrupted.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    showError("Unable to execute query.\n" + cause.getMessage());
                } finally {
                    setLoading(false);
                }
            }
        };

        worker.execute();
    }

    private DefaultTableModel toTableModel(QueryService.QueryResult queryResult) {
        DefaultTableModel model = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (String column : queryResult.getColumns()) {
            model.addColumn(column);
        }

        for (Object[] row : queryResult.getRows()) {
            model.addRow(row);
        }

        return model;
    }

    private void setLoading(boolean loading) {
        loadingLabel.setText(loading ? "Loading query results..." : "");
        for (JButton button : queryButtons) {
            button.setEnabled(!loading);
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Query Error", JOptionPane.ERROR_MESSAGE);
    }
}
