import io.qameta.allure.Allure;
import io.qameta.allure.Step;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class OrderListTest {
    @BeforeEach
    public void setUp() {
        RestAssured.baseURI = "https://qa-scooter.education-services.ru";
    }

    @Step("Запрос списка заказов")
    public Response getOrder() {
        Allure.addAttachment("Эндпоинт для get", "/api/v1/orders");
        return given()
                .get("/api/v1/orders");
    }

    @Step("Проверка статуса ответа и что список не null")
    public void assertOrdersListNotNull(Response response) {
        response.then().statusCode(200);
        response.then().body("orders", notNullValue());
        response.then().body("orders", hasSize(greaterThan(0)));
    }


    @Test
    public void getOrders() {
        Response response = getOrder();
        assertOrdersListNotNull(response);
    }
}
