// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports @WebServlet.
import jakarta.servlet.annotation.WebServlet;
// Imports the request object.
import jakarta.servlet.http.HttpServletRequest;
// Imports LinkedHashMap.
import java.util.LinkedHashMap;
// Imports Map.
import java.util.Map;

/** GET /api/reports : revenue, supplier stock value, never-sold medicines and the sales register. */
// Maps the URL `/api/reports` to this servlet.
@WebServlet("/api/reports")
// Declares the servlet extending ApiServlet.
public class ReportServlet extends ApiServlet {

    // Marks that we replace get().
    @Override
    // Runs when the Reports page opens.
    protected Object get(HttpServletRequest req) throws Exception {
        // Creates the result object that will hold four lists.
        Map<String, Object> out = new LinkedHashMap<>();

        // Adds the "revenue" list.
        out.put("revenue", Db.query(
                // Per medicine: total units sold and total revenue (quantity x price).
                "SELECT m.medicine_name, SUM(si.quantity) AS units_sold, SUM(si.quantity * si.unit_price) AS revenue "
              // Reads sale items and joins their batch...
              + "FROM sale_item si JOIN batch b ON b.batch_id = si.batch_id "
              // ...and the medicine of that batch.
              + "JOIN medicine m ON m.medicine_id = b.medicine_id "
              // Groups per medicine and sorts by highest revenue.
              + "GROUP BY m.medicine_name ORDER BY revenue DESC"));

        // Adds the "suppliers" list.
        out.put("suppliers", Db.query(
                // Per supplier: name, city and number of batches.
                "SELECT s.supplier_name, s.city, COUNT(b.batch_id) AS batches, "
              // Adds the stock value (units x cost price), 0 when there is none.
              + "       COALESCE(SUM(b.qty_available * b.cost_price), 0) AS stock_value "
              // LEFT JOIN keeps suppliers with no batches; only non-expired batches count.
              + "FROM supplier s LEFT JOIN batch b ON b.supplier_id = s.supplier_id AND b.expiry_date > CURDATE() "
              // Groups per supplier and sorts by highest stock value.
              + "GROUP BY s.supplier_id, s.supplier_name, s.city ORDER BY stock_value DESC"));

        // Adds the "never_sold" list.
        out.put("never_sold", Db.query(
                // Selects medicines whose id is NOT IN the list of sold medicines...
                "SELECT medicine_name, category FROM medicine WHERE medicine_id NOT IN "
              // ...which is built from the sale items.
              + "(SELECT b.medicine_id FROM sale_item si JOIN batch b ON b.batch_id = si.batch_id)"));

        // Adds the "sales" register list.
        out.put("sales", Db.query(
                // Selects sale id, date, customer, medicine, batch and expiry date.
                "SELECT s.sale_id, s.sale_date, c.customer_name, m.medicine_name, b.batch_no, b.expiry_date, "
              // Adds quantity, unit price and the line total.
              + "       si.quantity, si.unit_price, si.quantity * si.unit_price AS line_total "
              // Starts from the sale and joins the customer...
              + "FROM sale s JOIN customer c ON c.customer_id = s.customer_id "
              // ...the sale items...
              + "JOIN sale_item si ON si.sale_id = s.sale_id "
              // ...the batch used...
              + "JOIN batch b ON b.batch_id = si.batch_id "
              // ...and the medicine.
              + "JOIN medicine m ON m.medicine_id = b.medicine_id "
              // Newest sale first, limited to the last 100 rows.
              + "ORDER BY s.sale_id DESC, b.expiry_date LIMIT 100"));
        // Returns the four lists as one JSON object.
        return out;
    }
}
