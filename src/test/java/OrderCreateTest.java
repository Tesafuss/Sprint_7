import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Step;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ru.scooter.order.OrderCreateRequest;

import java.util.List;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.notNullValue;

public class OrderCreateTest {

    static Stream<Arguments> orderCreateData() {
        return Stream.of(
                Arguments.of(new OrderCreateRequest("Hinata", "Hougo", "Hougo Palace", "7", "+7 200 000 00 03", 4, "2027-06-06", "i didn't call you, go away", List.of("BLACK")), 201),
                Arguments.of(new OrderCreateRequest("Hinata", "Hougo", "Hougo Palace", "7", "+7 200 000 00 03", 4, "2027-06-06", "i didn't call you, go away", List.of("GREY")), 201),
                Arguments.of(new OrderCreateRequest("Hinata", "Hougo", "Hougo Palace", "7", "+7 200 000 00 03", 4, "2027-06-06", "i didn't call you, go away", List.of("BLACK", "GREY")), 201),
                Arguments.of(new OrderCreateRequest("Hinata", "Hougo", "Hougo Palace", "7", "+7 200 000 00 03", 4, "2027-06-06", "i didn't call you, go away", null), 201)
        );
    }

    @BeforeEach
    public void setUp() {
        RestAssured.baseURI = "https://qa-scooter.education-services.ru";
    }

    @Step("Создать заказ")
    public Response createOrder(OrderCreateRequest order) {
        Allure.addAttachment("Эндпоинт", "/api/v1/orders");
        Allure.addAttachment("Тело запроса", "application/json", order.toString());

        return given()
                .header("Content-type", "application/json")
                .body(order)
                .when()
                .post("/api/v1/orders");
    }

    @Step("Проверить успешное создание заказа: статус ответа и track не null")
    public void assertOrderCreate(Response response, int expectedStatus) {
        response.then().statusCode(expectedStatus);
        response.then().body("track", notNullValue());
        Allure.addAttachment("Ответ", "application/json", response.asString());
    }


    @ParameterizedTest(name = "[{index}] цвета: {7}")
    @Description("Проверка создания заказа с различными вариантами расцветки")
    @MethodSource("orderCreateData")
    public void createNewOrderAndCheckResponse(OrderCreateRequest order, int expectedStatus) {
        Response response = createOrder(order);

        assertOrderCreate(response, expectedStatus);
    }
}
