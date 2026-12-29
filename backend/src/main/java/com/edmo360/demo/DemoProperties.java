package com.edmo360.demo;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("edmo.demo")
public record DemoProperties(boolean enabled, String password) {
}
