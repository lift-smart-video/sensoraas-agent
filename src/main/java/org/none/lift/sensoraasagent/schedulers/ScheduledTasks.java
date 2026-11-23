// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.sensoraasagent.schedulers;

import org.none.lift.sensoraasagent.dto.SchedulerType;
import org.none.lift.sensoraasagent.services.DiscoveryService;
import org.none.lift.sensoraasagent.services.DiscoveryServiceRefactored;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;

import java.util.concurrent.ScheduledFuture;

import static org.none.lift.sensoraasagent.SensoraasAgentApplication.systemStarted;

@Component
@Slf4j
@RequiredArgsConstructor
public class ScheduledTasks {
    private final Logger logger = LoggerFactory.getLogger(ScheduledTasks.class);
    @Value("${discovery.schedule}")
    private String agentScheduleExpression;
//    @Value("${isProactive}")
//    private boolean isProactive;

    @Lazy
    @Autowired
    private DiscoveryService discoveryService;
    @Lazy
    @Autowired
    private DiscoveryServiceRefactored discoveryServiceRefactored;
    private final TaskScheduler taskScheduler;
    private ScheduledFuture agentConfigCheckState;
    private ScheduledFuture discoveryAgentCheckState;
    private ScheduledFuture discoveryAgentHostVerificationState;

    public void executeAgent() {
        logger.info("Executing Discover Devices..");
//        if (!isProactive)
        discoveryServiceRefactored.discoverDevices();
//        else
//            discoveryService.discoverDevices();
    }

    public void executeGetAgentConfig() {
        logger.info("Executing Get Agent Config..");
//        if (!isProactive)
        discoveryServiceRefactored.getAgentConfiguration(agentScheduleExpression);
//        else
//            discoveryService.getAgentConfiguration(agentScheduleExpression);
    }

    @EventListener(ApplicationStartedEvent.class)
    public void filterMACAddressByInterfaces() {
        systemStarted = true;
        logger.info("Executing MAC Addresses By Interface.");
//        if (!isProactive)
        discoveryServiceRefactored.findAndFilterMACAddress();
//        else
//            discoveryService.findAndFilterMACAddress();
    }

    // Method to dynamically change the cron expression
    public void changeCronExpression(String newCronExpression, SchedulerType schedulerType) {
        if (SchedulerType.DISCOVERY_AGENT.equals(schedulerType)) {
            if (discoveryAgentCheckState == null) {
                discoveryAgentCheckState = taskScheduler.schedule(this::executeAgent, new CronTrigger(newCronExpression));
            } else {
                discoveryAgentCheckState.cancel(true);
                logger.info("Cancelling current scheduler and rescheduling DACS");
                discoveryAgentCheckState = taskScheduler.schedule(this::executeAgent, new CronTrigger(newCronExpression));
            }
        } else if (SchedulerType.DISCOVERY_AGENT_CONFIG.equals(schedulerType)) {
            if (agentConfigCheckState == null) {
                agentConfigCheckState = taskScheduler.schedule(this::executeGetAgentConfig, new CronTrigger(newCronExpression));
            } else {
                agentConfigCheckState.cancel(true);
                logger.info("Cancelling current scheduler and rescheduling ACCS");
                agentConfigCheckState = taskScheduler.schedule(this::executeGetAgentConfig, new CronTrigger(newCronExpression));
            }
        } else if (SchedulerType.DISCOVERY_AGENT_HOST_VERIFICATION.equals(schedulerType)) {
            if (discoveryAgentHostVerificationState == null) {
                discoveryAgentHostVerificationState = taskScheduler.schedule(this::filterMACAddressByInterfaces, new CronTrigger(newCronExpression));
            } else {
                discoveryAgentHostVerificationState.cancel(true);
                logger.info("Cancelling current scheduler and rescheduling DAHVS");
                discoveryAgentHostVerificationState = taskScheduler.schedule(this::filterMACAddressByInterfaces, new CronTrigger(newCronExpression));
            }
        }
    }

    public void stopCronExpression(SchedulerType schedulerType) {
        logger.debug("Cancelling current scheduler for SchedulerType: {}", schedulerType);
        if (SchedulerType.DISCOVERY_AGENT.equals(schedulerType)) {

        } else if (SchedulerType.DISCOVERY_AGENT_CONFIG.equals(schedulerType)) {

        } else if (SchedulerType.DISCOVERY_AGENT_HOST_VERIFICATION.equals(schedulerType)) {
            if (discoveryAgentHostVerificationState != null) {
                discoveryAgentHostVerificationState.cancel(true);
            }
        }
    }
}