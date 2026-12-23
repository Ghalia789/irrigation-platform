package com.ghalia.irrigation.arrosageservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.ghalia.irrigation.arrosageservice.config.AjustementMeteoProperties;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
@EnableConfigurationProperties(AjustementMeteoProperties.class)
public class ArrosageServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ArrosageServiceApplication.class, args);
	}

}
