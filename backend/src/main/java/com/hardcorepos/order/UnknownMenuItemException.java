package com.hardcorepos.order;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
class UnknownMenuItemException extends RuntimeException {

	UnknownMenuItemException(int menuItemId) {
		super("Item " + menuItemId + " is not on the menu");
	}

}
