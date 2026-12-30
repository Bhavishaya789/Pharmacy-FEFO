// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports @WebServlet.
import jakarta.servlet.annotation.WebServlet;
// Imports the request object.
import jakarta.servlet.http.HttpServletRequest;
// Imports BigDecimal for exact money calculations.
import java.math.BigDecimal;
// Imports JDBC classes (Connection, PreparedStatement, ResultSet, Statement, SQLException).
import java.sql.*;
// Imports collections (List, ArrayList, Map, LinkedHashMap).
import java.util.*;

/**
 * The heart of the project: FEFO (First Expiry, First Out) dispensing.
 *
 * GET  /api/dispense?medicine_id=1  -> the order in which batches will be used
 * POST /api/dispense                -> sell a whole cart as ONE transaction
 *        customer_id = 2
 *        items       = "1:50,3:10"   (medicineId:quantity, comma separated)
 */
// Maps the URL `/api/dispense` to this servlet.
@WebServlet("/api/dispense")
// Declares the servlet extending ApiServlet.
public class DispenseServlet extends ApiServlet {

    // Marks that we replace get().
    @Override
    // Runs for the FEFO preview chips on the Dispense page.
    protected Object get(HttpServletRequest req) throws Exception {
        // Runs the SELECT with one parameter and returns the rows.
        return Db.query(
                // Selects batch number, expiry date, days left and units available.
                "SELECT batch_no, expiry_date, DATEDIFF(expiry_date, CURDATE()) AS days_left, qty_available "
              // Only batches of the chosen medicine that have stock and are not expired.
              + "FROM batch WHERE medicine_id = ? AND qty_available > 0 AND expiry_date > CURDATE() "
              // ORDER BY expiry_date ASC puts the earliest expiry first (that is FEFO). The id
              // comes from the request.
              + "ORDER BY expiry_date ASC", intParam(req, "medicine_id"));
    }

    // Marks that we replace post().
    @Override
    // Runs when the "Dispense (FEFO)" button is pressed.
    protected Object post(HttpServletRequest req) throws Exception {
        // Reads the customer id from the form.
        int customerId = intParam(req, "customer_id");
        // Reads the cart text and splits it at commas into one entry per medicine.
        String[] items = param(req, "items").split(",");

        // Opens one database connection for the whole sale (closed automatically at the end).
        try (Connection con = Db.connect()) {
            // Turns off auto-commit, which starts a transaction: nothing is saved until commit().
            con.setAutoCommit(false);                       // START TRANSACTION
            // Start of the inner try that lets us roll back on any error.
            try {
                // Creates the sale row and remembers its id.
                int saleId = createSale(con, customerId);
                // Starts the bill total at zero.
                BigDecimal total = BigDecimal.ZERO;

                // Loops over each cart entry.
                for (String item : items) {                 // each item looks like "medicineId:quantity"
                    // Splits "medicineId:quantity" at the colon.
                    String[] part = item.split(":");
                    // Calls sellFefo() for this medicine and adds the returned amount to the
                    // total.
                    total = total.add(sellFefo(con, saleId, Integer.parseInt(part[0]), Integer.parseInt(part[1])));
                }

                // Prepares an UPDATE to store the final total in the sale row.
                try (PreparedStatement ps = con.prepareStatement("UPDATE sale SET total_amount = ? WHERE sale_id = ?")) {
                    // Sets the first `?` to the total.
                    ps.setBigDecimal(1, total);
                    // Sets the second `?` to the sale id.
                    ps.setInt(2, saleId);
                    // Runs the UPDATE.
                    ps.executeUpdate();
                }
                // commit() saves everything permanently: the whole cart succeeded.
                con.commit();                               // everything worked: save it

                // Creates the bill object to send back to the browser.
                Map<String, Object> bill = new LinkedHashMap<>();
                // Adds the sale id.
                bill.put("sale_id", saleId);
                // Adds the total amount.
                bill.put("total", total);
                // Adds "lines": the list of batches used...
                bill.put("lines", Db.query(
                        // ...selecting medicine, batch, expiry date, quantity and unit price...
                        "SELECT m.medicine_name, b.batch_no, b.expiry_date, si.quantity, si.unit_price, "
                      // ...and the line total for each.
                      + "       si.quantity * si.unit_price AS line_total "
                      // Reads sale items and joins their batch...
                      + "FROM sale_item si JOIN batch b ON b.batch_id = si.batch_id "
                      // ...and the medicine of that batch.
                      + "JOIN medicine m ON m.medicine_id = b.medicine_id "
                      // Only items of this sale, sorted by medicine and expiry date.
                      + "WHERE si.sale_id = ? ORDER BY m.medicine_name, b.expiry_date", saleId));
                // Returns the bill as JSON.
                return bill;
            // If anything failed (not enough stock, bad data, SQL error)...
            } catch (Exception e) {
                // ...rollback() undoes every change made in this sale, so nothing is half-saved.
                con.rollback();                             // something failed: undo everything
                // Re-throws the error so ApiServlet sends it to the page as {"error": ...}.
                throw e;
            }
        }
    }

    /** Insert an empty sale row and return its id. */
    // Private helper method that creates the sale row.
    private int createSale(Connection con, int customerId) throws SQLException {
        // Prepares the INSERT and asks JDBC to return the generated id.
        try (PreparedStatement ps = con.prepareStatement(
                // Inserts only the customer; date and total use their defaults.
                "INSERT INTO sale (customer_id) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            // Sets the customer id in the `?`.
            ps.setInt(1, customerId);
            // Runs the INSERT.
            ps.executeUpdate();
            // Reads the generated keys (the new sale id).
            try (ResultSet keys = ps.getGeneratedKeys()) {
                // Moves to the first key.
                keys.next();
                // Returns the new sale id.
                return keys.getInt(1);
            }
        }
    }

    /**
     * Take 'qty' units of one medicine from the batches that expire first.
     * If one batch is not enough, the rest comes from the next batch.
     * Returns the amount to pay for this medicine.
     */
    // Private method with the FEFO logic for one medicine in the cart.
    private BigDecimal sellFefo(Connection con, int saleId, int medicineId, int qty) throws SQLException {
        // Rejects a quantity of zero or less.
        if (qty <= 0) throw new IllegalArgumentException("Quantity must be more than zero");

        // 1. name and price of the medicine
        // Variable for the medicine name.
        String name;
        // Variable for the unit price.
        BigDecimal price;
        // Prepares a SELECT for the medicine's name and price.
        try (PreparedStatement ps = con.prepareStatement("SELECT medicine_name, unit_price FROM medicine WHERE medicine_id = ?")) {
            // Sets the medicine id.
            ps.setInt(1, medicineId);
            // Runs the query.
            try (ResultSet rs = ps.executeQuery()) {
                // If no row was found, the medicine does not exist: stop with an error.
                if (!rs.next()) throw new IllegalArgumentException("Medicine not found");
                // Reads the name.
                name = rs.getString("medicine_name");
                // Reads the price.
                price = rs.getBigDecimal("unit_price");
            }
        }

        // 2. usable batches, earliest expiry first (expired batches are never selected)
        // Creates a list that will hold {batch_id, qty_available} pairs.
        List<int[]> batches = new ArrayList<>();            // each entry: {batch_id, qty_available}
        // Prepares the batch SELECT.
        try (PreparedStatement ps = con.prepareStatement(
                // Selects batch id and available quantity...
                "SELECT batch_id, qty_available FROM batch "
              // ...only for this medicine, with stock and not expired (expired batches are never
              // sold).
              + "WHERE medicine_id = ? AND qty_available > 0 AND expiry_date > CURDATE() "
              // ORDER BY expiry_date ASC = earliest expiry first. FOR UPDATE locks these rows so
              // nobody else can sell them at the same moment.
              + "ORDER BY expiry_date ASC FOR UPDATE")) {   // FOR UPDATE locks these rows during the sale
            // Sets the medicine id.
            ps.setInt(1, medicineId);
            // Runs the query.
            try (ResultSet rs = ps.executeQuery()) {
                // Adds each batch to the list as a small array.
                while (rs.next()) batches.add(new int[]{rs.getInt("batch_id"), rs.getInt("qty_available")});
            }
        }

        // 3. take from each batch until the quantity is complete
        // `needed` is how many units are still missing.
        int needed = qty;
        // Loops over the batches in FEFO order.
        for (int[] batch : batches) {
            // Stops as soon as the full quantity has been taken.
            if (needed == 0) break;
            // Takes the smaller number: all of this batch, or only what is still needed.
            int take = Math.min(batch[1], needed);

            // Prepares an UPDATE that reduces the batch stock.
            try (PreparedStatement ps = con.prepareStatement("UPDATE batch SET qty_available = qty_available - ? WHERE batch_id = ?")) {
                // Sets how many units to remove.
                ps.setInt(1, take);
                // Sets which batch.
                ps.setInt(2, batch[0]);
                // Runs the UPDATE.
                ps.executeUpdate();
            }
            // Prepares an INSERT of a sale item (one bill line).
            try (PreparedStatement ps = con.prepareStatement(
                    // Columns: sale, batch, quantity and price.
                    "INSERT INTO sale_item (sale_id, batch_id, quantity, unit_price) VALUES (?, ?, ?, ?)")) {
                // Sets the sale id.
                ps.setInt(1, saleId);
                // Sets the batch id.
                ps.setInt(2, batch[0]);
                // Sets the quantity taken from this batch.
                ps.setInt(3, take);
                // Sets the unit price.
                ps.setBigDecimal(4, price);
                // Runs the INSERT.
                ps.executeUpdate();
            }
            // Reduces the still-needed quantity by what was taken.
            needed -= take;
        }

        // If units are still missing, all usable batches are empty.
        if (needed > 0) {
            // Throws "Not enough non-expired stock..." which triggers the rollback in post().
            throw new IllegalArgumentException("Not enough non-expired stock for " + name + " (short by " + needed + ")");
        }
        // Returns price x quantity, the amount to pay for this medicine.
        return price.multiply(BigDecimal.valueOf(qty));
    }
}
