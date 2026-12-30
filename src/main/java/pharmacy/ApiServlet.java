// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports HttpServlet, the base class of all servlets.
import jakarta.servlet.http.HttpServlet;
// Imports the request object (what the browser sent).
import jakarta.servlet.http.HttpServletRequest;
// Imports the response object (what we send back).
import jakarta.servlet.http.HttpServletResponse;
// Imports IOException, thrown when writing the response fails.
import java.io.IOException;
// Imports LinkedHashMap, used to build small result objects.
import java.util.LinkedHashMap;
// Imports Map.
import java.util.Map;

/**
 * Base class for every servlet in this project.
 * doGet / doPost call get() / post() in the child servlet, turn the returned object
 * into JSON, and report any error as {"error": "..."} so the page can show it.
 */
// Declares an abstract class (cannot be used alone, only extended by other servlets).
public abstract class ApiServlet extends HttpServlet {

    /** Child servlets override the one(s) they support. */
    // Default get(): child servlets override this to answer GET requests (reading data).
    protected Object get(HttpServletRequest req) throws Exception {
        // If a child does not override it, the user sees this error message.
        throw new IllegalArgumentException("GET is not supported here");
    }

    // Default post(): child servlets override this to answer POST requests (saving data).
    protected Object post(HttpServletRequest req) throws Exception {
        // If a child does not override it, the user sees this error message.
        throw new IllegalArgumentException("POST is not supported here");
    }

    // Marks that we replace the servlet's normal doGet.
    @Override
    // Tomcat calls doGet when the browser sends a GET request.
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // Passes the work to respond() with isPost = false.
        respond(req, resp, false);
    }

    // Marks that we replace the servlet's normal doPost.
    @Override
    // Tomcat calls doPost when the browser sends a POST request.
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // Passes the work to respond() with isPost = true.
        respond(req, resp, true);
    }

    // Shared method that does the work for both GET and POST.
    private void respond(HttpServletRequest req, HttpServletResponse resp, boolean isPost) throws IOException {
        // Reads form data as UTF-8 so special characters are not broken.
        req.setCharacterEncoding("UTF-8");
        // Tells the browser that the reply is JSON.
        resp.setContentType("application/json;charset=UTF-8");
        // Tells the browser never to cache the answer, so data is always fresh.
        resp.setHeader("Cache-Control", "no-store");
        // Variable that will hold whatever the child servlet returns.
        Object result;
        // Start of the try block.
        try {
            // Calls post() or get() depending on the request type.
            result = isPost ? post(req) : get(req);
        // If anything goes wrong (validation, SQL, stock error)...
        } catch (Exception e) {
            // ...set the HTTP status to 400 (bad request).
            resp.setStatus(400);
            // Builds {"error": "message"} so the web page can show it in a toast.
            result = message("error", e.getMessage() == null ? e.toString() : e.getMessage());
        }
        // Converts the result to JSON and writes it to the browser.
        resp.getWriter().write(Json.of(result));
    }

    // ---------- small helpers used by the servlets ----------

    /** Required text parameter. */
    // Reads a required text value sent by the form.
    protected static String param(HttpServletRequest req, String name) {
        // Gets the raw value by name.
        String v = req.getParameter(name);
        // If it is missing or empty, stop with a message naming the field.
        if (v == null || v.trim().isEmpty()) throw new IllegalArgumentException("Please fill in: " + name);
        // Returns the value with extra spaces removed.
        return v.trim();
    }

    /** Required whole-number parameter. */
    // Reads a required whole number sent by the form.
    protected static int intParam(HttpServletRequest req, String name) {
        // Try to convert text to a number.
        try {
            // Reads the text with param() and converts it with Integer.parseInt().
            return Integer.parseInt(param(req, name));
        // If the text is not a valid number...
        } catch (NumberFormatException e) {
            // ...throw a clear error message.
            throw new IllegalArgumentException("Not a valid number: " + name);
        }
    }

    // Small helper that builds a one-entry result such as {"written_off": 3}.
    protected static Map<String, Object> message(String key, Object value) {
        // Creates a new ordered map.
        Map<String, Object> m = new LinkedHashMap<>();
        // Puts the single key/value pair in the map.
        m.put(key, value);
        // Returns the map.
        return m;
    }
}
