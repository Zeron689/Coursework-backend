package dev.andrew.kursach.resource;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static dev.andrew.kursach.resource.AuthResourceIT.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class QueueResourceIT {

    // ── POST /queues ──────────────────────────────────────────────────────────

    @Test
    void createQueue_authenticated_returns201() {
        String token = registerAndGetToken(uniqueEmail());

        given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body("{\"name\":\"My Queue\"}")
        .when()
            .post("/queues")
        .then()
            .statusCode(201)
            .body("id", notNullValue())
            .body("name", is("My Queue"))
            .body("closed", is(false))
            .body("size", is(0));
    }

    @Test
    void createQueue_unauthenticated_returns401() {
        given()
            .contentType(ContentType.JSON)
            .body("{\"name\":\"Queue\"}")
        .when()
            .post("/queues")
        .then()
            .statusCode(401);
    }

    @Test
    void createQueue_blankName_returns400() {
        String token = registerAndGetToken(uniqueEmail());

        given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body("{\"name\":\"\"}")
        .when()
            .post("/queues")
        .then()
            .statusCode(400);
    }

    // ── GET /queues/{id} ──────────────────────────────────────────────────────

    @Test
    void getQueue_exists_returns200() {
        String token = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(token, "Info Queue");

        given()
        .when()
            .get("/queues/" + queueId)
        .then()
            .statusCode(200)
            .body("id", is(queueId))
            .body("name", is("Info Queue"));
    }

    @Test
    void getQueue_notFound_returns404() {
        given()
        .when()
            .get("/queues/" + UUID.randomUUID())
        .then()
            .statusCode(404);
    }

    // ── POST /queues/{id}/join ────────────────────────────────────────────────

    @Test
    void join_valid_returns204AndPositionIsAvailable() {
        String token = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(token, "Join Queue");

        given()
            .header("Authorization", "Bearer " + token)
        .when()
            .post("/queues/" + queueId + "/join")
        .then()
            .statusCode(204);

        given()
            .header("Authorization", "Bearer " + token)
        .when()
            .get("/queues/" + queueId + "/position")
        .then()
            .statusCode(200)
            .body("position", is(1));
    }

    @Test
    void join_unauthenticated_returns401() {
        String token = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(token, "Queue");

        given()
        .when()
            .post("/queues/" + queueId + "/join")
        .then()
            .statusCode(401);
    }

    @Test
    void join_closedQueue_returns403() {
        String token = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(token, "Queue To Close");
        closeQueue(token, queueId);

        given()
            .header("Authorization", "Bearer " + token)
        .when()
            .post("/queues/" + queueId + "/join")
        .then()
            .statusCode(403);
    }

    @Test
    void join_twice_secondCallReturns400() {
        String token = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(token, "Double Join");

        given().header("Authorization", "Bearer " + token).post("/queues/" + queueId + "/join");

        given()
            .header("Authorization", "Bearer " + token)
        .when()
            .post("/queues/" + queueId + "/join")
        .then()
            .statusCode(400);
    }

    // ── GET /queues/{id}/position ─────────────────────────────────────────────

    @Test
    void getPosition_notInQueue_returns404() {
        String token = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(token, "Empty Queue");

        given()
            .header("Authorization", "Bearer " + token)
        .when()
            .get("/queues/" + queueId + "/position")
        .then()
            .statusCode(404);
    }

    @Test
    void multipleUsers_positionsAreOrdered() {
        String ownerToken = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(ownerToken, "Ordered Queue");
        String user2Token = registerAndGetToken(uniqueEmail());
        String user3Token = registerAndGetToken(uniqueEmail());

        given().header("Authorization", "Bearer " + ownerToken).post("/queues/" + queueId + "/join");
        given().header("Authorization", "Bearer " + user2Token).post("/queues/" + queueId + "/join");
        given().header("Authorization", "Bearer " + user3Token).post("/queues/" + queueId + "/join");

        given().header("Authorization", "Bearer " + ownerToken)
            .get("/queues/" + queueId + "/position").then().body("position", is(1));
        given().header("Authorization", "Bearer " + user2Token)
            .get("/queues/" + queueId + "/position").then().body("position", is(2));
        given().header("Authorization", "Bearer " + user3Token)
            .get("/queues/" + queueId + "/position").then().body("position", is(3));
    }

    // ── POST /queues/{id}/next ────────────────────────────────────────────────

    @Test
    void next_asOwner_returns204AndShiftsQueue() {
        String ownerToken = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(ownerToken, "Next Queue");
        String user2Token = registerAndGetToken(uniqueEmail());

        given().header("Authorization", "Bearer " + ownerToken).post("/queues/" + queueId + "/join");
        given().header("Authorization", "Bearer " + user2Token).post("/queues/" + queueId + "/join");

        given()
            .header("Authorization", "Bearer " + ownerToken)
        .when()
            .post("/queues/" + queueId + "/next")
        .then()
            .statusCode(204);

        given().header("Authorization", "Bearer " + user2Token)
            .get("/queues/" + queueId + "/position").then().body("position", is(1));

        given().header("Authorization", "Bearer " + ownerToken)
            .get("/queues/" + queueId + "/position").then().statusCode(404);
    }

    @Test
    void next_asNonOwner_returns403() {
        String ownerToken = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(ownerToken, "Queue");
        String otherToken = registerAndGetToken(uniqueEmail());

        given()
            .header("Authorization", "Bearer " + otherToken)
        .when()
            .post("/queues/" + queueId + "/next")
        .then()
            .statusCode(403);
    }

    // ── DELETE /queues/{id}/members/{userId} ──────────────────────────────────

    @Test
    void removeUser_asOwner_returns204AndUserGone() {
        String ownerToken = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(ownerToken, "Remove Queue");
        String userToken = registerAndGetToken(uniqueEmail());

        given().header("Authorization", "Bearer " + userToken).post("/queues/" + queueId + "/join");

        String userId = given().header("Authorization", "Bearer " + userToken)
            .get("/auth/me").jsonPath().getString("id");

        given()
            .header("Authorization", "Bearer " + ownerToken)
        .when()
            .delete("/queues/" + queueId + "/members/" + userId)
        .then()
            .statusCode(204);

        given().header("Authorization", "Bearer " + userToken)
            .get("/queues/" + queueId + "/position").then().statusCode(404);
    }

    @Test
    void removeUser_asNonOwner_returns403() {
        String ownerToken = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(ownerToken, "Queue");
        String otherToken = registerAndGetToken(uniqueEmail());

        given()
            .header("Authorization", "Bearer " + otherToken)
        .when()
            .delete("/queues/" + queueId + "/members/" + UUID.randomUUID())
        .then()
            .statusCode(403);
    }

    // ── POST /queues/{id}/close ───────────────────────────────────────────────

    @Test
    void close_asOwner_returns204AndQueueIsClosed() {
        String token = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(token, "Close Me");

        given()
            .header("Authorization", "Bearer " + token)
        .when()
            .post("/queues/" + queueId + "/close")
        .then()
            .statusCode(204);

        given()
        .when()
            .get("/queues/" + queueId)
        .then()
            .statusCode(200)
            .body("closed", is(true));
    }

    @Test
    void close_asNonOwner_returns403() {
        String ownerToken = registerAndGetToken(uniqueEmail());
        String queueId = createQueue(ownerToken, "Queue");
        String otherToken = registerAndGetToken(uniqueEmail());

        given()
            .header("Authorization", "Bearer " + otherToken)
        .when()
            .post("/queues/" + queueId + "/close")
        .then()
            .statusCode(403);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private String createQueue(String token, String name) {
        return given()
            .header("Authorization", "Bearer " + token)
            .contentType(ContentType.JSON)
            .body("{\"name\":\"" + name + "\"}")
            .post("/queues")
            .jsonPath().getString("id");
    }

    private void closeQueue(String token, String queueId) {
        given().header("Authorization", "Bearer " + token).post("/queues/" + queueId + "/close");
    }
}
