package com.labellens.fx.api;

import com.labellens.fx.json.Json;
import com.labellens.fx.json.JsonObject;
import com.labellens.fx.model.Alternative;
import com.labellens.fx.model.DietitianOpinion;
import com.labellens.fx.model.DietitianReview;
import com.labellens.fx.model.Product;
import com.labellens.fx.model.SavedItem;
import com.labellens.fx.model.User;
import com.labellens.fx.model.UserProfile;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/**
 * Calls the LabelLens Express API (server/routes/api.ts). Every method blocks, so call them
 * from a background thread (see Ui.runAsync), never from the JavaFX thread.
 */
public final class ApiClient {

    private static final ApiClient INSTANCE = new ApiClient();

    private final HttpClient http = HttpClient.newBuilder()
            // HTTP/1.1: with HTTP/2, Java sends "Upgrade: h2c", which some Node servers reject
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final Session session = Session.get();

    private ApiClient() { }

    public static ApiClient get() {
        return INSTANCE;
    }

    // ------------------------------------------------------------------ auth

    /** Result of login/register: the token and the user. */
    public record AuthResult(String token, User user) { }

    public AuthResult login(String email, String password) throws ApiException {
        JsonObject body = new JsonObject().put("email", email).put("password", password);
        JsonObject res = send("POST", "/api/auth/login", body);
        return new AuthResult(res.getString("token"), User.fromJson(res.getObject("user")));
    }

    public AuthResult register(String name, String email, String password, boolean dietitian, String credentials)
            throws ApiException {
        JsonObject body = new JsonObject()
                .put("name", name).put("email", email).put("password", password)
                .put("role", dietitian ? "dietitian" : "user");
        if (dietitian) body.put("credentials", credentials);
        body.put("profile", new JsonObject().put("region", session.getRegion()));
        JsonObject res = send("POST", "/api/auth/register", body);
        return new AuthResult(res.getString("token"), User.fromJson(res.getObject("user")));
    }

    public User getMe() throws ApiException {
        return User.fromJson(send("GET", "/api/auth/me", null).getObject("user"));
    }

    public User updateProfile(UserProfile profile) throws ApiException {
        return User.fromJson(send("PUT", "/api/user/profile", profile.toJson()).getObject("user"));
    }

    // ------------------------------------------------------- history & favourites

    public List<SavedItem> getHistory() throws ApiException {
        return send("GET", "/api/user/history", null).getArray("history").mapObjects(SavedItem::fromJson);
    }

    public void recordHistory(Product p) throws ApiException {
        send("POST", "/api/user/history", summary(p));
    }

    public List<SavedItem> getFavorites() throws ApiException {
        return send("GET", "/api/user/favorites", null).getArray("favorites").mapObjects(SavedItem::fromJson);
    }

    public void addFavorite(Product p) throws ApiException {
        send("POST", "/api/user/favorites", summary(p));
    }

    public void removeFavorite(String barcode) throws ApiException {
        send("DELETE", "/api/user/favorites/" + enc(barcode), null);
    }

    private JsonObject summary(Product p) {
        return new JsonObject()
                .put("barcode", p.getBarcode()).put("name", p.getName()).put("brand", p.getBrand())
                .put("image", p.getImage()).put("healthScore", p.getAnalysis().getHealthScore());
    }

    // -------------------------------------------------------------- products

    public Product getProduct(String barcode) throws ApiException {
        return Product.fromJson(send("GET", "/api/products/barcode/" + enc(barcode) + regionQuery("?"), null)
                .getObject("product"));
    }

    public List<Product> search(String query, String filter) throws ApiException {
        String path = "/api/products/search?q=" + enc(query) + "&filter=" + enc(filter) + regionQuery("&");
        return send("GET", path, null).getArray("results").mapObjects(Product::fromJson);
    }

    /** Healthier alternatives plus the explanation text the API gives. */
    public record Alternatives(List<Alternative> items, String explanation, String categoryName) { }

    public Alternatives getAlternatives(String barcode) throws ApiException {
        JsonObject res = send("GET", "/api/products/" + enc(barcode) + "/alternatives" + regionQuery("?"), null);
        return new Alternatives(res.getArray("alternatives").mapObjects(Alternative::fromJson),
                res.getString("explanation"), res.getString("categoryName"));
    }

    public DietitianOpinion getDietitianOpinion(String barcode) throws ApiException {
        JsonObject body = new JsonObject().put("barcode", barcode).put("region", session.getRegion());
        return DietitianOpinion.fromJson(send("POST", "/api/ai/dietitian-opinion", body).getObject("opinion"));
    }

    /** Returns the AI analysis text, or the server's explanation of why AI is unavailable. */
    public String getAiInsights(Product p) throws ApiException {
        JsonObject body = new JsonObject()
                .put("productName", p.getName()).put("brand", p.getBrand())
                .put("ingredientsText", p.getIngredientsText())
                .put("healthScore", p.getAnalysis().getHealthScore())
                .put("allergens", p.getAllergensTags());
        JsonObject res = send("POST", "/api/ai/deep-insights", body);
        return res.getBoolean("available", false) ? res.getString("insights") : res.getString("message");
    }

    // ------------------------------------------------------- add a product

    /** Step 1: look the product up (label photos, Open Food Facts name match, AI web search). */
    public JsonObject lookupNewProduct(String barcode, String name, String brand, List<String> imageDataUrls)
            throws ApiException {
        JsonObject body = new JsonObject().put("barcode", barcode).put("name", name).put("brand", brand)
                .put("images", imageDataUrls).put("region", session.getRegion());
        return send("POST", "/api/products/contribute/lookup" + regionQuery("?"), body);
    }

    /** Step 2: save the reviewed draft. */
    public Product contributeProduct(JsonObject payload) throws ApiException {
        return Product.fromJson(send("POST", "/api/products/contribute" + regionQuery("?"), payload)
                .getObject("product"));
    }

    // ------------------------------------------------------- dietitian reviews

    public List<DietitianReview> getProductReviews(String barcode) throws ApiException {
        return send("GET", "/api/products/" + enc(barcode) + "/reviews", null)
                .getArray("reviews").mapObjects(DietitianReview::fromJson);
    }

    public List<DietitianReview> getMyReviews() throws ApiException {
        return send("GET", "/api/dietitian/reviews", null).getArray("reviews").mapObjects(DietitianReview::fromJson);
    }

    public void saveReview(String barcode, String verdict, int rating, String comment, List<String> suitableFor)
            throws ApiException {
        JsonObject body = new JsonObject().put("barcode", barcode).put("verdict", verdict)
                .put("rating", rating).put("comment", comment).put("suitableFor", suitableFor);
        send("POST", "/api/dietitian/reviews", body);
    }

    public void deleteReview(String barcode) throws ApiException {
        send("DELETE", "/api/dietitian/reviews/" + enc(barcode), null);
    }

    public JsonObject checkHealth() throws ApiException {
        return send("GET", "/api/health", null);
    }

    // ------------------------------------------------------------- plumbing

    private String regionQuery(String prefix) {
        return prefix + "region=" + enc(session.getRegion());
    }

    private static String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private JsonObject send(String method, String path, JsonObject body) throws ApiException {
        // The Express server listens on IPv4 only, but Java may resolve "localhost" to IPv6 (::1) first
        String base = session.getServerUrl().replaceFirst("^(?<scheme>https?://)localhost(?=[:/]|$)", "${scheme}127.0.0.1");
        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(base + path))
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");
        String token = session.getToken();
        if (token != null) req.header("Authorization", "Bearer " + token);
        req.method(method, body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(Json.stringify(body), StandardCharsets.UTF_8));

        HttpResponse<String> res;
        try {
            res = http.send(req.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ApiException("Can't reach the LabelLens server at " + session.getServerUrl()
                    + ". Is it running (npm run dev)? (" + e.getClass().getSimpleName() + ")", 0);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("Request cancelled", 0);
        } catch (IllegalArgumentException e) {
            throw new ApiException("The server address is not valid: " + session.getServerUrl(), 0);
        }

        JsonObject data = Json.parseObject(res.body());
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            String msg = data.getString("error", data.getString("message", "Request failed with status " + res.statusCode()));
            throw new ApiException(msg, res.statusCode());
        }
        return data;
    }
}
