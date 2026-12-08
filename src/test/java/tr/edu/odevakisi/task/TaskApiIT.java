package tr.edu.odevakisi.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TaskApiIT {
    @LocalServerPort private int port;
    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void taskCanBeCreatedListedCompletedAndDeleted() throws Exception {
        HttpResponse<String> created = send("POST", "/api/tasks", "{\"title\":\"Fen ödevi\"}");
        assertEquals(201, created.statusCode());
        assertTrue(created.body().contains("\"title\":\"Fen ödevi\""));
        long id = readId(created.body());

        HttpResponse<String> listed = send("GET", "/api/tasks", null);
        assertTrue(listed.body().contains("\"id\":" + id));

        HttpResponse<String> completed = send("PUT", "/api/tasks/" + id + "/complete", null);
        assertEquals(200, completed.statusCode());
        assertTrue(completed.body().contains("\"completed\":true"));

        HttpResponse<String> deleted = send("DELETE", "/api/tasks/" + id, null);
        assertEquals(204, deleted.statusCode());
        HttpResponse<String> afterDelete = send("GET", "/api/tasks", null);
        assertTrue(!afterDelete.body().contains("\"id\":" + id));
    }

    private long readId(String json) {
        Matcher matcher = Pattern.compile("\\\"id\\\":\\s*(\\d+)").matcher(json);
        if (!matcher.find()) throw new AssertionError("Görev yanıtında id bulunamadı: " + json);
        return Long.parseLong(matcher.group(1));
    }

    private HttpResponse<String> send(String method, String path, String jsonBody) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (jsonBody != null) {
            request.header("Content-Type", "application/json");
            request.method(method, HttpRequest.BodyPublishers.ofString(jsonBody));
        } else if (method.equals("GET")) {
            request.GET();
        } else {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
