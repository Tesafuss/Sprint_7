import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Step;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ru.scooter.courier.CourierCreateRequest;
import ru.scooter.courier.CourierLoginRequest;
import ru.scooter.courier.CourierLoginResponse;

import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class CourierLoginTest {
    private final String createdLogin = "testNaruto130";
    private final String createdPassword = "hokage";

    static Stream<Arguments> courierLoginData() {
        return Stream.of(
                //Валидный курьер
                Arguments.of("testNaruto130", "hokage", 200, null),
                //Без логина
                Arguments.of("", "hokage", 400, "Недостаточно данных для входа"),
                //Без пароля
                Arguments.of("testNaruto130", "", 400, "Недостаточно данных для входа"),
                //Несуществующий пользователь
                Arguments.of("130testovNaruto130", "hokage12", 404, "Учетная запись не найдена")
        );
    }

    @Step("Создание курьера")
    private Response createCourier(CourierCreateRequest courier) {
        Response response =
                given()
                        .header("Content-type", "application/json")
                        .body(courier)
                        .when()
                        .post("/api/v1/courier");

        // Прикрепляем тело запроса и ответа как текстовые вложения
        Allure.addAttachment("Эндпоинт", "/api/v1/courier");
        Allure.addAttachment("Тело запроса", "application/json", courier.toString());
        Allure.addAttachment("Ответ", "application/json", response.asString());
        return response;
    }

    @Step("Успешный логин курьера с логином {login} и получение его id")
    private int successLogin(String login, String password) {

        CourierLoginRequest loginRequest = new CourierLoginRequest(login, password);

        Response response = given()
                .header("Content-type", "application/json")
                .body(loginRequest)
                .when()
                .post("/api/v1/courier/login");

        // Провели десериализацию
        CourierLoginResponse loginResponse = response.as(CourierLoginResponse.class);

        //Проверили успешный код ответа
        response.then().statusCode(200);

        //Проверяем, что id не null
        assertNotNull(loginResponse.getId(),
                "id не должен быть null");

        Allure.addAttachment("Эндпоинт", "/api/v1/courier/login");
        Allure.addAttachment("Ответ", "application/json", response.asString());
        Allure.addAttachment("id присвоенный при логине", "application/json", response.getBody().asString());

        return loginResponse.getId();
    }

    @Step("Проверить ошибку логина с ожидаемым статусом {expectedStatus} и сообщением {expectedText}")
    private void errorLogin(String login, String password, int expectedStatus, String expectedText) {
        CourierLoginRequest loginRequest = new CourierLoginRequest(login, password);

        Response response = given()
                .header("Content-type", "application/json")
                .body(loginRequest)
                .when()
                .post("/api/v1/courier/login");

        Allure.addAttachment("Эндпоинт", "/api/v1/courier/login");
        Allure.addAttachment("Тело запроса", "application/json", loginRequest.toString());
        Allure.addAttachment("Ответ", "application/json", response.getBody().asString());

        // Провели десериализацию
        CourierLoginResponse loginResponse = response.as(CourierLoginResponse.class);

        // Проверяем статус ответа
        response.then().statusCode(expectedStatus);
        assertEquals(expectedText, loginResponse.getMessage(), "Текст ошибки не совпадает");

        Allure.addAttachment("Ожидаемое сообщение", expectedText);
        Allure.addAttachment("Фактическое сообщение", loginResponse.getMessage());
    }

    @Step("Удаление курьера с id {id}")
    private void deleteCourier(int id) {
        Response response =
                given()
                        .when()
                        .delete("/api/v1/courier/" + id);

        Allure.addAttachment("Эндпоинт", "/api/v1/courier/" + id);
        Allure.addAttachment("Статус удаления", String.valueOf(response.statusCode()));
    }

    @Step("Получение id курьера")
    public int tryLoginAndGetId( String login, String password){
        CourierLoginRequest loginRequest = new CourierLoginRequest(login, password);

        Response response =
                given()
                        .header("Content-type", "application/json")
                        .body(loginRequest)
                        .when()
                        .post("/api/v1/courier/login");
        if(response.statusCode() == 200){
            return response.as(CourierLoginResponse.class).getId();
        }
        return -1;
    }

    @BeforeEach
    public void setUp() {
        RestAssured.baseURI = "https://qa-scooter.education-services.ru";

        Allure.step("Убедиться, что курьера нет в системе перед тестом", () -> {
            int id = tryLoginAndGetId(createdLogin, createdPassword);
            if (id > 0) {
                deleteCourier(id);
            }
        });
        // Создаём нового
        CourierCreateRequest courier = new CourierCreateRequest(createdLogin, createdPassword, "Naruto");

        createCourier(courier).then().statusCode(201);
    }

    @AfterEach
    public void tearDown() {
        int id = tryLoginAndGetId(createdLogin, createdPassword);
        deleteCourier(id);
    }


    @ParameterizedTest(name = "[{index}] login: {0}, password: {1}")
    @Description("Проверка логина курьера с различными данными")
    @MethodSource("courierLoginData")
    public void loginCourierAndCheckResponse(String login, String password, int expectedStatus, String expectedText) {
        if (expectedStatus == 200) {
            successLogin(login, password);
        } else {
            errorLogin(login, password, expectedStatus, expectedText);
        }

    }
}
