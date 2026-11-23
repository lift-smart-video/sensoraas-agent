// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.sensoraasagent.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.onvif.ver10.device.wsdl.*;
import org.onvif.ver10.media.wsdl.GetProfilesResponse;
import org.onvif.ver10.media.wsdl.GetStreamUriResponse;

import java.lang.reflect.Field;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

@Getter
@Setter
@ToString
public class DeviceDTO {
    String deviceAddress;
    String ipAddress;
    String macAddress;
    String hostMACAddress;
    GetDeviceInformationResponse deviceInformationResponse;
    GetSystemDateAndTimeResponse systemDateAndTimeResponse;
    GetNetworkInterfacesResponse networkInterfacesResponse;
    GetCapabilitiesResponse capabilitiesResponse;
    GetServicesResponse servicesResponse;
    GetProfilesResponse profilesResponse;
    boolean isClockSync = false;
    boolean isProcessed = false;
    boolean hasCredentials = false;
    boolean isWhitelisted = false;
    Map<String, GetStreamUriResponse> streamUriResponses = new HashMap<>();
    HostInfoDTO hostInfoDTO; // can be from Cradlepoint or Transcoder or Raspberry Pi .. //  extract MacAddress and IMEI of cradelepoint  and macaddress of transcode server ((uuid))
    CredentialsDTO credentialsDTO; // can be from Cradlepoint or Transcoder or Raspberry Pi .. //  extract MacAddress and IMEI of cradelepoint  and macaddress of transcode server ((uuid))
    String hash;
}
