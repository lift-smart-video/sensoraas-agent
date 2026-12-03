# LIFT Sensor as a Service Agent

LIFT Smart Video Platform Discovery Agent for Edge Devices.

## Getting Started

This project is based on Spring Boot (4.1.3 was 3.2.2) framework. It exposes services via REST APIs.

## FLow Diagram

![flow-diagram.png](flow-diagram.png)

## Requirements

For building and running the application you need:

- [JDK25](https://docs.aws.amazon.com/corretto/latest/corretto-25-ug/downloads-list.html)
- [Maven 3](https://maven.apache.org/)

## Running the application locally

Post application startup, the Discovery Agent will start looking for the cameras on the local network. If it finds it, it will show up in the logs.

We can also call the API with required operation that we want to perform

### Configuration

    server:
      port: 10080 ### Port on which Server will run
    discovery:
        schedule: '0 */1 * ? * *' ### Schedule at which agent will run. Currently it's 1 min.
        getConfigurationSchedule: '0 */2 * ? * *' ### Schedule at which the Configuration to be fetched from Discovery Server. Currently it's 2 mins
        validateNetworkInterfacesSchedule: '0 */1 * ? * *' ### Schedule at which the network interface check job will be scheduled. Currently it's 1 min.
        apiServerURL: http://localhost:10081
        apiServerGetAgentConfigurationEP: /agent/config
        apiServerSaveDeviceEP: /devices
        apiServerFetchCredentialsEP: /devices/credentials/mac-address
        apiServerGetMACDetailsEP: /agent/mac-address
    spring:
        task:
            scheduling:
                pool:
                    size: 5
        main:
            web-application-type: reactive
            webclient:
                timeout: 10000
    LOG_PATH: logs

### Configuration Information
#### Order of Schedulers
- Validate Network Interfaces
  - This will be the first job to execute. If the network interfaces is not found on Discovery server, no other job will execute.
- Get Configuration
  - After validating the network interfaces, Configuration of the agent will be fetched. If the configuration doesn't exists, this will continue to execute.
- Agent Schedule
  - After getting the configuration, the agent will start looking for devices in the local network.
#### Testing mode
- To enable the testing mode, where we can set a static MAC Address, can be done via the 

### To run the application

There are several ways to run a Spring Boot application on your local machine. One way is to execute the `main` method in the `org.none.lift.sensoraasagent.SensoraasAgentApplication` class from your IDE.

Alternatively you can use the [Spring Boot Maven plugin](https://docs.spring.io/spring-boot/docs/current/reference/html/build-tool-plugins-maven-plugin.html) like so:

```shell
mvn spring-boot:run
```

## License

This code base is licensed under the MIT license.

## Acknowledgment

This project was developed as a prototype for demonstration purposes at Ericsson AB.

