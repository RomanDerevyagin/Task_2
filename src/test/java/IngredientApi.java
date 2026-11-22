import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.List;

public class IngredientApi {
    private final RequestSpecification spec;

    public IngredientApi(RequestSpecification spec) {
        this.spec = spec;
    }

    public List<String> getIngredientIds() {
        Response response = spec.get("/ingredients");
        return response.jsonPath().getList("data._id");
    }
}