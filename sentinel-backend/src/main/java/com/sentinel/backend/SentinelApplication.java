package com.sentinel.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point for the Sentinel backend.
 *
 * <p>{@code scanBasePackages} covers {@code com.sentinel.backend}, which
 * contains every Spring-managed bean. {@code com.sentinel.core} is
 * intentionally never scanned — it has no Spring annotations at all, by
 * design (see the sentinel-core module Javadoc), and the backend wires its
 * domain services and repositories together explicitly via
 * {@code @Configuration} classes instead of relying on component scanning
 * to reach into a framework-independent module.</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class SentinelApplication {

    public static void main(String[] args) {
        SpringApplication.run(SentinelApplication.class, args);
    }
}
