// Puts this class in the `pharmacy` package, the same package as all other servlets.
package pharmacy;

// Imports InputStream so we can read the db.properties file.
import java.io.InputStream;
// Imports all JDBC classes (Connection, PreparedStatement, ResultSet, etc.).
import java.sql.*;
// Imports Java collections (List, Map, Properties, ArrayList, LinkedHashMap).
import java.util.*;

/** All JDBC plumbing in one place: read db.properties, open connections, run queries. */
// Declares the class `Db`, the one place that talks to MySQL.
public class Db {

    // Creates one shared Properties object that will hold the settings from db.properties.
    private static final Properties cfg = new Properties();

    // Static block: runs once, the first time the class is used.
    static {
        // Opens db.properties from the classpath (it is copied into the app by start.bat).
        try (InputStream in = Db.class.getResourceAsStream("/db.properties")) {
            // Loads host, port, user, password and database name into `cfg`.
            cfg.load(in);
            // Loads the MySQL JDBC driver class so DriverManager can connect to MySQL.
            Class.forName("com.mysql.cj.jdbc.Driver");   // load the MySQL JDBC driver
        // If anything above fails (file missing, driver missing), catch the error.
        } catch (Exception e) {
            // Stops the app with a clear message instead of failing later in a confusing way.
            throw new RuntimeException("Cannot start: " + e);
        }
    }

    // Builds the JDBC connection URL; the flag says whether to include the database name.
    private static String url(boolean withDatabase) {
        // Starts the URL: `jdbc:mysql://host:port/`.
        return "jdbc:mysql://" + cfg.getProperty("host") + ":" + cfg.getProperty("port") + "/"
                // Adds the database name only when `withDatabase` is true (false is used to create
                // the database).
                + (withDatabase ? cfg.getProperty("database") : "")
                // Adds options: no SSL (simple local setup) and allow MySQL 8 to fetch its public
                // key for password login.
                + "?useSSL=false&allowPublicKeyRetrieval=true";
    }

    // Opens a new connection to MySQL (private helper used by the two public methods below).
    private static Connection open(boolean withDatabase) throws SQLException {
        // Try to connect.
        try {
            // Connects with the URL, user and password from db.properties and returns the
            // connection.
            return DriverManager.getConnection(url(withDatabase), cfg.getProperty("user"), cfg.getProperty("password"));
        // If MySQL refuses the connection, catch the error.
        } catch (SQLException e) {
            // Throws a friendlier error message that tells the student what to check.
            throw new SQLException("Cannot connect to MySQL. Is it running? Check user and password in db.properties. ("
                    // Adds MySQL's original error text at the end (for example "Access denied").
                    + e.getMessage() + ")");
        }
    }

    /** Connection to the pharmacy database. */
    // Public method that connects to the pharmacy database (used by all servlets).
    public static Connection connect() throws SQLException { return open(true); }

    /** Connection to the MySQL server only (used to create the database). */
    // Public method that connects to the MySQL server only, without choosing a database (used to
    // create it).
    public static Connection connectToServer() throws SQLException { return open(false); }

    // Returns the database name from db.properties (used in messages and in the setup check).
    public static String databaseName() { return cfg.getProperty("database"); }

    /** Run a SELECT and return every row as a Map (column name -> value). */
    // Runs a SELECT. `Object... params` lets callers pass any number of values for the `?`
    // placeholders.
    public static List<Map<String, Object>> query(String sql, Object... params) throws SQLException {
        // Opens a connection and a PreparedStatement; try-with-resources closes both
        // automatically.
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            // Fills each `?` in the SQL with the matching parameter (JDBC counts from 1, hence i +
            // 1).
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            // Runs the query and opens the ResultSet (closed automatically at the end).
            try (ResultSet rs = ps.executeQuery()) {
                // Converts the ResultSet into a list of rows and returns it.
                return rows(rs);
            }
        }
    }

    /** Run an INSERT / UPDATE / DELETE and return the number of rows changed. */
    // Runs INSERT / UPDATE / DELETE statements with the same `?` parameter style.
    public static int update(String sql, Object... params) throws SQLException {
        // Opens a connection and PreparedStatement (auto-closed).
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            // Fills each `?` with its parameter.
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            // Executes the change and returns how many rows were changed.
            return ps.executeUpdate();
        }
    }

    /** Turn a ResultSet into a list of rows. */
    // Public helper that converts a ResultSet into a list of Maps (one Map per row).
    public static List<Map<String, Object>> rows(ResultSet rs) throws SQLException {
        // Creates the empty list that will hold all rows.
        List<Map<String, Object>> list = new ArrayList<>();
        // Gets the metadata so we know the column names and how many columns there are.
        ResultSetMetaData md = rs.getMetaData();
        // Loops once for every row in the result.
        while (rs.next()) {
            // Creates a Map for this row; LinkedHashMap keeps columns in SELECT order.
            Map<String, Object> row = new LinkedHashMap<>();
            // Loops over every column of the row (JDBC columns start at 1).
            for (int i = 1; i <= md.getColumnCount(); i++) {
                // Stores the column label as the key and the cell value as the value.
                row.put(md.getColumnLabel(i), rs.getObject(i));
            }
            // Adds the finished row to the list.
            list.add(row);
        }
        // Returns all rows; Json.of() later turns this into JSON for the browser.
        return list;
    }
}
