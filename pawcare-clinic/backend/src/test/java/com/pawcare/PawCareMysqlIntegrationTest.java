package com.pawcare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "PAWCARE_RUN_MYSQL_TESTS", matches = "true")
class PawCareMysqlIntegrationTest {
  @LocalServerPort private int port;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private ObjectMapper objectMapper;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  @BeforeEach
  void resetTestDatabaseToNineSeedStays() {
    jdbcTemplate.execute("DELETE FROM reschedule_logs");
    jdbcTemplate.execute("DELETE FROM stays");
    jdbcTemplate.execute("ALTER TABLE stays AUTO_INCREMENT = 1");
    jdbcTemplate.execute("ALTER TABLE reschedule_logs AUTO_INCREMENT = 1");
    jdbcTemplate.execute(
        """
        INSERT INTO stays (pet_name, owner_name, kennel_type, check_in_date, nights, total_price, status, reschedule_count, total_fee, discount, final_amount) VALUES
          ('Milo',  'Nguyen Minh Anh', 'SMALL', '2026-12-25', 2, 400000, 'BOOKED',    0, 0, 0, NULL),
          ('Bong',  'Tran Quoc Bao',   'SMALL', '2026-12-22', 3, 600000, 'BOOKED',    0, 0, 0, NULL),
          ('Lucky', 'Le Thu Ha',       'LARGE', '2026-12-20', 2, 500000, 'BOOKED',    0, 0, 0, NULL),
          ('Kiki',  'Pham Gia Huy',    'SMALL', '2026-12-28', 1, 200000, 'CANCELLED', 0, 0, 0, NULL),
          ('Max',   'Do Hai Nam',      'LARGE', '2026-12-15', 2, 500000, 'COMPLETED', 0, 0, 0, 500000),
          ('Su',    'Vo Lan Chi',      'SMALL', '2026-12-26', 1, 200000, 'BOOKED',    0, 0, 0, NULL),
          ('Bi',    'Hoang Duc Anh',   'SMALL', '2026-12-26', 1, 200000, 'BOOKED',    0, 0, 0, NULL),
          ('Na',    'Bui Thanh Mai',   'SMALL', '2026-12-26', 1, 200000, 'BOOKED',    0, 0, 0, NULL),
          ('Xoai',  'Dang Quang Vinh', 'SMALL', '2026-12-26', 1, 200000, 'BOOKED',    0, 0, 0, NULL)
        """);
  }

  private HttpResponse<String> send(String method, String path, String jsonBody) throws Exception {
    HttpRequest.Builder builder =
        HttpRequest.newBuilder()
            .uri(URI.create("http://127.0.0.1:" + port + path))
            .header("Content-Type", "application/json");
    if (jsonBody != null) {
      builder.method(method, HttpRequest.BodyPublishers.ofString(jsonBody));
    } else {
      builder.method(method, HttpRequest.BodyPublishers.noBody());
    }
    return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
  }

  @Test
  void issue1SearchCreateCancelAndEdgeCasesPersistInMysql() throws Exception {
    HttpResponse<String> health = send("GET", "/api/health", null);
    assertEquals(200, health.statusCode());
    assertEquals("2026-12-20", objectMapper.readTree(health.body()).get("today").asText());

    HttpResponse<String> all = send("GET", "/api/stays", null);
    assertEquals(200, all.statusCode());
    JsonNode allJson = objectMapper.readTree(all.body());
    assertEquals(9, allJson.size());
    for (int i = 1; i < allJson.size(); i++) {
      assertTrue(allJson.get(i - 1).get("id").asLong() < allJson.get(i).get("id").asLong());
    }

    HttpResponse<String> searchSpaces = send("GET", "/api/stays?petName=%20milo%20", null);
    assertEquals(200, searchSpaces.statusCode());
    assertEquals("Milo", objectMapper.readTree(searchSpaces.body()).get(0).get("petName").asText());

    HttpResponse<String> searchUpper = send("GET", "/api/stays?petName=MIL", null);
    assertEquals(200, searchUpper.statusCode());
    assertEquals("Milo", objectMapper.readTree(searchUpper.body()).get(0).get("petName").asText());

    assertEquals(400, send("GET", "/api/stays?status=INVALID", null).statusCode());

    HttpResponse<String> createSmall =
        send(
            "POST",
            "/api/stays",
            """
            {"petName":"Biscuit","ownerName":"Nam","kennelType":"SMALL","checkInDate":"2026-12-24","nights":2}
            """);
    assertEquals(201, createSmall.statusCode());
    JsonNode createdSmall = objectMapper.readTree(createSmall.body());
    assertEquals(400_000, createdSmall.get("totalPrice").asInt());
    long createdId = createdSmall.get("id").asLong();

    HttpResponse<String> createLarge =
        send(
            "POST",
            "/api/stays",
            """
            {"petName":"Rex","ownerName":"Lan","kennelType":"LARGE","checkInDate":"2026-12-26","nights":3}
            """);
    assertEquals(201, createLarge.statusCode());
    assertEquals(750_000, objectMapper.readTree(createLarge.body()).get("totalPrice").asInt());

    // Capacity 4 SMALL full on 2026-12-26
    assertEquals(
        409,
        send(
                "POST",
                "/api/stays",
                """
                {"petName":"FullSmall","ownerName":"Huy","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1}
                """)
            .statusCode());

    // Decimal nights, bad calendar date, past date, 0/31 nights -> 400
    assertEquals(
        400,
        send(
                "POST",
                "/api/stays",
                """
                {"petName":"Dec","ownerName":"A","kennelType":"SMALL","checkInDate":"2026-12-24","nights":1.5}
                """)
            .statusCode());
    assertEquals(
        400,
        send(
                "POST",
                "/api/stays",
                """
                {"petName":"BadDate","ownerName":"A","kennelType":"SMALL","checkInDate":"2026-02-31","nights":1}
                """)
            .statusCode());
    assertEquals(
        400,
        send(
                "POST",
                "/api/stays",
                """
                {"petName":"Past","ownerName":"A","kennelType":"SMALL","checkInDate":"2026-12-19","nights":1}
                """)
            .statusCode());

    // Boundary nights 1 and 30 on TODAY 2026-12-20
    assertEquals(
        201,
        send(
                "POST",
                "/api/stays",
                """
                {"petName":"OneNight","ownerName":"A","kennelType":"SMALL","checkInDate":"2026-12-20","nights":1}
                """)
            .statusCode());
    assertEquals(
        201,
        send(
                "POST",
                "/api/stays",
                """
                {"petName":"ThirtyNights","ownerName":"B","kennelType":"SMALL","checkInDate":"2026-12-20","nights":30}
                """)
            .statusCode());

    // Cancel BOOKED keeps record in MySQL
    HttpResponse<String> cancelRes = send("PATCH", "/api/stays/" + createdId + "/cancel", null);
    assertEquals(200, cancelRes.statusCode());
    assertEquals("CANCELLED", objectMapper.readTree(cancelRes.body()).get("status").asText());
    String dbStatus =
        jdbcTemplate.queryForObject(
            "SELECT status FROM stays WHERE id = ?", String.class, createdId);
    assertEquals("CANCELLED", dbStatus);

    assertEquals(409, send("PATCH", "/api/stays/4/cancel", null).statusCode());
    assertEquals(409, send("PATCH", "/api/stays/5/cancel", null).statusCode());
    assertEquals(404, send("PATCH", "/api/stays/999/cancel", null).statusCode());
  }

  @Test
  void issue2RescheduleFeesHistoryAndRollbackInMysql() throws Exception {
    // #1 Milo: 2026-12-25 -> 2026-12-27 (5 days notice -> 0 fee)
    HttpResponse<String> miloRes =
        send("PATCH", "/api/stays/1/reschedule", "{\"newCheckInDate\":\"2026-12-27\"}");
    assertEquals(200, miloRes.statusCode());
    assertEquals(0, objectMapper.readTree(miloRes.body()).get("fee").asInt());

    // #2 Bong: 2026-12-22 -> 2026-12-24 (2 days notice -> 90,000), then -> 2026-12-25 (4 days -> 0), 3rd -> 409
    HttpResponse<String> bong1 =
        send("PATCH", "/api/stays/2/reschedule", "{\"newCheckInDate\":\"2026-12-24\"}");
    assertEquals(200, bong1.statusCode());
    assertEquals(90_000, objectMapper.readTree(bong1.body()).get("fee").asInt());

    HttpResponse<String> bong2 =
        send("PATCH", "/api/stays/2/reschedule", "{\"newCheckInDate\":\"2026-12-25\"}");
    assertEquals(200, bong2.statusCode());
    assertEquals(0, objectMapper.readTree(bong2.body()).get("fee").asInt());
    assertEquals(90_000, objectMapper.readTree(bong2.body()).get("stay").get("totalFee").asInt());
    assertEquals(2, objectMapper.readTree(bong2.body()).get("history").size());

    assertEquals(
        409,
        send("PATCH", "/api/stays/2/reschedule", "{\"newCheckInDate\":\"2026-12-27\"}").statusCode());

    Integer logCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM reschedule_logs WHERE stay_id = 2", Integer.class);
    assertEquals(2, logCount);

    // #3 Lucky (LARGE, 2026-12-20 -> 2026-12-26): 0 days notice -> 150,000, allowed even though SMALL is full
    HttpResponse<String> luckyRes =
        send("PATCH", "/api/stays/3/reschedule", "{\"newCheckInDate\":\"2026-12-26\"}");
    assertEquals(200, luckyRes.statusCode());
    assertEquals(150_000, objectMapper.readTree(luckyRes.body()).get("fee").asInt());

    // #1 Milo trying to reschedule to full SMALL 2026-12-26 -> 409, and logs unchanged (still 1)
    assertEquals(
        409,
        send("PATCH", "/api/stays/1/reschedule", "{\"newCheckInDate\":\"2026-12-26\"}").statusCode());
    assertEquals(
        1,
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM reschedule_logs WHERE stay_id = 1", Integer.class));

    // Past check-in date (< TODAY) booked stay -> 409
    jdbcTemplate.execute(
        "INSERT INTO stays (pet_name, owner_name, kennel_type, check_in_date, nights, total_price, status) VALUES ('Old','Owner','SMALL','2026-12-19',1,200000,'BOOKED')");
    Long oldId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM stays", Long.class);
    assertEquals(
        409,
        send("PATCH", "/api/stays/" + oldId + "/reschedule", "{\"newCheckInDate\":\"2026-12-27\"}")
            .statusCode());
  }

  @Test
  void issue3CompleteWithPaw10AndDailyReportsInMysql() throws Exception {
    // Reschedule #2 Bong (totalPrice 600,000 -> fee 90,000), then complete with PAW10 -> discount 60,000, finalAmount 630,000
    assertEquals(
        200,
        send("PATCH", "/api/stays/2/reschedule", "{\"newCheckInDate\":\"2026-12-24\"}")
            .statusCode());
    HttpResponse<String> completedBong =
        send("PATCH", "/api/stays/2/complete", "{\"loyaltyCode\":\"PAW10\"}");
    assertEquals(200, completedBong.statusCode());
    JsonNode bongJson = objectMapper.readTree(completedBong.body());
    assertEquals(60_000, bongJson.get("discount").asInt());
    assertEquals(630_000, bongJson.get("finalAmount").asInt());
    assertEquals("COMPLETED", bongJson.get("status").asText());

    // Cannot cancel, reschedule, or complete again after COMPLETED
    assertEquals(409, send("PATCH", "/api/stays/2/cancel", null).statusCode());
    assertEquals(
        409,
        send("PATCH", "/api/stays/2/reschedule", "{\"newCheckInDate\":\"2026-12-25\"}")
            .statusCode());
    assertEquals(409, send("PATCH", "/api/stays/2/complete", "{}").statusCode());

    // Single-night stay #6 with PAW10 -> 400
    assertEquals(
        400,
        send("PATCH", "/api/stays/6/complete", "{\"loyaltyCode\":\"PAW10\"}").statusCode());
    // Invalid loyalty code -> 400
    assertEquals(
        400,
        send("PATCH", "/api/stays/1/complete", "{\"loyaltyCode\":\"INVALID\"}").statusCode());

    // Daily report on 2026-12-24 shows Bong COMPLETED revenue
    HttpResponse<String> report24 = send("GET", "/api/reports/daily?date=2026-12-24", null);
    assertEquals(200, report24.statusCode());
    JsonNode rev24 = objectMapper.readTree(report24.body()).get("revenue");
    assertEquals(1, rev24.get("completedCount").asInt());
    assertEquals(600_000, rev24.get("grossRevenue").asLong());
    assertEquals(90_000, rev24.get("totalFee").asLong());
    assertEquals(60_000, rev24.get("totalDiscount").asLong());
    assertEquals(630_000, rev24.get("netRevenue").asLong());

    // Daily report on 2026-12-26 shows SMALL 4/4, LARGE 0/4, revenue 0
    HttpResponse<String> report26 = send("GET", "/api/reports/daily?date=2026-12-26", null);
    assertEquals(200, report26.statusCode());
    JsonNode r26 = objectMapper.readTree(report26.body());
    assertEquals(4, r26.get("capacity").get("SMALL").get("used").asInt());
    assertEquals(0, r26.get("capacity").get("SMALL").get("available").asInt());
    assertEquals(4, r26.get("capacity").get("LARGE").get("available").asInt());
    assertEquals(0, r26.get("revenue").get("netRevenue").asLong());

    // Daily report on 2026-12-15 shows #5 Max COMPLETED
    HttpResponse<String> report15 = send("GET", "/api/reports/daily?date=2026-12-15", null);
    assertEquals(200, report15.statusCode());
    assertEquals(
        500_000,
        objectMapper.readTree(report15.body()).get("revenue").get("netRevenue").asLong());

    assertEquals(400, send("GET", "/api/reports/daily", null).statusCode());
    assertEquals(400, send("GET", "/api/reports/daily?date=2026-02-31", null).statusCode());
  }

  @Test
  void concurrentCreatesForSameSlotDoNotExceedCapacityFour() throws Exception {
    int threads = 6;
    ExecutorService executor = Executors.newFixedThreadPool(threads);
    CountDownLatch ready = new CountDownLatch(threads);
    CountDownLatch start = new CountDownLatch(1);
    List<Callable<Integer>> tasks = new ArrayList<>();

    for (int i = 0; i < threads; i++) {
      final int idx = i;
      tasks.add(
          () -> {
            ready.countDown();
            start.await();
            HttpResponse<String> res =
                send(
                    "POST",
                    "/api/stays",
                    String.format(
                        "{\"petName\":\"Pet%d\",\"ownerName\":\"Owner%d\",\"kennelType\":\"SMALL\",\"checkInDate\":\"2026-12-30\",\"nights\":1}",
                        idx, idx));
            return res.statusCode();
          });
    }

    List<Future<Integer>> futures = new ArrayList<>();
    for (Callable<Integer> task : tasks) {
      futures.add(executor.submit(task));
    }
    ready.await();
    start.countDown();

    int createdCount = 0;
    int conflictCount = 0;
    for (Future<Integer> future : futures) {
      int code = future.get();
      if (code == 201) {
        createdCount++;
      } else if (code == 409) {
        conflictCount++;
      }
    }
    executor.shutdown();

    assertEquals(4, createdCount);
    assertEquals(2, conflictCount);
    Integer dbCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM stays WHERE check_in_date = '2026-12-30' AND kennel_type = 'SMALL' AND status = 'BOOKED'",
            Integer.class);
    assertEquals(4, dbCount);
  }
}
