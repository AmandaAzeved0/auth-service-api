package com.amanda.authservice.api;

import com.amanda.authservice.BaseApiIT;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

class AuthApiIT extends BaseApiIT {

    @Test
    void register_success_returns201() {
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"name":"John","email":"john.register@example.com","password":"Password1!"}
                        """)
        .when()
                .post("/auth/register")
        .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("email", equalTo("john.register@example.com"))
                .body("role", equalTo("USER"));
    }

    @Test
    void register_duplicateEmail_returns409() {
        String body = """
                {"name":"John","email":"duplicate@example.com","password":"Password1!"}
                """;
        given().contentType(ContentType.JSON).body(body)
                .post("/auth/register").then().statusCode(201);

        given()
                .contentType(ContentType.JSON)
                .body(body)
        .when()
                .post("/auth/register")
        .then()
                .statusCode(409)
                .body("error", equalTo("USER_ALREADY_EXISTS"));
    }

    @Test
    void register_invalidPassword_returns422() {
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"name":"John","email":"weak@example.com","password":"weak"}
                        """)
        .when()
                .post("/auth/register")
        .then()
                .statusCode(422)
                .body("error", equalTo("VALIDATION_ERROR"));
    }

    @Test
    void login_success_returnsTokens() {
        given().contentType(ContentType.JSON)
                .body("""
                        {"name":"John","email":"john.login@example.com","password":"Password1!"}
                        """)
                .post("/auth/register").then().statusCode(201);

        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"email":"john.login@example.com","password":"Password1!"}
                        """)
        .when()
                .post("/auth/login")
        .then()
                .statusCode(200)
                .body("accessToken", notNullValue())
                .body("refreshToken", notNullValue())
                .body("tokenType", equalTo("Bearer"))
                .body("expiresIn", equalTo(900));
    }

    @Test
    void login_wrongPassword_returns401() {
        given().contentType(ContentType.JSON)
                .body("""
                        {"name":"John","email":"john.wrongpw@example.com","password":"Password1!"}
                        """)
                .post("/auth/register").then().statusCode(201);

        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"email":"john.wrongpw@example.com","password":"WrongPassword1!"}
                        """)
        .when()
                .post("/auth/login")
        .then()
                .statusCode(401)
                .body("error", equalTo("INVALID_CREDENTIALS"));
    }

    @Test
    void refresh_success_returnsNewTokens() {
        given().contentType(ContentType.JSON)
                .body("""
                        {"name":"John","email":"john.refresh@example.com","password":"Password1!"}
                        """)
                .post("/auth/register").then().statusCode(201);

        String refreshToken = given()
                .contentType(ContentType.JSON)
                .body("""
                        {"email":"john.refresh@example.com","password":"Password1!"}
                        """)
                .post("/auth/login")
                .jsonPath().getString("refreshToken");

        given()
                .contentType(ContentType.JSON)
                .body("{\"refreshToken\":\"" + refreshToken + "\"}")
        .when()
                .post("/auth/refresh")
        .then()
                .statusCode(200)
                .body("accessToken", notNullValue())
                .body("refreshToken", not(equalTo(refreshToken)));
    }

    @Test
    void refresh_invalidToken_returns401() {
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"refreshToken":"invalid-token"}
                        """)
        .when()
                .post("/auth/refresh")
        .then()
                .statusCode(401);
    }

    @Test
    void getMe_withValidToken_returnsProfile() {
        given().contentType(ContentType.JSON)
                .body("""
                        {"name":"John","email":"john.me@example.com","password":"Password1!"}
                        """)
                .post("/auth/register").then().statusCode(201);

        String accessToken = given()
                .contentType(ContentType.JSON)
                .body("""
                        {"email":"john.me@example.com","password":"Password1!"}
                        """)
                .post("/auth/login")
                .jsonPath().getString("accessToken");

        given()
                .header("Authorization", "Bearer " + accessToken)
        .when()
                .get("/auth/me")
        .then()
                .statusCode(200)
                .body("email", equalTo("john.me@example.com"))
                .body("name", equalTo("John"));
    }

    @Test
    void getMe_withoutToken_returns401() {
        given()
        .when()
                .get("/auth/me")
        .then()
                .statusCode(401);
    }

    @Test
    void logout_success_returns204() {
        given().contentType(ContentType.JSON)
                .body("""
                        {"name":"John","email":"john.logout@example.com","password":"Password1!"}
                        """)
                .post("/auth/register").then().statusCode(201);

        var loginResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {"email":"john.logout@example.com","password":"Password1!"}
                        """)
                .post("/auth/login").jsonPath();

        String accessToken = loginResponse.getString("accessToken");
        String refreshToken = loginResponse.getString("refreshToken");

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body("{\"refreshToken\":\"" + refreshToken + "\"}")
        .when()
                .post("/auth/logout")
        .then()
                .statusCode(204);
    }

    @Test
    void forgotPassword_alwaysReturns200() {
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"email":"nonexistent@example.com"}
                        """)
        .when()
                .post("/auth/password/forgot")
        .then()
                .statusCode(200)
                .body("message", notNullValue());
    }
}
