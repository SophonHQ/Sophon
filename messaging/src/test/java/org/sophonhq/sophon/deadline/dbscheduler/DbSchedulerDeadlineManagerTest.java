/*
 * Copyright (c) 2010-2023. Axon Framework
 * Modifications Copyright (c) 2026. SophonHQ
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.sophonhq.sophon.deadline.dbscheduler;

import com.github.kagkarlsson.scheduler.Scheduler;
import com.github.kagkarlsson.scheduler.task.Execution;
import com.github.kagkarlsson.scheduler.task.TaskInstance;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.sophonhq.sophon.utils.DbSchedulerTestUtil.getScheduler;
import static org.sophonhq.sophon.utils.DbSchedulerTestUtil.reCreateTable;

@ContextConfiguration
@ExtendWith(SpringExtension.class)
class DbSchedulerDeadlineManagerTest {

    @Autowired
    protected DataSource dataSource;

    @BeforeEach
    void prepare() {
        reCreateTable(dataSource);
    }

    @Test
    void binaryShouldFailWhenNotinitialized() {
        DbSchedulerDeadlineManagerSupplier supplier = new DbSchedulerDeadlineManagerSupplier();
        Scheduler scheduler = getScheduler(dataSource, DbSchedulerDeadlineManager.binaryTask(supplier));
        scheduler.start();
        try {
            TaskInstance<DbSchedulerBinaryDeadlineDetails> instance =
                    DbSchedulerDeadlineManager.binaryTask(supplier)
                                              .instance("id", new DbSchedulerBinaryDeadlineDetails());
            scheduler.scheduleIfNotExists(instance, Instant.now());
            await().atMost(Duration.ofSeconds(1L)).untilAsserted(
                    () -> {
                        List<Execution> failures = scheduler.getFailingExecutions(Duration.ofHours(1L));
                        assertThat(failures).hasSize(1);
                        assertThat(failures.get(0).lastFailure).isNotNull();
                    }
            );
        } finally {
            scheduler.stop();
        }
    }

    @Test
    void humanReadableShouldFailWhenNotinitialized() {
        DbSchedulerDeadlineManagerSupplier supplier = new DbSchedulerDeadlineManagerSupplier();
        Scheduler scheduler = getScheduler(dataSource, DbSchedulerDeadlineManager.humanReadableTask(supplier));
        scheduler.start();
        try {
            TaskInstance<DbSchedulerHumanReadableDeadlineDetails> instance =
                    DbSchedulerDeadlineManager.humanReadableTask(supplier)
                                              .instance("id", new DbSchedulerHumanReadableDeadlineDetails());
            scheduler.scheduleIfNotExists(instance, Instant.now());
            await().atMost(Duration.ofSeconds(1L)).untilAsserted(
                    () -> {
                        List<Execution> failures = scheduler.getFailingExecutions(Duration.ofHours(1L));
                        assertThat(failures).hasSize(1);
                        assertThat(failures.get(0).lastFailure).isNotNull();
                    }
            );
        } finally {
            scheduler.stop();
        }
    }

    @Configuration
    public static class Context {

        @SuppressWarnings("Duplicates")
        @Bean
        public DataSource dataSource() {
            JdbcDataSource dataSource = new JdbcDataSource();
            dataSource.setURL("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1");
            dataSource.setUser("sa");
            dataSource.setPassword("");
            return dataSource;
        }
    }
}
