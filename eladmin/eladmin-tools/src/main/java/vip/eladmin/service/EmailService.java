/*
 *  Copyright 2019-2025 Zheng Jie
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *  http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package vip.eladmin.service;

import vip.eladmin.domain.vo.EmailVo;
import vip.eladmin.domain.EmailConfig;

/**
 * @author Zheng Jie
 * @date 2018-12-26
 */
public interface EmailService {

    /**
     * Update email config
     * @param emailConfig Email config
     * @param old /
     * @return /
     * @throws Exception /
     */
    EmailConfig config(EmailConfig emailConfig);

    /**
     * Query config
     * @return EmailConfig Email config
     */
    EmailConfig find();

    /**
     * Send email
     * @param emailVo Email content
     * @param emailConfig Email config
     */
    void send(EmailVo emailVo, EmailConfig emailConfig);
}
