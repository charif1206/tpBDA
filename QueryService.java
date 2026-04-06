import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Holds predefined dashboard queries and executes them through JDBC.
 */
public class QueryService {

    private final List<QueryDefinition> predefinedQueries;

    public QueryService() {
        this.predefinedQueries = buildQueries();
    }

    public List<QueryDefinition> getPredefinedQueries() {
        return Collections.unmodifiableList(predefinedQueries);
    }

    public QueryResult executeQuery(QueryDefinition queryDefinition) throws SQLException {
        List<String> columns = new ArrayList<String>();
        List<Object[]> rows = new ArrayList<Object[]>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(queryDefinition.getSqlStatement());
                ResultSet resultSet = statement.executeQuery()
        ) {
            // Build table columns dynamically from metadata.
            ResultSetMetaData metaData = resultSet.getMetaData();
            int columnCount = metaData.getColumnCount();
            for (int index = 1; index <= columnCount; index++) {
                columns.add(metaData.getColumnLabel(index));
            }

            // Read every row into a generic object array for JTable.
            while (resultSet.next()) {
                Object[] row = new Object[columnCount];
                for (int index = 1; index <= columnCount; index++) {
                    row[index - 1] = resultSet.getObject(index);
                }
                rows.add(row);
            }
        }

        return new QueryResult(columns, rows);
    }

    private List<QueryDefinition> buildQueries() {
        List<QueryDefinition> queries = new ArrayList<QueryDefinition>();

        queries.add(new QueryDefinition(
                "1) Show All Tables",
                "List every table available in the current database.",
                "SELECT table_name AS table_name " +
                        "FROM information_schema.tables " +
                        "WHERE table_schema = DATABASE() " +
                        "ORDER BY table_name"
        ));

        queries.add(new QueryDefinition(
                "2) Row Estimates",
                "Display approximate row count for each table.",
                "SELECT table_name, table_rows AS estimated_rows " +
                        "FROM information_schema.tables " +
                        "WHERE table_schema = DATABASE() " +
                        "ORDER BY table_rows DESC"
        ));

        queries.add(new QueryDefinition(
                "3) Database Size (MB)",
                "Calculate current database total size in megabytes.",
                "SELECT table_schema AS database_name, " +
                        "ROUND(SUM(data_length + index_length) / 1024 / 1024, 2) AS size_mb " +
                        "FROM information_schema.tables " +
                        "WHERE table_schema = DATABASE() " +
                        "GROUP BY table_schema"
        ));

        queries.add(new QueryDefinition(
                "4) Column Count Per Table",
                "Count number of columns for each table.",
                "SELECT table_name, COUNT(*) AS column_count " +
                        "FROM information_schema.columns " +
                        "WHERE table_schema = DATABASE() " +
                        "GROUP BY table_name " +
                        "ORDER BY column_count DESC"
        ));

        queries.add(new QueryDefinition(
                "5) Storage Engine Breakdown",
                "Show how many tables use each storage engine.",
                "SELECT engine, COUNT(*) AS table_count " +
                        "FROM information_schema.tables " +
                        "WHERE table_schema = DATABASE() " +
                        "GROUP BY engine " +
                        "ORDER BY table_count DESC"
        ));

        return queries;
    }

    /**
     * Immutable query definition displayed in the left panel.
     */
    public static class QueryDefinition {
        private final String name;
        private final String description;
        private final String sqlStatement;

        public QueryDefinition(String name, String description, String sqlStatement) {
            this.name = name;
            this.description = description;
            this.sqlStatement = sqlStatement;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public String getSqlStatement() {
            return sqlStatement;
        }
    }

    /**
     * Generic table-like result returned from JDBC query execution.
     */
    public static class QueryResult {
        private final List<String> columns;
        private final List<Object[]> rows;

        public QueryResult(List<String> columns, List<Object[]> rows) {
            this.columns = new ArrayList<String>(columns);
            this.rows = new ArrayList<Object[]>(rows);
        }

        public List<String> getColumns() {
            return new ArrayList<String>(columns);
        }

        public List<Object[]> getRows() {
            return new ArrayList<Object[]>(rows);
        }
    }
}
