package com.claimsworkbench;

import java.net.URI;
import java.net.http.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.assertThat;

@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ClaimsApiTest {
    @LocalServerPort int port;
    final HttpClient client = HttpClient.newHttpClient();
    final JsonMapper json = JsonMapper.builder().findAndAddModules().build();

    String call(String path, String body, UUID key, int expected) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/claims" + path));
        if (key != null) request.header("Idempotency-Key", key.toString());
        if (body != null) request.header("Content-Type", "application/json")
                .method(path.endsWith("estimate") ? "PATCH" : "POST", HttpRequest.BodyPublishers.ofString(body));
        var response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(expected);
        return response.body();
    }

    String get(String path) throws Exception { return call(path, null, null, 200); }

    @Test
    void filtersSortsAndTotalsBeyondPage() throws Exception {
        var result = json.readTree(get("?status=APPROVED&sort=outstandingLiability,desc&size=1"));
        assertThat(result.get("totalElements").asInt()).isEqualTo(3);
        assertThat(result.get("items").size()).isEqualTo(1);
        assertThat(result.at("/items/0/claimNumber").asString()).isEqualTo("CLM-1012");
        assertThat(result.at("/summary/outstandingExposure").asString()).isEqualTo("600000.00");
        assertThat(get("?search=amit&priority=LOW&claimType=Motor")).contains("CLM-1001");
        assertThat(get("?search=missing")).contains("\"outstandingExposure\":\"0.00\"");
        for (String type : java.util.List.of("Motor", "Property")) {
            var filtered = json.readTree(get("?claimType=" + type));
            assertThat(filtered.get("totalElements").asInt()).isEqualTo(6);
            for (var row : filtered.get("items")) assertThat(row.get("claimType").asString()).isEqualTo(type);
        }
        call("?claimType=Health", null, null, 400);
        call("?size=0", null, null, 400);
        call("?sort=bad", null, null, 400);
        call("/9999", null, null, 404);
    }

    @Test
    void handlesVersionsPaymentReplayAndSettlement() throws Exception {
        var id = "/" + json.readTree(get("?search=CLM-1003")).at("/items/0/id").asLong();
        var key = UUID.randomUUID();
        String body = """
                {"amount":"75000.00","paymentDate":"2026-12-01","reference":"test","version":0}
                """;
        call(id + "/transitions", "{\"targetStatus\":\"SETTLED\",\"version\":0}", null, 422);
        call(id + "/payments", body.replace("75000","75001"), key, 422);
        call(id + "/payments", body.replace("75000.00","-1.00"), key, 400);
        var paid = call(id + "/payments", body, key, 200);
        assertThat(paid).contains("\"version\":1", "\"outstandingLiability\":\"0.00\"");
        assertThat(call(id + "/payments", body, key, 200)).isEqualTo(paid);
        call(id + "/payments", body.replace("test","different"), key, 409);
        call(id + "/notes", "{\"content\":\"stale\",\"version\":0}", null, 409);
        assertThat(json.readTree(get(id + "/payments")).size()).isEqualTo(2);
        call(id + "/transitions", "{\"targetStatus\":\"SETTLED\",\"version\":1}", null, 200);
        call(id + "/transitions", "{\"targetStatus\":\"CLOSED\",\"version\":2}", null, 200);
        call(id + "/notes", "{\"content\":\"closed\",\"version\":3}", null, 422);
        assertThat(get(id + "/activities")).contains("RECORD_PAYMENT","CLOSED");
    }

    @Test
    void revisesAndReleasesEstimateWithHistory() throws Exception {
        var id = "/" + json.readTree(get("?search=CLM-1002")).at("/items/0/id").asLong();
        call(id + "/estimate", """
                {"estimatedTotalCost":"120.25","reason":"review","version":0}
                """, null, 200);
        call(id + "/notes", "{\"content\":\"checked\",\"version\":1}", null, 200);
        assertThat(get(id + "/notes")).contains("checked");
        call(id + "/transitions", "{\"targetStatus\":\"REJECTED\",\"version\":2}", null, 422);
        call(id + "/transitions", """
                {"targetStatus":"REJECTED","reason":"duplicate","version":2}
                """, null, 200);
        assertThat(get(id)).contains("\"estimatedTotalCost\":\"0.00\"");
        assertThat(get(id + "/activities")).contains("RELEASE_ESTIMATE","120.25");
    }

    @Test
    void simultaneousPaymentsCannotBothConsumeTheSameBalance() throws Exception {
        var id = "/" + json.readTree(get("?search=CLM-1003")).at("/items/0/id").asLong();
        var uri = URI.create("http://127.0.0.1:" + port + "/api/v1/claims" + id + "/payments");
        var request = HttpRequest.newBuilder(uri).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                    {"amount":"60000.00","paymentDate":"2026-12-01","reference":"race","version":0}
                    """));
        var first = client.sendAsync(request.setHeader("Idempotency-Key", UUID.randomUUID().toString()).build(),
                HttpResponse.BodyHandlers.ofString());
        var second = client.sendAsync(request.setHeader("Idempotency-Key", UUID.randomUUID().toString()).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(java.util.List.of(first.join().statusCode(), second.join().statusCode()))
                .containsExactlyInAnyOrder(200, 409);
        assertThat(get(id)).contains("\"outstandingLiability\":\"15000.00\"");
        assertThat(json.readTree(get(id + "/payments")).size()).isEqualTo(2);
        assertThat(json.readTree(get(id + "/activities")).size()).isEqualTo(2);
    }

    @Test
    void recordsRepairerContactAndAttachmentMetadata() throws Exception {
        var id = "/" + json.readTree(get("?search=CLM-1001")).at("/items/0/id").asLong();
        var body = """
                {"version":0,"content":"Estimate received by phone","repairerName":"Example Garage",
                 "attachment":{"fileName":"estimate.pdf","sizeBytes":1250,"mediaType":"application/pdf"}}
                """;
        call(id + "/notes", body.replace("1250","-1"), null, 400);
        call(id + "/notes", body, null, 200);
        var notes = json.readTree(get(id + "/notes"));
        assertThat(notes.size()).isEqualTo(1);
        assertThat(notes.at("/0/repairerName").asString()).isEqualTo("Example Garage");
        assertThat(notes.at("/0/attachment/fileName").asString()).isEqualTo("estimate.pdf");
        assertThat(notes.at("/0/attachment/sizeBytes").asLong()).isEqualTo(1250);
        assertThat(notes.at("/0/attachment/mediaType").asString()).isEqualTo("application/pdf");
    }
}
