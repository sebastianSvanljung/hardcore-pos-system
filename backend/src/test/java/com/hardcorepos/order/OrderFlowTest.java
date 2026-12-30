package com.hardcorepos.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.handler;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hardcorepos.SampleMenu;
import com.hardcorepos.TestcontainersConfiguration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OrderFlowTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void deleteAllOrders() {
		SampleMenu.reset(jdbcTemplate);
		orderRepository.deleteAll();
	}

	@Test
	void listsOpenOrdersOldestFirst() throws Exception {
		createOrder(UUID.randomUUID(), "A-1");
		createOrder(UUID.randomUUID(), "A-2");
		// Make the second order the older one, so only real sorting can put it first
		jdbcTemplate.update("update customer_order set created_at = created_at - interval '1 hour' "
				+ "where ticket_label = 'A-2'");

		listOpenOrders()
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].ticketLabel").value("A-2"))
				.andExpect(jsonPath("$[1].ticketLabel").value("A-1"))
				.andExpect(jsonPath("$[0].lines.length()").value(2))
				.andExpect(jsonPath("$[0].lines[0].itemName").value("Latte"));
	}

	@Test
	void markingReadyRemovesOrderFromOpenList() throws Exception {
		UUID finishedOrderId = UUID.randomUUID();
		createOrder(finishedOrderId, "A-1");
		createOrder(UUID.randomUUID(), "A-2");

		markReady(finishedOrderId)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("READY"));

		listOpenOrders()
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].ticketLabel").value("A-2"));
	}

	@Test
	void markingReadyTwiceIsHarmless() throws Exception {
		UUID orderId = UUID.randomUUID();
		createOrder(orderId, "A-1");

		markReady(orderId).andExpect(status().isOk());
		markReady(orderId)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("READY"));
	}

	@Test
	void markingUnknownOrderReturns404() throws Exception {
		markReady(UUID.randomUUID())
				.andExpect(status().isNotFound())
				// A missing address also answers 404, so check that our own method was reached
				.andExpect(handler().methodName("markReady"));
	}

	// One latte and one muffin, so each order has two lines
	private void createOrder(UUID orderId, String ticketLabel) throws Exception {
		String order = """
				{"id": "%s", "ticketLabel": "%s",
				 "lines": [{"menuItemId": 1, "quantity": 1}, {"menuItemId": 4, "quantity": 1}]}
				""".formatted(orderId, ticketLabel);
		mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order))
				.andExpect(status().isCreated());
	}

	private ResultActions listOpenOrders() throws Exception {
		return mockMvc.perform(get("/api/orders").param("status", "NEW"));
	}

	private ResultActions markReady(UUID orderId) throws Exception {
		return mockMvc.perform(post("/api/orders/{id}/ready", orderId));
	}

}
