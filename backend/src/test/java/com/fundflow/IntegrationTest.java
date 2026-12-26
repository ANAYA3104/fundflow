package com.fundflow;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

/** Marks a test that runs the whole application against a temporary PostgreSQL database. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Import({ TestcontainersConfiguration.class, ApiClient.class })
@SpringBootTest(properties = { "fundflow.demo.username=demo", "fundflow.demo.password=test-password" })
@AutoConfigureMockMvc
public @interface IntegrationTest {
}
