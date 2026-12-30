// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports @WebServlet.
import jakarta.servlet.annotation.WebServlet;
// Imports the request object.
import jakarta.servlet.http.HttpServletRequest;

/** POST /api/reset : put the demo database back to its original state. */
// Maps the URL `/api/reset` to this servlet.
@WebServlet("/api/reset")
// Declares the servlet extending ApiServlet.
public class ResetServlet extends ApiServlet {

    // Marks that we replace post() (a GET request is rejected by the base class).
    @Override
    // Runs when "Reset demo data" is confirmed.
    protected Object post(HttpServletRequest req) throws Exception {
        // Re-runs schema.sql: drops the database and creates it again with the demo data.
        Setup.run();
        // Returns {"message": "Demo data restored"}.
        return message("message", "Demo data restored");
    }
}
