package com.example.configuration;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

/**
 * Stand-in: the real project already enables Feign for the clients in intf.
 * New clients in intf are picked up with no change, as long as they are inside its scanned packages.
 */
@Configuration
@EnableFeignClients(basePackages = "com.example")
public class FeignConfig {
}
