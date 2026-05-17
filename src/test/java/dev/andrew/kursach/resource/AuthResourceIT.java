package dev.andrew.kursach.resource;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class AuthResourceIT {

    // ── POST /auth/register ───────────────────────────────────────────────────

    @Test
    void register_valid_returns201WithToken() {
        given()
            .contentType(ContentType.JSON)
            .body(registerBody(uniqueEmail()))
        .when()
            .post("/auth/register")
        .then()
            .statusCode(201)
            .body("token", notNullValue())
            .body("token", hasLength(64));
    }

    @Test
    void register_duplicateEmail_returns400() {
        String email = uniqueEmail();
        String body = registerBody(email);

        given().contentType(ContentType.JSON).body(body).post("/auth/register");

        given()
            .contentType(ContentType.JSON)
            .body(body)
        .when()
            .post("/auth/register")
        .then()
            .statusCode(400)
            .body("error", containsString("Email already in use"));
    }

    @Test
    void register_missingFields_returns400() {
        given()
            .contentType(ContentType.JSON)
            .body("{\"email\":\"no-name@test.com\"}")
        .when()
            .post("/auth/register")
        .then()
            .statusCode(400);
    }

    @Test
    void register_invalidEmail_returns400() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {"firstName":"A","lastName":"B","email":"not-an-email","password":"password1","age":25}
            """)
        .when()
            .post("/auth/register")
        .then()
            .statusCode(400);
    }

    @Test
    void register_shortPassword_returns400() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {"firstName":"A","lastName":"B","email":"a@b.com","password":"short","age":25}
            """)
        .when()
            .post("/auth/register")
        .then()
            .statusCode(400);
    }

    // ── POST /auth/login ──────────────────────────────────────────────────────

    @Test
    void login_valid_returns200WithToken() {
        String email = uniqueEmail();
        given().contentType(ContentType.JSON).body(registerBody(email)).post("/auth/register");

        given()
            .contentType(ContentType.JSON)
            .body(loginBody(email))
        .when()
            .post("/auth/login")
        .then()
            .statusCode(200)
            .body("token", notNullValue());
    }

    @Test
    void login_wrongPassword_returns400() {
        String email = uniqueEmail();
        given().contentType(ContentType.JSON).body(registerBody(email)).post("/auth/register");

        given()
            .contentType(ContentType.JSON)
            .body("{\"email\":\"" + email + "\",\"password\":\"wrongpass\"}")
        .when()
            .post("/auth/login")
        .then()
            .statusCode(400);
    }

    @Test
    void login_unknownEmail_returns400() {
        given()
            .contentType(ContentType.JSON)
            .body(loginBody("nobody@nowhere.com"))
        .when()
            .post("/auth/login")
        .then()
            .statusCode(400);
    }

    // ── GET /auth/me ──────────────────────────────────────────────────────────

    @Test
    void me_validToken_returns200WithUserData() {
        String email = uniqueEmail();
        String token = registerAndGetToken(email);

        given()
            .header("Authorization", "Bearer " + token)
        .when()
            .get("/auth/me")
        .then()
            .statusCode(200)
            .body("email", is(email))
            .body("firstName", is("Test"))
            .body("lastName", is("User"))
            .body("age", is(25))
            .body("role", is("USER"));
    }

    @Test
    void me_invalidToken_returns401() {
        given()
            .header("Authorization", "Bearer totally-fake-token")
        .when()
            .get("/auth/me")
        .then()
            .statusCode(401);
    }

    @Test
    void me_missingHeader_returns401() {
        given()
        .when()
            .get("/auth/me")
        .then()
            .statusCode(401);
    }

    // ── POST /auth/logout ─────────────────────────────────────────────────────

    @Test
    void logout_valid_returns204() {
        String token = registerAndGetToken(uniqueEmail());

        given()
            .header("Authorization", "Bearer " + token)
        .when()
            .post("/auth/logout")
        .then()
            .statusCode(204);
    }

    @Test
    void logout_tokenIsInvalidatedAfterLogout() {
        String token = registerAndGetToken(uniqueEmail());

        given().header("Authorization", "Bearer " + token).post("/auth/logout");

        given()
            .header("Authorization", "Bearer " + token)
        .when()
            .get("/auth/me")
        .then()
            .statusCode(401);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    static String uniqueEmail() {
        return UUID.randomUUID() + "@test.com";
    }

    static String registerBody(String email) {
        return String.format(
            "{\"firstName\":\"Test\",\"lastName\":\"User\",\"email\":\"%s\",\"password\":\"password1\",\"age\":25}",
            email);
    }

    static String loginBody(String email) {
        return String.format("{\"email\":\"%s\",\"password\":\"password1\"}", email);
    }

    static String registerAndGetToken(String email) {
        return given()
            .contentType(ContentType.JSON)
            .body(registerBody(email))
            .post("/auth/register")
            .jsonPath().getString("token");
    }
}
