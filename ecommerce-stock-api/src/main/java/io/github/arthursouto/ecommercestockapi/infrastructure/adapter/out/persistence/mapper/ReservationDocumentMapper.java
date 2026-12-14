package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.mapper;

import io.github.arthursouto.ecommercestockapi.domain.model.ReservationDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.ReservationItemDomain;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.ReservationDocument;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.ReservationItemDocument;

public final class ReservationDocumentMapper {

    private ReservationDocumentMapper() {
    }

    public static ReservationDocument toDocument(ReservationDomain reservation) {
        return new ReservationDocument(
                reservation.id(),
                reservation.orderId(),
                reservation.status(),
                reservation.items().stream()
                        .map(item -> new ReservationItemDocument(item.productId(), item.quantity()))
                        .toList(),
                reservation.createdAt()
        );
    }

    public static ReservationDomain toDomain(ReservationDocument document) {
        return new ReservationDomain(
                document.id(),
                document.orderId(),
                document.status(),
                document.items().stream()
                        .map(item -> new ReservationItemDomain(item.productId(), item.quantity()))
                        .toList(),
                document.createdAt()
        );
    }
}
