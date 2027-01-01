package io.twba.tk.cdc.outbox.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.ColumnTransformer;

@Data
@Entity
@Table(schema="outbox_schema", name = "outbox",
        indexes = {
                @Index(name = "idx_outbox_type", columnList = "type"),
                @Index(name = "idx_outbox_epoch", columnList = "epoch")
        })
public class OutboxMessageEntity {

    @Id
    String uuid;
    // Plain text with a cast, so that Hibernate does not need a JSON library of its own.
    @Column(columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    String metadata;
    @Column(columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    String payload;
    String type;
    long epoch;
    String partitionKey;
    int partition;
    String tenantId;
    String correlationId;
    String source;
    String aggregateId;
}
