package com.webnine.suryafishadda.v9.db;

import com.webnine.suryafishadda.config.FishAddaProperties;

/** Settings of the database choice from application.properties / secrets.properties / Windows variables. */
public interface DataSourceSettings {
    static DbChooser.Settings of(FishAddaProperties props) {
        FishAddaProperties.Db d = props.db();
        return new DbChooser.Settings(d.aivenUrl(), d.aivenUser(), d.aivenPassword(), System.getenv("AIVEN_PORT"), System.getenv("AIVEN_DB"), d.forceOffline(),
                d.localMysql(), d.localUrl(), d.localUser(), d.localPassword(), d.offlineUrl(), System.getenv("RENDER") != null);
    }
}
