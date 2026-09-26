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

import lombok.extern.slf4j.Slf4j;
import vip.eladmin.exception.BadRequestException;
import vip.eladmin.modules.quartz.domain.QuartzJob;
import vip.eladmin.modules.quartz.task.QuartzTaskRegistry;
import org.quartz.*;
import org.quartz.impl.triggers.CronTriggerImpl;
import org.springframework.stereotype.Component;
import javax.annotation.Resource;
import java.util.Date;
import static org.quartz.TriggerBuilder.newTrigger;

/**
 * @author Zheng Jie
 * @date 2019-01-07
 */
@Slf4j
@Component
public class QuartzManage {

    private static final String JOB_NAME = "TASK_";

    @Resource
    private Scheduler scheduler;

    @Resource
    private QuartzTaskRegistry taskRegistry;

    public void addJob(QuartzJob quartzJob){
        taskRegistry.validate(quartzJob);
        try {
            // Build job info
            JobDetail jobDetail = JobBuilder.newJob(ExecutionJob.class).
                    withIdentity(JOB_NAME + quartzJob.getId()).build();

            //Create by trigger name and cron expression Trigger
            Trigger cronTrigger = newTrigger()
                    .withIdentity(JOB_NAME + quartzJob.getId())
                    .startNow()
                    .withSchedule(CronScheduleBuilder.cronSchedule(quartzJob.getCronExpression()))
                    .build();

            cronTrigger.getJobDataMap().put(QuartzJob.JOB_KEY, quartzJob);

            //Reset start time
            ((CronTriggerImpl)cronTrigger).setStartTime(new Date());

            //Execute the scheduled task; if it is persistent, an error occurs here, capture the output
            try {
                scheduler.scheduleJob(jobDetail,cronTrigger);
            } catch (ObjectAlreadyExistsException e) {
                log.warn("Scheduled task already exists, skipping load");
            }

            // Pause task
            if (quartzJob.getIsPause()) {
                pauseJob(quartzJob);
            }
        } catch (Exception e){
            log.error("Failed to create scheduled task", e);
            throw new BadRequestException("Failed to create scheduled task");
        }
    }

    /**
     * Update the job cron expression
     * @param quartzJob /
     */
    public void updateJobCron(QuartzJob quartzJob){
        taskRegistry.validate(quartzJob);
        try {
            TriggerKey triggerKey = TriggerKey.triggerKey(JOB_NAME + quartzJob.getId());
            CronTrigger trigger = (CronTrigger) scheduler.getTrigger(triggerKey);
            // Create a scheduled task if it does not exist
            if(trigger == null){
                addJob(quartzJob);
                trigger = (CronTrigger) scheduler.getTrigger(triggerKey);
            }
            CronScheduleBuilder scheduleBuilder = CronScheduleBuilder.cronSchedule(quartzJob.getCronExpression());
            trigger = trigger.getTriggerBuilder().withIdentity(triggerKey).withSchedule(scheduleBuilder).build();
            //Reset start time
            ((CronTriggerImpl)trigger).setStartTime(new Date());
            trigger.getJobDataMap().put(QuartzJob.JOB_KEY,quartzJob);

            scheduler.rescheduleJob(triggerKey, trigger);
            // Pause task
            if (quartzJob.getIsPause()) {
                pauseJob(quartzJob);
            }
        } catch (Exception e){
            log.error("Failed to update scheduled task", e);
            throw new BadRequestException("Failed to update scheduled task");
        }

    }

    /**
     * Delete one job
     * @param quartzJob /
     */
    public void deleteJob(QuartzJob quartzJob){
        try {
            JobKey jobKey = JobKey.jobKey(JOB_NAME + quartzJob.getId());
            scheduler.pauseJob(jobKey);
            scheduler.deleteJob(jobKey);
        } catch (Exception e){
            log.error("Failed to delete scheduled task", e);
            throw new BadRequestException("Failed to delete scheduled task");
        }
    }

    /**
     * Resume one job
     * @param quartzJob /
     */
    public void resumeJob(QuartzJob quartzJob){
        taskRegistry.validate(quartzJob);
        try {
            TriggerKey triggerKey = TriggerKey.triggerKey(JOB_NAME + quartzJob.getId());
            CronTrigger trigger = (CronTrigger) scheduler.getTrigger(triggerKey);
            // Create a scheduled task if it does not exist
            if(trigger == null) {
                addJob(quartzJob);
            }
            JobKey jobKey = JobKey.jobKey(JOB_NAME + quartzJob.getId());
            scheduler.resumeJob(jobKey);
        } catch (Exception e){
            log.error("Failed to resume scheduled task", e);
            throw new BadRequestException("Failed to resume scheduled task");
        }
    }

    /**
     * Execute now job
     * @param quartzJob /
     */
    public void runJobNow(QuartzJob quartzJob){
        taskRegistry.validate(quartzJob);
        try {
            TriggerKey triggerKey = TriggerKey.triggerKey(JOB_NAME + quartzJob.getId());
            CronTrigger trigger = (CronTrigger) scheduler.getTrigger(triggerKey);
            // Create a scheduled task if it does not exist
            if(trigger == null) {
                addJob(quartzJob);
            }
            JobDataMap dataMap = new JobDataMap();
            dataMap.put(QuartzJob.JOB_KEY, quartzJob);
            JobKey jobKey = JobKey.jobKey(JOB_NAME + quartzJob.getId());
            scheduler.triggerJob(jobKey,dataMap);
        } catch (Exception e){
            log.error("Scheduled task execution failed", e);
            throw new BadRequestException("Scheduled task execution failed");
        }
    }

    /**
     * Pause one job
     * @param quartzJob /
     */
    public void pauseJob(QuartzJob quartzJob){
        try {
            JobKey jobKey = JobKey.jobKey(JOB_NAME + quartzJob.getId());
            scheduler.pauseJob(jobKey);
        } catch (Exception e){
            log.error("Failed to pause scheduled task", e);
            throw new BadRequestException("Failed to pause scheduled task");
        }
    }
}
