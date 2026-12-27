package com.fundflow;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Small helper that lets tests call the API as a logged-in user and start from an empty database. */
@TestComponent
public class ApiClient {

	private final MockMvc mockMvc;

	private final JdbcTemplate jdbc;

	ApiClient(MockMvc mockMvc, JdbcTemplate jdbc) {
		this.mockMvc = mockMvc;
		this.jdbc = jdbc;
	}

	/** CASCADE also empties every table that refers to these. Ids start again from 1. */
	public void emptyTables() {
		jdbc.execute("TRUNCATE TABLE fund, investor RESTART IDENTITY CASCADE");
	}

	public ResultActions getJson(String url) throws Exception {
		return mockMvc.perform(get(url).with(user("demo")));
	}

	public ResultActions postJson(String url, String json) throws Exception {
		return mockMvc.perform(post(url).with(user("demo")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	public ResultActions deleteJson(String url) throws Exception {
		return mockMvc.perform(delete(url).with(user("demo")).with(csrf()));
	}

	public ResultActions uploadCsv(String url, String csv) throws Exception {
		return mockMvc.perform(multipart(url).file("file", csv.getBytes(StandardCharsets.UTF_8))
				.with(user("demo")).with(csrf()));
	}

	/** Sends all requests at the same moment and returns their HTTP status codes. */
	public List<Integer> postTogether(String url, List<String> bodies) throws Exception {
		return runTogether(bodies.stream()
				.<Callable<Integer>>map(body -> () -> postJson(url, body).andReturn().getResponse().getStatus())
				.toList());
	}

	public List<Integer> runTogether(List<Callable<Integer>> requests) throws Exception {
		try (var threads = Executors.newFixedThreadPool(requests.size())) {
			return threads.invokeAll(requests).stream().map(Future::resultNow).toList();
		}
	}

}
