package io.github.arthursouto.ecommercecatalogapi.infrastructure.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

@Component
public class MongoConnectionLogger {

    private static final Logger log = LoggerFactory.getLogger(MongoConnectionLogger.class);

    private final MongoTemplate mongoTemplate;

    public MongoConnectionLogger(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void verificarConexao() {
        try {
            mongoTemplate.executeCommand("{ ping: 1 }");
            log.info("MongoDB connection successful: {}", mongoTemplate.getDb().getName());;
        } catch (Exception e) {
            log.error("Failed to connect MongoDB", e);
        }
    }
}