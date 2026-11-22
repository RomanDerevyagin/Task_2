import io.qameta.allure.Step;
import io.restassured.response.Response;
import org.example.Login;
import org.example.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;

public class CreateOrderTest extends BaseTest {
    private AuthApi authApi;
    private OrderApi orderApi;
    private IngredientApi ingredientApi;
    private String email;
    private String password;

    @BeforeEach
    public void init() {
        authApi = new AuthApi(requestSpec());
        orderApi = new OrderApi(requestSpec());
        ingredientApi = new IngredientApi(requestSpec());
        email = "createorder_" + System.currentTimeMillis() + "@test.ru";
        password = "12345";
        authApi.register(new User(email, password, "testik"));
    }

    @Test
    @DisplayName("Создание заказа авторизованным пользователем с ингредиентами")
    void createOrderWithAuth() {
        String token = loginAndGetToken(email, password);
        Response response = orderApi.createOrder(token, validIngredientsBody());
        compareCreatedOrder(response);
    }

    @Test
    @DisplayName("Создание заказа неавторизованным пользователем")
    void createOrderWithoutAuth() {
        Response response = orderApi.createOrderWithoutAuth(validIngredientsBody());
        compareUnauthorizedOrder(response);
    }

    @Test
    @DisplayName("Создание заказа без ингредиентов")
    void createOrderWithoutIngredients() {
        String token = loginAndGetToken(email, password);
        Response response = orderApi.createOrderWithoutBody(token);
        compareMissingIngredients(response);
    }

    @Test
    @DisplayName("Создание заказа с неверным хэшем ингредиентов")
    void createOrderWithInvalidIngredients() {
        String token = loginAndGetToken(email, password);
        Map<String, List<String>> body = Map.of("ingredients",
                List.of("1ae327a87e8698001b542b3f", "2ae327a87e8698001b542b38"));
        Response response = orderApi.createOrder(token, body);
        compareInvalidIngredients(response);
    }

    @Step("Авторизация и получение токена")
    public String loginAndGetToken(String email, String password) {
        Response response = authApi.login(new Login(email, password));
        response.then().body("success", equalTo(true)).statusCode(200);
        return response.jsonPath().getString("accessToken");
    }

    @Step("Получение тела заказа с двумя валидными ингредиентами через GET /ingredients")
    private Map<String, List<String>> validIngredientsBody() {
        List<String> ids = ingredientApi.getIngredientIds();
        return Map.of("ingredients", List.of(ids.get(0), ids.get(1)));
    }

    @Step("Проверка: статус 200, success: true, order.status = created")
    public void compareCreatedOrder(Response response) {
        response.then()
                .body("success", equalTo(true))
                .and().body("order.status", equalTo("created"))
                .and().statusCode(200);
    }

    @Step("Проверка: статус 200, success: true, order.status отсутствует")
    public void compareUnauthorizedOrder(Response response) {
        response.then()
                .body("success", equalTo(true))
                .and().body("order.status", nullValue())
                .and().statusCode(200);
    }

    @Step("Проверка: статус 400 и сообщение Ingredient ids must be provided")
    public void compareMissingIngredients(Response response) {
        response.then()
                .body("success", equalTo(false))
                .and().body("message", equalTo("Ingredient ids must be provided"))
                .and().statusCode(400);
    }

    @Step("Проверка: статус 400 и сообщение One or more ids provided are incorrect")
    public void compareInvalidIngredients(Response response) {
        response.then()
                .body("success", equalTo(false))
                .and().body("message", equalTo("One or more ids provided are incorrect"))
                .and().statusCode(400);
    }

    @AfterEach
    void deleteUser() {
        Response login = authApi.login(new Login(email, password));
        if (login.statusCode() == 200) {
            String t = login.jsonPath().getString("accessToken");
            authApi.deleteUser(t);
        }
    }
}