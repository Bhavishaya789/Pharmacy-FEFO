// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports @WebServlet.
import jakarta.servlet.annotation.WebServlet;
// Imports the request object.
import jakarta.servlet.http.HttpServletRequest;
// Imports Map for the returned row.
import java.util.Map;

/** GET /api/customers : list.  POST : register a customer. */
// Maps the URL `/api/customers` to this servlet.
@WebServlet("/api/customers")
// Declares the servlet extending ApiServlet.
public class CustomerServlet extends ApiServlet {

    // Marks that we replace get().
    @Override
    // Runs when the page needs the customer list (Dispense page dropdown).
    protected Object get(HttpServletRequest req) throws Exception {
        // Returns id, name and phone of every customer, sorted by name.
        return Db.query("SELECT customer_id, customer_name, phone FROM customer ORDER BY customer_name");
    }

    // Marks that we replace post().
    @Override
    // Runs when a new customer is saved.
    protected Object post(HttpServletRequest req) throws Exception {
        // Inserts the new customer...
        Db.update("INSERT INTO customer (customer_name, phone) VALUES (?, ?)",
                // ...using the name and phone from the form.
                param(req, "customer_name"), param(req, "phone"));
        // Looks the customer up again by phone to get the id MySQL generated...
        Map<String, Object> newest = Db.query("SELECT customer_id FROM customer WHERE phone = ?",
                // ...using the same phone value.
                param(req, "phone")).get(0);
        // Returns {"customer_id": ...} so the page can select the new customer.
        return newest;
    }
}
