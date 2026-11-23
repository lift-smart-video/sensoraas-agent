// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

//package org.none.lift.sensoraasagent.interfaces;
//
//import org.none.lift.sensoraasagent.client.OnvifClient;
//import lombok.RequiredArgsConstructor;
//import org.onvif.ver10.device.wsdl.*;
//import org.onvif.ver10.media.wsdl.GetProfiles;
//import org.onvif.ver10.media.wsdl.GetProfilesResponse;
//import org.onvif.ver10.media.wsdl.GetStreamUri;
//import org.onvif.ver10.media.wsdl.GetStreamUriResponse;
//import org.onvif.ver10.schema.*;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.stereotype.Component;
//
//@Component
//@RequiredArgsConstructor
//public class OnvifImpl implements OnvifInterface {
//    private Logger logger = LoggerFactory.getLogger(OnvifImpl.class);
//
////    private final OnvifClient onvifClient;
//
//    @Override
//    public GetDeviceInformationResponse getDeviceInformation(String uri) {
//        GetDeviceInformation req = new GetDeviceInformation();
//        return (GetDeviceInformationResponse) onvifClient.callWebService(uri, req);
//    }
//
//    @Override
//    public GetSystemDateAndTimeResponse getSystemDateAndTime(String uri) {
//        GetSystemDateAndTime req = new GetSystemDateAndTime();
//        return (GetSystemDateAndTimeResponse) onvifClient.callWebService(uri, req);
//    }
//
//    @Override
//    public GetNetworkInterfacesResponse getNetworkInterfaces(String uri) {
//        GetNetworkInterfaces req = new GetNetworkInterfaces();
//        return (GetNetworkInterfacesResponse) onvifClient.callWebService(uri, req);
//    }
//
//    @Override
//    public GetCapabilitiesResponse getCapabilities(String uri) {
//        GetCapabilities req = new GetCapabilities();
//        req.getCategory().add(CapabilityCategory.ALL);
//        return (GetCapabilitiesResponse) onvifClient.callWebService(uri, req);
//    }
//
//    @Override
//    public GetServicesResponse getServices(String uri) {
//        GetServices req = new GetServices();
//        return (GetServicesResponse) onvifClient.callWebService(uri, req);
//    }
//
//    @Override
//    public GetProfilesResponse getProfiles(String uri) {
//        GetProfiles req = new GetProfiles();
//        return (GetProfilesResponse) onvifClient.callWebService(uri, req);
//    }
//
//    @Override
//    public GetStreamUriResponse getStreamUri(String profToken, String uri, TransportProtocol transportProtocol) {
//
//        GetStreamUri getStreamUri = new GetStreamUri();
//
//        StreamSetup streamSetup = new StreamSetup();
//        streamSetup.setStream(StreamType.RTP___UNICAST);
//
//        Transport transport = new Transport();
//        transport.setProtocol(transportProtocol);
//        streamSetup.setTransport(transport);
//
//        getStreamUri.setStreamSetup(streamSetup);
//        getStreamUri.setProfileToken(profToken);
//
//        return (GetStreamUriResponse) onvifClient.callWebService(uri, getStreamUri);
//    }
//
//    @Override
//    public GetStreamUriResponse getPTZConfiguration(String profileToken, String uri) {
//        return null;
//    }
//}
