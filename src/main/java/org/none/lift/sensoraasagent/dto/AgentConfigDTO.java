// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.sensoraasagent.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@ToString
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode
public class AgentConfigDTO implements Cloneable {
    
    private String agentID;
    private String agentSchedule;
    private String configurationCheckSchedule;
    private boolean ignoreSSLVerification;
    private boolean forceProcess;
    private boolean hasScheduleUpdated;
    private List<String> blackListedIPs;

    @Override
    public Object clone() throws CloneNotSupportedException {
        AgentConfigDTO clonedConfig = (AgentConfigDTO) super.clone();
        clonedConfig.setBlackListedIPs(new ArrayList<>(blackListedIPs));
        return clonedConfig;
    }
}
