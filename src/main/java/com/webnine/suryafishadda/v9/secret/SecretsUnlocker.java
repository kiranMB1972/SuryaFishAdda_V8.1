package com.webnine.suryafishadda.v9.secret;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.*;

import java.util.HashMap;
import java.util.Map;

/** V9.0 - at start, every ENC(...) setting (secrets.properties or Windows variable) is unlocked in memory only; the files stay encrypted. */
public class SecretsUnlocker implements EnvironmentPostProcessor, Ordered {
    @Override public int getOrder() { return ConfigDataEnvironmentPostProcessor.ORDER + 1; }      // after the settings files were read

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) { unlock(env, SecretBox.ofThisPc(false)); }

    static void unlock(ConfigurableEnvironment env, SecretBox box) {
        Map<String, Object> open = new HashMap<>();
        for (PropertySource<?> ps : env.getPropertySources()) {
            if (!(ps instanceof EnumerablePropertySource<?> e)) continue;
            for (String name : e.getPropertyNames()) {
                Object v = e.getProperty(name);
                String s = v == null ? "" : v.toString();                                          // the first source that has a name wins, as in Spring itself
                if (open.containsKey(name) || !SecretBox.isEncrypted(s) || !s.equals(String.valueOf(env.getPropertySources().stream().filter(p -> p.containsProperty(name)).findFirst().map(p -> p.getProperty(name)).orElse("")))) continue;
                if (box == null) throw new IllegalStateException("the setting " + name + " is encrypted but master.key is missing - run Setup_Keys.bat again");
                open.put(name, box.decrypt(s));
            }
        }
        if (!open.isEmpty()) env.getPropertySources().addFirst(new MapPropertySource("fishadda-unlocked", open));
    }
}
