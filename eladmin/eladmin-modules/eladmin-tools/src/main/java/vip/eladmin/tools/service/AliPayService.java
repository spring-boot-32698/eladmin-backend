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
package vip.eladmin.tools.service;

import vip.eladmin.tools.model.req.TradeVo;
import vip.eladmin.tools.model.entity.AlipayConfig;

/**
 * @author Zheng Jie
 * @date 2018-12-31
 */
public interface AliPayService {

    /**
     * Query config
     * @return AlipayConfig
     */
    AlipayConfig find();

    /**
     * Update config
     * @param alipayConfig Alipay config
     * @return AlipayConfig
     */
    AlipayConfig config(AlipayConfig alipayConfig);

    /**
     * Handle trade requests from PC
     * @param alipay Alipay config
     * @param trade Trade details
     * @return String
     * @throws Exception Exception
     */
    String toPayAsPc(AlipayConfig alipay, TradeVo trade) throws Exception;

    /**
     * Handle trade requests from mobile web pages
     * @param alipay Alipay config
     * @param trade Trade details
     * @return String
     * @throws Exception Exception
     */
    String toPayAsWeb(AlipayConfig alipay, TradeVo trade) throws Exception;
}
