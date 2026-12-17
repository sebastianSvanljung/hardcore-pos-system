package com.hardcorepos.order;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// Spring turns this exception into a 409 Conflict answer
@ResponseStatus(HttpStatus.CONFLICT)
class OrderConflictException extends RuntimeException {

	OrderConflictException(UUID orderId) {
		super("Order " + orderId + " was already saved with a different label or different items");
	}

}
