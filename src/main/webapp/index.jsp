<%@ page language="java" contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%-- JSP page directive: tells Tomcat this is a Java page and the output is HTML in UTF-8. --%>
<%-- Tells the browser this is an HTML5 document. --%>
<!DOCTYPE html>
<%-- Opens the page; `lang="en"` says the text is English. --%>
<html lang="en">
<%-- Opens the head (information about the page, not shown on it). --%>
<head>
<%-- Sets the text encoding to UTF-8 so symbols like the rupee sign display correctly. --%>
<meta charset="UTF-8">
<%-- Makes the page scale properly on phones. --%>
<meta name="viewport" content="width=device-width, initial-scale=1">
<%-- The title shown in the browser tab. --%>
<title>Pharmacy FEFO | Expiry-first dispensing</title>
<%-- Loads the stylesheet css/style.css (all colours and animations). --%>
<link rel="stylesheet" href="css/style.css">
</head>
<%-- Opens the body (the visible page). --%>
<body>
<%-- The animated background: three blurred coloured blobs (decoration only, hidden from screen --%>
<%-- readers). --%>
<div class="bg" aria-hidden="true"><i class="blob b1"></i><i class="blob b2"></i><i class="blob b3"></i></div>

<%-- JSP include directive: pastes the top bar (brand and six tabs) from topbar.jspf. This replaces --%>
<%-- the 15 header lines that were copied in the old index.html. --%>
<%@ include file="/WEB-INF/jspf/topbar.jspf" %>

<%-- Opens the main content area. --%>
<main>
  <%-- Comment: the Dashboard section starts here. --%>
  <!-- ============ DASHBOARD ============ -->
  <%-- The Dashboard section; `active` means it is visible at the start. --%>
  <section class="view active" id="view-dashboard">
    <%-- Opens the hero (big heading) block. --%>
    <div class="hero">
      <%-- Small label above the title; now also mentions JSP. --%>
      <p class="eyebrow">Servlets &middot; JSP &middot; JDBC &middot; MySQL</p>
      <%-- The big heading, with "nearest expiry" in a shiny gradient. --%>
      <h1>Sell the <span class="shine">nearest expiry</span> first.</h1>
      <%-- One-sentence explanation of FEFO. --%>
      <p class="lead">Every sale automatically picks the batch that expires first, skips expired stock, and splits across batches when one is not enough.</p>
    </div>
    <%-- Empty box where JavaScript puts the six statistic cards. --%>
    <div class="stats" id="stats"></div>

    <%-- Heading row "Stock board" with a small explanation. --%>
    <div class="section-head reveal"><h2>Stock board</h2><span class="muted small">Usable stock per medicine (expired batches not counted)</span></div>
    <%-- Stock board container. <jsp:include page="board.jsp" /> is a dynamic include: at request --%>
    <%-- time Tomcat runs board.jsp and puts its output here. The same file is fetched again by --%>
    <%-- app.js to refresh the board. --%>
    <div class="board" id="board"><jsp:include page="board.jsp" /></div>

    <%-- Heading "How FEFO works". --%>
    <div class="section-head reveal"><h2>How FEFO works</h2></div>
    <%-- Opens the row of three explanation cards. --%>
    <div class="steps">
      <%-- Card 1: Sort by expiry (ORDER BY expiry_date). --%>
      <article class="card reveal" style="--i:0"><span class="stepno">1</span><h3>Sort by expiry</h3><p>Batches of the medicine are read with <code>ORDER BY expiry_date</code>, so the nearest expiry comes first, not the oldest delivery.</p></article>
      <%-- Card 2: Split across batches. --%>
      <article class="card reveal" style="--i:1"><span class="stepno">2</span><h3>Split across batches</h3><p>If one batch has too few units, the servlet takes what it can and moves to the next batch in the same sale.</p></article>
      <%-- Card 3: All or nothing (one transaction, rollback on error). --%>
      <article class="card reveal" style="--i:2"><span class="stepno">3</span><h3>All or nothing</h3><p>The whole cart runs in one JDBC transaction. Any error means <code>rollback()</code>, so stock and bills never disagree.</p></article>
    </div>
    <%-- Button that resets the demo data (handled in app.js). --%>
    <div class="center"><button class="btn ghost" id="resetBtn">Reset demo data</button></div>
  </section>

  <%-- Comment: the Inventory section starts here. --%>
  <!-- ============ INVENTORY ============ -->
  <%-- The Inventory section (hidden until its tab is clicked). --%>
  <section class="view" id="view-inventory">
    <%-- Page title and short description. --%>
    <div class="page-title"><h2>Inventory</h2><p class="muted">Every batch on the shelf, with how much life it has left.</p></div>
    <%-- Opens the toolbar with the filters. --%>
    <div class="toolbar">
      <%-- Dropdown to filter by medicine (filled by JavaScript). --%>
      <select id="invMedicine"></select>
      <%-- Opens the group of status filter chips. --%>
      <div class="chips" id="invChips">
        <%-- Chip "All" (active at start); `data-f` holds the filter value. --%>
        <button class="chip on" data-f="ALL">All</button>
        <%-- Chip "Safe". --%>
        <button class="chip" data-f="SAFE">Safe</button>
        <%-- Chip "Expiring". --%>
        <button class="chip" data-f="EXPIRING">Expiring</button>
        <%-- Chip "Expired". --%>
        <button class="chip" data-f="EXPIRED">Expired</button>
      </div>
    </div>
    <%-- Card with an empty table that JavaScript fills with batches. --%>
    <div class="card table-card"><table id="invTable"></table></div>
  </section>

  <%-- Comment: the Dispense section starts here. --%>
  <!-- ============ DISPENSE ============ -->
  <%-- The Dispense section. --%>
  <section class="view" id="view-dispense">
    <%-- Page title and description. --%>
    <div class="page-title"><h2>Dispense</h2><p class="muted">Build a cart. The servlet decides which batches to use.</p></div>
    <%-- Opens a two-column layout (form on the left, cart on the right). --%>
    <div class="two">
      <%-- Left card: the form. --%>
      <div class="card pad">
        <%-- Label for the customer field. --%>
        <label>Customer</label>
        <%-- Row containing the dropdown and the "+ New" button. --%>
        <div class="row">
          <%-- Customer dropdown (filled by JavaScript). --%>
          <select id="dCustomer"></select>
          <%-- Button that shows or hides the "new customer" mini form. --%>
          <button class="btn small ghost" id="newCustToggle" type="button">+ New</button>
        </div>
        <%-- Hidden mini form for adding a customer. --%>
        <div class="inline-form" id="newCust" hidden>
          <%-- Input for the customer name. --%>
          <input id="ncName" placeholder="Customer name">
          <%-- Input for the customer phone. --%>
          <input id="ncPhone" placeholder="Phone">
          <%-- Button that saves the new customer. --%>
          <button class="btn small" id="ncSave" type="button">Save customer</button>
        </div>

        <%-- Label for the medicine field. --%>
        <label>Medicine</label>
        <%-- Medicine dropdown (filled by JavaScript). --%>
        <select id="dMedicine"></select>
        <%-- Box where the FEFO batch order chips appear. --%>
        <div class="fefo-preview" id="fefoPreview"></div>

        <%-- Label for the quantity field. --%>
        <label>Quantity</label>
        <%-- Row containing the quantity box and the add button. --%>
        <div class="row">
          <%-- Number input for the quantity (minimum 1, starts at 10). --%>
          <input id="dQty" type="number" min="1" value="10">
          <%-- "Add to cart" button. --%>
          <button class="btn primary" id="addCart" type="button">Add to cart</button>
        </div>
      </div>

      <%-- Right card: the cart. --%>
      <div class="card pad cart">
        <%-- Cart heading. --%>
        <h3>Cart</h3>
        <%-- Empty list where cart items appear. --%>
        <ul id="cartList" class="cart-list"></ul>
        <%-- Line showing the estimated total; the rupee symbol is written as `&#8377;`. --%>
        <div class="cart-total"><span>Estimated total</span><strong id="cartTotal">&#8377;0.00</strong></div>
        <%-- The "Dispense (FEFO)" button that sends the cart to the servlet. --%>
        <button class="btn primary wide" id="dispenseBtn" type="button">Dispense (FEFO)</button>
      </div>
    </div>
    <%-- Hidden card where the bill is shown after a sale. --%>
    <div class="card pad bill" id="bill" hidden></div>
  </section>

  <%-- Comment: the Expiry section starts here. --%>
  <!-- ============ EXPIRY ============ -->
  <%-- The Expiry section. --%>
  <section class="view" id="view-expiry">
    <%-- Page title and description. --%>
    <div class="page-title"><h2>Expiry watch</h2><p class="muted">Sell expiring batches first, return them, or write off what has expired.</p></div>
    <%-- Heading for the "expiring in 30 days" table. --%>
    <h3 class="sub">Expiring in the next 30 days</h3>
    <%-- Card with the empty table for expiring batches. --%>
    <div class="card table-card"><table id="expiringTable"></table></div>
    <%-- Heading "Already expired" and the red "Write off expired stock" button. --%>
    <div class="section-head"><h3 class="sub nomargin">Already expired</h3><button class="btn danger small" id="writeOff">Write off expired stock</button></div>
    <%-- Card with the empty table for expired batches. --%>
    <div class="card table-card"><table id="expiredTable"></table></div>
  </section>

  <%-- Comment: the Receive section starts here. --%>
  <!-- ============ RECEIVE ============ -->
  <%-- The Receive section. --%>
  <section class="view" id="view-receive">
    <%-- Page title and description. --%>
    <div class="page-title"><h2>Receive stock</h2><p class="muted">Record a new batch from a supplier, or add a new medicine.</p></div>
    <%-- Opens the two-column layout (two forms). --%>
    <div class="two">
      <%-- The "New batch" form. --%>
      <form class="card pad" id="receiveForm">
        <%-- Form heading. --%>
        <h3>New batch</h3>
        <%-- Batch number field (required). --%>
        <label>Batch number</label><input name="batch_no" placeholder="e.g. DL-D404" required>
        <%-- Medicine dropdown (filled by JavaScript). --%>
        <label>Medicine</label><select name="medicine_id" id="rMedicine"></select>
        <%-- Supplier dropdown (filled by JavaScript). --%>
        <label>Supplier</label><select name="supplier_id" id="rSupplier"></select>
        <%-- Opens a two-column grid for the smaller fields. --%>
        <div class="grid2">
          <%-- Manufacturing date field. --%>
          <div><label>Manufactured</label><input name="mfg_date" type="date" required></div>
          <%-- Expiry date field. The label now says 10+ days; app.js sets the earliest allowed date --%>
          <%-- (today + 10 days) and the server checks it again. --%>
          <div><label>Expires (10+ days from today)</label><input name="expiry_date" type="date" required></div>
          <%-- Quantity field (whole number, minimum 1). --%>
          <div><label>Quantity</label><input name="qty" type="number" min="1" required></div>
          <%-- Cost price field (minimum 0.01, two decimals). --%>
          <div><label>Cost price (&#8377;)</label><input name="cost_price" type="number" step="0.01" min="0.01" required></div>
        </div>
        <%-- Submit button "Receive batch". --%>
        <button class="btn primary wide" type="submit">Receive batch</button>
      </form>

      <%-- The "New medicine" form. --%>
      <form class="card pad" id="medicineForm">
        <%-- Form heading. --%>
        <h3>New medicine</h3>
        <%-- Brand name field. --%>
        <label>Brand name</label><input name="medicine_name" required>
        <%-- Generic name field. --%>
        <label>Generic name</label><input name="generic_name" required>
        <%-- Category field. --%>
        <label>Category</label><input name="category" placeholder="e.g. Antibiotic" required>
        <%-- Opens a two-column grid. --%>
        <div class="grid2">
          <%-- Unit price field. --%>
          <div><label>Unit price (&#8377;)</label><input name="unit_price" type="number" step="0.01" min="0.01" required></div>
          <%-- Reorder level field (starts at 50). --%>
          <div><label>Reorder level</label><input name="reorder_level" type="number" min="0" value="50" required></div>
        </div>
        <%-- Checkbox "Needs prescription". --%>
        <label class="check"><input type="checkbox" name="needs_prescription"> Needs prescription</label>
        <%-- Submit button "Add medicine". --%>
        <button class="btn wide" type="submit">Add medicine</button>
      </form>
    </div>
  </section>

  <%-- Comment: the Reports section starts here. --%>
  <!-- ============ REPORTS ============ -->
  <%-- The Reports section. --%>
  <section class="view" id="view-reports">
    <%-- Page title and description. --%>
    <div class="page-title"><h2>Reports</h2><p class="muted">Revenue, supplier stock and the sales register.</p></div>
    <%-- Opens the two-column layout. --%>
    <div class="two">
      <%-- Card with the revenue bars (filled by JavaScript). --%>
      <div class="card pad"><h3>Revenue per medicine</h3><div id="revBars"></div></div>
      <%-- Card with the supplier stock value table. --%>
      <div class="card pad"><h3>Supplier stock value</h3><table id="supTable"></table>
        <%-- Heading "Never sold" and the empty box for the medicine names. --%>
        <h3 class="mt">Never sold</h3><div id="neverSold" class="tags"></div></div>
    </div>
    <%-- Heading "Sales register". --%>
    <h3 class="sub">Sales register</h3>
    <%-- Card with the empty sales table. --%>
    <div class="card table-card"><table id="salesTable"></table></div>
  </section>
</main>

<%-- JSP include directive: pastes the footer (with the current year) from footer.jspf. --%>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
<%-- Empty box where small pop-up messages (toasts) are shown. --%>
<div id="toasts"></div>
<%-- Loads the JavaScript file that makes everything work. --%>
<script src="js/app.js"></script>
</body>
</html>
