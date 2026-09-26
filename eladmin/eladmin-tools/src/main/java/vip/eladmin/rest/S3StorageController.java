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
package vip.eladmin.rest;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import vip.eladmin.annotation.AllowedSortFields;
import vip.eladmin.annotation.Log;
import vip.eladmin.config.AmzS3Config;
import vip.eladmin.domain.S3Storage;
import vip.eladmin.service.S3StorageService;
import vip.eladmin.service.dto.S3StorageQueryCriteria;
import vip.eladmin.utils.PageResult;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * amz S3 protocol cloud storage management
 * @author Zheng Jie
 * @date 2025-06-25
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/s3Storage")
@Api(tags = "Tools: S3 protocol cloud storage management")
public class S3StorageController {

    private final AmzS3Config amzS3Config;
    private final S3StorageService s3StorageService;

    @ApiOperation("Export data")
    @GetMapping(value = "/download")
    @PreAuthorize("@el.check('storage:list')")
    public void exportS3Storage(HttpServletResponse response, S3StorageQueryCriteria criteria) throws IOException {
        s3StorageService.download(s3StorageService.queryAll(criteria), response);
    }

    @GetMapping
    @ApiOperation("Query files")
    @PreAuthorize("@el.check('storage:list')")
    public ResponseEntity<PageResult<S3Storage>> queryS3Storage(S3StorageQueryCriteria criteria,
            @AllowedSortFields({"id", "createTime", "updateTime", "fileName", "fileRealName", "fileSize",
                    "fileMimeType", "fileType"})
            Pageable pageable){
        return new ResponseEntity<>(s3StorageService.queryAll(criteria, pageable),HttpStatus.OK);
    }

    @PostMapping
    @ApiOperation("上传文件")
    @PreAuthorize("@el.check('storage:add')")
    public ResponseEntity<Object> uploadS3Storage(@RequestParam MultipartFile file){
        S3Storage storage = s3StorageService.upload(file);
        Map<String,Object> map = new HashMap<>(3);
        map.put("id",storage.getId());
        map.put("errno",0);
        map.put("data",new String[]{amzS3Config.getDomain() + "/" + storage.getFilePath()});
        return new ResponseEntity<>(map,HttpStatus.OK);
    }

    @Log("Download file")
    @ApiOperation("Download file")
    @GetMapping(value = "/download/{id}")
    @PreAuthorize("@el.check('storage:list')")
    public ResponseEntity<Object> downloadS3Storage(@PathVariable Long id){
        Map<String,Object> map = new HashMap<>(1);
        S3Storage storage = s3StorageService.getById(id);
        if (storage == null) {
            map.put("message", "File does not exist or has been deleted");
            return new ResponseEntity<>(map, HttpStatus.NOT_FOUND);
        }
        // Only suitable for public file access; for private files use the privateDownload method in the service
        String url = amzS3Config.getDomain() + "/" + storage.getFilePath();
        map.put("url", url);
        return new ResponseEntity<>(map,HttpStatus.OK);
    }

    @Log("Delete multiple files")
    @DeleteMapping
    @ApiOperation("Delete multiple files")
    @PreAuthorize("@el.check('storage:del')")
    public ResponseEntity<Object> deleteAllS3Storage(@RequestBody List<Long> ids) {
        s3StorageService.deleteAll(ids);
        return new ResponseEntity<>(HttpStatus.OK);
    }
}
