package com.webnine.suryafishadda.v9.db;

import com.webnine.suryafishadda.config.FishAddaProperties;
import com.webnine.suryafishadda.service.Events;
import com.webnine.suryafishadda.tools.AivenUrlRules;
import com.webnine.suryafishadda.v2.processlog.ProcessLog;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * V9.0 - while the app runs on this PC's database and an Aiven login is set, the cloud is tried every 5 minutes. When it answers, the admin is told once:
 * restart with Run_All.bat to move over. The app never changes database in the middle of the day by itself (tokens and open orders would split in two).
 */
@Component
public class CloudWatch extends RouteBuilder {
    private final DbTarget target;
    private final FishAddaProperties props;
    private final Events events;
    private boolean told;

    public CloudWatch(DbTarget target, FishAddaProperties props, Events events) { this.target = target; this.props = props; this.events = events; }

    @Override public void configure() {
        DbChooser.Settings s = DataSourceSettings.of(props);
        if (target.cloud() || s.forceOffline() || s.aivenUrl() == null || s.aivenUrl().isBlank()) return;
        from("timer:cloud-watch?period=300000&delay=300000").routeId("cloud-watch").process(e -> look(s));
    }

    void look(DbChooser.Settings s) {
        if (told) return;
        AivenUrlRules.Result r = AivenUrlRules.normalize(s.aivenUrl(), s.aivenPort(), s.aivenDb());
        if (!r.ok() || DbChooser.login(r.url(), s.aivenUser(), s.aivenPassword()) != null) return;
        told = true;
        String text = "The cloud database is available. After closing time, restart with Run_All.bat to use it.";
        ProcessLog.info(ProcessLog.JAVA, "update.cloud-available", text);
        events.publish("watch-alert", Map.of("text", text), null);
    }
}
