// Copy and Paste the below code to https://mermaid.live/edit to get the flow diagram image.


graph TD

    A[Application Starts-up] -->|isProactive flag set to FALSE| B[Validate MAC with Discovery server]
    B --> C[Fetch agent configuration from Discovery server]
    C -->|Configuration exist| D[Schedule Device discovery job]
    C -->|Configuration doesn't exist| E[Schedule Agent configuration check job]
    D --> F[Discover Devices via ONVIF]
    E --> C
    F --> |Extract Device URL, IP and MAC| G[Filter Devices and Get Credentials from Discovery Server]
    G --> |Extract Details for Filtered Devices| H[Push all the details to Discovery Server]
    H --> F

    A -->|isProactive flag set to TRUE| B1[Validate MAC with Discovery server]
    B1 --> C1[Fetch agent configuration from Discovery server]
    C1 -->|Configuration exist| D1[Schedule Device discovery job]
    C1 -->|Configuration exist| E2[Schedule Agent configuration check job]
    D1 --> G1[Discover and push devices to Discovery server]
    G1 --> H1[UI shows list of IP and MAC]
    H1 --> I1[Multi-select option to whitelist]
