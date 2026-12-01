package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

class PartAndInventoryIntegrationTest extends AbstractIntegrationTest {

    @Test
    void partCrudStockInPreservesStockAndWritesFilteredInventoryTransaction() throws Exception {
        JsonNode created = api(HttpMethod.POST, "/api/parts", token("parts"),
                body("partNo", "P-TEST-001", "name", "测试滤芯", "specification", "标准",
                        "unit", "个", "salePriceCents", 1000, "minStock", 2, "enabled", true),
                HttpStatus.OK);
        long partId = created.at("/data/id").asLong();
        assertThat(created.at("/data/stockQuantity").asInt()).isZero();

        JsonNode stocked = api(HttpMethod.POST, "/api/parts/" + partId + "/stock-in", token("parts"),
                body("quantity", 5, "remark", "测试入库五个"), HttpStatus.OK);
        assertThat(stocked.at("/data/stockQuantity").asInt()).isEqualTo(5);
        assertThat(stock(partId)).isEqualTo(5);

        JsonNode updated = api(HttpMethod.PUT, "/api/parts/" + partId, token("parts"),
                body("partNo", "P-TEST-001", "name", "更新滤芯", "specification", "新规格",
                        "unit", "个", "salePriceCents", 2000, "minStock", 3, "enabled", true),
                HttpStatus.OK);
        assertThat(updated.at("/data/salePriceCents").asLong()).isEqualTo(2000);
        assertThat(updated.at("/data/stockQuantity").asInt()).isEqualTo(5);
        JsonNode fetched = api(HttpMethod.GET, "/api/parts/" + partId, token("parts"), null, HttpStatus.OK);
        assertThat(fetched.at("/data/name").asText()).isEqualTo("更新滤芯");

        JsonNode filtered = api(HttpMethod.GET, "/api/parts?keyword=P-TEST&enabled=true&page=1&size=1",
                token("parts"), null, HttpStatus.OK);
        assertThat(filtered.at("/data/total").asLong()).isEqualTo(1);
        assertThat(filtered.at("/data/records/0/id").asLong()).isEqualTo(partId);
        assertThat(filtered.at("/data/records").size()).isEqualTo(1);

        JsonNode transactions = api(HttpMethod.GET,
                "/api/inventory-transactions?partId=" + partId + "&page=1&size=10", token("parts"), null,
                HttpStatus.OK);
        assertThat(transactions.at("/data/total").asLong()).isEqualTo(1);
        assertThat(transactions.at("/data/records/0/transactionType").asText()).isEqualTo("STOCK_IN");
        assertThat(transactions.at("/data/records/0/changeQuantity").asInt()).isEqualTo(5);
        assertThat(transactions.at("/data/records/0/beforeQuantity").asInt()).isZero();
        assertThat(transactions.at("/data/records/0/afterQuantity").asInt()).isEqualTo(5);
        assertThat(transactions.at("/data/records/0/remark").asText()).isEqualTo("测试入库五个");
    }

    @Test
    void disabledPartCannotBeStockedAndUnreferencedPartCanBeDeleted() throws Exception {
        JsonNode created = api(HttpMethod.POST, "/api/parts", token("parts"),
                body("partNo", "P-DISABLED", "name", "停用配件", "unit", "个",
                        "salePriceCents", 500, "minStock", 0, "enabled", false), HttpStatus.OK);
        long partId = created.at("/data/id").asLong();
        assertThat(created.at("/data/enabled").asBoolean()).isFalse();

        JsonNode stockIn = api(HttpMethod.POST, "/api/parts/" + partId + "/stock-in", token("parts"),
                body("quantity", 2), HttpStatus.CONFLICT);
        assertThat(stockIn.path("message").asText()).isEqualTo("配件已停用，不能入库");
        assertThat(stock(partId)).isZero();

        JsonNode disabledList = api(HttpMethod.GET, "/api/parts?enabled=false", token("parts"), null,
                HttpStatus.OK);
        assertThat(disabledList.at("/data/total").asLong()).isEqualTo(1);
        assertThat(disabledList.at("/data/records/0/id").asLong()).isEqualTo(partId);
        api(HttpMethod.DELETE, "/api/parts/" + partId, token("parts"), null, HttpStatus.OK);
        api(HttpMethod.GET, "/api/parts/" + partId, token("parts"), null, HttpStatus.NOT_FOUND);
    }

    @Test
    void referencedPartDeletionFailsAndLeavesInventoryUntouched() throws Exception {
        int before = stock(1);

        JsonNode response = api(HttpMethod.DELETE, "/api/parts/1", token("parts"), null,
                HttpStatus.CONFLICT);

        assertThat(response.path("message").asText()).isEqualTo("数据存在关联或违反唯一约束，操作未执行");
        assertThat(stock(1)).isEqualTo(before);
        assertThat(count("SELECT COUNT(*) FROM part WHERE id = 1")).isEqualTo(1);
    }

    @Test
    void partAndPaginationParametersAreValidated() throws Exception {
        JsonNode badPage = api(HttpMethod.GET, "/api/parts?page=0", token("parts"), null,
                HttpStatus.BAD_REQUEST);
        JsonNode badSize = api(HttpMethod.GET, "/api/parts?size=101", token("parts"), null,
                HttpStatus.BAD_REQUEST);
        JsonNode negativePrice = api(HttpMethod.POST, "/api/parts", token("parts"),
                body("partNo", "BAD-PRICE", "name", "非法价格", "unit", "个",
                        "salePriceCents", -1, "minStock", 0), HttpStatus.BAD_REQUEST);
        JsonNode zeroStockIn = api(HttpMethod.POST, "/api/parts/1/stock-in", token("parts"),
                body("quantity", 0), HttpStatus.BAD_REQUEST);

        assertThat(badPage.path("message").asText()).contains("page");
        assertThat(badSize.path("message").asText()).contains("size");
        assertThat(negativePrice.path("message").asText()).contains("salePriceCents");
        assertThat(zeroStockIn.path("message").asText()).contains("quantity");
        assertThat(count("SELECT COUNT(*) FROM part WHERE part_no = 'BAD-PRICE'")).isZero();
        assertThat(stock(1)).isEqualTo(50);
    }
}
