package com.webnine.suryafishadda.v9.rabbit;

import com.webnine.suryafishadda.v2.processlog.ProcessLog;
import com.webnine.suryafishadda.v41.dispatch.DispatchService;
import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.net.URI;

/**
 * V9.0 - messages travel  database outbox -> Camel -> RabbitMQ queue "sfa.dispatch" -> Camel -> WhatsApp / SMS / e-mail.
 * Only the row's id is in the queue; text, number and state stay in the database, so nothing is lost and nothing private sits in the broker.
 * A look every 20 s: broker running -> the consumer route starts and the outbox hands over; broker gone -> the outbox sends by itself.
 * Settings: RABBITMQ_URL (amqp://user:password@host:port/vhost, amqps for a hosted one); empty = localhost with RabbitMQ's own guest login. FISHADDA_RABBIT=off switches it off.
 */
@Component
public class RabbitPipe extends RouteBuilder implements DispatchService.Carrier {
    static final String EXCHANGE = "sfa.messages", QUEUE = "sfa.dispatch", KEY = "dispatch", CONSUMER = "rabbit-dispatch";

    @Configuration
    static class Broker {
        @Bean("sfaRabbit")
        ConnectionFactory sfaRabbit(@Value("${fishadda.rabbit.url:}") String url) {
            CachingConnectionFactory f = new CachingConnectionFactory("localhost");
            if (!url.isBlank()) f.setUri(URI.create(url.trim()));
            f.setConnectionTimeout(3000);
            f.setRequestedHeartBeat(30);
            return f;
        }
    }

    private final ConnectionFactory cf;
    private final DispatchService dispatch;
    private final ProducerTemplate producer;
    private final CamelContext camel;
    private final boolean on;
    private volatile boolean up;
    private boolean saidDown;

    public RabbitPipe(@Qualifier("sfaRabbit") ConnectionFactory cf, DispatchService dispatch, ProducerTemplate producer, CamelContext camel, @Value("${fishadda.rabbit.mode:auto}") String mode) {
        this.cf = cf; this.dispatch = dispatch; this.producer = producer; this.camel = camel; this.on = !"off".equalsIgnoreCase(mode.trim()) && dispatch.enabled();
        if (on) dispatch.useCarrier(this);
    }

    @Override public void configure() {
        if (!on) return;
        from("spring-rabbitmq:" + EXCHANGE + "?connectionFactory=#sfaRabbit&queues=" + QUEUE + "&routingKey=" + KEY + "&autoDeclare=false&prefetchCount=5")
                .routeId(CONSUMER).autoStartup(false).convertBodyTo(String.class).process(e -> dispatch.deliver(e.getMessage().getBody(String.class)));
        from("timer:rabbit-watch?period=20000&delay=3000&fixedRate=false").routeId("rabbit-watch").process(e -> look());
    }

    @Override public boolean ready() { return up; }
    @Override public void carry(String id) { producer.sendBody("spring-rabbitmq:" + EXCHANGE + "?connectionFactory=#sfaRabbit&routingKey=" + KEY + "&autoDeclare=false", id); }

    synchronized void look() {
        boolean now;
        try { Connection c = cf.createConnection(); now = c.isOpen(); c.close(); } catch (RuntimeException e) { now = false; }
        if (now == up) { if (!now && !saidDown) { saidDown = true; ProcessLog.info(ProcessLog.CAMEL, "rabbit.state", "RabbitMQ is not running - messages go straight from the database outbox"); } return; }
        try {
            if (now) { declare(); camel.getRouteController().startRoute(CONSUMER); up = true; ProcessLog.info(ProcessLog.CAMEL, "update.rabbit-up", "RabbitMQ is running - messages travel through queue " + QUEUE); }
            else { up = false; saidDown = true; camel.getRouteController().stopRoute(CONSUMER); ProcessLog.warn(ProcessLog.CAMEL, "rabbit.state", "RabbitMQ stopped - messages go straight from the database outbox"); }
        } catch (Exception e) { up = false; ProcessLog.warn(ProcessLog.CAMEL, "rabbit.state", "RabbitMQ could not be used: " + e.getMessage()); }
    }

    private void declare() {
        RabbitAdmin a = new RabbitAdmin(cf);
        DirectExchange x = new DirectExchange(EXCHANGE, true, false);
        Queue q = QueueBuilder.durable(QUEUE).build();
        a.declareExchange(x); a.declareQueue(q); a.declareBinding(BindingBuilder.bind(q).to(x).with(KEY));
    }
}
