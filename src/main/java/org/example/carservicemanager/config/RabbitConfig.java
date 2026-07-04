package org.example.carservicemanager.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    private final String exchange;
    private final String queue;
    private final String routingKey;

    public RabbitConfig(@Value("${audit.exchange}") String exchange,
                        @Value("${audit.queue}") String queue,
                        @Value("${audit.routing-key}") String routingKey) {
        this.exchange = exchange;
        this.queue = queue;
        this.routingKey = routingKey;
    }

    private String dlxName() { return exchange + ".dlx"; }
    private String dlqName() { return queue + ".dlq"; }

    @Bean
    TopicExchange auditExchange() {
        return new TopicExchange(exchange, true, false);
    }

    @Bean
    Queue auditQueue() {
        return QueueBuilder.durable(queue)
                .withArgument("x-dead-letter-exchange", dlxName())
                .withArgument("x-dead-letter-routing-key", routingKey)
                .build();
    }

    @Bean
    Binding auditBinding() {
        return BindingBuilder.bind(auditQueue()).to(auditExchange()).with(routingKey);
    }

    @Bean
    TopicExchange auditDlx() {
        return new TopicExchange(dlxName(), true, false);
    }

    @Bean
    Queue auditDlq() {
        return QueueBuilder.durable(dlqName()).build();
    }

    @Bean
    Binding auditDlqBinding() {
        return BindingBuilder.bind(auditDlq()).to(auditDlx()).with(routingKey);
    }

    @Bean
    MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTrustedPackages("org.example.carservicemanager.*");
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }

    @Bean
    RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter converter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(converter);
        template.setMandatory(true);
        return template;
    }
}