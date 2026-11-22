import io.qameta.allure.Step;
import io.restassured.response.Response;
import org.example.Login;
import org.example.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.equalTo;

public class ChangeUserTest extends BaseTest {

    private static final String EMAIL_PREFIX = "changeuser_";
    private static final String DOMAIN = "@test.ru";
    private static final String PASSWORD = "12345678";
    private static final String ORIGINAL_NAME = "test";
    private static final String NEW_NAME = "qwerty";

    private AuthApi authApi;
    private String email;
    private String token;

    @BeforeEach
    @Step("Создание пользователя с уникальным email")
    public void init() {
        authApi = new AuthApi(requestSpec());
        email = EMAIL_PREFIX + System.currentTimeMillis() + DOMAIN;
        authApi.register(new User(email, PASSWORD, ORIGINAL_NAME));

        Response login = authApi.login(new Login(email, PASSWORD));
        token = login.jsonPath().getString("accessToken");
    }

    @Test
    @DisplayName("Изменение имени пользователя")
    void changeUserName() {
        Response response = authApi.updateUser(token, new User(email, null, NEW_NAME));
        response.then()
                .body("user.name", equalTo(NEW_NAME))
                .and()
                .statusCode(200);
    }

    @Test
    @DisplayName("Изменение email пользователя")
    void changeUserEmail() {
        String newEmail = EMAIL_PREFIX + System.currentTimeMillis() + "_new" + DOMAIN;
        Response response = authApi.updateUser(token, new User(newEmail, null, ORIGINAL_NAME));
        response.then()
                .body("user.email", equalTo(newEmail))
                .and()
                .statusCode(200);
        // обновляем email, чтобы @AfterEach удалил по актуальному
        email = newEmail;
    }

    @Test
    @DisplayName("Изменение данных пользователя без авторизации")
    void changeUserWithoutAuth() {
        Response response = authApi.updateUserWithoutAuth(new User(email, null, NEW_NAME));
        response.then()
                .body("message", equalTo("You should be authorised"))
                .and()
                .statusCode(401);
    }

    @AfterEach
    @Step("Удаление пользователя")
    void deleteUser() {
        Response login = authApi.login(new Login(email, PASSWORD));
        if (login.statusCode() == 200) {
            String t = login.jsonPath().getString("accessToken");
            authApi.deleteUser(t);
        }
    }
}