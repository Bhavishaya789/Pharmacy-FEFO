// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports @WebServlet.
import jakarta.servlet.annotation.WebServlet;
// Imports the request object.
import jakarta.servlet.http.HttpServletRequest;
// Imports LocalDate (built-in Java class for a date without time) to compare dates.
import java.time.LocalDate;
// Imports DateTimeParseException, the error thrown when a date text is not valid.
import java.time.format.DateTimeParseException;

/** GET /api/batches : every batch with its expiry status.  POST : receive a new batch from a supplier. */
// Maps the URL `/api/batches` to this servlet.
@WebServlet("/api/batches")
// Declares the servlet extending ApiServlet.
public class BatchServlet extends ApiServlet {

    // Marks that we replace get().
    @Override
    // Runs when the browser asks for the batch list (Inventory page).
    protected Object get(HttpServletRequest req) throws Exception {
        // Runs the SELECT and returns the rows.
        return Db.query(
                // Selects batch id and number plus the medicine and supplier names.
                "SELECT b.batch_id, b.batch_no, m.medicine_id, m.medicine_name, s.supplier_name, "
              // Selects the dates and calculates days left until expiry (negative if expired).
              + "       b.mfg_date, b.expiry_date, DATEDIFF(b.expiry_date, CURDATE()) AS days_left, "
              // Selects quantities received and still available, and the cost price.
              + "       b.qty_received, b.qty_available, b.cost_price, "
              // Starts a status column: EXPIRED when the expiry date is today or earlier...
              + "       CASE WHEN b.expiry_date <= CURDATE() THEN 'EXPIRED' "
              // ...EXPIRING when it expires within 30 days...
              + "            WHEN b.expiry_date <= CURDATE() + INTERVAL 30 DAY THEN 'EXPIRING' "
              // ...otherwise SAFE.
              + "            ELSE 'SAFE' END AS expiry_status "
              // Reads from the batch table.
              + "FROM batch b "
              // Joins medicine to get the medicine name.
              + "JOIN medicine m ON m.medicine_id = b.medicine_id "
              // Joins supplier to get the supplier name.
              + "JOIN supplier s ON s.supplier_id = b.supplier_id "
              // Sorts by medicine name, then nearest expiry first.
              + "ORDER BY m.medicine_name, b.expiry_date");
    }

    // Marks that we replace post().
    @Override
    // Runs when the "New batch" form is submitted.
    protected Object post(HttpServletRequest req) throws Exception {
        // Reads the quantity as a whole number.
        int qty = intParam(req, "qty");

        // date rules: manufactured today or earlier, expiry at least 10 days after today (the receiving date)
        // Today's date from the computer clock (built-in LocalDate.now()). Today is the receiving
        // date.
        LocalDate today = LocalDate.now();
        // Two variables for the manufacturing date and the expiry date.
        LocalDate mfg, expiry;
        // Start of try: converting text to dates may fail.
        try {
            // Reads mfg_date with param() (user-defined) and converts the text 2026-12-31 into a
            // LocalDate.
            mfg = LocalDate.parse(param(req, "mfg_date"));
            // Same for expiry_date.
            expiry = LocalDate.parse(param(req, "expiry_date"));
        // If a date is not written correctly, catch the error.
        } catch (DateTimeParseException e) {
            // Reply with a friendly message instead of a technical error.
            throw new IllegalArgumentException("Dates must look like 2026-12-31");
        }
        // Rule 1: a medicine cannot be manufactured in the future.
        if (mfg.isAfter(today)) throw new IllegalArgumentException("Manufacturing date cannot be in the future");
        // Rule 2: the expiry date must not be before today + 10 days.
        if (expiry.isBefore(today.plusDays(10))) {
            // Error message that tells the exact earliest allowed date.
            throw new IllegalArgumentException("Expiry date must be at least 10 days after today (" + today.plusDays(10) + " or later)");
        }

        // Inserts a new batch row...
        Db.update("INSERT INTO batch (batch_no, medicine_id, supplier_id, mfg_date, expiry_date, "
                        // ...with eight `?` placeholders.
                        + "qty_received, qty_available, cost_price) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                // Reads batch number, medicine id and supplier id from the form.
                param(req, "batch_no"), intParam(req, "medicine_id"), intParam(req, "supplier_id"),
                // Reads dates and cost; the quantity is used twice because received = available
                // for a new batch.
                param(req, "mfg_date"), param(req, "expiry_date"), qty, qty, param(req, "cost_price"));
        // Returns {"message": "Batch received"}.
        return message("message", "Batch received");
    }
}
