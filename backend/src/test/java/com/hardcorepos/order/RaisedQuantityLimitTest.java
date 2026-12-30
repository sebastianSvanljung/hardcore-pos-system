package com.hardcorepos.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hardcorepos.SampleMenu;
import com.hardcorepos.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

// A restaurant that does catering and has raised its limit
@SpringBootTest(properties = "orders.max-quantity-per-line=200")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RaisedQuantityLimitTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void startWithSampleMenu() {
		SampleMenu.reset(jdbcTemplate);
	}

	@Test
	void acceptsMoreThanNinetyNineWhenTheRestaurantAllowsIt() throws Exception {
		send("""
				{"id": "0d5b7f7a-58f0-4a7f-9d8e-1f2b3c4d5e6f", "ticketLabel": "A-1",
				 "lines": [{"menuItemId": 1, "quantity": 150}]}
				""", 201);
	}

	@Test
	void stillRefusesMoreThanItsOwnLimit() throws Exception {
		send("""
				{"id": "1e6c8a8b-69a1-4b80-8e9f-2a3c4d5e6f70", "ticketLabel": "A-2",
				 "lines": [{"menuItemId": 1, "quantity": 201}]}
				""", 400);
	}

	private void send(String order, int expectedStatus) throws Exception {
		mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order))
				.andExpect(status().is(expectedStatus));
	}

}
