package com.xu.taskplatform.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.Document;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@org.springframework.data.mongodb.core.mapping.Document(collection = "raw_event_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RawEventLog {

    @Id
    private String id;

    @Indexed
    @Field("event_id")
    private String eventId;

    @Indexed
    @Field("event_type")
    private String eventType;

    @Field("routing_key")
    private String routingKey;

    @Indexed
    @Field("order_id")
    private String orderId;

    @Field("payload")
    private Document payload;

    @Field("headers")
    private Document headers;

    @Indexed
    @Field("received_at")
    private Instant receivedAt;
}
