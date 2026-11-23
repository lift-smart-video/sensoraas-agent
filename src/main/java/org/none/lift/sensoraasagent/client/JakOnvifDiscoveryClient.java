// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what test ONVIF Discovery Client
*/

package org.none.lift.sensoraasagent.client;

import jakarta.xml.ws.EndpointReference;
import org.apache.cxf.helpers.DOMUtils;
import org.apache.cxf.jaxws.JaxWsProxyFactoryBean;
import org.apache.cxf.ws.discovery.WSDiscoveryClient;
import org.onvif.ver10.media.wsdl.Media;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.namespace.QName;
import javax.xml.transform.dom.DOMResult;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

@Component
public class JakOnvifDiscoveryClient {

    Logger logger = LoggerFactory.getLogger(JakOnvifDiscoveryClient.class);

    public List<EndpointReference> probe(QName type) {
        List<EndpointReference> res = null;

        try (WSDiscoveryClient client = new WSDiscoveryClient()) {
            client.setVersion10();
            client.setDefaultProbeTimeout(5000);

            logger.info("Probe on: {}'", client.getAddress());
            res = client.probe(type);
        } catch (Exception ex) {
            logger.error("Exception during discovery call.. ", ex);
        }
        return res;
    }

    public Object callClient(String uri) {

        Object onvifService = createOnvifService(Media.class, uri);

        // Example: Call the GetProfiles method
        callOnvifMethod(onvifService, "getProfiles");

        return null;
    }

    private void callOnvifMethod(Object onvifService, String methodName) {
        try {
            // Find the method by name
            Method method = onvifService.getClass().getMethod(methodName);

            // Invoke the method dynamically
            Object result = method.invoke(onvifService);

            // Process the result as needed
            logger.info("Method: {} invoked successfully", methodName);
            logger.info("Result: {}", result);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            logger.error("Exception occurred during callOnvifMethod ",e);
            logger.error("Error invoking method: {}", e.getMessage());
        }
    }

    private Object createOnvifService(Class<?> serviceClass, String serviceUrl) {
        JaxWsProxyFactoryBean factoryBean = new JaxWsProxyFactoryBean();
        factoryBean.setServiceClass(serviceClass);
        factoryBean.setAddress(serviceUrl);
        return factoryBean.create();
    }

    public String getWSAddress(EndpointReference ref) {
        String res = null;

        Element element = DOMUtils.createDocument().createElement("ref");
        ref.writeTo(new DOMResult(element));
        NodeList nl = element.getElementsByTagNameNS("http://www.w3.org/2005/08/addressing", "Address");

        if (nl.getLength() > 0) {
            res = DOMUtils.getContent(nl.item(0)).trim();
        }
        return res;
    }
}
