package com.hardcorepos.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

record NewOrderRequest(
		@NotNull UUID id,
		// The till's letter, a dash and a number, for example A-57
		@NotNull @Pattern(regexp = "[A-Z]-\\d{1,6}") String ticketLabel,
		// Integer, not int: it can be empty, for a counter sale
		@Min(1) Integer tableNumber,
		@NotEmpty @Size(max = 50) List<@NotNull @Valid NewOrderLine> lines) {
}
