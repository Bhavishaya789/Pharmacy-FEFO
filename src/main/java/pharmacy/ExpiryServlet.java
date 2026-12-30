// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports @WebServlet.
import jakarta.servlet.annotation.WebServlet;
// Imports the request object.
import jakarta.servlet.http.HttpServletRequest;
// Imports LinkedHashMap to build the result object.
import java.util.LinkedHashMap;
// Imports Map.
import java.util.Map;

/** GET /api/expiry : batches expiring in 30 days + already expired stock.  POST : write off expired stock. */
// Maps the URL `/api/expiry` to this servlet.
@WebServlet("/api/expiry")
// Declares the servlet extending ApiServlet.
public class ExpiryServlet extends ApiServlet {

    // Marks that we replace get().
    @Override
    // Runs when the Expiry page opens.
    protected Object get(HttpServletRequest req) throws Exception {
        // Creates the result object that will hold two lists.
        Map<String, Object> out = new LinkedHashMap<>();
        // Adds a list called "expiring" (the next query).
        out.put("expiring", Db.query(
                // Selects batch number, medicine, supplier and expiry date.
                "SELECT b.batch_no, m.medicine_name, s.supplier_name, b.expiry_date, "
              // Calculates days left and the units still available.
              + "       DATEDIFF(b.expiry_date, CURDATE()) AS days_left, b.qty_available, "
              // Calculates value at risk (units x cost price).
              + "       b.qty_available * b.cost_price AS value_at_risk "
              // Joins batch with medicine...
              + "FROM batch b JOIN medicine m ON m.medicine_id = b.medicine_id "
              // ...and with supplier.
              + "JOIN supplier s ON s.supplier_id = b.supplier_id "
              // Only batches with stock that have not expired yet...
              + "WHERE b.qty_available > 0 AND b.expiry_date > CURDATE() "
              // ...but expire within 30 days.
              + "  AND b.expiry_date <= CURDATE() + INTERVAL 30 DAY "
              // Nearest expiry first.
              + "ORDER BY b.expiry_date"));
        // Adds a list called "expired" (the next query).
        out.put("expired", Db.query(
                // Selects batch number, medicine and expiry date.
                "SELECT b.batch_no, m.medicine_name, b.expiry_date, "
              // Calculates how many days ago it expired and the units left.
              + "       DATEDIFF(CURDATE(), b.expiry_date) AS days_expired, b.qty_available, "
              // Calculates the loss value of the expired stock.
              + "       b.qty_available * b.cost_price AS loss_value "
              // Joins batch with medicine.
              + "FROM batch b JOIN medicine m ON m.medicine_id = b.medicine_id "
              // Only batches that still hold stock but are already expired.
              + "WHERE b.qty_available > 0 AND b.expiry_date <= CURDATE() "
              // Oldest expiry first.
              + "ORDER BY b.expiry_date"));
        // Returns both lists as one JSON object.
        return out;
    }

    /** Write-off = set the quantity of every expired batch to zero. */
    // Marks that we replace post().
    @Override
    // Runs when "Write off expired stock" is confirmed.
    protected Object post(HttpServletRequest req) throws Exception {
        // Sets qty_available to 0 for every expired batch and counts the rows changed.
        int batches = Db.update("UPDATE batch SET qty_available = 0 WHERE qty_available > 0 AND expiry_date <= CURDATE()");
        // Returns {"written_off": number of batches}.
        return message("written_off", batches);
    }
}
