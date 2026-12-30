// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports @WebServlet.
import jakarta.servlet.annotation.WebServlet;
// Imports the request object.
import jakarta.servlet.http.HttpServletRequest;

/** GET /api/suppliers : list of suppliers (for the "receive batch" form). */
// Maps the URL `/api/suppliers` to this servlet.
@WebServlet("/api/suppliers")
// Declares the servlet extending ApiServlet.
public class SupplierServlet extends ApiServlet {

    // Marks that we replace get().
    @Override
    // Runs when the Receive page needs suppliers.
    protected Object get(HttpServletRequest req) throws Exception {
        // Returns id, name and city of every supplier, sorted by name.
        return Db.query("SELECT supplier_id, supplier_name, city FROM supplier ORDER BY supplier_name");
    }
}
