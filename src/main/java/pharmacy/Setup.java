// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports InputStream to read schema.sql.
import java.io.InputStream;
// Imports UTF-8 charset to read the file correctly.
import java.nio.charset.StandardCharsets;
// Imports JDBC classes.
import java.sql.*;

/** Creates the database and the demo data by running schema.sql. */
// Declares the class `Setup`.
public class Setup {

    /** True if the pharmacy tables already exist. */
    // Checks whether the pharmacy tables already exist.
    public static boolean databaseReady() throws SQLException {
        // Connects to the MySQL server (the database may not exist yet).
        try (Connection con = Db.connectToServer();
             // Prepares a query on information_schema (MySQL's list of all tables).
             PreparedStatement ps = con.prepareStatement(
                     // Counts tables named `batch` in our database; if there is one, the setup was
                     // already done.
                     "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ? AND table_name = 'batch'")) {
            // Fills the `?` with the database name from db.properties.
            ps.setString(1, Db.databaseName());
            // Runs the query.
            try (ResultSet rs = ps.executeQuery()) {
                // Moves to the first (only) result row.
                rs.next();
                // Returns true when at least one matching table was found.
                return rs.getInt(1) > 0;
            }
        }
    }

    /** Drops and re-creates the database with the original demo data. */
    // Runs the whole setup; also used by the "Reset demo data" button.
    public static void run() throws Exception {
        // Variable that will hold the text of schema.sql.
        String script;
        // Opens schema.sql from inside the app (start.bat copies it there).
        try (InputStream in = Setup.class.getResourceAsStream("/schema.sql")) {
            // Reads the whole file as text.
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        // Builds a new script text without comment lines.
        StringBuilder sql = new StringBuilder();
        // Goes through the script line by line.
        for (String line : script.split("\n")) {
            // Keeps the line unless it starts with `--` (a SQL comment).
            if (!line.trim().startsWith("--")) sql.append(line).append('\n');   // skip comment lines
        }
        // Connects to the MySQL server and creates a Statement to run SQL.
        try (Connection con = Db.connectToServer(); Statement st = con.createStatement()) {
            // Splits the script at every `;`, so each SQL command is run separately.
            for (String statement : sql.toString().split(";")) {
                // Skips empty pieces and executes every real command.
                if (!statement.trim().isEmpty()) st.execute(statement);
            }
        }
    }
}
