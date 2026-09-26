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

import vip.eladmin.tools.model.req.LocalStorageUpdateReq;
import vip.eladmin.tools.model.resp.LocalStorageVo;
import vip.eladmin.tools.model.query.LocalStorageQueryCriteria;
import vip.eladmin.common.model.PageResult;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
* @author Zheng Jie
* @date 2019-09-05
*/
public interface LocalStorageService {

    /**
     * Paged query
     * @param criteria Condition
     * @param pageable Pagination parameters
     * @return /
     */
    PageResult<LocalStorageVo> queryAll(LocalStorageQueryCriteria criteria, Pageable pageable);

    /**
     * Query all data
     * @param criteria Condition
     * @return /
     */
    List<LocalStorageVo> queryAll(LocalStorageQueryCriteria criteria);

    /**
     * Query by ID
     * @param id /
     * @return /
     */
    LocalStorageVo findById(Long id);

    /**
     * Upload
     * @param name File name
     * @param file File
     * @return /
     */
    LocalStorageVo create(String name, MultipartFile file);

    /**
     * Edit
     * @param resources File info
     */
    void update(LocalStorageUpdateReq resources);

    /**
     * Multi-select delete
     * @param ids /
     */
    void deleteAll(Long[] ids);

    /**
     * Export data
     * @param localStorageDtos Data to export
     * @param response /
     * @throws IOException /
     */
    void download(List<LocalStorageVo> localStorageVos, HttpServletResponse response) throws IOException;

    /**
     * 下载单个本地存储文件
     * @param id 文件ID
     * @param request 请求对象
     * @param response 响应对象
     * @throws IOException /
     */
    void downloadFile(Long id, HttpServletRequest request, HttpServletResponse response) throws IOException;
}
