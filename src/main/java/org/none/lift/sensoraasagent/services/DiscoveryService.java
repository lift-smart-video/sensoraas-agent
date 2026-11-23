// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.sensoraasagent.services;

import org.none.lift.sensoraasagent.SensoraasAgentApplication;
import org.none.lift.sensoraasagent.client.JakOnvifDiscoveryClient;
import org.none.lift.sensoraasagent.constants.DiscoveryConstants;
import org.none.lift.sensoraasagent.dto.*;
import org.none.lift.sensoraasagent.interfaces.DeviceSEIInterface;
import org.none.lift.sensoraasagent.schedulers.ScheduledTasks;
import org.none.lift.sensoraasagent.util.HashUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.xml.ws.EndpointReference;
import lombok.RequiredArgsConstructor;
import onvif_relay.relay.invokers.CheckClockSyncAndAccess;
import org.apache.cxf.ws.discovery.WSDiscoveryClient;
import org.onvif.ver10.device.wsdl.*;
import org.onvif.ver10.media.wsdl.*;
import org.onvif.ver10.schema.Profile;
import org.onvif.ver10.schema.StreamType;
import org.onvif.ver10.schema.TransportProtocol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import javax.xml.namespace.QName;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.NetworkInterface;
import java.time.Duration;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.none.lift.sensoraasagent.SensoraasAgentApplication.systemStarted;

@Service
@RequiredArgsConstructor
public class DiscoveryService {
    private final Logger logger = LoggerFactory.getLogger(DiscoveryService.class);

    private final DeviceSEIInterface deviceSEIInterface;
    private final JakOnvifDiscoveryClient jakOnvifDiscoveryClient;
    private final WebClient webClient;
    private final ScheduledTasks scheduledTasks;
    private static final String IP_ADDRESS_PATTERN = "(\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3})";
    private static final String MAC_ADDRESS_PATTERN = "[0-9a-f]+:[0-9a-f]+:[0-9a-f]+:[0-9a-f]+:[0-9a-f]+:[0-9a-f]+";
    private static final Pattern ipPattern = Pattern.compile(IP_ADDRESS_PATTERN);
    private static final Pattern macAddressPattern = Pattern.compile(MAC_ADDRESS_PATTERN);
    private static final String KEY_HOST_DETAILS = "HOST_DETAILS";

    @Value("${AGENT_ID}")
    private String agentID;
    @Value("${discovery.apiServerURL}")
    private String apiServerURL;
    @Value("${discovery.apiServerGetAgentConfigurationEP}")
    private String apiServerGetAgentConfigurationEP;
    @Value("${discovery.apiServerGetMACDetailsEP}")
    private String apiServerGetMACDetailsEP;
    @Value("${discovery.apiServerFetchCredentialsEP}")
    private String fetchCredentialsBulkEP;
    @Value("${discovery.apiServerSaveDeviceEP}")
    private String apiServerSaveDeviceEP;
    @Value("${spring.main.webClient.timeout:5000}")
    private Integer webClientTimeout;
    @Value("${discovery.schedule}")
    private String agentScheduleExpression;
    @Value("${discovery.getConfigurationSchedule}")
    private String agentConfigScheduleExpression;
    @Value("${discovery.validateNetworkInterfacesSchedule}")
    private String validateNetworkInterfacesSchedule;
    @Value("${testing}")
    private boolean isTesting;
    ObjectMapper objectMapper = new ObjectMapper();

    public void getAgentConfiguration(String discoverDeviceSchedule) {
        logger.debug("Configuration Check Started ");

        HostInfoDTO hostInfoDTO = SensoraasAgentApplication.hostInfoDTO.get(KEY_HOST_DETAILS);
        if (hostInfoDTO.getMacAddress() != null) {
            agentID = hostInfoDTO.getMacAddress();
            logger.debug("AgentID: {}", agentID);
        } else {
            logger.warn("MAC Address Found Null, Reverting to application configuration.");
        }

        AgentConfigDTO agentConfig = new AgentConfigDTO(agentID, agentConfigScheduleExpression, discoverDeviceSchedule, false, false, false, Collections.emptyList());

        ResponseObject responseObject = webClient.post()
                .uri(apiServerURL.concat(apiServerGetAgentConfigurationEP))
                .body(BodyInserters.fromValue(agentConfig))
                .retrieve()
                .bodyToMono(ResponseObject.class)
                .onErrorResume(e -> setDefaultAgentConfig())
                .block(Duration.ofMillis(10000));

        if (responseObject != null) {
            AgentConfigDTO updateAgentConfig = objectMapper.convertValue(responseObject.getData(), AgentConfigDTO.class);
            logger.debug("Agent Configuration retrieved successfully: {}", updateAgentConfig);
            assert updateAgentConfig != null;
            if (systemStarted) {
                updateAgentConfig.setHasScheduleUpdated(true);
                systemStarted = false;
            }
            if (updateAgentConfig.isHasScheduleUpdated()) {
                logger.info("Agent configuration has changed");
                scheduledTasks.changeCronExpression(updateAgentConfig.getAgentSchedule(), SchedulerType.DISCOVERY_AGENT);
                scheduledTasks.changeCronExpression(updateAgentConfig.getConfigurationCheckSchedule(), SchedulerType.DISCOVERY_AGENT_CONFIG);
            }
            SensoraasAgentApplication.agentConfig.put(agentID, updateAgentConfig);
        } else {
            logger.warn("Unable to get configuration of Agent from Discovery Server");
            setDefaultAgentConfig();
        }

        logger.debug("Configuration Check Finished ");
    }

    private Mono<? extends ResponseObject> setDefaultAgentConfig() {
        logger.info("Setting default agent configuration");

        if (!SensoraasAgentApplication.agentConfig.containsKey(agentID)) {
            AgentConfigDTO updateAgentConfig = getAgentConfigDTO();
            SensoraasAgentApplication.agentConfig.put(agentID, updateAgentConfig);
            if (updateAgentConfig.isHasScheduleUpdated()) {
                logger.debug("SetDefaultAgentConfig Agent configuration has changed");
                scheduledTasks.changeCronExpression(updateAgentConfig.getAgentSchedule(), SchedulerType.DISCOVERY_AGENT);
                scheduledTasks.changeCronExpression(updateAgentConfig.getConfigurationCheckSchedule(), SchedulerType.DISCOVERY_AGENT_CONFIG);
            } else {
                logger.debug("SetDefaultAgentConfig Agent configuration has not changed");
                scheduledTasks.changeCronExpression(updateAgentConfig.getAgentSchedule(), SchedulerType.DISCOVERY_AGENT);
                scheduledTasks.changeCronExpression(updateAgentConfig.getConfigurationCheckSchedule(), SchedulerType.DISCOVERY_AGENT_CONFIG);
            }
        }
        return null;
    }

    private AgentConfigDTO getAgentConfigDTO() {
        AgentConfigDTO updateAgentConfig = new AgentConfigDTO();
        updateAgentConfig.setAgentID(agentID);
        updateAgentConfig.setAgentSchedule(agentScheduleExpression);
        updateAgentConfig.setConfigurationCheckSchedule(agentConfigScheduleExpression);
        updateAgentConfig.setForceProcess(false);
        updateAgentConfig.setHasScheduleUpdated(true);
        updateAgentConfig.setBlackListedIPs(Collections.emptyList());
        updateAgentConfig.setIgnoreSSLVerification(true);
        return updateAgentConfig;
    }

    public void discoverDevices() {
        logger.debug("Starting Discover Devices ");
        startDeviceCredentialsCheck();
        fetchCredentialsFromDiscoveryService();
        extractDevicesInfo();
        logger.debug("Finish Discover Devices ");
    }

    public void fetchCredentialsFromDiscoveryService() {

        List<DeviceDTO> deviceDTOs = new ArrayList<>(SensoraasAgentApplication.deviceMaps.values().stream().toList());
        if (!deviceDTOs.isEmpty()) {
            ResponseObject responseObject = webClient.post()
                    .uri(apiServerURL.concat(fetchCredentialsBulkEP))
                    .body(BodyInserters.fromValue(deviceDTOs))
                    .retrieve()
                    .bodyToMono(ResponseObject.class)
                    .doOnError(throwable -> logger.error("Failed GetCredentials API to Discovery Server for some reason", throwable))
                    .onErrorResume(e -> Mono.empty())
                    .block();

            if (responseObject != null) {
                List<DeviceDTO> updatedDeviceDTOs = objectMapper.convertValue(responseObject.getData(), new TypeReference<List<DeviceDTO>>() {
                });
                logger.debug("CredentialsDTO retrieved successfully: {}", updatedDeviceDTOs);
                assert updatedDeviceDTOs != null;
                updatedDeviceDTOs.forEach(updateDeviceDTO -> {
                    if (updateDeviceDTO.isWhitelisted()) {
                        logger.debug("Device Whitelisted IP: {} - MAC: {}", updateDeviceDTO.getIpAddress(), updateDeviceDTO.getMacAddress());
                        SensoraasAgentApplication.deviceMaps.put(updateDeviceDTO.getDeviceInformationResponse().getSerialNumber(), updateDeviceDTO);
                    } else {
                        SensoraasAgentApplication.deviceMaps.remove(updateDeviceDTO.getDeviceInformationResponse().getSerialNumber());
                    }
                });
            } else {
                logger.warn("Unable to get credentials from Server");
            }
        }
        logger.info("Finished Getting Credentials for devices: {}", deviceDTOs);
    }

    public void extractDevicesInfo() {
        logger.debug("extractDevicesInfo Size: {}", SensoraasAgentApplication.deviceMaps.size());

        if (SensoraasAgentApplication.deviceMaps.isEmpty()) {
            logger.info("Device Maps is empty. ");
        }

        try {
            for (Map.Entry<String, DeviceDTO> deviceDTOEntry : SensoraasAgentApplication.deviceMaps.entrySet()) {
                DeviceDTO deviceDTO = deviceDTOEntry.getValue();
                MDC.put("DEVICE_IP", deviceDTO.getIpAddress());
                String currentHash = HashUtil.generateHash(deviceDTO);

                if (isTesting)
                    deviceDTO.setMacAddress("00-15-5d-a6-bc-67");

                logger.debug("Hash updated of the device, will be resending it to DeviceDiscovery OLD: {} NEW: {}", deviceDTO.getHash(), currentHash);

                if (!currentHash.equals(deviceDTO.getHash())) {
                    logger.debug("Hash updated of the device, will be resending it to DeviceDiscovery OLD: {} NEW: {}", deviceDTO.getHash(), currentHash);
                    logger.debug("Hash updated of the device, will be resending it to DeviceDiscovery OLD: {} NEW: {}", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(SensoraasAgentApplication.hashMaps.get(deviceDTO.getDeviceInformationResponse().getSerialNumber())), objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(SensoraasAgentApplication.deviceMaps.get(deviceDTO.getDeviceInformationResponse().getSerialNumber())));
                    deviceDTO.setProcessed(false);
                }

                if (!deviceDTO.isProcessed()) {

                    Object[] res = null;
                    String addr = deviceDTO.getDeviceAddress();
                    CredentialsDTO credentialsDTO = deviceDTO.getCredentialsDTO();

                    boolean isIgnoreSSLVerification = false;
                    AgentConfigDTO agentConfigDTO = SensoraasAgentApplication.agentConfig.get(agentID);
                    if (addr.contains("https") && agentConfigDTO.isIgnoreSSLVerification()) {
                        isIgnoreSSLVerification = true;
                    }

                    res = deviceSEIInterface.getDeviceDetailsDirect(addr, GetDeviceInformation.class.getSimpleName(), "{ }", credentialsDTO != null ? credentialsDTO.getUsername() : null, credentialsDTO != null ? credentialsDTO.getPassword() : null, isIgnoreSSLVerification);

                    if (!Objects.isNull(res) && res.length > 1) {
                        deviceDTO.setDeviceInformationResponse((GetDeviceInformationResponse) res[1]);
                    }

                    logger.debug("GetDeviceInformation Response: {}", res);

                    res = deviceSEIInterface.getDeviceDetailsDirect(addr, GetNetworkInterfaces.class.getSimpleName(), "{ }", credentialsDTO != null ? credentialsDTO.getUsername() : null, credentialsDTO != null ? credentialsDTO.getPassword() : null, isIgnoreSSLVerification);

                    logger.debug("GetNetworkInterfaces Response: {}", res);
                    if (!Objects.isNull(res) && res.length > 1) {
                        deviceDTO.setNetworkInterfacesResponse((GetNetworkInterfacesResponse) res[1]);
                    }

                    res = deviceSEIInterface.getDeviceDetailsDirect(addr, GetServices.class.getSimpleName(), "{ }", credentialsDTO != null ? credentialsDTO.getUsername() : null, credentialsDTO != null ? credentialsDTO.getPassword() : null, isIgnoreSSLVerification);

                    logger.debug("GetServices Response: {}", res);
                    if (!Objects.isNull(res) && res.length > 1) {
                        deviceDTO.setServicesResponse((GetServicesResponse) res[1]);
                    }

                    res = deviceSEIInterface.getDeviceDetailsDirect(addr, GetSystemDateAndTime.class.getSimpleName(), "{ }", credentialsDTO != null ? credentialsDTO.getUsername() : null, credentialsDTO != null ? credentialsDTO.getPassword() : null, isIgnoreSSLVerification);

                    logger.debug("GetSystemDateAndTime Response: {}", res);
                    if (!Objects.isNull(res) && res.length > 1) {
                        deviceDTO.setSystemDateAndTimeResponse((GetSystemDateAndTimeResponse) res[1]);
                    }

                    res = deviceSEIInterface.getDeviceDetailsDirect(addr, GetCapabilities.class.getSimpleName(), "{ \"category\": [\"ALL\"] }", credentialsDTO != null ? credentialsDTO.getUsername() : null, credentialsDTO != null ? credentialsDTO.getPassword() : null, isIgnoreSSLVerification);

                    logger.debug("GetCapabilities Response: {}", res);
                    if (!Objects.isNull(res) && res.length > 1) {
                        deviceDTO.setCapabilitiesResponse((GetCapabilitiesResponse) res[1]);
                        addr = deviceDTO.getCapabilitiesResponse().getCapabilities().getMedia().getXAddr();
                    }

                    res = deviceSEIInterface.getDeviceDetailsDirect(addr, GetProfiles.class.getSimpleName(), "{ }", credentialsDTO != null ? credentialsDTO.getUsername() : null, credentialsDTO != null ? credentialsDTO.getPassword() : null, isIgnoreSSLVerification);

                    logger.debug("GetProfiles Response: {}", res);
                    if (!Objects.isNull(res) && res.length > 1) {
                        deviceDTO.setProfilesResponse((GetProfilesResponse) res[1]);
                        for (Profile pr : deviceDTO.getProfilesResponse().getProfiles()) {

                            res = deviceSEIInterface.getDeviceDetailsDirect(addr, GetProfile.class.getSimpleName(), "{ \"profileToken\": \"" + pr.getToken() + "\" }", credentialsDTO != null ? credentialsDTO.getUsername() : null, credentialsDTO != null ? credentialsDTO.getPassword() : null, isIgnoreSSLVerification);

                            if (!Objects.isNull(res)) {
                                logger.debug("GetProfile Response: {}", res);
                            }

                            res = deviceSEIInterface.getDeviceDetailsDirect(addr, GetStreamUri.class.getSimpleName(), "{\n" +
                                    "  \"streamSetup\": {\n" +
                                    "    \"stream\": \"" + StreamType.RTP___UNICAST + "\",\n" +
                                    "    \"transport\": {\n" +
                                    "      \"protocol\": \"" + TransportProtocol.RTSP + "\"\n" +
                                    "    }\n" +
                                    "  },\n" +
                                    "  \"profileToken\": \"" + pr.getToken() + "\"\n" +
                                    "}", credentialsDTO != null ? credentialsDTO.getUsername() : null, credentialsDTO != null ? credentialsDTO.getPassword() : null, isIgnoreSSLVerification);

                            logger.debug("Response: {}", res);
                            if (!Objects.isNull(res) && res.length > 1) {
                                deviceDTO.getStreamUriResponses().put(pr.getToken(), (GetStreamUriResponse) res[1]);
                            }
                        }
                    }

                    deviceDTO.setHash(HashUtil.generateHash(deviceDTO));
                    if (logger.isDebugEnabled())
                        logger.debug("Sending Device Object: {}", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(deviceDTO));

                    ResponseObject responseObject = webClient.post().uri(apiServerURL.concat(apiServerSaveDeviceEP))
                            .body(BodyInserters.fromValue(deviceDTO))
                            .retrieve()
                            .bodyToMono(ResponseObject.class)
                            .doOnError(throwable -> logger.error("Failed SaveDevice API to Discovery Server for some reason", throwable))
                            .block(Duration.ofMillis(webClientTimeout));

                    assert responseObject != null;

                    logger.info("Received Response Device Object: {} for Device: {}", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(responseObject), deviceDTO);


                    if (responseObject.isSuccess()) {
                        deviceDTO = objectMapper.convertValue(responseObject.getData(), DeviceDTO.class);
                        SensoraasAgentApplication.deviceMaps.put(deviceDTO.getDeviceInformationResponse().getSerialNumber(), deviceDTO);
//                        SensoraasAgentApplication.hashMaps.put(deviceDTO.getDeviceInformationResponse().getSerialNumber(), deviceDTO);

                    }
                }
            }
            if (SensoraasAgentApplication.agentConfig.containsKey(agentID) && SensoraasAgentApplication.agentConfig.get(agentID).isForceProcess()) {
                AgentConfigDTO agentConfigDTO = SensoraasAgentApplication.agentConfig.get(agentID);
                agentConfigDTO.setForceProcess(false);
                SensoraasAgentApplication.agentConfig.put(agentID, agentConfigDTO);
            }
        } catch (Exception e) {
            logger.error("Exception occurred: ", e);
        }
        MDC.remove("DEVICE_IP");

    }

    public void startDeviceCredentialsCheck() {
        String user = "admin";
        String passwd = "admin";
        CheckClockSyncAndAccess check = null;
        Object[] chk = null;
        AgentConfigDTO agentConfigDTO = SensoraasAgentApplication.agentConfig.get(agentID);

        QName type = new QName("http://www.onvif.org/ver10/network/wsdl", "NetworkVideoTransmitter");
        try (WSDiscoveryClient client = new WSDiscoveryClient()) {
            client.setVersion10();
            client.setDefaultProbeTimeout(5000);

            logger.info("Probe on: {}", client.getAddress());
            List<EndpointReference> found = client.probe(type);

            HostInfoDTO hostInfoDTO = SensoraasAgentApplication.hostInfoDTO.get(KEY_HOST_DETAILS);

            if (found != null) {

                for (EndpointReference ref : found) {

                    DeviceDTO deviceDTO = new DeviceDTO();
                    check = new CheckClockSyncAndAccess();
                    String addr = jakOnvifDiscoveryClient.getWSAddress(ref);

                    Matcher matcher = ipPattern.matcher(addr);
                    String ipAddress = null;

                    if (matcher.find()) {
                        ipAddress = matcher.group();
                    }

                    MDC.put("DEVICE_IP", ipAddress);

                    if (!agentConfigDTO.getBlackListedIPs().isEmpty() && Objects.nonNull(ipAddress) && agentConfigDTO.getBlackListedIPs().contains(ipAddress)) {
                        logger.info("Found IP: {} in Blacklisted IPs list, will skip ", ipAddress);
                        continue;
                    }

                    //TODO:MANOJ -> TO REMOVE POST TESTING
//            String addr = "https://192.168.2.6:8443/onvif/device_service";

                    deviceDTO.setDeviceAddress(addr);
                    deviceDTO.setHostInfoDTO(hostInfoDTO);

                    //TODO: MANOJ  -> CHECK FOR WHITELIST PRIORITY >>>
                    // Test auth access type
                    chk = check.checkAccess(addr, user, passwd, agentConfigDTO.isIgnoreSSLVerification());
                    if (chk != null) {
                        GetDeviceInformationResponse getDeviceInformationResponse = (GetDeviceInformationResponse) chk[2];

                        if (agentConfigDTO.isForceProcess()) {
                            logger.debug("Force Reload the Device Info is Enabled");
                        }
                        if (!SensoraasAgentApplication.deviceMaps.containsKey(getDeviceInformationResponse.getSerialNumber())) {

                            logger.info("Access Check: {} ", chk[0]);
                            deviceDTO.setDeviceInformationResponse(getDeviceInformationResponse);

                            deviceDTO.setCredentialsDTO(new CredentialsDTO());
                            if (DiscoveryConstants.DIGEST.equals(chk[0]) || DiscoveryConstants.WS_SECURITY.equals(chk[0])) {
                                deviceDTO.getCredentialsDTO().setCredentialType(DiscoveryConstants.DIGEST.equals(chk[0]) ? CredentialType.DIGEST : CredentialType.WS_SECURITY);
                            } else {
                                deviceDTO.getCredentialsDTO().setCredentialType(CredentialType.NO_AUTH);
                            }
                            String macAddress = getMACAddressByRARP(ipAddress);
                            deviceDTO.setIpAddress(ipAddress);
                            deviceDTO.setMacAddress(macAddress);

                            if (isTesting) {
                                deviceDTO.setMacAddress("00-15-5d-a6-bc-67");
                            }

                            SensoraasAgentApplication.deviceMaps.put(deviceDTO.getDeviceInformationResponse().getSerialNumber(), deviceDTO);
                            chk = check.checkClockSync(addr, user, passwd, (String) chk[0], agentConfigDTO.isIgnoreSSLVerification());
                            deviceDTO = SensoraasAgentApplication.deviceMaps.get(deviceDTO.getDeviceInformationResponse().getSerialNumber());
                            if (chk != null && chk[0] != null) {
                                logger.info("Clock Sync Check: {}", chk[0]);
                                deviceDTO.setClockSync(true);
                            } else {
                                logger.info("Clock Sync Check: failed for the device with url: {}", addr);
                                deviceDTO.setClockSync(false);
                            }
                            SensoraasAgentApplication.deviceMaps.put(deviceDTO.getDeviceInformationResponse().getSerialNumber(), deviceDTO);
                        }
                    }
                }
            }
            logger.info("Executed Device Discovery Method");
        } catch (Exception ex) {
            logger.error("Exception during discovery call.. ", ex);
        }
        MDC.remove("DEVICE_IP");
    }

    private NetworkInterfacesDTO getNetworkInterfacesMACAddresses() {
        NetworkInterfacesDTO networkInterfacesDTO = new NetworkInterfacesDTO();
        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterface = networkInterfaces.nextElement();
                byte[] mac = networkInterface.getHardwareAddress();
                if (mac != null) {
                    StringBuilder stringBuilder = new StringBuilder();
                    for (int i = 0; i < mac.length; i++) {
                        stringBuilder.append(String.format("%02x%s", mac[i], (i < mac.length - 1) ? "-" : ""));
                    }
                    logger.info("MAC address : {}", stringBuilder.toString());
                    networkInterfacesDTO.getMacAddresses().add(stringBuilder.toString().replace(":", "-"));
                }
            }
        } catch (Exception e) {
            logger.error("Exception occurred during - Get Network Interfaces.. ", e);
        }

        return networkInterfacesDTO;
        //TODO: MANOJ -> EXTRACT IMEI
//        try {
//            InetAddress localHost = InetAddress.getLocalHost();
//            NetworkInterface ni = NetworkInterface.getByInetAddress(localHost);
//            byte[] hardwareAddress = ni.getHardwareAddress();
//            String[] hexadecimal = new String[hardwareAddress.length];
//            for (int i = 0; i < hardwareAddress.length; i++) {
//                hexadecimal[i] = String.format("%02X", hardwareAddress[i]);
//            }
//            String macAddress = String.join("-", hexadecimal);
//            logger.info("MAC Address: {}", macAddress);
//        } catch (Exception e) {
//            logger.error("Exception Occurred while getting MAC Address", e);
//        }

    }

    /**
     * To get MAC Address by Reverse ARP command.
     *
     * @param ipAddress
     * @return
     */
    private String getMACAddressByRARP(String ipAddress) {
        String macAddress = null;
        try {
            // Execute the 'arp' command
            ProcessBuilder processBuilder = new ProcessBuilder("arp", ipAddress);
            Process process = processBuilder.start();

            // Read the output of the command
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line = reader.readLine();
            while (line != null) {
                Matcher m = macAddressPattern.matcher(line);
                // when Matcher finds a Line then return it as result
                if (m.find()) {
                    macAddress = m.group(0);
                    logger.info("Device: IP Address: {} , MAC Address:{} ", ipAddress, macAddress);
                    return macAddress.replace(":", "-");
                }
                line = reader.readLine();
            }
            // Wait for the command to finish and check its exit status
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                logger.warn("Error: Command 'arp' returned non-zero exit status: {} ", exitCode);
            }
        } catch (IOException | InterruptedException e) {
            logger.error("Exception occurred getMACAddressByRARP  - LINUX ", e);
        }
        return macAddress;
    }

    public void findAndFilterMACAddress() {
        logger.debug("Executing method: findAndFilterMACAddress");
        NetworkInterfacesDTO networkInterfacesDTO = getNetworkInterfacesMACAddresses();

        ResponseObject responseObject = webClient.post()
                .uri(apiServerURL.concat(apiServerGetMACDetailsEP))
                .body(BodyInserters.fromValue(networkInterfacesDTO))
                .retrieve()
                .bodyToMono(ResponseObject.class)
                .doOnError(throwable -> logger.error("Error occurred during Filtering MAC Address. Please check Discovery server: {}", throwable.getMessage()))
                .onErrorResume(e -> Mono.empty())
                .block();

        if (responseObject != null) {
            NetworkInterfacesDTO resultNetworkInterfaces = objectMapper.convertValue(responseObject.getData(), NetworkInterfacesDTO.class);
            logger.debug("Response received from Discovery Server successfully: {}", resultNetworkInterfaces);
            assert resultNetworkInterfaces != null;
            HostInfoDTO hostInfoDTO = new HostInfoDTO();

            if (!resultNetworkInterfaces.getMacAddresses().isEmpty()) {
                hostInfoDTO.setMacAddress(resultNetworkInterfaces.getMacAddresses().get(0));
                scheduledTasks.stopCronExpression(SchedulerType.DISCOVERY_AGENT_HOST_VERIFICATION);
                scheduledTasks.changeCronExpression(agentConfigScheduleExpression, SchedulerType.DISCOVERY_AGENT_CONFIG);
                logger.debug("Executing method: findAndFilterMACAddress success.");
            } else {
                logger.warn("Host MAC Address doesn't exist in the Discovery Server. Rescheduling the Job..");
                scheduledTasks.changeCronExpression(validateNetworkInterfacesSchedule, SchedulerType.DISCOVERY_AGENT_HOST_VERIFICATION);
                //SLOW LOOP FOR KEEP CHECKING IF HOST IS WHITELISTED
            }
            SensoraasAgentApplication.hostInfoDTO.put(KEY_HOST_DETAILS, hostInfoDTO);
        } else {
            logger.warn("Unable to get configuration of Agent from Discovery Server");
            scheduledTasks.changeCronExpression(validateNetworkInterfacesSchedule, SchedulerType.DISCOVERY_AGENT_HOST_VERIFICATION);
        }
    }
}
