// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports @WebServlet.
import jakarta.servlet.annotation.WebServlet;
// Imports the request object.
import jakarta.servlet.http.HttpServletRequest;

/** GET /api/medicines : medicines with usable (not expired) stock.  POST : add a medicine. */
// Maps the URL `/api/medicines` to this servlet.
@WebServlet("/api/medicines")
// Declares the servlet extending ApiServlet.
public class MedicineServlet extends ApiServlet {

    // Marks that we replace get().
    @Override
    // Runs when the browser asks for the medicine list.
    protected Object get(HttpServletRequest req) throws Exception {
        // Runs the SELECT and returns the rows (they become a JSON list).
        return Db.query(
                // Selects the medicine's basic columns.
                "SELECT m.medicine_id, m.medicine_name, m.generic_name, m.category, m.unit_price, "
              // Also selects the reorder level and the prescription flag.
              + "       m.reorder_level, m.needs_prescription, "
              // Adds up stock only from non-expired batches; this is the "usable_stock" shown in
              // the app.
              + "       COALESCE(SUM(CASE WHEN b.expiry_date > CURDATE() THEN b.qty_available END), 0) AS usable_stock, "
              // Finds the nearest expiry date among usable batches (next_expiry).
              + "       MIN(CASE WHEN b.expiry_date > CURDATE() AND b.qty_available > 0 THEN b.expiry_date END) AS next_expiry "
              // Joins medicine with its batches (LEFT JOIN keeps medicines that have no batch
              // yet).
              + "FROM medicine m LEFT JOIN batch b ON b.medicine_id = m.medicine_id "
              // Groups by medicine so each medicine appears once...
              + "GROUP BY m.medicine_id, m.medicine_name, m.generic_name, m.category, "
              // ...(all selected plain columns must be listed in GROUP BY).
              + "         m.unit_price, m.reorder_level, m.needs_prescription "
              // Sorts the list by medicine name.
              + "ORDER BY m.medicine_name");
    }

    // Marks that we replace post().
    @Override
    // Runs when the "New medicine" form is submitted.
    protected Object post(HttpServletRequest req) throws Exception {
        // Inserts a new row into the medicine table...
        Db.update("INSERT INTO medicine (medicine_name, generic_name, category, unit_price, reorder_level, needs_prescription) "
                        // ...with six `?` placeholders (safe against SQL injection).
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                // Reads name, generic name and category from the form (each required).
                param(req, "medicine_name"), param(req, "generic_name"), param(req, "category"),
                // Reads the unit price and the reorder level (a whole number).
                param(req, "unit_price"), intParam(req, "reorder_level"),
                // The checkbox is only sent when ticked, so "not null" means needs a prescription.
                req.getParameter("needs_prescription") != null);
        // Returns {"message": "Medicine added"} for the page to show.
        return message("message", "Medicine added");
    }
}
