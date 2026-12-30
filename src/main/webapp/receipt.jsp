<%@ page language="java" contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" import="pharmacy.Db,java.util.*" %>
<%-- JSP page directive: Java page, HTML/UTF-8 output, imports Db and java.util. --%>
<%-- Includes helpers.jspf so this page can also use h() to escape text. --%>
<%@ include file="/WEB-INF/jspf/helpers.jspf" %>
<%-- Starts a scriptlet (Java code that runs on the server). --%>
<%
  // receipt.jsp?sale_id=5  ->  printable bill, built on the server
  // Will hold the bill header row (sale id, date, total, customer).
  Map<String, Object> sale = null;
  // Will hold the bill lines (one per batch used).
  List<Map<String, Object>> lines = new ArrayList<>();
  // Will hold an error message if something goes wrong.
  String error = null;
  // Start of try.
  try {
      // request is a JSP implicit object. getParameter("sale_id") reads the number from the URL;
      // Integer.parseInt turns it into an int.
      int saleId = Integer.parseInt(request.getParameter("sale_id"));
      // Runs the bill-header SQL through our own Db.query(). Start of the SQL.
      List<Map<String, Object>> found = Db.query(
          // SQL: sale number, date, total and the customer name and phone.
          "SELECT s.sale_id, s.sale_date, s.total_amount, c.customer_name, c.phone "
        // SQL: join sale with customer; ? is filled with saleId (a PreparedStatement parameter, so
        // no SQL injection).
        + "FROM sale s JOIN customer c ON c.customer_id = s.customer_id WHERE s.sale_id = ?", saleId);
      // If the query returned no row, the bill does not exist.
      if (found.isEmpty()) {
          // Set a friendly error message.
          error = "Bill number " + saleId + " was not found.";
      // Otherwise the bill exists.
      } else {
          // Take the one header row.
          sale = found.get(0);
          // Second query: the lines of the bill. Start of the SQL.
          lines = Db.query(
              // SQL: medicine, batch used, expiry, quantity and unit price of each line.
              "SELECT m.medicine_name, b.batch_no, b.expiry_date, si.quantity, si.unit_price, "
            // SQL: line total = quantity x price.
            + "       si.quantity * si.unit_price AS line_total "
            // SQL: sale_item joined with batch.
            + "FROM sale_item si JOIN batch b ON b.batch_id = si.batch_id "
            // SQL: and with medicine to get the name.
            + "JOIN medicine m ON m.medicine_id = b.medicine_id "
            // SQL: only this sale, sorted by medicine and expiry; saleId is the ? value.
            + "WHERE si.sale_id = ? ORDER BY m.medicine_name, b.expiry_date", saleId);
      }
  // Catch: the sale_id in the URL is missing or not a number.
  } catch (NumberFormatException e) {
      // Message that tells the user the correct URL.
      error = "Open this page like receipt.jsp?sale_id=1";
  // Catch anything else (for example a database error).
  } catch (Exception e) {
      // Keep the error text.
      error = e.getMessage();
  }
// Ends the scriptlet. The rest of the file is HTML with small Java pieces.
%>
<%-- Declares an HTML5 page. --%>
<!DOCTYPE html>
<%-- Opens the html tag. --%>
<html lang="en">
<%-- Opens the head. --%>
<head>
<%-- Sets UTF-8 so the rupee sign and other characters show correctly. --%>
<meta charset="UTF-8">
<%-- Browser tab title. --%>
<title>Pharmacy FEFO | Bill</title>
<%-- Starts the page CSS (kept inside this file so the receipt is self-contained and prints cleanly). --%>
<style>
  /* CSS: page font, width, centering and text colour. */
  body { font-family: "Segoe UI", system-ui, sans-serif; max-width: 760px; margin: 2rem auto; padding: 0 1rem; color: #14232a; }
  /* CSS: heading font. */
  h1 { font-family: Georgia, serif; margin: 0 0 .2rem; }
  /* CSS: the table uses the full width. */
  table { width: 100%; border-collapse: collapse; margin-top: 1rem; }
  /* CSS: cell padding and a thin line under each row. */
  th, td { text-align: left; padding: .5rem .6rem; border-bottom: 1px solid #d5dedc; }
  /* CSS: number columns are right aligned. */
  th.num, td.num { text-align: right; }
  /* CSS: the total line. */
  .total { text-align: right; font-size: 1.3rem; margin-top: 1rem; }
  /* CSS: row that holds the Print button and the back link. */
  .actions { margin-top: 1.5rem; display: flex; gap: .8rem; }
  /* CSS: look of the buttons and the link. */
  .actions a, .actions button { padding: .5rem 1rem; border: 1px solid #14232a; background: #fff; border-radius: 8px; cursor: pointer; text-decoration: none; color: inherit; font: inherit; }
  /* CSS: error text colour. */
  .error { color: #b3261e; }
  /* CSS: when printing, hide the buttons. */
  @media print { .actions { display: none; } }
</style>
</head>
<%-- Opens the body. --%>
<body>
<%-- Page heading. --%>
<h1>Pharmacy FEFO</h1>
<%-- JSP if: when there is an error, show only the error. --%>
<% if (error != null) { %>
  <%-- Prints the error text, escaped with h(). --%>
  <p class="error"><%= h(error) %></p>
<%-- Else branch: the bill exists, so print it. --%>
<% } else { %>
  <%-- Prints bill number and date from the header row. --%>
  <p>Bill <b>#<%= h(sale.get("sale_id")) %></b> &middot; <%= h(sale.get("sale_date")) %><br>
     <%-- Prints the customer name and phone. --%>
     Customer: <%= h(sale.get("customer_name")) %> (<%= h(sale.get("phone")) %>)</p>
  <%-- Opens the bill table. --%>
  <table>
    <%-- Table heading row. --%>
    <tr><th>Medicine</th><th>Batch</th><th>Expiry</th><th class="num">Qty</th><th class="num">Price</th><th class="num">Line total</th></tr>
<%-- JSP loop: repeats the <tr> below once for every bill line. --%>
<%   for (Map<String, Object> line : lines) { %>
    <%-- Opens one table row. --%>
    <tr>
      <%-- Medicine name. --%>
      <td><%= h(line.get("medicine_name")) %></td>
      <%-- Batch used (FEFO picked this one). --%>
      <td><%= h(line.get("batch_no")) %></td>
      <%-- Expiry date of that batch. --%>
      <td><%= h(line.get("expiry_date")) %></td>
      <%-- Quantity taken. --%>
      <td class="num"><%= h(line.get("quantity")) %></td>
      <%-- Unit price. --%>
      <td class="num"><%= h(line.get("unit_price")) %></td>
      <%-- Line total. --%>
      <td class="num"><%= h(line.get("line_total")) %></td>
    </tr>
<%-- Closes the for loop. --%>
<%   } %>
  </table>
  <%-- Prints the bill total with the rupee sign. --%>
  <p class="total">Total: <b>&#8377;<%= h(sale.get("total_amount")) %></b></p>
<%-- Closes the else block. --%>
<% } %>
<%-- Print button (browser print dialog) and a link back to the app. --%>
<div class="actions"><button onclick="window.print()">Print</button><a href="index.jsp">Back to the app</a></div>
<%-- Includes the shared footer (with the current year). --%>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
