package com.fundflow.security;

import java.security.Principal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lets the React app check whether someone is logged in. */
@RestController
public class CurrentUserController {

	public record CurrentUser(String username) {
	}

	@GetMapping("/api/me")
	public CurrentUser currentUser(Principal principal) {
		return new CurrentUser(principal.getName());
	}

}
