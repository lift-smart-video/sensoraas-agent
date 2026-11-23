// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

//package org.none.lift.sensoraasagent.client;
//
//import org.apache.wss4j.common.ConfigurationConstants;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.ws.client.core.WebServiceTemplate;
//import org.springframework.ws.client.core.support.WebServiceGatewaySupport;
//import org.springframework.ws.client.support.interceptor.ClientInterceptor;
//import org.springframework.ws.soap.client.SoapFaultClientException;
//import org.springframework.ws.soap.security.wss4j2.Wss4jSecurityInterceptor;
//
////@Configuration
//public class OnvifClient extends WebServiceGatewaySupport {
//    Logger logger = LoggerFactory.getLogger(this.getClass());
//
//    public Object callWebService(String uri, Object requestObject, String username, String password) {
//        logger.info("Requesting location for URI: {}, object: {}", uri, requestObject);
//        try {
//
//            WebServiceTemplate webServiceTemplate = wsSecurityTemplate(username, password);
//
//            return webServiceTemplate.marshalSendAndReceive(uri, requestObject);
//        } catch (SoapFaultClientException e) {
//            logger.info("SOAPFault Exception occurred: ", e);
//            return null;
//        } catch (Exception e) {
//            logger.info("Exception occurred: ", e);
//            return null;
//        }
//    }
//
//    public Object callWebService(String uri, Object requestObject) {
//        logger.info("Requesting location for URI: {}, object: {}", uri, requestObject);
//        try {
//
//            WebServiceTemplate webServiceTemplate = getWSSecurityWebServiceTemplate();
//
//            return webServiceTemplate.marshalSendAndReceive(uri, requestObject);
//        } catch (SoapFaultClientException e) {
//            logger.info("SOAPFault Exception occurred: ", e);
//            return null;
//        } catch (Exception e) {
//            logger.info("Exception occurred: ", e);
//            return null;
//        }
//    }
//
//    private WebServiceTemplate getWSSecurityWebServiceTemplate() {
//        WebServiceTemplate webServiceTemplate = new WebServiceTemplate();
//
//        // Configure WS-Security Interceptor for UsernameToken
//        Wss4jSecurityInterceptor securityInterceptor = new Wss4jSecurityInterceptor();
//        securityInterceptor.setSecurementUsername("username");
//        securityInterceptor.setSecurementPassword("password");
//        securityInterceptor.setSecurementUsernameTokenNonce(true);
//        securityInterceptor.setSecurementActions("UsernameToken"); // Add other actions as needed
//
//        // Add the security interceptor to the web service template
//        webServiceTemplate.setInterceptors(new ClientInterceptor[]{securityInterceptor});
//
//        return webServiceTemplate;
//    }
//
//    private WebServiceTemplate wsSecurityTemplate(String username, String password) {
//        WebServiceTemplate webServiceTemplate = new WebServiceTemplate();
//
//        Wss4jSecurityInterceptor securityInterceptor = new Wss4jSecurityInterceptor();
//        securityInterceptor.setSecurementUsername(username);
//        securityInterceptor.setSecurementPassword(password);
//        securityInterceptor.setSecurementActions(ConfigurationConstants.USERNAME_TOKEN);
//        securityInterceptor.setSecurementPasswordType("PasswordDigest");
//
//        webServiceTemplate.setInterceptors(new ClientInterceptor[]{securityInterceptor});
//
//
//        return webServiceTemplate;
//    }
//}
