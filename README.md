# Pharmacy FEFO - Servlets + JDBC

Pharmacy stock system that always sells the **batch that expires first** (FEFO = First Expiry, First Out).
This is the simplified Advanced Java version of the DBMS project: no Node.js, no stored procedures.
All the logic is plain Java (servlets + JDBC) and the front end is JSP pages plus plain CSS/JS.

## Run it
1. Install **JDK 17+** and **MySQL 8** (service running).
2. Open `db.properties` and put your MySQL password.
3. Double-click **`start.bat`**. First run downloads Tomcat 10.1 and the MySQL driver (internet needed).
4. The browser opens `http://localhost:8080`. The database `pharmacy_java` and demo data are created automatically.
   Use the "Reset demo data" button on the dashboard to start over.

## Structure
```
database/schema.sql          tables + demo data
db.properties                MySQL host, user, password
src/main/java/pharmacy/
  Db.java                    JDBC helper: connect, query, update
  Json.java                  tiny JSON writer
  ApiServlet.java            base class: get()/post() return an object, it becomes JSON
  *Servlet.java              one small servlet per page (Dashboard, Medicine, Batch, ...)
  DispenseServlet.java       the FEFO logic (the important file)
  Setup.java, InitListener   create the database on startup
src/main/webapp/
  index.jsp                  main page (JSP): draws the stock board on the server
  receipt.jsp                printable bill: receipt.jsp?sale_id=N
  WEB-INF/jspf/              shared JSP pieces: helpers (h()), topbar, footer
  css/style.css, js/app.js   design and front-end logic
start.bat                    build + deploy + run
```

## How FEFO works (DispenseServlet)
1. `setAutoCommit(false)` starts a transaction.
2. For each cart item: `SELECT ... WHERE expiry_date > CURDATE() ORDER BY expiry_date FOR UPDATE`.
3. Take stock from the first batch; if it is not enough, continue with the next batch.
4. Insert one `sale_item` per batch used and reduce `qty_available`.
5. `commit()` if all items succeed, otherwise `rollback()` so nothing is half-saved.

## Removed to keep it simple
Stored procedures, triggers, audit log and alerts, MySQL roles (DCL), SQL console, public tunnel, Three.js 3D effects.
The checks they did (no expired sale, no negative stock) now live in `DispenseServlet` and in `CHECK` constraints.

## Testing note
The servlets were compiled and run against a fake servlet API and a fake JDBC driver, and the UI against a mock server.
It was not run on a real Tomcat/MySQL/Windows here. If something fails on first run, read the console window:
connection errors point to `db.properties`.
