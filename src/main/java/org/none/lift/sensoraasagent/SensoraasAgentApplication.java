// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.sensoraasagent;

import org.none.lift.sensoraasagent.dto.AgentConfigDTO;
import org.none.lift.sensoraasagent.dto.DeviceDTO;
import org.none.lift.sensoraasagent.dto.HostInfoDTO;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@SpringBootApplication
@EnableScheduling
public class SensoraasAgentApplication {

    public static Map<String, DeviceDTO> deviceMaps = new ConcurrentHashMap<>();
    public static Map<String, String> hashMaps = new ConcurrentHashMap<>();
    public static Map<String, AgentConfigDTO> agentConfig = new ConcurrentHashMap<>();
    public static Map<String, HostInfoDTO> hostInfoDTO = new ConcurrentHashMap<>();
    public static boolean systemStarted = false;

    public static void main(String[] args) {
        SpringApplication.run(SensoraasAgentApplication.class, args);
    }

    @Bean
    public WebClient webClient() {
        return WebClient.builder()
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }
}
