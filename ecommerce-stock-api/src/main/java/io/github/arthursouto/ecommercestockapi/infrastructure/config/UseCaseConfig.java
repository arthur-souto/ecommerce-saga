package io.github.arthursouto.ecommercestockapi.infrastructure.config;

import io.github.arthursouto.ecommercestockapi.application.port.out.ProcessedEventRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.ReservationRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockEventOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommercestockapi.application.usecase.ProcessOrderUseCase;
import io.github.arthursouto.ecommercestockapi.application.usecase.QueryStockUseCase;
import io.github.arthursouto.ecommercestockapi.application.usecase.StockListenerUseCase;
import io.github.arthursouto.ecommercestockapi.application.usecase.UpdateStockUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfig {

    @Bean
    public StockListenerUseCase stockListenerUseCase(TransactionalOutputPort transactionalOutputPort,
                                                         ProcessedEventRepositoryOutputPort processedEventRepository,
                                                         StockRepositoryOutputPort stockRepository) {
        return new StockListenerUseCase(transactionalOutputPort, processedEventRepository, stockRepository);
    }

    @Bean
    public ProcessOrderUseCase processOrderUseCase(TransactionalOutputPort transactionalOutputPort,
                                                   ProcessedEventRepositoryOutputPort processedEventRepository,
                                                   StockRepositoryOutputPort stockRepository,
                                                   ReservationRepositoryOutputPort reservationRepository,
                                                   StockEventOutputPort stockEventOutputPort) {
        return new ProcessOrderUseCase(transactionalOutputPort, processedEventRepository, stockRepository,
                reservationRepository, stockEventOutputPort);
    }

    @Bean
    public QueryStockUseCase queryStockUseCase(StockRepositoryOutputPort stockRepository) {
        return new QueryStockUseCase(stockRepository);
    }

    @Bean
    public UpdateStockUseCase updateStockUseCase(StockRepositoryOutputPort stockRepository,
                                                 TransactionalOutputPort transactionalOutputPort) {
        return new UpdateStockUseCase(stockRepository, transactionalOutputPort);
    }
}
