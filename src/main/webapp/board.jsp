<%@ page language="java" contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" import="pharmacy.Db,java.util.*" %>
<%-- JSP page directive: Java page, HTML/UTF-8 output, imports Db and java.util. --%>
<%-- Includes helpers.jspf to get the h() method (HTML escaping). --%>
<%@ include file="/WEB-INF/jspf/helpers.jspf" %>
<%-- board.jsp: only the rows of the Stock board. index.jsp includes it, and app.js fetches it again to refresh the board. --%>
<%-- Starts a JSP scriptlet: plain Java code that runs on the server each time the page is requested. --%>
<%
  // JSP renders the stock board on the server: one row per medicine.
  // Creates an empty list that will hold one Map (column name -> value) per medicine.
  List<Map<String, Object>> meds = new ArrayList<>();
  // Variable that will keep a database error message, if there is one.
  String boardError = null;
  // Start of try: the database call may fail (for example MySQL not running).
  try {
      // Calls our own Db.query() (user-defined, Db.java) to run the SELECT below and fill the
      // list. Start of the SQL text.
      meds = Db.query("SELECT m.medicine_name, m.category, m.needs_prescription, m.reorder_level, "
          // SQL: usable stock = sum of quantities of batches that have not expired (expired
          // batches are not counted).
          + "COALESCE(SUM(CASE WHEN b.expiry_date > CURDATE() THEN b.qty_available END), 0) AS usable_stock "
          // SQL: every medicine, joined with its batches (LEFT JOIN keeps medicines that have no
          // batch).
          + "FROM medicine m LEFT JOIN batch b ON b.medicine_id = m.medicine_id "
          // SQL: GROUP BY because SUM() works per medicine.
          + "GROUP BY m.medicine_id, m.medicine_name, m.category, m.needs_prescription, m.reorder_level "
          // SQL: sort the board alphabetically by medicine name. Ends the Db.query() call.
          + "ORDER BY m.medicine_name");
  // If any error happens, catch it.
  } catch (Exception e) {
      // Keep the error text so the page can show it instead of crashing.
      boardError = e.getMessage();
  }
  // If there was an error, show it (next lines).
  if (boardError != null) {
// Ends the scriptlet so plain HTML can be written.
%>
  <%-- JSP expression: prints the error text. h() escapes it so it cannot break the HTML. --%>
  <p class="muted"><%= h(boardError) %></p>
<%-- Starts a new scriptlet. --%>
<%
  }
  // Row counter. It becomes the CSS variable - -i used for the staggered appear animation.
  int rowNo = 0;
  // Loop over every medicine in the list. Everything between here and the closing brace is
  // repeated once per medicine.
  for (Map<String, Object> m : meds) {
      // Reads usable stock from the row as a number (SUM() returns a Number such as BigDecimal).
      double usable = ((Number) m.get("usable_stock")).doubleValue();
      // Reads the reorder level (the minimum stock the pharmacy wants to keep).
      double reorderAt = ((Number) m.get("reorder_level")).doubleValue();
      // Percentage for the bar: usable stock compared with twice the reorder level, limited to
      // 100.
      int pct = (int) Math.min(100, Math.round(usable / Math.max(reorderAt * 2, 1) * 100));
      // true when stock is below the reorder level (shows the red REORDER badge).
      boolean low = usable < reorderAt;
      // Reads the needs_prescription value as text because MySQL may return it as true/false or
      // 1/0.
      String rx = String.valueOf(m.get("needs_prescription"));
      // true if the medicine needs a prescription.
      boolean needsRx = rx.equals("true") || rx.equals("1");
// Ends the scriptlet; the HTML below is the template for one row.
%>
  <%-- Starts one board row. < %= rowNo++ % > prints the counter and then adds 1. --%>
  <div class="brow" style="--i:<%= rowNo++ %>">
    <%-- Medicine name, category and an "Rx" mark when a prescription is needed. h() escapes every --%>
    <%-- value. --%>
    <div><b><%= h(m.get("medicine_name")) %></b><span class="cat"><%= h(m.get("category")) %><%= needsRx ? " &middot; Rx" : "" %></span></div>
    <%-- Bar container: class "low" is added when stock is low. data-w holds the bar width in --%>
    <%-- percent; app.js animates it. --%>
    <div class="tank <%= low ? "low" : "" %>"><i data-w="<%= pct %>"></i></div>
    <%-- Shows "usable / reorder level", for example 40 / 100. --%>
    <div class="qty"><%= (long) usable %> / <%= (long) reorderAt %></div>
    <%-- JSP if/else inside HTML: prints a REORDER badge when low, otherwise an OK badge. --%>
    <% if (low) { %><span class="badge REORDER">REORDER</span><% } else { %><span class="badge ok">OK</span><% } %>
  </div>
<%-- Closes the for loop that started at line 47. --%>
<% } %>
