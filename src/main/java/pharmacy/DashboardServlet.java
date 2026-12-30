// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports @WebServlet, which maps a URL to this servlet.
import jakarta.servlet.annotation.WebServlet;
// Imports the request object.
import jakarta.servlet.http.HttpServletRequest;

/** GET /api/dashboard : the numbers shown on the home page. */
// Maps the URL `/api/dashboard` to this servlet.
@WebServlet("/api/dashboard")
// Declares the servlet; it extends ApiServlet so JSON and error handling are automatic.
public class DashboardServlet extends ApiServlet {

    // Marks that we replace the default get().
    @Override
    // Runs when the browser asks for the dashboard (GET request).
    protected Object get(HttpServletRequest req) throws Exception {
        // Starts building one SQL query made of seven small sub-queries.
        String sql = "SELECT "
                // Counts all medicines.
                + "(SELECT COUNT(*) FROM medicine) AS medicines, "
                // Adds up the units in batches that are not expired (usable units).
                + "(SELECT COALESCE(SUM(qty_available), 0) FROM batch WHERE expiry_date > CURDATE()) AS usable_units, "
                // Counts batches that still have stock and are not yet expired...
                + "(SELECT COUNT(*) FROM batch WHERE qty_available > 0 AND expiry_date > CURDATE() "
                // ...but expire within the next 30 days (expiring soon).
                + "     AND expiry_date <= CURDATE() + INTERVAL 30 DAY) AS expiring_soon, "
                // Counts batches that are already expired and still hold stock.
                + "(SELECT COUNT(*) FROM batch WHERE qty_available > 0 AND expiry_date <= CURDATE()) AS expired_batches, "
                // Calculates the money value of expired stock (units x cost price).
                + "(SELECT COALESCE(SUM(qty_available * cost_price), 0) FROM batch WHERE expiry_date <= CURDATE()) AS expired_value, "
                // Adds up the total amount of all sales (revenue).
                + "(SELECT COALESCE(SUM(total_amount), 0) FROM sale) AS revenue, "
                // Counts the number of sales.
                + "(SELECT COUNT(*) FROM sale) AS sales";
        // Runs the query and returns its single row, which becomes the JSON object.
        return Db.query(sql).get(0);
    }
}
