package com.hardcorepos.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hardcorepos.SampleMenu;
import com.hardcorepos.TestcontainersConfiguration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
class CreateOrderTest {

	// Two lattes and one muffin. The unitPriceMinor of 1 is a cheating client.
	private static final String TWO_LATTES_ONE_MUFFIN = """
			[{"menuItemId": 1, "quantity": 2, "unitPriceMinor": 1},
			 {"menuItemId": 4, "quantity": 1}]
			""";

	private static final String ONE_TEA = """
			[{"menuItemId": 3, "quantity": 1}]
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	// Every test starts with no orders, so counting them means something
	@BeforeEach
	void deleteAllOrders() {
		SampleMenu.reset(jdbcTemplate);
		orderRepository.deleteAll();
	}

	@Test
	void sendingAgainReturnsTheSavedOrder() throws Exception {
		UUID orderId = UUID.randomUUID();

		send(orderId, "A-57", TWO_LATTES_ONE_MUFFIN).andExpect(status().isCreated());
		send(orderId, "A-57", TWO_LATTES_ONE_MUFFIN)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalMinor").value(1010));

		assertThat(orderRepository.count()).isEqualTo(1);
	}

	@Test
	void refusesSameIdWithDifferentLines() throws Exception {
		UUID orderId = UUID.randomUUID();
		send(orderId, "A-57", TWO_LATTES_ONE_MUFFIN).andExpect(status().isCreated());

		send(orderId, "A-57", ONE_TEA).andExpect(status().isConflict());

		// The first order is untouched
		send(orderId, "A-57", TWO_LATTES_ONE_MUFFIN).andExpect(jsonPath("$.totalMinor").value(1010));
	}

	@Test
	void simultaneousSendsSaveOneOrder() throws Exception {
		try (ExecutorService twoSenders = Executors.newFixedThreadPool(2)) {
			// Repeated because a timing bug does not show up on every attempt
			for (int attempt = 0; attempt < 20; attempt++) {
				UUID orderId = UUID.randomUUID();
				CountDownLatch startSignal = new CountDownLatch(1);
				Callable<Integer> sendOrder = () -> {
					startSignal.await();
					return send(orderId, "A-1", ONE_TEA).andReturn().getResponse().getStatus();
				};
				Future<Integer> first = twoSenders.submit(sendOrder);
				Future<Integer> second = twoSenders.submit(sendOrder);
				startSignal.countDown();

				assertThat(List.of(first.get(), second.get())).containsExactlyInAnyOrder(201, 200);
			}
		}
		assertThat(orderRepository.count()).isEqualTo(20);
	}

	@Test
	void savesOrderWithMenuPrices() throws Exception {
		send(UUID.randomUUID(), "A-57", TWO_LATTES_ONE_MUFFIN)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("NEW"))
				.andExpect(jsonPath("$.totalMinor").value(1010))
				.andExpect(jsonPath("$.lines[0].itemName").value("Latte"))
				.andExpect(jsonPath("$.lines[0].unitPriceMinor").value(380));
	}

	// Runs twice: once with 0 and once with 100
	@ParameterizedTest
	@ValueSource(ints = {0, 100})
	void refusesQuantityOutsideOneToNinetyNine(int quantity) throws Exception {
		String lines = """
				[{"menuItemId": 1, "quantity": %d}]
				""".formatted(quantity);

		send(UUID.randomUUID(), "A-57", lines).andExpect(status().isBadRequest());

		assertThat(orderRepository.count()).isZero();
	}

	@ParameterizedTest
	@ValueSource(strings = {
			// no lines
			"""
			{"id": "6f1c2a4e-0b1d-4c55-9a53-2d9f4b7e1a10", "ticketLabel": "A-57", "lines": []}
			""",
			// a line that is nothing
			"""
			{"id": "6f1c2a4e-0b1d-4c55-9a53-2d9f4b7e1a10", "ticketLabel": "A-57", "lines": [null]}
			""",
			// label without the till letter
			"""
			{"id": "6f1c2a4e-0b1d-4c55-9a53-2d9f4b7e1a10", "ticketLabel": "57", "lines": [{"menuItemId": 1, "quantity": 1}]}
			""",
			// no label
			"""
			{"id": "6f1c2a4e-0b1d-4c55-9a53-2d9f4b7e1a10", "lines": [{"menuItemId": 1, "quantity": 1}]}
			""",
			// no id
			"""
			{"ticketLabel": "A-57", "lines": [{"menuItemId": 1, "quantity": 1}]}
			""" })
	void refusesIncompleteOrders(String order) throws Exception {
		mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order))
				.andExpect(status().isBadRequest());

		assertThat(orderRepository.count()).isZero();
	}

	@Test
	void refusesItemsThatAreNotOnTheMenu() throws Exception {
		send(UUID.randomUUID(), "A-57", """
				[{"menuItemId": 999, "quantity": 1}]
				""").andExpect(status().isBadRequest());

		// Tea exists, but the restaurant has taken it off the menu
		jdbcTemplate.update("update menu_item set active = false where id = 3");
		try {
			send(UUID.randomUUID(), "A-58", ONE_TEA).andExpect(status().isBadRequest());
		}
		finally {
			jdbcTemplate.update("update menu_item set active = true where id = 3");
		}

		assertThat(orderRepository.count()).isZero();
	}

	@Test
	void savesTheTableNumber() throws Exception {
		sendToTable(UUID.randomUUID(), "5")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.tableNumber").value(5));
	}

	@Test
	void refusesTableNumberZero() throws Exception {
		sendToTable(UUID.randomUUID(), "0").andExpect(status().isBadRequest());

		assertThat(orderRepository.count()).isZero();
	}

	// Otherwise a waiter who fixes a wrong table is told "saved", and the food goes to the old table
	@Test
	void refusesSameIdForADifferentTable() throws Exception {
		UUID orderId = UUID.randomUUID();
		sendToTable(orderId, "5").andExpect(status().isCreated());

		sendToTable(orderId, "6").andExpect(status().isConflict());
	}

	private ResultActions sendToTable(UUID orderId, String tableNumber) throws Exception {
		String order = """
				{"id": "%s", "ticketLabel": "A-57", "tableNumber": %s, "lines": %s}
				""".formatted(orderId, tableNumber, ONE_TEA);
		return mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order));
	}

	private ResultActions send(UUID orderId, String ticketLabel, String lines) throws Exception {
		String order = """
				{"id": "%s", "ticketLabel": "%s", "lines": %s}
				""".formatted(orderId, ticketLabel, lines);
		return mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order));
	}

}
