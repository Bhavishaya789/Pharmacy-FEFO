// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports the event object given when the web app starts.
import jakarta.servlet.ServletContextEvent;
// Imports the listener interface that lets us react to app start.
import jakarta.servlet.ServletContextListener;
// Imports the @WebListener annotation that registers this class with Tomcat automatically.
import jakarta.servlet.annotation.WebListener;

/** Runs once when the web app starts: creates the database if it is missing. */
// Registers the class as a listener (no web.xml file is needed).
@WebListener
// Declares the listener class.
public class InitListener implements ServletContextListener {

    // Marks that we replace the method from the interface.
    @Override
    // Tomcat calls this once at startup.
    public void contextInitialized(ServletContextEvent event) {
        // Start of try block.
        try {
            // Checks if the tables already exist.
            if (!Setup.databaseReady()) {
                // If not, run schema.sql to create the database and demo data.
                Setup.run();
                // Prints a console message that the database was created.
                System.out.println("[Pharmacy] Database '" + Db.databaseName() + "' created with demo data.");
            // Otherwise...
            } else {
                // ...prints a console message that the database was found.
                System.out.println("[Pharmacy] Database '" + Db.databaseName() + "' found.");
            }
        // If MySQL is down or the password is wrong...
        } catch (Exception e) {
            // ...prints the problem in the Tomcat window.
            System.out.println("[Pharmacy] DATABASE PROBLEM: " + e.getMessage());
            // ...and tells the user what to do (start MySQL, fix db.properties, run start.bat
            // again).
            System.out.println("[Pharmacy] Start MySQL and check user/password in db.properties, then run start.bat again.");
        }
    }
}
