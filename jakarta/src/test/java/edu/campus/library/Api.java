package edu.campus.library;

import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Black-box HTTP helpers shared by the tests. Only knows a base URL and the two users.
 * Base URL: -Dapi.base=http://localhost:8080/library (IntelliJ) or http://localhost:8080 (Docker).
 * Users: the same local properties file the server reads (-Dlibrary.users.file, LIBRARY_USERS_FILE,
 * or ../users.local.properties next to the jakarta folder).
 */
final class Api {

    static final String BASE = System.getProperty("api.base", "http://localhost:8080");
    static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");
    private static final Properties USERS = loadUsers();

    /** A caller: null means anonymous. */
    record User(String name, String password) {
        String basicHeader() {
            return "Basic " + Base64.getEncoder()
                    .encodeToString((name + ":" + password).getBytes(StandardCharsets.UTF_8));
        }
    }

    static final User ANONYMOUS = null;
    static final User LIBRARIAN = user("librarian");
    static final User STUDENT = user("student");

    private Api() {
    }

    static long createBook(String title) throws Exception {
        HttpResponse<String> response = post(LIBRARIAN, "/api/books",
                "{\"title\":\"" + title + "\",\"author\":\"Test Author\",\"isbn\":\"9780000000000\"}");
        assertEquals(201, response.statusCode(), response.body());
        return idOf(response.body());
    }

    static long createMember() throws Exception {
        HttpResponse<String> response = post(ANONYMOUS, "/api/members",
                "{\"name\":\"Test Member\",\"email\":\"member" + System.nanoTime() + "@campus.edu\"}");
        assertEquals(201, response.statusCode(), response.body());
        return idOf(response.body());
    }

    static HttpResponse<String> borrow(User user, long bookId, long memberId) throws Exception {
        return post(user, "/api/loans", "{\"bookId\":" + bookId + ",\"memberId\":" + memberId + "}");
    }

    static boolean isAvailable(long bookId) throws Exception {
        String body = get("/api/books/" + bookId).body();
        assertTrue(body.matches("(?s).*\"available\"\\s*:\\s*(true|false).*"), body);
        return body.matches("(?s).*\"available\"\\s*:\\s*true.*");
    }

    static void assertProblemJson(HttpResponse<String> response, int status) {
        String contentType = response.headers().firstValue("Content-Type").orElse("");
        assertTrue(contentType.startsWith("application/problem+json"), "Content-Type was: " + contentType);
        String body = response.body();
        assertTrue(body.matches("(?s).*\"type\"\\s*:\\s*\"[^\"]+\".*"), "Body was: " + body);
        assertTrue(body.matches("(?s).*\"title\"\\s*:\\s*\"[^\"]+\".*"), "Body was: " + body);
        assertTrue(body.matches("(?s).*\"status\"\\s*:\\s*" + status + "\\b.*"), "Body was: " + body);
    }

    static long idOf(String json) {
        Matcher matcher = ID.matcher(json);
        assertTrue(matcher.find(), "No id in: " + json);
        return Long.parseLong(matcher.group(1));
    }

    static HttpRequest.Builder request(User user, String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(BASE + path)).header("Accept", "application/json");
        return user == null ? builder : builder.header("Authorization", user.basicHeader());
    }

    static HttpResponse<String> get(String path) throws Exception {
        return send(request(ANONYMOUS, path).GET().build());
    }

    static HttpResponse<String> post(User user, String path, String json) throws Exception {
        HttpRequest.Builder builder = request(user, path);
        if (json == null) {
            builder.POST(HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json));
        }
        return send(builder.build());
    }

    static HttpResponse<String> send(HttpRequest request) throws Exception {
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static User user(String name) {
        String password = USERS.getProperty(name + ".password");
        if (password == null) {
            throw new IllegalStateException("No " + name + ".password in the users file. Copy users.example.properties "
                    + "to users.local.properties (repository root) and set the passwords the server uses.");
        }
        return new User(name, password);
    }

    private static Properties loadUsers() {
        Path file = Stream.of(System.getProperty("library.users.file"), System.getenv("LIBRARY_USERS_FILE"),
                        "../users.local.properties", "users.local.properties")
                .filter(p -> p != null && Files.isRegularFile(Path.of(p)))
                .map(Path::of)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No users file found: copy users.example.properties "
                        + "to users.local.properties in the repository root"));
        Properties props = new Properties();
        try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return props;
    }
}
