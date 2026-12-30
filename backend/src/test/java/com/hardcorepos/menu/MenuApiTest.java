package com.hardcorepos.menu;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hardcorepos.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.junit.jupiter.api.BeforeEach;
import com.hardcorepos.SampleMenu;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.springframework.http.MediaType;


@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MenuApiTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void startWithSampleMenu() {
		SampleMenu.reset(jdbcTemplate);
	}

	@Test
	void listsActiveMenuItems() throws Exception {
		mockMvc.perform(get("/api/menu-items"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(4))
				.andExpect(jsonPath("$[0].name").value("Latte"))
				.andExpect(jsonPath("$[0].priceMinor").value(380));
	}

	@Test
	void hidesInactiveItems() throws Exception {
		jdbcTemplate.update("update menu_item set active = false where id = 3");
		try {
			mockMvc.perform(get("/api/menu-items"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.length()").value(3))
					.andExpect(jsonPath("$[2].name").value("Muffin"));
		}
		finally {
			jdbcTemplate.update("update menu_item set active = true where id = 3");
		}
	}

	@Test
	void addsAMenuItem() throws Exception {
		mockMvc.perform(post("/api/menu-items")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name": "Scone", "priceMinor": 295}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(5))
				.andExpect(jsonPath("$.name").value("Scone"))
				.andExpect(jsonPath("$.priceMinor").value(295));

		mockMvc.perform(get("/api/menu-items"))
				.andExpect(jsonPath("$.length()").value(5));
	}


	@Test
	void refuseAnItemWithoutAName() throws Exception {
		mockMvc.perform(post("/api/menu-items")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name": "  ", "priceMinor": 295}
						"""))
				.andExpect(status().isBadRequest());
	}


	@Test
	void refusesANegativePrice() throws Exception {
		mockMvc.perform(post("/api/menu-items")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name": "Scone", "priceMinor": -1}
						"""))
				.andExpect(status().isBadRequest());
	}



}
