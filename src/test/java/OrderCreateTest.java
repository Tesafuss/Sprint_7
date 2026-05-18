import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Step;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import net.datafaker.Faker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ru.scooter.order.OrderCreateRequest;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.notNullValue;

public class OrderCreateTest {
    private static final Faker faker = new Faker(new Locale("ru"));
    private int orderTrack;

    static List<Arguments> orderCreateData() {
        return List.of(Arguments.of(new OrderCreateRequest(faker.name().firstName(), faker.name().lastName(), faker.address().streetAddress(), "7",   // станция
                faker.phoneNumber().phoneNumber(), 4,     // rentTime
                "2027-06-06", faker.yoda().quote(), List.of("BLACK")), 201), Arguments.of(new OrderCreateRequest(faker.name().firstName(), faker.name().lastName(), faker.address().streetAddress(), "7",   // станция
                faker.phoneNumber().phoneNumber(), 4,     // rentTime
                "2027-06-06", faker.yoda().quote(), List.of("GREY")), 201), Arguments.of(new OrderCreateRequest(faker.name().firstName(), faker.name().lastName(), faker.address().streetAddress(), "7",   // станция
                faker.phoneNumber().phoneNumber(), 4,     // rentTime
                "2027-06-06", faker.yoda().quote(), List.of("BLACK", "GREY")), 201), Arguments.of(new OrderCreateRequest(faker.name().firstName(), faker.name().lastName(), faker.address().streetAddress(), "7",   // станция
                faker.phoneNumber().phoneNumber(), 4,     // rentTime
                "2027-06-06", faker.yoda().quote(), null), 201));
    }

    @BeforeEach
    public void setUp() {
        RestAssured.baseURI = "https://qa-scooter.education-services.ru";
    }

    @AfterEach
    public void tearDown() {
        cancelOrder(orderTrack);
    }

    @Step("Создать заказ")
    public Response createOrder(OrderCreateRequest order) {
        Allure.addAttachment("Эндпоинт", "/api/v1/orders");
        Allure.addAttachment("Тело запроса", "application/json", order.toString());

        return given().header("Content-type", "application/json").body(order).when().post("/api/v1/orders");
    }

    @Step("Проверить успешное создание заказа: статус ответа и track не null")
    public void assertOrderCreate(Response response, int expectedStatus) {
        response.then().statusCode(expectedStatus);
        response.then().body("track", notNullValue());
        Allure.addAttachment("Ответ", "application/json", response.asString());

        orderTrack = response.jsonPath().getInt("track");
    }


    @Step("Отмена созданного заказа")
    public void cancelOrder(int orderTrack) {
        given().header("Content-type", "application/json").body(Map.of("track", orderTrack)).when().put("/api/v1/orders/cancel");
    }


    @ParameterizedTest(name = "[{index}] цвета: {7}")
    @Description("Проверка создания заказа с различными вариантами расцветки")
    @MethodSource("orderCreateData")
    public void createNewOrderAndCheckResponse(OrderCreateRequest order, int expectedStatus) {
        Response response = createOrder(order);

        assertOrderCreate(response, expectedStatus);
    }
}
