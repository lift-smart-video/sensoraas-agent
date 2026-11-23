// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.sensoraasagent.interfaces;

import jakarta.xml.ws.Holder;
import jakarta.xml.ws.soap.SOAPFaultException;
import onvif_relay.relay.converters.JsonRequestResponse;
import onvif_relay.relay.invokers.InvokeOperation;
import org.onvif.ver10.device.wsdl.*;
import org.onvif.ver10.media.wsdl.*;
import org.onvif.ver10.schema.Capabilities;
import org.onvif.ver10.schema.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.xml.namespace.QName;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Component
public class DeviceSEIInterface {
    Logger logger = LoggerFactory.getLogger(DeviceSEIInterface.class);

    public Object[] getDeviceDetailsDirect(String addr, String getReq, String reqInput, String username, String password, boolean isSkipSSLVerification) {
        Object[] res = null;
        String call = "{\"target\": \"" + addr + "\"," +
                "\"user\": \"" + username + "\", \"password\": \"" + password + "\"," +
                "\"reqclass\": \"" + getReq + "\"," +
                "\"request\": " + reqInput +
                "}";
        Map<String, String> ctrl = new HashMap<>();
        ctrl.put("security", "digest");
        ctrl.put("debug", "false");
        ctrl.put("sslvalidate", Boolean.toString(isSkipSSLVerification));
        boolean altAuth = false, authFault = false;
        InvokeOperation onvifOp = new InvokeOperation();
        do {
            try {

                authFault = false;

                JsonRequestResponse callo = JsonRequestResponse.create(call);

                Object[] proxy = onvifOp.createSEI(callo, ctrl);

                switch (callo.reqclass) {
                    case "GetDeviceInformation": {
                        GetDeviceInformationResponse resp = new GetDeviceInformationResponse();
                        Holder<String> man = new Holder<>();
                        Holder<String> mod = new Holder<>();
                        Holder<String> firm = new Holder<>();
                        Holder<String> serial = new Holder<>();
                        Holder<String> hard = new Holder<>();
                        ((Device) proxy[2]).GetDeviceInformation(man, mod, firm, serial, hard);
                        resp.setManufacturer(man.value.toString());
                        resp.setModel(mod.value.toString());
                        resp.setFirmwareVersion(firm.value.toString());
                        resp.setSerialNumber(serial.value.toString());
                        resp.setHardwareId(hard.value.toString());
                        callo.response = resp;
                        res = new Object[2];
                        res[0] = callo.ser();
                        res[1] = resp;
                    }
                    break;
                    case "GetProfiles": {
                        List<Profile> lp = ((Media) proxy[2]).GetProfiles();
                        GetProfilesResponse resp = new GetProfilesResponse();
                        resp.getProfiles().addAll(lp);
                        callo.response = resp;
                        res = new Object[2];
                        res[0] = callo.ser();
                        res[1] = resp;
                    }
                    break;
                    case "GetProfile": {
                        Profile lp = ((Media) proxy[2]).GetProfile(((GetProfile) callo.request).getProfileToken());
                        GetProfileResponse resp = new GetProfileResponse();
                        resp.setProfile(lp);
                        callo.response = resp;
                        res = new Object[2];
                        res[0] = callo.ser();
                        res[1] = resp;
                    }
                    break;
                    case "GetNetworkInterfaces": {
                        List<NetworkInterface> lp = ((Device) proxy[2]).GetNetworkInterfaces();
                        GetNetworkInterfacesResponse resp = new GetNetworkInterfacesResponse();
                        resp.getNetworkInterfaces().addAll(lp);
                        callo.response = resp;
                        res = new Object[2];
                        res[0] = callo.ser();
                        res[1] = resp;
                    }
                    break;
                    case "GetServices": {
                        List<Service> lp = ((Device) proxy[2]).GetServices(false);
                        GetServicesResponse resp = new GetServicesResponse();
                        resp.getService().addAll(lp);
                        callo.response = resp;
                        res = new Object[2];
                        res[0] = callo.ser();
                        res[1] = resp;
                    }
                    break;
                    case "GetCapabilities": {
                        Capabilities lp = ((Device) proxy[2]).GetCapabilities(((GetCapabilities) callo.request).getCategory());
                        GetCapabilitiesResponse resp = new GetCapabilitiesResponse();
                        resp.setCapabilities(lp);
                        callo.response = resp;
                        res = new Object[2];
                        res[0] = callo.ser();
                        res[1] = resp;
                    }
                    break;
                    case "GetSystemDateAndTime": {
                        SystemDateTime lp = ((Device) proxy[2]).GetSystemDateAndTime();
                        GetSystemDateAndTimeResponse resp = new GetSystemDateAndTimeResponse();
                        resp.setSystemDateAndTime(lp);
                        callo.response = resp;
                        res = new Object[2];
                        res[0] = callo.ser();
                        res[1] = resp;
                    }
                    break;
                    case "GetStreamUri": {
                        MediaUri lp = ((Media) proxy[2]).GetStreamUri(((GetStreamUri) callo.request).getStreamSetup(), ((GetStreamUri) callo.request).getProfileToken());
                        GetStreamUriResponse resp = new GetStreamUriResponse();
                        resp.setMediaUri(lp);
                        callo.response = resp;
                        res = new Object[2];
                        res[0] = callo.ser();
                        res[1] = resp;
                    }
                    break;
                    default:
                        throw new IllegalStateException("Unexpected value: " + callo.reqclass);
                }

                logger.info("Response test: {}", res[0]); //output of first response test.

            } catch (SOAPFaultException sex) {
                Iterator<QName> it = sex.getFault().getFaultSubcodes();
                if (it.hasNext()) {
                    QName err = it.next();
                }
                if (sex.getMessage().contains("NotAuthorized")) {
                    authFault = true;
                    if (!altAuth) {
                        altAuth = true;
                        ctrl.put("security", "ws-security");
                    } else {
                        altAuth = false;
                    }
                }
            } catch (Exception ex) {
                logger.error("Exception occurred during Invoke Operations: ", ex);
            }
        } while (authFault && altAuth);

        return res;
    }
}
