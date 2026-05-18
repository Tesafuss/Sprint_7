import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Step;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import net.datafaker.Faker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ru.scooter.courier.CourierCreateRequest;
import ru.scooter.courier.CourierCreateResponse;
import ru.scooter.courier.CourierLoginRequest;
import ru.scooter.courier.CourierLoginResponse;

import java.util.List;
import java.util.Locale;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CourierCreateTest {
    private static final Faker faker = new Faker(new Locale("ru"));

    private static List<Arguments> courierCreateData() {
        return List.of(
                //Валидный курьер
                Arguments.of(new CourierCreateRequest(faker.name().username(), faker.internet().password(), faker.name().firstName()), 201, null),
                //Без пароля
                Arguments.of(new CourierCreateRequest(faker.name().username(), null, faker.name().firstName()), 400, "Недостаточно данных для создания учетной записи"),
                //Без логина
                Arguments.of(new CourierCreateRequest(null, faker.internet().password(), faker.name().firstName()), 400, "Недостаточно данных для создания учетной записи")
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

    @Step("Проверить успешное создание курьера: статус 201 и ok: true")
    private void assertCreated(Response response) {
        Allure.addAttachment("Тело ответа", "application/json", response.getBody().asString());

        response.then().statusCode(201);
        CourierCreateResponse courierResponse = response.as(CourierCreateResponse.class);
        assertTrue(courierResponse.getOk(), "Поле ok должно быть true при успешном создании");

        Allure.addAttachment("Результат", "ok: " + courierResponse.getOk());
    }

    @Step("Проверить ошибку создания: ожидаемый статус {expectedStatus} и сообщение '{expectedText}'")
    private void assertError(Response response, int expectedStatus, String expectedText) {
        Allure.addAttachment("Тело ответа", "application/json", response.getBody().asString());

        response.then().statusCode(expectedStatus);
        CourierCreateResponse courierResponse = response.as(CourierCreateResponse.class);
        assertEquals(expectedText, courierResponse.getMessage(), "Текст ошибки не совпадает");

        Allure.addAttachment("Ожидаемое сообщение", expectedText);
        Allure.addAttachment("Фактическое сообщение", courierResponse.getMessage());
    }

    @Step("Логин курьера с логином {login} и получение его id")
    private int loginCourier(String login, String password) {
        CourierLoginRequest loginRequest = new CourierLoginRequest(login, password);

        Response response = given()
                .header("Content-type", "application/json")
                .body(loginRequest)
                .when()
                .post("/api/v1/courier/login");

        Allure.addAttachment("id присвоенный при логине", "application/json", response.getBody().asString());

        CourierLoginResponse loginResponse = response.as(CourierLoginResponse.class);
        return loginResponse.getId();
    }

    @Step("Удаление курьера из прошлого шага с id {id}")
    private void deleteCourier(int id) {
        Response response =
                given()
                        .when()
                        .delete("/api/v1/courier/" + id);

        Allure.addAttachment("Статус удаления", String.valueOf(response.statusCode()));
    }

    @BeforeEach
    public void setUp() {
        RestAssured.baseURI = "https://qa-scooter.education-services.ru";
    }

    @ParameterizedTest(name = "[{index}] курьер: {0}, статус: {1}")
    @Description("Проверка создания курьера с различными наборами данных")
    @MethodSource("courierCreateData")
    public void createNewCourierAndCheckResponse(CourierCreateRequest courier, int expectedStatus, String expectedText) {

        Response response = createCourier(courier);

        if (expectedStatus == 201) {
            assertCreated(response);
            int id = loginCourier(courier.getLogin(), courier.getPassword());
            deleteCourier(id);
        } else {
            assertError(response, expectedStatus, expectedText);
        }
    }

    @Test
    @Description("Проверка, что нельзя создать курьера с уже существующим логином")
    public void duplicateCourierShouldReturn409() {
        Faker faker = new Faker(new Locale("ru"));
        String login = faker.name().username();
        String password = faker.internet().password();

        CourierCreateRequest courier = new CourierCreateRequest(login, password, faker.name().firstName());

        // Создали первого курьера
        Response response = createCourier(courier);

        // Проверили успех
        assertCreated(response);

        // Пытаемся создать дубликат
        response = createCourier(courier);

        // Проверили ошибку
        assertError(response, 409, "Этот логин уже используется. Попробуйте другой.");

        //Удаление
        int id = loginCourier(courier.getLogin(), courier.getPassword());
        deleteCourier(id);
    }
}
