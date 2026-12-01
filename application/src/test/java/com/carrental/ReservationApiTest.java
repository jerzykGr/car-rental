package com.carrental;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@IntegrationTest
class ReservationApiTest {

    private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");
    private static final RequestPostProcessor STAFF = httpBasic("staff", "staff");
    private static final String PASSWORD = "secret";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private MutableClock clock;

    @Test
    void offersSedansSuvsAndVans() throws Exception {
        mvc.perform(get("/car-types").with(STAFF))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code").value(org.hamcrest.Matchers.hasItems("SEDAN", "SUV", "VAN")));
    }

    @Test
    void aCustomerReservesPicksUpAndReturnsTheOnlySuvAndPaysPrepaymentAndReturnCharges() throws Exception {
        LocalDateTime start = startTomorrowAt10();
        String branch = branchWithCars("SUV", 1);
        String alice = registerCustomer();
        String bob = registerCustomer();

        JsonNode placed = json.readTree(mvc.perform(post("/reservations").with(httpBasic(alice, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationJson(branch, "SUV", start, 2, true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(158.00))
                .andReturn().getResponse().getContentAsString());
        String reservationId = placed.get("reservationId").asText();

        mvc.perform(post("/reservations").with(httpBasic(bob, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationJson(branch, "SUV", start.plusDays(1), 1, false)))
                .andExpect(status().isConflict());

        await().untilAsserted(() -> assertThat(charged(alice, reservationId)).isEqualTo("158.0"));

        clock.set(start.atZone(WARSAW).toInstant());
        mvc.perform(json(post("/reservations/{id}/pickup", reservationId), """
                        {"carId": "%s-SUV-1"}""".formatted(branch)).with(STAFF))
                .andExpect(status().isOk());

        clock.set(start.plusDays(2).plusHours(3).atZone(WARSAW).toInstant());
        mvc.perform(json(post("/reservations/{id}/return", reservationId), """
                        {"branch": "%s", "kilometresDriven": 250, "fuelMissingPercent": 10}""".formatted(branch)).with(STAFF))
                .andExpect(status().isOk());

        // 3 hours late at 10.00 per hour plus 10 % fuel at 1.50 per percent
        await().untilAsserted(() -> assertThat(charged(alice, reservationId)).isEqualTo("203.0"));
        await().untilAsserted(() -> assertThat(reservationStatus(alice, reservationId)).isEqualTo("RETURNED"));
    }

    @Test
    void aDeclinedPrepaymentCancelsTheReservation() throws Exception {
        LocalDateTime start = startTomorrowAt10();
        String branch = branchWithCars("VAN", 1);
        String carol = registerCustomer();

        JsonNode placed = json.readTree(mvc.perform(post("/reservations").with(httpBasic(carol, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationJson(branch, "VAN", start, 12, true)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());

        await().untilAsserted(() -> assertThat(reservationStatus(carol, placed.get("reservationId").asText()))
                .isEqualTo("CANCELLED"));
    }

    private LocalDateTime startTomorrowAt10() {
        LocalDateTime nineToday = LocalDateTime.now(WARSAW).withHour(9).withMinute(0).withSecond(0).withNano(0);
        clock.set(nineToday.atZone(WARSAW).toInstant());
        return nineToday.plusDays(1).withHour(10);
    }

    private String branchWithCars(String carType, int cars) throws Exception {
        String branch = "T" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        mvc.perform(json(post("/branches"), """
                        {"code": "%s", "name": "Test", "zoneId": "Europe/Warsaw"}""".formatted(branch)).with(STAFF))
                .andExpect(status().isCreated());
        for (int number = 1; number <= cars; number++) {
            mvc.perform(json(post("/fleets/{branch}/{carType}/cars", branch, carType), """
                            {"carId": "%s-%s-%d"}""".formatted(branch, carType, number)).with(STAFF))
                    .andExpect(status().isCreated());
        }
        return branch;
    }

    private String registerCustomer() throws Exception {
        String username = "customer-" + UUID.randomUUID();
        mvc.perform(json(post("/customers"), """
                        {"username": "%s", "password": "%s"}""".formatted(username, PASSWORD)))
                .andExpect(status().isCreated());
        return username;
    }

    private String charged(String customer, String reservationId) throws Exception {
        String body = mvc.perform(get("/reservations/{id}/payments", reservationId).with(httpBasic(customer, PASSWORD)))
                .andReturn().getResponse().getContentAsString();
        return body.isEmpty() || !body.contains("charged") ? "" : json.readTree(body).get("charged").asText();
    }

    private String reservationStatus(String customer, String reservationId) throws Exception {
        String body = mvc.perform(get("/reservations/{id}", reservationId).with(httpBasic(customer, PASSWORD)))
                .andReturn().getResponse().getContentAsString();
        return body.contains("\"status\"") ? json.readTree(body).get("status").asText() : "";
    }

    private static String reservationJson(String branch, String carType, LocalDateTime start, int days, boolean prepaid) {
        return """
                {"branch": "%s", "carType": "%s", "start": "%s", "days": %d, "insured": false, "prepaid": %b}"""
                .formatted(branch, carType, start, days, prepaid);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
