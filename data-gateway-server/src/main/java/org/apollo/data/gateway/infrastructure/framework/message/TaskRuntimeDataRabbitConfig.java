package org.apollo.data.gateway.infrastructure.framework.message;

import org.aopalliance.aop.Advice;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@EnableRabbit
@Configuration
public class TaskRuntimeDataRabbitConfig {

    public static final String EXCHANGE = "data-gateway.task-runtime.exchange";
    public static final String QUEUE = "data-gateway.task-runtime.save.queue";
    public static final String ROUTING_KEY = "task-runtime.save";
    public static final String DEAD_LETTER_EXCHANGE = "data-gateway.task-runtime.dlx";
    public static final String DEAD_LETTER_QUEUE = "data-gateway.task-runtime.save.dlq";
    public static final String DEAD_LETTER_ROUTING_KEY = "task-runtime.save.dead";
    public static final String DAILY_STATS_EXCHANGE = "data-gateway.task-daily-stats.exchange";
    public static final String DAILY_STATS_QUEUE = "data-gateway.task-daily-stats.save.queue";
    public static final String DAILY_STATS_ROUTING_KEY = "task-daily-stats.save";
    public static final String DAILY_STATS_DEAD_LETTER_EXCHANGE = "data-gateway.task-daily-stats.dlx";
    public static final String DAILY_STATS_DEAD_LETTER_QUEUE = "data-gateway.task-daily-stats.save.dlq";
    public static final String DAILY_STATS_DEAD_LETTER_ROUTING_KEY = "task-daily-stats.save.dead";

    @Bean
    public DirectExchange taskRuntimeDataExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue taskRuntimeDataQueue() {
        return QueueBuilder.durable(QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding taskRuntimeDataBinding(Queue taskRuntimeDataQueue,
                                          DirectExchange taskRuntimeDataExchange) {
        return BindingBuilder.bind(taskRuntimeDataQueue)
                .to(taskRuntimeDataExchange)
                .with(ROUTING_KEY);
    }

    @Bean
    public DirectExchange taskRuntimeDataDeadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    public Queue taskRuntimeDataDeadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
    }

    @Bean
    public Binding taskRuntimeDataDeadLetterBinding(Queue taskRuntimeDataDeadLetterQueue,
                                                    DirectExchange taskRuntimeDataDeadLetterExchange) {
        return BindingBuilder.bind(taskRuntimeDataDeadLetterQueue)
                .to(taskRuntimeDataDeadLetterExchange)
                .with(DEAD_LETTER_ROUTING_KEY);
    }

    @Bean
    public DirectExchange transformTaskDailyStatsExchange() {
        return new DirectExchange(DAILY_STATS_EXCHANGE, true, false);
    }

    @Bean
    public Queue transformTaskDailyStatsQueue() {
        return QueueBuilder.durable(DAILY_STATS_QUEUE)
                .deadLetterExchange(DAILY_STATS_DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DAILY_STATS_DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding transformTaskDailyStatsBinding(Queue transformTaskDailyStatsQueue,
                                                  DirectExchange transformTaskDailyStatsExchange) {
        return BindingBuilder.bind(transformTaskDailyStatsQueue)
                .to(transformTaskDailyStatsExchange)
                .with(DAILY_STATS_ROUTING_KEY);
    }

    @Bean
    public DirectExchange transformTaskDailyStatsDeadLetterExchange() {
        return new DirectExchange(DAILY_STATS_DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    public Queue transformTaskDailyStatsDeadLetterQueue() {
        return QueueBuilder.durable(DAILY_STATS_DEAD_LETTER_QUEUE).build();
    }

    @Bean
    public Binding transformTaskDailyStatsDeadLetterBinding(Queue transformTaskDailyStatsDeadLetterQueue,
                                                            DirectExchange transformTaskDailyStatsDeadLetterExchange) {
        return BindingBuilder.bind(transformTaskDailyStatsDeadLetterQueue)
                .to(transformTaskDailyStatsDeadLetterExchange)
                .with(DAILY_STATS_DEAD_LETTER_ROUTING_KEY);
    }

    @Bean
    public MessageConverter rabbitMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory,
                                                                              MessageConverter messageConverter) {
        Advice retryAdvice = RetryInterceptorBuilder.stateless()
                .maxAttempts(3)
                .recoverer(new RejectAndDontRequeueRecoverer())
                .build();
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter);
        factory.setAdviceChain(retryAdvice);
        return factory;
    }
}
