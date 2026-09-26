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
package vip.eladmin.modules.quartz.utils;

import cn.hutool.extra.template.Template;
import cn.hutool.extra.template.TemplateConfig;
import cn.hutool.extra.template.TemplateEngine;
import cn.hutool.extra.template.TemplateUtil;
import vip.eladmin.domain.vo.EmailVo;
import vip.eladmin.modules.quartz.domain.QuartzJob;
import vip.eladmin.modules.quartz.domain.QuartzLog;
import vip.eladmin.modules.quartz.repository.QuartzLogRepository;
import vip.eladmin.modules.quartz.service.QuartzJobService;
import vip.eladmin.modules.quartz.task.QuartzTaskRegistry;
import vip.eladmin.service.EmailService;
import vip.eladmin.utils.RedisUtils;
import vip.eladmin.utils.SpringBeanHolder;
import vip.eladmin.utils.StringUtils;
import vip.eladmin.utils.ThrowableUtil;
import org.quartz.JobExecutionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.quartz.QuartzJobBean;
import java.util.*;

/**
 * Refer to renren-fast,<a href="https://gitee.com/renrenio/renren-security">...</a>
 * @author /
 * @date 2019-01-07
 */
public class ExecutionJob extends QuartzJobBean {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private static final long SUB_JOB_STATUS_TTL_SECONDS = 300L;
    private static final TemplateEngine TEMPLATE_ENGINE = TemplateUtil.createEngine(
            new TemplateConfig("template", TemplateConfig.ResourceMode.CLASSPATH));

    @Override
    public void executeInternal(JobExecutionContext context) {
        // Get tasks
        QuartzJob quartzJob = (QuartzJob) context.getMergedJobDataMap().get(QuartzJob.JOB_KEY);
        // Get spring bean
        QuartzLogRepository quartzLogRepository = SpringBeanHolder.getBean(QuartzLogRepository.class);
        QuartzJobService quartzJobService = SpringBeanHolder.getBean(QuartzJobService.class);
        RedisUtils redisUtils = SpringBeanHolder.getBean(RedisUtils.class);

        String uuid = quartzJob.getUuid();

        QuartzLog log = new QuartzLog();
        log.setJobName(quartzJob.getJobName());
        log.setBeanName(quartzJob.getBeanName());
        log.setMethodName(quartzJob.getMethodName());
        log.setParams(quartzJob.getParams());
        long startTime = System.currentTimeMillis();
        log.setCronExpression(quartzJob.getCronExpression());
        try {
            // 直接在当前 Quartz 工作线程执行，避免二次提交 taskAsync 再阻塞 future.get() 导致双倍线程占用与死锁
            QuartzTaskRegistry taskRegistry = SpringBeanHolder.getBean(QuartzTaskRegistry.class);
            taskRegistry.resolve(quartzJob).call();
            long times = System.currentTimeMillis() - startTime;
            log.setTime(times);
            if (StringUtils.isNotBlank(uuid)) {
                redisUtils.set(uuid, true, SUB_JOB_STATUS_TTL_SECONDS);
            }
            // Task status
            log.setIsSuccess(true);
            logger.info("Task executed successfully, task name:{}, Execution time:{}Milliseconds", quartzJob.getJobName(), times);
            // Check whether sub-tasks exist
            if(StringUtils.isNotBlank(quartzJob.getSubTask())){
                String[] tasks = quartzJob.getSubTask().split("[,, ]");
                // Execute sub-task
                quartzJobService.executionSubJob(tasks);
            }
        } catch (Exception e) {
            if (StringUtils.isNotBlank(uuid)) {
                redisUtils.set(uuid, false, SUB_JOB_STATUS_TTL_SECONDS);
            }
            logger.error("Task execution failed, task name:{}", quartzJob.getJobName());
            long times = System.currentTimeMillis() - startTime;
            log.setTime(times);
            // Task status 0: success 1: failure
            log.setIsSuccess(false);
            log.setExceptionDetail(ThrowableUtil.getStackTrace(e));
            // Pause the task if it fails
            if(quartzJob.getPauseAfterFailure() != null && quartzJob.getPauseAfterFailure()){
                //Update status
                quartzJob.setIsPause(false);
                quartzJobService.updateIsPause(quartzJob);
            }
            if(quartzJob.getEmail() != null){
                EmailService emailService = SpringBeanHolder.getBean(EmailService.class);
                // Email alarm
                if(StringUtils.isNoneBlank(quartzJob.getEmail())){
                    EmailVo emailVo = taskAlarm(quartzJob, ThrowableUtil.getStackTrace(e));
                    emailService.send(emailVo, emailService.find());
                }
            }
        } finally {
            quartzLogRepository.save(log);
        }
    }

    private EmailVo taskAlarm(QuartzJob quartzJob, String msg) {
        EmailVo emailVo = new EmailVo();
        emailVo.setSubject("Scheduled task ["+ quartzJob.getJobName() +"] failed, please handle it as soon as possible!");
        Map<String, Object> data = new HashMap<>(16);
        data.put("task", quartzJob);
        data.put("msg", msg);
        Template template = TEMPLATE_ENGINE.getTemplate("taskAlarm.ftl");
        emailVo.setContent(template.render(data));
        List<String> emails = Arrays.asList(quartzJob.getEmail().split("[,, ]"));
        emailVo.setTos(emails);
        return emailVo;
    }
}
