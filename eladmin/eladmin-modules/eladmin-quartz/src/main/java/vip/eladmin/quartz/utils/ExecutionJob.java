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
package vip.eladmin.quartz.utils;

import cn.hutool.extra.template.Template;
import cn.hutool.extra.template.TemplateConfig;
import cn.hutool.extra.template.TemplateEngine;
import cn.hutool.extra.template.TemplateUtil;
import org.springframework.beans.BeansException;
import vip.eladmin.common.api.MailApi;
import vip.eladmin.common.model.MailMessage;
import vip.eladmin.quartz.model.entity.QuartzJob;
import vip.eladmin.quartz.model.entity.QuartzLog;
import vip.eladmin.quartz.repository.QuartzLogRepository;
import vip.eladmin.quartz.service.QuartzJobService;
import vip.eladmin.quartz.task.QuartzTaskRegistry;
import vip.eladmin.common.utils.RedisUtils;
import vip.eladmin.common.utils.SpringBeanHolder;
import vip.eladmin.common.utils.StringUtils;
import vip.eladmin.common.utils.ThrowableUtil;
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
            if(StringUtils.isNotBlank(quartzJob.getEmail())){
                try {
                    MailApi mailApi = SpringBeanHolder.getBean(MailApi.class);
                    mailApi.send(taskAlarm(quartzJob, ThrowableUtil.getStackTrace(e)));
                } catch (BeansException ex) {
                    logger.warn("未启用邮件模块，跳过定时任务异常告警邮件发送，任务名称：{}", quartzJob.getJobName());
                }
            }
        } finally {
            quartzLogRepository.save(log);
        }
    }

    private MailMessage taskAlarm(QuartzJob quartzJob, String msg) {
        MailMessage mailMessage = new MailMessage();
        mailMessage.setSubject("定时任务【"+ quartzJob.getJobName() +"】执行失败，请尽快处理！");
        Map<String, Object> data = new HashMap<>(16);
        data.put("task", quartzJob);
        data.put("msg", msg);
        Template template = TEMPLATE_ENGINE.getTemplate("taskAlarm.ftl");
        mailMessage.setContent(template.render(data));
        List<String> emails = Arrays.asList(quartzJob.getEmail().split("[,，]"));
        mailMessage.setTos(emails);
        return mailMessage;
    }
}
